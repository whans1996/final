<script setup>
// AU-1 AC23: 지도 노드를 더블클릭하거나 "메서드 보기"를 누르면 지도를 바꾸지 않고 옆 패널에 메서드 목록과 코드 미리 보기를 띄운다.
// 메서드를 누르면 패널 안에서 그 줄 범위를 칠해 보이고(UX-7 AC11), 파일 탭으로 가는 링크는 따로 둔다 (지도 맥락 유지).
// UX-7 AC32: 순서는 한 줄 역할 → 이 파일이 부르는 곳 → 이 파일을 부르는 곳 → 핵심 메서드 → 관련 개념 → 코드(접힘).
// AC33 연결 항목을 누르면 그 파일을 고르고, AC36 "왜?"를 누르면 그 연결의 근거 줄·쉬운 문장·관련 개념 카드를 보인다.
// AC35 이 파일의 원문으로 나가는 선의 이름표(호출 이름)를 뽑아 부모에 labels로 알린다.
import { computed, nextTick, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { X } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import { fetchAnalysisFile, fetchFileSymbols } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { symbolLines } from '@/utils/structureZoom'
import { EDGE_CONCEPT, EDGE_TYPE_LABELS, edgeLabelFromLine, whySentence } from '@/utils/mapEdges'
import { keepRoomQuery } from '@/utils/codeLink'

const route = useRoute()

const props = defineProps({
  analysisId: { type: Number, required: true },
  // { fileId, name, path, role? }
  file: { type: Object, required: true },
  // UX-7 AC32: 구조 응답 { nodes, edges } (연결 목록을 만든다). 없으면 연결 절을 그리지 않는다
  structure: { type: Object, default: null },
  // UX-7 AC36: 설명할 연결 { from, to, type, line } (지도에서 선을 눌렀을 때)
  whyEdge: { type: Object, default: null },
  // UX-7 AC32: 이 분석의 개념 연결 [{ conceptId, name, fileId }]
  concepts: { type: Array, default: () => [] },
  // UX-17 AC30: 지도 아래 온 폭에 놓일 때. 부르는 곳·불리는 곳·메서드를 세 칸으로 나눈다
  wide: { type: Boolean, default: false },
})
const emit = defineEmits(['close', 'select-file', 'why', 'labels'])

const nodeById = computed(() => new Map((props.structure?.nodes ?? []).map((n) => [n.fileId, n])))
const role = computed(() => props.file.role ?? nodeById.value.get(props.file.fileId)?.role ?? '')
function connections(direction) {
  const id = props.file.fileId
  const seen = new Set()
  return (props.structure?.edges ?? [])
    .filter((e) => (direction === 'out' ? e.from === id : e.to === id))
    .filter((e) => {
      const key = `${e.from}-${e.to}`
      if (seen.has(key)) return false
      seen.add(key)
      return true
    })
    .map((e) => ({ edge: e, node: nodeById.value.get(direction === 'out' ? e.to : e.from) }))
    .filter((c) => c.node)
}
const outgoing = computed(() => connections('out'))
const incoming = computed(() => connections('in'))
const relatedConcepts = computed(() => {
  const seen = new Set()
  return props.concepts.filter((c) => {
    if (c.fileId !== props.file.fileId || seen.has(c.conceptId)) return false
    seen.add(c.conceptId)
    return true
  })
})
const why = computed(() => {
  const e = props.whyEdge
  if (!e) return null
  const from = nodeById.value.get(e.from)?.name ?? `파일 ${e.from}`
  const to = nodeById.value.get(e.to)?.name ?? `파일 ${e.to}`
  return {
    from,
    to,
    sentence: whySentence(e, from, to),
    evidence: e.line
      ? {
          query: {
            ...keepRoomQuery(route?.query),
            tab: 'files',
            file: String(e.from),
            lines: `${e.line}-${e.line}`,
          },
        }
      : { query: { ...keepRoomQuery(route?.query), tab: 'files', file: String(e.from) } },
    concept: EDGE_CONCEPT[e.type] ?? EDGE_CONCEPT.IMPORT,
    typeLabel: EDGE_TYPE_LABELS[e.type] ?? e.type,
  }
})
const codeOpen = ref(false)

const KIND_LABELS = { METHOD: '메서드', CONSTRUCTOR: '생성자', FUNCTION: '함수' }
const PREVIEW_LINES = 30

const symbols = ref(null)
const content = ref('')
const loading = ref(false)
const error = ref('')
const picked = ref(null)
const latest = useLatestRequest()

async function load() {
  const req = latest.begin()
  symbols.value = null
  content.value = ''
  picked.value = null
  loading.value = true
  error.value = ''
  try {
    const [s, f] = await Promise.all([
      fetchFileSymbols(props.analysisId, props.file.fileId),
      fetchAnalysisFile(props.analysisId, props.file.fileId),
    ])
    if (!req.isCurrent()) return
    symbols.value = s.symbols
    content.value = f.content ?? ''
    emitLabels()
  } catch (e) {
    if (req.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}
watch(() => props.file.fileId, load, { immediate: true })

const allLines = computed(() => content.value.split('\n'))

// UX-7 AC35: 이 파일에서 나가는 선의 이름표 (근거 줄의 호출 이름)
function emitLabels() {
  const lines = content.value.split('\n')
  const labels = {}
  for (const { edge } of connections('out')) {
    labels[`${edge.from}-${edge.to}`] = edgeLabelFromLine(
      edge.line ? lines[edge.line - 1] : null,
      edge.type,
      edge.line ?? null,
    )
  }
  emit('labels', labels)
}
// 고른 메서드 줄 범위(앞뒤 맥락 2줄 포함), 고르지 않았으면 파일 앞 30줄
// UX-7 AC11: 메서드 줄은 형광펜(bg-highlight-line)으로 칠하고, 고르면 코드 상자를 그 첫 줄로 스크롤한다
const CONTEXT_LINES = 2
const preview = computed(() => {
  const s = picked.value
  const total = allLines.value.length
  const start = s ? Math.max(1, s.startLine - CONTEXT_LINES) : 1
  const end = s ? Math.min(total, s.endLine + CONTEXT_LINES) : Math.min(total, PREVIEW_LINES)
  return allLines.value.slice(start - 1, end).map((text, i) => {
    const no = start + i
    return { no, text, hl: Boolean(s) && no >= s.startLine && no <= s.endLine }
  })
})
const previewEl = ref(null)
watch(picked, async (symbol) => {
  if (!symbol) return
  codeOpen.value = true
  await nextTick()
  const box = previewEl.value
  const first = box?.querySelector('[data-hl]')
  if (box && first) box.scrollTop = Math.max(0, first.offsetTop - box.offsetTop)
})

function fileTabLink(symbol) {
  const query = {
    ...keepRoomQuery(route?.query),
    tab: 'files',
    file: String(props.file.fileId),
  }
  if (symbol) query.lines = symbolLines(symbol)
  return { query }
}
</script>

<template>
  <aside
    class="flex min-w-0 flex-col gap-2 rounded-md bg-surface p-5"
    :class="wide ? 'sm:px-6' : 'lg:w-96 lg:shrink-0'"
    :aria-label="`${file.name} 파일 설명과 연결`"
    data-section="methods"
  >
    <div class="flex items-start gap-2">
      <div class="min-w-0 flex-1">
        <h3 class="m-0 text-base wrap-anywhere">{{ file.name }}</h3>
        <p class="m-0 truncate font-mono text-xs text-text-muted" :title="file.path">
          {{ file.path }}
        </p>
      </div>
      <button
        type="button"
        class="inline-flex size-11 cursor-pointer items-center justify-center rounded-full bg-field hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
        aria-label="패널 닫기"
        data-action="close-methods"
        @click="emit('close')"
      >
        <X class="size-4" aria-hidden="true" />
      </button>
    </div>
    <p v-if="loading" class="m-0 text-sm text-text-muted" role="status">불러오는 중</p>
    <div v-else-if="error" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ error }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-symbols" @click="load">
        다시 시도
      </BaseButton>
    </div>
    <template v-else-if="symbols">
      <p v-if="role" class="m-0 text-sm" data-field="file-role">{{ role }}</p>

      <section
        v-if="why"
        class="flex flex-col gap-1 rounded-sm bg-primary-soft p-4 text-sm"
        data-section="why-edge"
        aria-live="polite"
      >
        <h4 class="m-0 text-sm font-bold">왜 연결됐나 · {{ why.typeLabel }}</h4>
        <p class="m-0">{{ why.sentence }}</p>
        <RouterLink :to="why.evidence" class="self-start" data-action="why-evidence">
          근거 코드 보기 ({{ why.from }}<template v-if="whyEdge.line">:{{ whyEdge.line }}</template
          >)
        </RouterLink>
        <RouterLink
          :to="{ path: '/concepts', query: { keyword: why.concept.keyword } }"
          class="self-start"
          data-action="why-concept"
        >
          관련 개념: {{ why.concept.label }}
        </RouterLink>
      </section>

      <div :class="wide ? 'grid gap-x-8 gap-y-4 pt-2 sm:grid-cols-2 lg:grid-cols-3' : 'contents'">
        <section v-if="structure" class="flex min-w-0 flex-col gap-1" data-section="calls">
          <h4 class="m-0 text-sm font-bold">이 파일이 부르는 곳 {{ outgoing.length }}</h4>
          <p v-if="outgoing.length === 0" class="m-0 text-sm text-text-muted">없어요.</p>
          <ul v-else class="m-0 flex list-none flex-col gap-0.5 ps-0">
            <li
              v-for="c in outgoing"
              :key="`out-${c.node.fileId}`"
              class="flex items-center gap-1"
              :data-connection="c.node.fileId"
            >
              <span class="w-16 shrink-0 text-xs text-text-muted">{{
                EDGE_TYPE_LABELS[c.edge.type] ?? c.edge.type
              }}</span>
              <button
                type="button"
                class="min-w-0 flex-1 truncate rounded-sm px-1 text-left font-mono text-sm hover:underline focus-visible:outline-2 focus-visible:outline-primary"
                :title="c.node.path"
                data-action="select-connection"
                @click="emit('select-file', c.node)"
              >
                {{ c.node.name }}
              </button>
              <button
                type="button"
                class="rounded-sm px-1 text-xs text-primary underline"
                data-action="why-connection"
                @click="emit('why', c.edge)"
              >
                왜?
              </button>
            </li>
          </ul>
        </section>
        <section v-if="structure" class="flex min-w-0 flex-col gap-1" data-section="called-by">
          <h4 class="m-0 text-sm font-bold">이 파일을 부르는 곳 {{ incoming.length }}</h4>
          <p v-if="incoming.length === 0" class="m-0 text-sm text-text-muted">없어요.</p>
          <ul v-else class="m-0 flex list-none flex-col gap-0.5 ps-0">
            <li
              v-for="c in incoming"
              :key="`in-${c.node.fileId}`"
              class="flex items-center gap-1"
              :data-connection="c.node.fileId"
            >
              <span class="w-16 shrink-0 text-xs text-text-muted">{{
                EDGE_TYPE_LABELS[c.edge.type] ?? c.edge.type
              }}</span>
              <button
                type="button"
                class="min-w-0 flex-1 truncate rounded-sm px-1 text-left font-mono text-sm hover:underline focus-visible:outline-2 focus-visible:outline-primary"
                :title="c.node.path"
                data-action="select-connection"
                @click="emit('select-file', c.node)"
              >
                {{ c.node.name }}
              </button>
              <button
                type="button"
                class="rounded-sm px-1 text-xs text-primary underline"
                data-action="why-connection"
                @click="emit('why', c.edge)"
              >
                왜?
              </button>
            </li>
          </ul>
        </section>

        <section class="flex min-w-0 flex-col gap-1" data-section="symbols">
          <h4 class="m-0 text-sm font-bold">핵심 메서드</h4>
          <p
            v-if="symbols.length === 0"
            class="m-0 text-sm text-text-muted"
            data-message="no-symbols"
          >
            이 파일에서 메서드를 찾지 못했어요.
          </p>
          <ul v-else class="m-0 flex max-h-48 list-none flex-col overflow-y-auto ps-0">
            <li v-for="symbol in symbols" :key="`${symbol.name}-${symbol.startLine}`">
              <button
                type="button"
                class="w-full rounded-sm px-1 py-1 text-left hover:bg-surface-raised focus-visible:outline-2 focus-visible:outline-primary"
                :aria-pressed="picked === symbol ? 'true' : 'false'"
                :class="picked === symbol ? 'bg-primary-soft' : ''"
                data-action="open-symbol"
                @click="picked = symbol"
              >
                <span class="font-mono text-sm">{{ symbol.name }}</span>
                <span class="text-xs text-text-muted">
                  · {{ KIND_LABELS[symbol.kind] ?? symbol.kind }} · L{{ symbolLines(symbol) }}</span
                >
              </button>
            </li>
          </ul>
        </section>
      </div>
      <section
        v-if="relatedConcepts.length"
        class="flex flex-col gap-1"
        data-section="file-concepts"
      >
        <h4 class="m-0 text-sm font-bold">관련 개념</h4>
        <ul class="m-0 flex list-none flex-wrap gap-x-3 gap-y-1 ps-0">
          <li v-for="c in relatedConcepts" :key="c.conceptId">
            <RouterLink :to="`/concepts/${c.conceptId}`" class="text-sm" data-action="file-concept">
              {{ c.name }}
            </RouterLink>
          </li>
        </ul>
      </section>
      <details :open="codeOpen" data-fold="code" @toggle="codeOpen = $event.target.open">
        <summary class="cursor-pointer text-sm font-bold">코드 보기</summary>
        <pre
          ref="previewEl"
          class="m-0 mt-2 max-h-72 overflow-auto rounded-sm bg-night p-4 text-xs leading-5 text-night-text [--vn-highlight-line:var(--vn-highlight-night)]"
          data-role="code-preview"
        ><code><span v-for="line in preview" :key="line.no" class="block" :class="line.hl ? 'bg-(--vn-highlight-line)' : ''" :data-hl="line.hl ? '' : undefined"><span class="me-2 inline-block w-8 text-right text-night-muted select-none">{{ line.no }}</span>{{ line.text }}</span></code></pre>
      </details>
      <RouterLink :to="fileTabLink(picked)" class="self-start text-sm" data-action="open-file-tab">
        파일 탭에서 열기
      </RouterLink>
    </template>
  </aside>
</template>
