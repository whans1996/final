<script setup>
// 분석 진행·실패 화면 (예전 AnalysisDetailView 아래쪽을 옮김, FR-1a AC12).
// 진행 중: 대기 순번(QUEUED), 남은 시간, 같은 커밋 안내, 알림 받기·취소, 단계 목록, 읽은 파일 기록 (WP-4 AC8~AC12·AC20·AU-1 AC17).
// FR-1a AC8 대기 화면: 스택·한 줄 요약이 저장되는 대로 먼저 보이고, 층 → API 순으로 채워진 것만 보인다(이미 응답에 있는 값만).
// 예측 질문 하나("API가 몇 개일까?")를 고르면 이 브라우저에 남겨 두었다가 끝난 뒤 한눈에 방이 정답과 비교한다 (analysisPrediction).
// FR-1a AC13(#579): 채워진 지도 노드(층 → API 줄)는 처음 그려질 때 화면 순서대로 하나씩 나타난다 (growNode, 동작 줄이기면 바로).
// FAILED: 취소·크기 초과·URL 다시 실행(남은 횟수, F-28a AC11)·ZIP 다시 올리기 (L-1a AC9, AU-1 AC18).
import { computed, onBeforeUnmount, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { rerunAnalysis } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { useAiUsageStore } from '@/stores/aiUsage'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { isInProgress } from '@/utils/analysisStatus'
import { estimateLabel } from '@/utils/analysisEstimate'
import { layerLabel, sortByLayer } from '@/utils/layers'
import { API_GUESSES, loadPrediction, savePrediction } from '@/utils/analysisPrediction'
import { roomLink } from '@/utils/codeLink'
import AnalysisStatusBadge from './AnalysisStatusBadge.vue'
import AnalysisProgressSteps from './AnalysisProgressSteps.vue'
import AnalysisProgressLog from './AnalysisProgressLog.vue'
import AnalysisProgressControls from './AnalysisProgressControls.vue'
import FactBadge from './room/FactBadge.vue'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  status: { type: Object, required: true },
  /** 상세 (진행 중이면 overview가 null일 수 있다) */
  analysis: { type: Object, default: null },
  mine: { type: Boolean, default: false },
  notice: { type: Object, required: true },
  detailError: { type: String, default: '' },
})
const emit = defineEmits(['cancelled', 'refresh', 'retry-detail'])

const router = useRouter()
const aiUsage = useAiUsageStore()
const exhausted = computed(() => aiUsage.isBlocked('ANALYSIS'))
const isFailed = computed(() => props.status.status === 'FAILED')
const cancelled = computed(() => isFailed.value && props.status.errorCode === 'ANALYSIS_021')
const headline = computed(() => {
  if (cancelled.value) return '길 놓기를 멈췄어요'
  if (isFailed.value) return '길 공사가 멈췄어요'
  return props.status.status === 'QUEUED' ? '곧 길을 놓을게요' : '길을 놓고 있어요'
})
const tooLarge = computed(() => props.status.errorCode === 'ANALYSIS_413')
const queueAhead = computed(() =>
  props.status.status === 'QUEUED' && props.status.queuePosition != null
    ? Math.max(0, props.status.queuePosition - 1)
    : null,
)
const etaLabel = computed(() => {
  const st = props.status
  if (!isInProgress(st.status)) return ''
  return estimateLabel(st.indexedFileCount ?? st.selectedFileCount ?? 0, st.fullAnalysis === true)
})
const sameCommitAnalysisId = computed(
  () => props.status.sameCommitAnalysisId ?? props.analysis?.sameCommitAnalysisId ?? null,
)

// AC8: 채워진 것만 (요약·스택 → 층 → API)
const overview = computed(() => (props.status.overviewReady ? props.analysis?.overview : null))
// AC9: 설정 파일에서 찾은 스택(stackSummary)은 코드 사실, overview.techStack은 AI가 덧붙인 것이 섞여 AI 표시
const stack = computed(() => {
  if (props.analysis?.stackSummary) return [props.analysis.stackSummary]
  return overview.value?.techStack ?? []
})
const stackKind = computed(() => (props.analysis?.stackSummary ? 'code' : 'ai'))
const previewLayers = computed(() => sortByLayer(overview.value?.layers ?? []))
const apis = computed(() => overview.value?.apis ?? [])

