<script setup>
// UX-8 AC29 흐름 읽기 단계: 단계를 하나씩 보인다. 위의 진행 길·표지판은 부모가 그린다. UX-18 시안 read: 한 줄 문장을 크게, 그 아래
// 코드 상자(`파일:줄`, 근거 줄 강조)와 근거 줄에 꽂힌 "왜?"(FlowWhyPin). "왜?"는 먼저 스스로 떠올려 보게 눌러서 연다(why). 이전·다음, 마지막 단계에서 "다 읽었어요"(done)를 부모가 PUT …/read로 남긴다.
// AC34: 근거가 약한 단계(grounded=false)는 "추정" 배지.
// 지금 단계는 부모가 주소(?step=, 1부터)에 둔다 (index, v-model).
import { computed, nextTick, ref, watch } from 'vue'
import { ArrowLeft, ArrowRight } from 'lucide-vue-next'
import { fetchAnalysisFile } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'
import CodeViewer from '@/components/analysis/CodeViewer.vue'
import TableNote from '@/components/analysis/TableNote.vue'
import FlowBar from './FlowBar.vue'
import FlowWhyPin from './FlowWhyPin.vue'
import { layerOf } from './railSteps'
import FactBadge from '@/components/analysis/room/FactBadge.vue'
import { useHotkeys } from '@/composables/useHotkeys'
import { fileLinesLabel } from '@/utils/codeLink'

const props = defineProps({
  analysisId: { type: Number, required: true },
  steps: { type: Array, required: true },
  /** 로그인한 회원이면 마지막 단계에 "다 읽었어요" */
  canMarkRead: { type: Boolean, default: true },
  marking: { type: Boolean, default: false },
  /** "왜?"를 연 단계 순서 */
  opened: { type: Set, default: () => new Set() },
})
const index = defineModel('index', { type: Number, default: 0 })
const emit = defineEmits(['done', 'select-file', 'why'])

const step = computed(() => props.steps[index.value] ?? null)
const layerName = computed(() => layerOf(step.value?.table ? 'entity' : step.value?.layer)[1])
const isLast = computed(() => index.value >= props.steps.length - 1)
const whyOpen = computed(() => props.opened.has(step.value?.order))

function baseName(path) {
  const parts = String(path ?? '').split(/[\\/]/)
  return parts[parts.length - 1] || String(path ?? '')
}

// 파일 내용은 단계가 바뀔 때 부른다. 같은 파일이면 다시 부르지 않는다
const files = ref({})
const fileError = ref('')
const latest = useLatestRequest()
async function loadFile(fileId) {
  // 앞 단계 파일의 오류 문구가 이미 받은 다른 파일 코드를 가리지 않게 먼저 지운다 (진행 중인 앞 요청도 무효)
  fileError.value = ''
  if (fileId == null || files.value[fileId]) {
    latest.invalidate()
    return
  }
  const req = latest.begin()
  try {
    const file = await fetchAnalysisFile(props.analysisId, fileId)
    if (!req.isCurrent()) return
    files.value = { ...files.value, [fileId]: file }
  } catch (error) {
    if (req.isCurrent()) fileError.value = errorMessage(error)
  }
}
watch(() => step.value?.fileId, loadFile, { immediate: true })

const content = computed(() => files.value[step.value?.fileId]?.content ?? null)
const highlight = computed(() => {
  const s = step.value
  if (!s || s.startLine == null) return null
  return { start: s.startLine, end: s.endLine ?? s.startLine }
})
// AC39: 근거 줄로 페이지를 끌어내리지 않는다 (흐름을 열면 제목·단계 버튼이 화면 밖으로 밀렸다).
// CodeViewer의 scrollIntoView는 끄고(scroll-ready=false), 큰 화면 상자(boxed) 안만 근거 줄로 옮긴다
const viewer = ref(null)
watch(
  [content, highlight],
  async ([text, range]) => {
    if (text == null || !range) return
    await nextTick()
    viewer.value?.reveal(range.start, range.end)
  },
  { flush: 'post' },
)

const where = computed(() => {
  const s = step.value
  if (!s) return ''
  return s.startLine != null
    ? fileLinesLabel(s.path, s.startLine, s.endLine ?? s.startLine)
    : baseName(s.path)
})

function go(i) {
  if (i >= 0 && i < props.steps.length) index.value = i
}

// FR-1d AC42: ←/→ 키로 단계를 넘긴다 (입력창·대화상자 안의 키는 useHotkeys가 거른다)
useHotkeys(
  { ArrowLeft: () => go(index.value - 1), ArrowRight: () => go(index.value + 1) },
  { label: '이전·다음 단계' },
)
</script>

