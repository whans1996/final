<script>
// 자동 재생 간격 (AC11)
export const AUTO_PLAY_MS = 4000
</script>

<script setup>
// 실행 흐름 재생 패널 (U-1a AC7~AC13). AnalysisFlowCard의 단계 목록 자리에 열린다.
// 단계를 이전·다음·칩·←→ 키(또는 자동 재생)로 넘기면 그 단계 파일을 불러 symbol의 선언 블록에 형광펜을 칠하고
// 범위 첫 줄을 코드 상자 가운데로 옮긴다. 위치는 utils/symbolRange가 찾고, 못 찾으면 파일 전체와 안내를 보여 준다.
// 파일은 패널이 열린 동안 fileId별로 한 번만 부르고, 늦게 온 앞 단계 응답은 버린다 (useLatestRequest).
// 동작 줄이기(reduce)면 자동 재생이 없고 형광펜·스크롤도 즉시다.
// UX-18: 재생 칸이 넓으면(컨테이너 42rem 이상) 큰 길(WayRoad)에서 캐릭터가 같은 index의 층으로 걸어간다 (층 쌓기 판을 대신한다).
// 길은 그림이라 aria-hidden이고 읽기·이동은 칩·단계 설명이 맡는다. 좁으면 길을 숨기고 칩만 둔다.
import { computed, inject, onBeforeUnmount, onMounted, reactive, ref, unref, watch } from 'vue'
import { ChevronLeft, ChevronRight, List, Pause, Play } from 'lucide-vue-next'
import { fetchAnalysisFile } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { TAB_ACTIVE } from '@/composables/usePolling'
import { findSymbolRange } from '@/utils/symbolRange'
import { stepGradeReason } from '@/utils/flowEvidence'
import GradeMark from '@/components/analysis/GradeMark.vue'
import { layerLabel } from '@/utils/layers'
import BaseButton from '@/components/common/BaseButton.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import ShikiCode from '@/components/replay/ShikiCode.vue'
import WayRoad from '@/components/way/WayRoad.vue'
import FlowSequence from '@/components/replay/FlowSequence.vue'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  flow: { type: Object, required: true },
  // WP-5 AC26: 지금 단계(1부터, 주소 ?step=). 바뀌면 그 단계로 가고, 패널에서 옮기면 update:stepNo를 낸다
  stepNo: { type: Number, default: 1 },
})

const emit = defineEmits(['close', 'update:stepNo'])

const reduced = useReducedMotion()
const root = ref(null)
const latest = useLatestRequest()

const steps = computed(() => props.flow.steps ?? [])
const index = ref(0)
const step = computed(() => steps.value[index.value] ?? steps.value[0] ?? null)
const stops = computed(() =>
  steps.value.map((s) => ({ key: s.no, label: s.layer ? layerLabel(s.layer) : `${s.no}단계` })),
)
const isFirst = computed(() => index.value <= 0)
const isLast = computed(() => index.value >= steps.value.length - 1)

// fileId → { status: 'loading' | 'done' | 'error', req?, file?, message? }
const files = reactive({})

const entry = computed(() => (step.value?.fileId == null ? null : files[step.value.fileId]))
// 'none'(분석 밖 파일) | 'loading' | 'done' | 'error'
const status = computed(() => {
  if (step.value?.fileId == null) return 'none'
  return entry.value?.status ?? 'loading'
})
const range = computed(() => {
  if (status.value !== 'done') return null
  const { file } = entry.value
  // WP-5 AC9: BE가 준 줄 범위가 있으면 그것을, 없을 때만 FE가 찾는다
  if (step.value.startLine != null) {
    return { start: step.value.startLine, end: step.value.endLine ?? step.value.startLine }
  }
  return findSymbolRange(file.content, step.value.symbol, step.value.path || file.path)
})
const stepIndex = computed(() => (step.value ? steps.value.indexOf(step.value) : -1))