const guess = ref(loadPrediction(props.status.analysisId))
function pick(value) {
  guess.value = value
  savePrediction(props.status.analysisId, value)
}

const rerunning = ref(false)
const rerunError = ref('')
let left = false
onBeforeUnmount(() => {
  left = true
})
async function rerun() {
  if (exhausted.value) return
  rerunning.value = true
  rerunError.value = ''
  try {
    const result = await rerunAnalysis(props.status.analysisId)
    aiUsage.refresh()
    // 기다리는 동안 다른 화면으로 떠났으면 끌고 가지 않는다 (UX-17 AC39)
    if (left) return
    await router.replace(roomLink(result.analysisId))
  } catch (error) {
    rerunError.value = errorMessage(error)
    if (['ANALYSIS_429', 'LLM_001'].includes(errorCode(error))) aiUsage.refresh()
  } finally {
    rerunning.value = false
  }
}

// NU-1e AC-E6: 개요 판이 처음 보일 때 한 번만 기운 판에서 평평하게 내려앉는다
const reducedMotion = useReducedMotion()
let settled = null
/** 이번 갱신에 판이 처음 내려앉는다 (함께 그려진 지도 노드는 조금 뒤에 나타난다, flushGrow) */
let plateFresh = false
function settlePreview(el) {
  if (!el || el === settled) return
  settled = el
  if (reducedMotion.value || typeof el.animate !== 'function') return
  plateFresh = true
  el.animate(
    [
      { transform: 'perspective(1200px) rotateX(38deg) translateY(-16px)', opacity: 0.3 },
      { transform: 'none', opacity: 1 },
    ],
    { duration: 900, easing: 'cubic-bezier(.16,1,.3,1)' },
  )
}

// FR-1a AC13(#579) 지도가 자란다: 층 → API 순서(화면 순서)로 노드가 하나씩 나타난다.
// 노드가 처음 그려질 때 한 번만 돌아, 나중 응답에 들어온 노드만 새로 나타난다(폴링으로 다시 그려도 이미 보인 노드는 그대로).
// 같은 화면 갱신에서 함께 그려진 노드는 화면 위 → 아래 순서로 늦추되, 모두 "들어올 때 한 번" 길이
// (--vn-dur-enter 1.2초, FR-1-ui 2절 토큰·1절 원칙 3) 안에 끝낸다. 판이 처음 내려앉는 갱신(위 settlePreview)이면
// 판이 어느 정도 내려온 뒤부터 나타난다. 동작 줄이기(OS 설정·설정 "모션 끄기"·?motion=off)거나 Web Animations가 없으면 끝 상태로 바로.
// 진행 중 상세는 개요가 저장될 때 한 번 받으므로 지금은 층·API가 한 응답에 함께 온다 (FR-1 spec 10절 12-22 #579).
const GROW_ENTER_MS = 1200
const GROW_NODE_MS = 350
const GROW_GAP_MS = 120
const GROW_AFTER_PLATE_MS = 300
const grown = new WeakSet()
/** 이번 갱신에 새로 그려진 노드. ref가 불리는 순서는 화면 순서와 다를 수 있어(중간에 끼워 넣기) 모았다가 화면 순서로 정렬한다 */
let batch = []
function growNode(el) {
  if (!el || grown.has(el)) return
  grown.add(el)
  if (reducedMotion.value || typeof el.animate !== 'function') return
  if (batch.length === 0) queueMicrotask(flushGrow)
  batch.push(el)
}
// 화면을 칠하기 전(microtask)에 시작하므로 노드가 한 번 보였다 사라지지 않는다
function flushGrow() {
  const nodes = batch
  const withPlate = plateFresh
  batch = []
  plateFresh = false
  nodes.sort((x, y) => (x.compareDocumentPosition(y) & Node.DOCUMENT_POSITION_FOLLOWING ? -1 : 1))
  const base = withPlate ? GROW_AFTER_PLATE_MS : 0
  nodes.forEach((el, order) => {
    el.animate(
      [
        { opacity: 0, transform: 'scale(0.95)' },
        { opacity: 1, transform: 'none' },
      ],
      {
        duration: GROW_NODE_MS,
        delay: Math.min(base + order * GROW_GAP_MS, GROW_ENTER_MS - GROW_NODE_MS),
        easing: 'cubic-bezier(.16,1,.3,1)',
        // 늦추는 동안에도 처음 모양(안 보임)으로 둔다
        fill: 'backwards',
      },
    )
  })
}
</script>

