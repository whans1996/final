<script setup>
// 시안(12-23) Files: 파일 목록·코드·AI 설명
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  createCustomFlowUnit,
  fetchAnalysisConcepts,
  fetchAnalysisFile,
  fetchAnalysisFiles,
  requestFileExplanation,
  searchAnalysisCode,
} from '@/api/analyses'
import { fetchLevels, reportExplanation } from '@/api/analysisExplanations'
import { errorMessage } from '@/api/http'
import { useJourney } from '@/composables/useJourney'
import { splitSentences } from '@/utils/coverLetterLabels'
import { layerLabel, LAYER_ORDER } from '@/utils/layers'
import { parseLines } from '@/utils/interviewFormat'
import DcShell from '../chrome/DcShell.vue'
import { useToast } from '../chrome/useToast'

const route = useRoute()
const router = useRouter()
const { toast, say } = useToast()
const analysisId = computed(() => Number(route.params.id))
const { isRead, setRead, load: loadJourney } = useJourney(analysisId)

const files = ref([])
const concepts = ref([])
const file = ref(null)
const loading = ref(true)
const failed = ref('')
const query = ref('')
const hits = ref([])
const mine = ref('')
const open = ref(false)
const bag = ref([])
const box = ref(null)
let timer
let alive = 0

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const clean = (value) => (value ?? '').replaceAll('`', '')
// 설명은 문장마다 한 문단으로 띄운다 (글머리 '- '는 뺀다)
const linesOf = (text) => splitSentences(clean(text).replace(/^\s*[-•]\s+/gm, ''))
const name = (path) => path?.split('/').pop() ?? ''
const fileId = computed(() => Number(route.query.file) || ordered.value[0]?.id || null)
const rank = (layer) => {
  const i = LAYER_ORDER.indexOf(layer)
  return i < 0 ? LAYER_ORDER.length : i
}
const ordered = computed(() => [...files.value].sort((a, b) => rank(a.layer) - rank(b.layer)))
const q = computed(() => query.value.trim().toLowerCase())
const hitCount = computed(() => {
  const count = {}
  for (const h of hits.value) count[h.fileId] = (count[h.fileId] ?? 0) + 1
  return count
})
const tree = computed(() => {
  const groups = new Map()
  for (const f of ordered.value) {
    if (q.value && !hitCount.value[f.id] && !f.path.toLowerCase().includes(q.value)) continue
    if (!groups.has(f.layer)) groups.set(f.layer, [])
    groups.get(f.layer).push({
      id: f.id,
      t: name(f.path),
      r: q.value && hitCount.value[f.id] ? `${hitCount.value[f.id]}곳` : isRead(f.id) ? '읽음' : '',
    })
  }
  return [...groups].map(([layer, items]) => ({ t: layerLabel(layer), items }))
})
// 근거 링크는 ?lines=a-b, 이 화면 안의 링크는 ?line=n
const range = computed(() => {
  const one = Number(route.query.line) || null
  return parseLines(route.query.lines) ?? (one ? { start: one, end: one } : null)
})
const line = computed(() => range.value?.start ?? null)
const rows = computed(() =>
  (file.value?.content ?? '').split('\n').map((t, i) => ({
    n: i + 1,
    t: t || ' ',
    bg:
      range.value && i + 1 >= range.value.start && i + 1 <= range.value.end
        ? 'rgba(255,92,26,.34)'
        : q.value && t.toLowerCase().includes(q.value)
          ? 'rgba(31,70,240,.5)'
          : 'transparent',
    c: /^\s*(\/\*\*|\*|\/\/|<!--)/.test(t) ? '#A9BCC3' : '#E9F0F1',
  })),
)
const card = computed(() => concepts.value.find((c) => c.fileId === fileId.value)?.concept ?? null)
const inBag = computed(() => bag.value.includes(fileId.value))
// 제목은 요약의 첫 문장만, 나머지는 아래에
const summary = computed(() => {
  const all = clean(file.value?.summary)
  const [head = ''] = all.match(/^.*?[.!?](?=\s|$)/) ?? [all]
  return { head: head || name(file.value?.path), rest: all.slice(head.length).trim() }
})

// 설명의 백틱 이름 가운데 코드에 없는 것. 응답은 모든 수준을 합친 목록이라 보이는 글에 있는 것만 고른다
const QUOTED = new RegExp('`[^`\\n]+`', 'g')
const guessed = computed(() => {
  const shown = [file.value?.summary, file.value?.whyThisWay, file.value?.role]
  const quoted = (shown.join('\n').match(QUOTED) ?? []).flatMap(
    (piece) => piece.match(/[A-Za-z_$][\w$]*/g) ?? [],
  )
  return (file.value?.unverifiedNames ?? []).filter((n) => quoted.includes(n))
})