function ensureFile(fileId) {
  if (fileId == null) return
  const current = files[fileId]
  if (current?.status === 'done') return
  if (current?.status === 'loading' && current.req.isCurrent()) return
  const req = latest.begin()
  files[fileId] = { status: 'loading', req }
  const settle = (next) => {
    if (req.isCurrent()) files[fileId] = next
    // 늦은 응답은 버린다. 그 단계로 돌아가면 다시 부르도록 이 요청의 자리를 비운다
    else if (files[fileId]?.req === req) delete files[fileId]
  }
  fetchAnalysisFile(props.analysisId, fileId).then(
    (file) => settle({ status: 'done', file }),
    (error) => settle({ status: 'error', message: errorMessage(error) }),
  )
}

function retry() {
  const fileId = step.value?.fileId
  if (fileId == null) return
  delete files[fileId]
  ensureFile(fileId)
}

watch(() => step.value?.fileId, ensureFile, { immediate: true })

// ---------- 이동·자동 재생 ----------

const playing = ref(false)
let timer = null

function clearTimer() {
  if (timer !== null) {
    clearTimeout(timer)
    timer = null
  }
}

function go(next) {
  index.value = Math.min(Math.max(next, 0), Math.max(steps.value.length - 1, 0))
}

// WP-5 AC26: 주소의 단계로 시작·이동하고, 패널에서 옮긴 단계를 올린다 (같은 값이면 내지 않는다)
go(props.stepNo - 1)
watch(
  () => props.stepNo,
  (value) => go(value - 1),
)
watch(index, (value) => {
  if (value + 1 !== props.stepNo) emit('update:stepNo', value + 1)
})

// 이전·다음 버튼은 자동 재생을 멈춘다. 칩·키는 멈추지 않고 그 단계부터 다시 센다
function stepBy(delta) {
  playing.value = false
  go(index.value + delta)
}

function onKey(event) {
  if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return
  if (event.altKey || event.metaKey || event.ctrlKey || event.shiftKey) return
  // 코드 상자 안에서는 ←→가 가로 스크롤이다
  if (event.target?.closest?.('[data-code-box]')) return
  event.preventDefault()
  go(index.value + (event.key === 'ArrowRight' ? 1 : -1))
}

function togglePlay() {
  playing.value = !playing.value
}

// 지금 단계 표시가 끝난 뒤(파일 불러오기 중이 아닐 때)부터 4초를 센다
function schedule() {
  clearTimer()
  if (!playing.value || reduced.value) return
  if (isLast.value) {
    playing.value = false
    return
  }
  if (status.value === 'loading') return
  timer = setTimeout(() => {
    timer = null
    go(index.value + 1)
  }, AUTO_PLAY_MS)
}

watch([index, status, playing, reduced], schedule)

// 열리면 패널에 포커스를 둬 ←→ 키를 바로 쓰게 한다 (AC13)
onMounted(() => root.value?.focus())
onBeforeUnmount(clearTimer)
// 숨겨 둔 탭 패널(TabActiveScope) 안이면 숨길 때 자동 재생을 멈춘다. 돌아와서 보지 않은 단계가 지나가 있지 않게 (UC-5 D4, PR 499 Codex)
const tabActive = inject(TAB_ACTIVE, null)
if (tabActive != null) {
  watch(
    () => unref(tabActive),
    (on) => {
      if (!on) playing.value = false
    },
  )
}
</script>