<template>
  <div class="flex min-w-0 flex-1 flex-col" data-section="flow-read">
    <p
      v-if="steps.length === 0"
      class="m-0 mx-auto w-full max-w-[45rem] text-text-muted"
      data-message="no-steps"
    >
      이 흐름의 단계를 아직 만들지 못했어요.
    </p>
    <template v-else>
      <article
        v-if="step"
        class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-4 pb-6 sm:gap-5"
        :data-read-step="step.order"
      >
        <div class="flex min-w-0 flex-col items-start gap-2.5" aria-live="polite">
          <p class="m-0 flex flex-wrap items-center gap-2 text-xs font-bold">
            <span class="rounded-sm bg-way-soft px-3 py-1" data-field="step-layer"
              >{{ index + 1 }}단계<template v-if="layerName"> · {{ layerName }}</template></span
            >
            <BaseBadge v-if="step.grounded === false" tone="neutral" data-badge="guess"
              >추정</BaseBadge
            >
            <!-- 단계 문장은 AI가 쓴 설명이다 (grounded는 문장 속 이름이 코드에 있는지만 본다, PR #592 Codex) -->
            <FactBadge
              v-if="step.sentence"
              kind="ai"
              class="font-normal"
              data-field="sentence-fact"
            />
          </p>
          <h3
            v-if="step.sentence"
            class="m-0 leading-snug font-black tracking-tight break-keep wrap-anywhere"
            :class="step.sentence.length <= 44 ? 'text-xl sm:text-2xl' : 'text-lg sm:text-xl'"
            data-field="sentence"
          >
            <InlineCode :text="step.sentence" />
          </h3>
        </div>

        <div class="relative flex min-w-0 flex-col overflow-hidden rounded-md bg-night">
          <p
            class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1 px-4 pt-3 pb-1"
            data-field="step-where"
          >
            <button
              type="button"
              class="min-h-9 cursor-pointer rounded-sm font-mono text-xs font-bold wrap-anywhere text-night-text underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-night-text"
              :title="step.path"
              data-action="step-file"
              @click="
                emit(
                  'select-file',
                  step.fileId,
                  highlight ? `${highlight.start}-${highlight.end}` : null,
                )
              "
            >
              {{ where }}
            </button>
            <!-- 파일·줄 위치와 아래 코드는 내 코드 그대로다 -->
            <FactBadge kind="code" class="ms-auto align-middle" on-night />
          </p>
          <p v-if="fileError" class="m-0 px-4 py-6 text-sm" role="alert">{{ fileError }}</p>
          <p v-else-if="content == null" class="m-0 px-4 py-6 text-sm text-night-muted">
            코드를 불러오는 중…
          </p>
          <CodeViewer
            v-else
            ref="viewer"
            :key="step.fileId"
            :content="content"
            :label="`${baseName(step.path)} 코드`"
            :highlight="highlight"
            :focus-on-highlight="false"
            :scroll-ready="false"
            trace
            fill
            class="transition-[max-height] duration-300"
            :class="
              whyOpen || !step.why
                ? 'max-h-[clamp(11rem,calc(100dvh-37rem),40rem)]'
                : 'max-h-[clamp(13rem,calc(100dvh-28rem),46rem)]'
            "
            data-role="step-code"
          />
          <!-- 모르는 줄에서 여는 "왜?". 먼저 스스로 떠올려 보게 눌러서 연다 -->
          <FlowWhyPin
            v-if="step.why && !whyOpen"
            :viewer="content == null ? null : viewer"
            :highlight="highlight"
          >
            <button
              type="button"
              class="press min-h-12 cursor-pointer rounded-[15px_15px_15px_4px] bg-primary px-5 text-base font-black text-on-solid [--edge:var(--sign-why-dark)] hover:bg-primary/90 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
              aria-expanded="false"
              data-action="open-why"
              @click="emit('why', step.order)"
            >
              왜?
            </button>
          </FlowWhyPin>
        </div>

        <div
          v-if="step.why && whyOpen"
          class="way-pop rounded-[4px_18px_18px_18px] border-2 border-primary bg-primary-soft px-5 py-4"
          data-field="why"
        >
          <p class="m-0 text-base leading-relaxed break-keep wrap-anywhere">
            <span class="font-black text-primary">왜?</span> <InlineCode :text="step.why" />
            <FactBadge kind="ai" class="ms-1 align-middle" />
          </p>
        </div>
        <TableNote v-if="step.table" :table="step.table" />
      </article>
      <FlowBar>
        <template #back>
          <slot name="back" />
          <button
            v-if="index > 0"
            type="button"
            class="grid size-11 cursor-pointer place-items-center rounded-sm text-text-muted hover:bg-field hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary"
            aria-label="이전 단계"
            data-action="read-prev"
            @click="go(index - 1)"
          >
            <ArrowLeft class="size-5" aria-hidden="true" />
          </button>
        </template>
        <BaseButton v-if="!isLast" data-action="read-next" @click="go(index + 1)">
          다음 단계 <ArrowRight class="size-5" aria-hidden="true" />
        </BaseButton>
        <BaseButton
          v-else-if="canMarkRead"
          data-action="read-done"
          :loading="marking"
          loading-label="남기는 중…"
          @click="emit('done')"
        >
          다 읽었어요 <ArrowRight class="size-5" aria-hidden="true" />
        </BaseButton>
      </FlowBar>
    </template>
  </div>
</template>