async function load() {
  loading.value = true
  failed.value = ''
  try {
    files.value = await fetchAnalysisFiles(analysisId.value)
    loadJourney()
    fetchAnalysisConcepts(analysisId.value)
      .then((response) => (concepts.value = response.items ?? []))
      .catch(() => (concepts.value = []))
  } catch (e) {
    failed.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
watch(analysisId, load, { immediate: true })

async function read(id) {
  const turn = ++alive
  if (!id) return
  try {
    let next = await fetchAnalysisFile(analysisId.value, id)
    if (turn !== alive) return
    file.value = next
    await nextTick()
    const target = box.value?.querySelectorAll('p[data-line]')[(line.value ?? 1) - 1]
    if (box.value) box.value.scrollTop = line.value && target ? target.offsetTop - 140 : 0
    while (turn === alive && next.explainStatus === 'PENDING') {
      await sleep(2000)
      next = await fetchAnalysisFile(analysisId.value, id)
      if (turn === alive) file.value = next
    }
  } catch (e) {
    if (turn === alive) failed.value = errorMessage(e)
  }
}
watch(
  fileId,
  (id) => {
    mine.value = ''
    open.value = false
    read(id)
  },
  { immediate: true },
)

watch(q, (value) => {
  clearTimeout(timer)
  if (value.length < 2) {
    hits.value = []
    return
  }
  timer = setTimeout(async () => {
    try {
      const response = await searchAnalysisCode(analysisId.value, value)
      if (q.value === value) hits.value = response.hits ?? []
    } catch {
      hits.value = []
    }
  }, 250)
})

function go(id) {
  const hit = q.value ? hits.value.find((h) => h.fileId === id) : null
  router.replace({
    query: { tab: 'files', file: id, ...(hit ? { line: hit.line } : {}) },
  })
}

async function explain() {
  try {
    await requestFileExplanation(analysisId.value, fileId.value)
    await read(fileId.value)
  } catch (e) {
    say(errorMessage(e))
  }
}

function put() {
  if (inBag.value) bag.value = bag.value.filter((id) => id !== fileId.value)
  else if (bag.value.length < 5) bag.value = [...bag.value, fileId.value]
  else say('한 묶음에 다섯 개까지 추가할 수 있어요')
}

async function makeUnit() {
  try {
    await createCustomFlowUnit(analysisId.value, { fileIds: bag.value })
    bag.value = []
    say('학습 묶음을 만들고 있어요. 끝나면 알려 드려요')
  } catch (e) {
    say(errorMessage(e))
  }
}

async function toggleRead() {
  if (!(await setRead(fileId.value, !isRead(fileId.value)))) say('저장하지 못했어요')
}

async function nextFile() {
  const current = fileId.value
  if (!isRead(current)) await setRead(current, true)
  const list = ordered.value
  const at = list.findIndex((f) => f.id === current)
  const rest = [...list.slice(at + 1), ...list.slice(0, at)]
  const next = rest.find((f) => !isRead(f.id)) ?? rest[0]
  if (next) router.replace({ query: { tab: 'files', file: next.id } })
}

async function report() {
  try {
    const { originalLevel } = await fetchLevels(analysisId.value)
    await reportExplanation(analysisId.value, {
      level: originalLevel,
      targetType: 'FILE',
      targetId: fileId.value,
      field: 'whyThisWay',
      reason: 'CODE_MISMATCH',
    })
    say('알려 줘서 고마워요. 관리자가 확인해요')
  } catch (e) {
    say(errorMessage(e))
  }
}
</script>

<template>
  <DcShell current="projects">
    <div class="pg">
      <p v-if="loading" role="status">불러오는 중</p>
      <p v-else-if="failed" class="er" role="alert">
        {{ failed }} <button type="button" class="lk" @click="load">다시 시도</button>
      </p>
      <p v-else-if="!files.length">볼 수 있는 파일이 없어요.</p>
      <div
        v-else
        class="cols"
        style="
          flex: 1;
          min-height: 0;
          display: grid;
          grid-template-columns: 260px minmax(0, 1.5fr) minmax(0, 1fr);
          gap: 20px;
        "
      >
        <nav class="w fit" aria-label="파일" style="padding: 22px 18px; overflow: auto">
          <label class="sr" for="fq">코드 검색</label>
          <input
            id="fq"
            v-model="query"
            class="in"
            placeholder="코드 검색"
            style="height: 48px; font-size: 16px; padding: 0 18px"
          />
          <template v-for="d in tree" :key="d.t">
            <p class="mu" style="margin: 30px 12px 10px; font-size: 14px; font-weight: 700">
              {{ d.t }}
            </p>
            <button
              v-for="f in d.items"
              :key="f.id"
              type="button"
              :aria-pressed="f.id === fileId"
              :style="`border:0;width:100%;text-align:left;display:flex;align-items:center;gap:8px;min-height:52px;margin-top:6px;padding:0 14px;border-radius:14px;font-size:15px;font-weight:700;background:${f.id === fileId ? '#FFD9C7' : 'transparent'}`"
              @click="go(f.id)"
            >
              <span
                class="g"
                style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap"
                >{{ f.t }}</span
              >
              <span class="s" style="font-weight: 400">{{ f.r }}</span>
            </button>
          </template>
          <p v-if="!tree.length" style="padding: 14px 10px">맞는 코드가 없어요.</p>
        </nav>
        <div
          ref="box"
          class="n mono fit"
          style="padding: 24px 0 26px; overflow: auto; position: relative"
        >
          <p style="padding: 0 24px 20px; font-size: 14px; color: #a9bcc3">{{ file?.path }}</p>
          <p
            v-for="l in rows"
            :data-highlighted="l.n === line || undefined"
            :key="l.n"
            data-line
            :style="`padding:1px 20px 1px 64px;text-indent:-40px;font-size:14px;line-height:2.15;white-space:pre-wrap;overflow-wrap:anywhere;background:${l.bg};color:${l.c}`"
          >
            <span style="display: inline-block; width: 40px; text-indent: 0; color: #a9bcc3">{{
              l.n
            }}</span>{{ l.t }}
          </p>
        </div>
        <section class="w c" style="gap: 26px; min-height: calc(100vh - 136px)">
          <p class="r" style="gap: 8px">
            <span class="ai">AI 설명</span>
            <span v-if="guessed.length" class="t" data-badge="guess">추정</span>
          </p>
          <p v-if="guessed.length" class="s mu" data-message="unverified-names">
            코드에서 찾지 못한 이름이 있어요: {{ guessed.join(', ') }}
          </p>
          <h1
            data-section="file-summary"
            style="font-size: 23px; line-height: 1.55; letter-spacing: -0.02em"
          >
            {{ summary.head }}
          </h1>
          <div v-if="summary.rest" class="c" style="gap: 20px">
            <p v-for="(line, i) in linesOf(summary.rest)" :key="i" style="line-height: 1.9">
              {{ line }}
            </p>
          </div>
          <template v-if="file && file.explainStatus !== 'DONE' && !file.whyThisWay">
            <p v-if="file.explainStatus === 'PENDING'" role="status">설명을 만들고 있어요</p>
            <button v-else type="button" class="b bl" @click="explain">설명 만들기</button>
          </template>
          <template v-else-if="!open">
            <p>이 파일은 왜 이렇게 썼을까요?</p>
            <label class="sr" for="fw">내 생각 먼저</label>
            <textarea
              id="fw"
              v-model="mine"
              class="ta"
              maxlength="1000"
              placeholder="내 생각을 한 줄로"
              style="flex: 1; min-height: 110px"
            ></textarea>
            <div class="r" style="gap: 8px">
              <button
                type="button"
                class="b bl g"
                :disabled="mine.trim().length < 5"
                @click="open = true"
              >
                먼저 직접 써 보기
              </button>
              <button type="button" class="b" @click="open = true">바로 보기</button>
            </div>
          </template>
          <div v-else class="drop c" style="gap: 30px">
            <div v-if="mine.trim()">
              <h2 style="font-size: 18px">내 생각</h2>
              <p>{{ mine }}</p>
            </div>
            <div>
              <h2 style="font-size: 20px; color: #1f46f0">왜 이렇게 썼나요</h2>
              <p
                v-for="(line, i) in linesOf(file?.whyThisWay || file?.role)"
                :key="i"
                style="margin-top: 14px; line-height: 1.9"
              >
                {{ line }}
              </p>
            </div>
            <div v-if="file?.commonMisconception">
              <h2 style="font-size: 20px">흔한 오해</h2>
              <p
                v-for="(line, i) in linesOf(file.commonMisconception)"
                :key="i"
                style="margin-top: 14px; line-height: 1.9"
              >
                {{ line }}
              </p>
            </div>
            <button
              v-if="card"
              type="button"
              class="b"
              style="align-self: flex-start"
              @click="router.push(`/concepts/${card.id}`)"
            >
              개념 카드: {{ card.name.split(' (')[0] }}
            </button>
          </div>
          <div class="c" style="margin-top: auto; gap: 8px">
            <div class="r" style="gap: 8px">
              <button type="button" class="b" style="flex: 1; padding: 0 12px" @click="put">
                {{
                  inBag ? `추가한 파일 빼기 · ${bag.length}` : `지금 파일 추가 ${bag.length} / 5`
                }}
              </button>
              <button
                type="button"
                class="b"
                style="flex: 1; padding: 0 12px"
                :disabled="!bag.length"
                @click="makeUnit"
              >
                학습 묶음 만들기
              </button>
            </div>
            <div class="r" style="gap: 8px">
              <button type="button" class="b" style="flex: 1; padding: 0 12px" @click="toggleRead">
                {{ isRead(fileId) ? '✓ 읽음' : '읽음으로 표시' }}
              </button>
              <button type="button" class="b or" style="flex: 1; padding: 0 12px" @click="nextFile">
                다음 파일
                <svg
                  aria-hidden="true"
                  width="22"
                  height="22"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="3"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                  style="flex: none"
                >
                  <path d="M4 12H20M14 6l6 6-6 6" />
                </svg>
              </button>
            </div>
            <button type="button" class="lk" style="align-self: flex-start" @click="report">
              설명이 틀렸어요
            </button>
          </div>
        </section>
      </div>
    </div>
    <p v-if="toast" role="status" class="drop tst">{{ toast }}</p>
  </DcShell>
</template>