<template>
  <section
    ref="root"
    class="@container flex min-w-0 flex-col gap-3 rounded-md focus:outline-none focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
    data-replay
    aria-label="흐름 재생"
    tabindex="-1"
    @keydown="onKey"
  >
    <div
      v-if="steps.length > 1"
      class="hidden overflow-x-clip pt-2 @2xl:block"
      aria-hidden="true"
      data-role="replay-road"
    >
      <WayRoad :stops="stops" :at="index" :buddy="104" />
    </div>

    <div class="flex flex-wrap items-center gap-2">
      <p class="m-0 min-w-16 font-num text-lg font-bold" data-replay-progress aria-live="polite">
        {{ index + 1 }} / {{ steps.length }}
      </p>
      <div class="ms-auto flex flex-wrap gap-2">
        <BaseButton
          variant="secondary"
          size="sm"
          data-action="replay-prev"
          aria-label="이전 단계"
          :disabled="isFirst"
          @click="stepBy(-1)"
        >
          <ChevronLeft class="size-4" aria-hidden="true" />이전
        </BaseButton>
        <BaseButton
          size="sm"
          data-action="replay-next"
          aria-label="다음 단계"
          :disabled="isLast"
          @click="stepBy(1)"
        >
          다음<ChevronRight class="size-4" aria-hidden="true" />
        </BaseButton>
        <BaseButton
          v-if="!reduced"
          variant="secondary"
          size="sm"
          data-action="replay-play"
          :aria-label="playing ? '자동 재생 일시정지' : '자동 재생 시작'"
          :disabled="!playing && isLast"
          @click="togglePlay"
        >
          <template v-if="playing"><Pause class="size-4" aria-hidden="true" />일시정지</template>
          <template v-else><Play class="size-4" aria-hidden="true" />자동 재생</template>
        </BaseButton>
        <BaseButton
          variant="ghost"
          size="sm"
          data-action="replay-close"
          aria-label="단계 목록으로 돌아가기"
          @click="emit('close')"
        >
          <List class="size-4" aria-hidden="true" />목록으로
        </BaseButton>
      </div>
    </div>

    <ol class="m-0 flex list-none flex-wrap gap-2 ps-0" aria-label="단계">
      <li v-for="(item, i) in steps" :key="item.no">
        <button
          type="button"
          class="inline-flex min-h-10 items-center gap-1.5 rounded-sm border-2 px-3.5 text-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :class="
            i === index
              ? 'border-primary bg-primary-soft text-primary'
              : 'border-border bg-bg text-text hover:bg-code-bg'
          "
          data-step-chip
          :aria-current="i === index ? 'step' : undefined"
          :aria-label="`${item.no}단계 ${item.title}`"
          @click="go(i)"
        >
          <span class="font-num font-bold">{{ item.no }}</span>
          <span v-if="item.layer">{{ layerLabel(item.layer) }}</span>
        </button>
      </li>
    </ol>

    <div class="min-w-0" data-role="replay-body">
      <div class="flex min-w-0 flex-col gap-3">
        <div v-if="step" class="flex min-w-0 flex-col gap-1">
          <p class="m-0 flex flex-wrap items-baseline gap-2">
            <strong class="text-xl">{{ step.title }}</strong>
            <code v-if="step.symbol" class="text-sm [overflow-wrap:anywhere]">{{
              step.symbol
            }}</code>
            <GradeMark
              v-if="step.grade"
              :grade="step.grade"
              :reason="stepGradeReason(step, stepIndex > 0 ? steps[stepIndex - 1] : null)"
            />
          </p>
          <p class="m-0 [overflow-wrap:anywhere]"><InlineCode :text="step.description" /></p>
          <p class="m-0 text-sm text-text-muted">
            <FilePath v-if="step.path" :path="step.path" />
            <!-- 이슈 468: 남에게는 선별 밖 파일 단계의 경로를 가린다 -->
            <span v-else data-step-hidden>공개하지 않는 파일</span>
          </p>
        </div>

        <p v-if="status === 'none'" class="m-0 text-text-muted">
          이 단계의 파일은 분석에 포함되지 않았어요.
        </p>
        <p v-else-if="status === 'loading'" class="m-0 text-text-muted" role="status">
          코드를 불러오는 중…
        </p>
        <div v-else-if="status === 'error'" class="flex flex-wrap items-center gap-3">
          <p class="m-0 text-danger">{{ entry.message }}</p>
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="replay-retry"
            aria-label="이 단계 파일 다시 시도"
            @click="retry"
          >
            다시 시도
          </BaseButton>
        </div>
        <template v-else>
          <p v-if="!range" class="m-0 text-sm text-text-muted">
            이 단계의 코드 위치를 찾지 못했어요. 파일 전체를 보여 줘요.
          </p>
          <ShikiCode
            :content="entry.file.content ?? ''"
            :path="step.path || entry.file.path"
            :highlight="range"
            :animate="!reduced"
            :label="`${step.path || entry.file.path} 코드`"
          />
        </template>
      </div>
    </div>
    <!-- UX-7 AC45·AC46: 레인 순서도 (단계를 누르면 그 단계로) -->
    <FlowSequence v-if="steps.length > 1" :steps="steps" :index="index" @go="go" />
  </section>
</template>