<template>
  <div
    class="mx-auto mt-6 flex w-full max-w-[45rem] flex-col gap-6"
    data-section="analysis-progress"
  >
    <div class="flex flex-col items-center gap-2 text-center">
      <AnalysisStatusBadge :status="status.status" :progress="status.progress" :bar="false" />
      <h2 class="m-0 text-xl font-black sm:text-[2rem]">{{ headline }}</h2>
      <p v-if="!isFailed" class="m-0 text-base text-text-muted">
        <span
          role="progressbar"
          aria-label="분석 진행률"
          aria-valuemin="0"
          aria-valuemax="100"
          :aria-valuenow="status.progress"
          class="font-bold text-text"
          >{{ status.progress }}%</span
        >
        · 화면을 닫아도 분석은 계속돼요. 내 프로젝트에서 다시 볼 수 있어요.
      </p>
    </div>

    <AnalysisProgressSteps :status="status" />

    <div
      v-if="isFailed"
      class="flex flex-col items-start gap-3 rounded-md bg-surface p-5 sm:p-6"
      data-message="failed"
    >
      <p v-if="cancelled" class="font-semibold" data-message="cancelled">분석을 취소했어요</p>
      <p v-else class="text-danger">{{ status.errorMessage }}</p>
      <template v-if="mine && analysis?.sourceType === 'URL' && tooLarge">
        <p class="text-text-muted" data-message="too-large">
          저장소가 너무 커서 받지 못했어요. 필요한 폴더만 ZIP으로 묶어 올려 주세요. 저장소 주소로는
          하위 폴더를 골라도 저장소 전체를 받아서 크기가 줄지 않아요.
        </p>
        <BaseButton :to="{ name: 'analysis-new', query: { source: 'ZIP' } }" data-action="zip">
          ZIP으로 올리기
        </BaseButton>
      </template>
      <template v-else-if="mine && analysis?.sourceType === 'URL'">
        <BaseButton
          variant="secondary"
          size="sm"
          data-action="rerun"
          aria-describedby="ai-remaining-rerun"
          :disabled="rerunning || exhausted"
          @click="rerun"
        >
          같은 설정으로 다시 실행
        </BaseButton>
        <AiRemainingNote id="ai-remaining-rerun" kind="ANALYSIS" fresh />
        <p v-if="rerunError" class="text-danger" role="alert" data-error="rerun">
          {{ rerunError }}
        </p>
      </template>
      <template v-else-if="mine && analysis?.sourceType === 'ZIP'">
        <p class="text-text-muted" data-message="zip-rerun">
          ZIP 분석은 원본을 보관하지 않아요. ZIP 파일을 다시 올려 주세요.
        </p>
        <BaseButton
          :to="{
            name: 'analysis-new',
            query: analysis.project ? { projectId: String(analysis.project.id) } : {},
          }"
          data-action="retry"
        >
          ZIP 다시 올리기
        </BaseButton>
      </template>
      <BaseButton v-else :to="{ name: 'analysis-new' }" data-action="retry">
        다시 요청하기
      </BaseButton>
    </div>
    <template v-else>
      <p v-if="status.status === 'QUEUED'" class="m-0 font-semibold" data-message="queued">
        대기 중<template v-if="queueAhead != null">
          · {{ queueAhead > 0 ? `앞에 ${queueAhead}개` : '곧 시작해요' }}</template
        >
      </p>
      <p v-if="etaLabel" class="m-0 font-semibold" data-message="eta">{{ etaLabel }}</p>
      <p
        v-if="sameCommitAnalysisId != null"
        class="m-0 text-sm text-text-muted"
        data-message="same-commit"
      >
        이전 분석과 같은 커밋·같은 수준이에요. 바뀐 파일이 없어 설명은 재사용했어요.
        <RouterLink :to="roomLink(sameCommitAnalysisId)">이전 분석 보기</RouterLink>
      </p>
      <AnalysisProgressControls
        :analysis-id="status.analysisId"
        :notify-permission="notice.permission.value"
        :notify-enabled="notice.enabled.value"
        @enable-notify="notice.enable()"
        @cancelled="emit('cancelled', $event)"
        @refresh="emit('refresh')"
      />
      <!-- AC8 예측 질문: 끝난 뒤 한눈에 방이 정답과 비교한다. API가 이미 채워졌으면 답이 보이므로 새로 묻지 않는다 -->
      <fieldset
        v-if="!apis.length || guess"
        class="m-0 flex flex-col gap-3 rounded-md border-0 bg-surface p-5 sm:p-6"
        data-section="predict"
      >
        <legend class="float-left mb-3 w-full p-0 text-lg font-black">
          기다리는 동안 맞혀 보기: API가 몇 개일까요?
        </legend>
        <div class="clear-both flex flex-wrap gap-2.5">
          <BaseButton
            v-for="g in API_GUESSES"
            :key="g.value"
            size="sm"
            variant="secondary"
            class="flex-1 aria-pressed:bg-way-soft aria-pressed:[--edge:var(--vn-way)] aria-pressed:[--line:var(--vn-way)]"
            :aria-pressed="guess === g.value ? 'true' : 'false'"
            :data-guess="g.value"
            @click="pick(g.value)"
          >
            {{ g.label }}
          </BaseButton>
        </div>
        <p v-if="guess" class="m-0 text-xs text-text-muted" data-message="predict-saved">
          골랐어요. 분석이 끝나면 한눈에 방에서 정답과 비교해요.
        </p>
      </fieldset>
    </template>

    <AnalysisProgressLog
      v-if="!isFailed && status.status !== 'QUEUED'"
      :files="status.recentFiles ?? []"
      :status="status.status"
    />

    <!-- F-28a AC9·FR-1a AC8: 저장된 것부터 먼저 (요약·스택 → 층 → API). 판은 한 번 내려앉는다 (NU-1e AC-E6) -->
    <section
      v-if="!isFailed && overview"
      :ref="settlePreview"
      class="flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-6"
      data-section="overview-preview"
    >
      <h2 class="m-0 text-lg">먼저 채워진 것</h2>
      <p class="m-0 wrap-anywhere" data-field="preview-summary">
        {{ overview.summary }} <FactBadge kind="ai" />
      </p>
      <p
        v-if="stack.length"
        class="m-0 flex flex-wrap items-center gap-2 text-sm"
        data-field="preview-stack"
      >
        <span class="font-semibold">스택</span> {{ stack.join(' · ') }}
        <FactBadge :kind="stackKind" />
      </p>
      <ul v-if="previewLayers.length" class="m-0 flex list-none flex-col gap-2 p-0">
        <li
          v-for="layer in previewLayers"
          :key="layer.layer"
          :ref="growNode"
          class="flex origin-left flex-col gap-0.5 rounded-sm bg-code-bg px-3 py-2 text-sm sm:flex-row sm:gap-3"
          :data-preview-layer="layer.layer"
        >
          <strong class="shrink-0">{{ layerLabel(layer.layer) }}</strong>
          <span class="wrap-anywhere text-text-muted">{{ layer.role }}</span>
        </li>
      </ul>
      <p
        v-if="apis.length"
        :ref="growNode"
        class="m-0 origin-left text-sm"
        data-field="preview-apis"
      >
        API {{ apis.length }}개를 찾았어요 <FactBadge kind="code" />
      </p>
      <p class="m-0 text-sm text-text-muted" data-message="preview-hint">
        분석이 끝나면 파일·흐름·개념·퀴즈가 열려요
      </p>
    </section>

    <div v-if="detailError" class="flex flex-col items-start gap-3">
      <p class="text-danger" role="alert" data-error="detail">{{ detailError }}</p>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="retry-detail"
        @click="emit('retry-detail')"
      >
        다시 시도
      </BaseButton>
    </div>
  </div>
</template>
