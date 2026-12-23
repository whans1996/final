<script setup>
// UX-8 AC28~AC34 흐름 하나 (?flow={unitId}): 위에 진행 표시 읽기 → 확인 → 내 말로 → 면접, 아래에 지금 단계 내용 하나만.
// 지금 단계·읽는 단계는 부모가 주소(?stage=·?step=)에 두어 뒤로 가기·새로 고침에도 남는다 (stage·step, navigate 이벤트).
// 주소에 단계가 없으면 흐름의 nextStage(처음 안 끝난 단계)로 연다. AC33: 비주인(checks.available=false)은 읽기만 보이고
// 다른 단계 주소로 오면 "분석 주인만 할 수 있어요". 확인·내 말로·면접을 마치면 흐름을 다시 받아 진행을 맞추고 changed로 부모 목록도 맞춘다.
import { computed, inject, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { plainPath } from '@/utils/features'
import { fetchFlowUnit, markFlowUnitRead } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { usePolling } from '@/composables/usePolling'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { useAuthStore } from '@/stores/auth'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
import { toRailSteps } from './railSteps'
import { readWhyOpened, saveWhyOpened } from '@/utils/whyOpened'
import FlowRail from './FlowRail.vue'
import FlowStageSteps from './FlowStageSteps.vue'
import FlowReadStep from './FlowReadStep.vue'
import FlowCheckStep from './FlowCheckStep.vue'
import FlowExplainStep from './FlowExplainStep.vue'
import FlowInterviewStep from './FlowInterviewStep.vue'
import { FLOW_STAGES, flowTitle, isFlowStage, stageOfNext } from './flowStages'

const props = defineProps({
  analysisId: { type: Number, required: true },
  unitId: { type: Number, required: true },
  /** 주소의 ?stage= (없으면 null) */
  stage: { type: String, default: null },
  /** 주소의 ?step= (1부터, 읽기 단계에서 보는 단계) */
  step: { type: Number, default: null },
  loggedIn: { type: Boolean, default: false },
  projectId: { type: Number, default: null },
})
// navigate({ stage, step, replace }): 부모가 주소를 바꾼다. back: 흐름 목록으로. changed: 진행이 바뀜(목록 다시 받기)
const emit = defineEmits(['navigate', 'back', 'changed', 'select-file'])

// UX-17: 회원 셸이면 4단계가 헤더 가운데 탭 자리로 간다. 방 네 개는 분석 머리 줄에 작게 남는다 (RoomLayout)
const tabsTarget = inject('shellTabsTarget', null)
const route = useRoute()
const mapTo = computed(() => roomLink(props.analysisId, 'MAP', keepRoomQuery(route.query)))

const unit = ref(null)
const loading = ref(true)
const error = ref('')
const notFound = ref(false)
const latest = useLatestRequest()

function showError(e) {
  if (['ANALYSIS_037', 'ANALYSIS_404'].includes(errorCode(e))) notFound.value = true
  else error.value = errorMessage(e)
}

async function load({ quiet = false, rethrow = false } = {}) {
  const req = latest.begin()
  if (!quiet) {
    loading.value = true
    error.value = ''
    notFound.value = false
  }
  try {
    const data = await fetchFlowUnit(props.analysisId, props.unitId, { signal: req.signal })
    if (!req.isCurrent()) return
    unit.value = data
    // 주소에 단계가 없을 때 여는 단계는 처음 받은 nextStage로 한 번만 정한다.
    // 첨삭 통과·면접 채점 뒤 진행을 다시 받아도 보던 단계(결과 화면)를 바꾸지 않는다 (Codex P1)
    if (entryStage.value == null)
      entryStage.value = data.checks?.available === false ? 'read' : stageOfNext(data.nextStage)
  } catch (e) {
    if (!req.isCurrent()) return
    if (rethrow) throw e
    if (!quiet) showError(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}
const entryStage = ref(null)
watch(
  () => [props.analysisId, props.unitId],
  () => {
    unit.value = null
    entryStage.value = null
    load()
  },
  { immediate: true },
)

// FR-1d AC46: 선택 단원은 접수 즉시 PENDING 행이 생긴다. 만드는 중이면 2초마다 다시 받아 끝나기를 기다린다
const building = computed(() => unit.value?.status === 'PENDING')
const buildFailed = computed(() => unit.value?.status === 'FAILED')
const buildPolling = usePolling(
  async (isCurrent) => {
    await load({ quiet: true, rethrow: true })
    if (!isCurrent()) return false
    if (unit.value?.status !== 'PENDING') {
      // 처음 연 nextStage는 만든 뒤 진행으로 다시 정한다
      entryStage.value = null
      if (unit.value) entryStage.value = stageOfNext(unit.value.nextStage)
      emit('changed')
      return false
    }
    return true
  },
  {
    // UX-17 AC39: 계속 실패하거나 분석이 지워졌으면 "만드는 중"에 머물지 않고 까닭과 다시 시도를 보인다
    onError: (e, { stopped }) => {
      if (!stopped) return
      unit.value = null
      showError(e)
    },
  },
)
watch(building, (now, before) => {
  if (now && !before) buildPolling.start({ delay: 2000 })
})

// FR-1d AC48: 선택 단원(source CUSTOM)은 method가 CUSTOM이라 HTTP 메서드처럼 보이지 않게 경로만
const routeLine = computed(() =>
  unit.value?.source === 'CUSTOM'
    ? (unit.value.path ?? '')
    : `${unit.value?.method ?? ''} ${plainPath(unit.value?.path ?? '')}`.trim(),
)
const readOnly = computed(() => unit.value?.checks?.available === false)
const title = computed(() => flowTitle(unit.value))
const current = computed(() => {
  if (isFlowStage(props.stage)) return props.stage
  return readOnly.value ? 'read' : (entryStage.value ?? stageOfNext(unit.value?.nextStage))
})
const locked = computed(() => readOnly.value && current.value !== 'read')
const stageLabel = computed(() => FLOW_STAGES.find((s) => s.key === current.value)?.label ?? '')
const steps = computed(() => unit.value?.steps ?? [])
// 읽기 단계에서 보는 단계 (0부터). 주소 ?step=은 1부터
const readIndex = computed({
  get: () => {
    const at = props.step != null ? steps.value.findIndex((s) => s.order === props.step) : -1
    return at >= 0 ? at : 0
  },
  set: (i) =>
    emit('navigate', { stage: 'read', step: steps.value[i]?.order ?? null, replace: true }),
})

// "왜?"를 연 단계. 안 연 단계는 길에 파란 물음표로 남고, 확인 문제를 다 맞히면 모두 펴진다 (UX-17 AC4)
const auth = useAuthStore()
const opened = ref(new Set())
watch(
  () => [auth.user?.id, props.analysisId, props.unitId],
  ([user, analysis, id]) => {
    opened.value = readWhyOpened(user, analysis, id)
  },
  { immediate: true },
)
function openWhy(order) {
  opened.value = new Set([...opened.value, order])
  saveWhyOpened(auth.user?.id, props.analysisId, props.unitId, opened.value)
}
const railIndex = computed(() => (current.value === 'read' ? readIndex.value : steps.value.length))
const railSteps = computed(() =>
  toRailSteps(steps.value, {
    index: railIndex.value,
    opened: opened.value,
    settled: unit.value?.progress?.checked === true,
  }),
)

function goStage(stage) {
  if (stage === current.value) return
  emit('navigate', { stage, step: null })
}
function goStep(order) {
  emit('navigate', { stage: 'read', step: order })
}

// 다 읽었어요 (AC29): 로그인 회원이면 읽음을 남기고, 주인이면 확인 단계로 간다
const marking = ref(false)
const markError = ref('')
async function onReadDone() {
  markError.value = ''
  if (props.loggedIn) {
    marking.value = true
    try {
      await markFlowUnitRead(props.analysisId, props.unitId)
      if (unit.value)
        unit.value = { ...unit.value, progress: { ...unit.value.progress, read: true } }
      emit('changed')
    } catch (e) {
      markError.value = errorMessage(e)
      return
    } finally {
      marking.value = false
    }
  }
  if (readOnly.value) emit('back')
  else goStage('check')
}

function refresh() {
  load({ quiet: true })
  emit('changed')
}

const BACK =
  'inline-flex min-h-12 cursor-pointer items-center rounded-full bg-surface px-4 text-base font-bold text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:px-5.5'
</script>

<template>
  <div class="flex min-w-0 flex-1 flex-col gap-3" data-section="flow-unit" :data-unit="unitId">
    <button
      v-if="!unit || building || buildFailed"
      type="button"
      class="min-h-11 cursor-pointer self-start rounded-full bg-surface px-4.5 text-sm font-bold text-text hover:bg-primary-soft"
      data-action="flow-back"
      @click="emit('back')"
    >
      흐름 목록
    </button>
    <p v-if="loading" class="m-0 text-text-muted">불러오는 중…</p>
    <p v-else-if="notFound" class="m-0 text-danger" data-message="flow-not-found">
      이 흐름을 찾을 수 없어요.
    </p>
    <div v-else-if="error" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ error }}</p>
      <BaseButton variant="secondary" size="sm" data-action="flow-retry" @click="load()">
        다시 시도
      </BaseButton>
    </div>
    <p v-else-if="building" class="m-0 font-semibold" role="status" data-state="custom-pending">
      고른 코드로 단원을 만드는 중이에요. 잠시만 기다려 주세요.
    </p>
    <div v-else-if="buildFailed" class="flex flex-col items-start gap-2" data-state="custom-failed">
      <p class="m-0 text-danger" role="alert">
        이 단원을 만들지 못했어요. 지도 방에서 파일을 다시 골라 만들어 보세요.
      </p>
    </div>
    <template v-else-if="unit">
      <Teleport defer :to="tabsTarget ?? 'body'" :disabled="!tabsTarget">
        <FlowStageSteps
          :current="current"
          :progress="unit.progress"
          :read-only="readOnly"
          @select="goStage"
        />
      </Teleport>
      <header class="flex min-w-0 flex-wrap items-center gap-x-4 gap-y-1">
        <h2 class="m-0 flex min-w-0 flex-wrap items-center gap-2 text-xl wrap-anywhere">
          <span data-field="flow-title">{{ title }}</span>
          <BaseBadge v-if="unit.grounded === false" tone="neutral" data-badge="guess"
            >추정</BaseBadge
          >
          <BaseBadge v-if="unit.progress?.explained" tone="success" data-badge="explained"
            >설명할 수 있음</BaseBadge
          >
        </h2>
        <p
          v-if="unit.oneLine"
          class="m-0 min-w-0 text-sm wrap-anywhere text-text-muted max-sm:hidden"
        >
          {{ unit.oneLine }}
        </p>
        <p
          v-if="title !== routeLine"
          class="m-0 ms-auto font-mono text-xs wrap-anywhere text-text-muted max-sm:ms-0"
          data-field="flow-route"
        >
          {{ routeLine }}
        </p>
      </header>
      <FlowRail
        v-if="railSteps.length"
        :steps="railSteps"
        :index="railIndex"
        :drop="current === 'read'"
        class="mb-1 lg:mb-3"
        @go="(i) => goStep(steps[i].order)"
      />
      <section
        class="flex min-w-0 flex-1 flex-col"
        :aria-label="`${stageLabel} 단계`"
        :data-stage-panel="current"
      >
        <p v-if="locked" class="m-0 text-text-muted" data-message="owner-only">
          분석 주인만 할 수 있어요.
        </p>
        <template v-else-if="current === 'read'">
          <FlowReadStep
            v-model:index="readIndex"
            :analysis-id="analysisId"
            :steps="steps"
            :can-mark-read="loggedIn || !readOnly"
            :marking="marking"
            :opened="opened"
            @why="openWhy"
            @done="onReadDone"
            @select-file="(fileId, lines) => emit('select-file', fileId, lines)"
          >
            <template #back>
              <RouterLink :to="mapTo" :class="BACK" data-action="flow-map">지도</RouterLink>
              <button
                type="button"
                :class="[BACK, 'max-sm:hidden']"
                data-action="flow-back"
                @click="emit('back')"
              >
                흐름 목록
              </button>
            </template>
          </FlowReadStep>
          <p v-if="markError" class="m-0 mt-2 text-sm text-danger" role="alert">{{ markError }}</p>
        </template>
        <FlowCheckStep
          v-else-if="current === 'check'"
          :analysis-id="analysisId"
          :unit-id="unitId"
          :checks="unit.checks"
          @submitted="refresh"
          @stale="load({ quiet: true })"
          @go-step="goStep"
          @next="goStage('explain')"
        >
          <template #back>
            <RouterLink :to="mapTo" :class="BACK" data-action="flow-map">지도</RouterLink>
            <button
              type="button"
              :class="[BACK, 'max-sm:hidden']"
              data-action="flow-back"
              @click="emit('back')"
            >
              흐름 목록
            </button>
          </template>
        </FlowCheckStep>
        <FlowExplainStep
          v-else-if="current === 'explain'"
          :analysis-id="analysisId"
          :unit-id="unitId"
          :paths="unit.steps.map((s) => s.path)"
          @explained="refresh"
          @go-step="goStep"
          @next="goStage('interview')"
        >
          <template #back>
            <RouterLink :to="mapTo" :class="BACK" data-action="flow-map">지도</RouterLink>
            <button
              type="button"
              :class="[BACK, 'max-sm:hidden']"
              data-action="flow-back"
              @click="emit('back')"
            >
              흐름 목록
            </button>
          </template>
        </FlowExplainStep>
        <FlowInterviewStep
          v-else
          :analysis-id="analysisId"
          :interview="unit.interview"
          :project-id="projectId"
          @answered="refresh"
          @go-step="goStep"
        >
          <template #back>
            <RouterLink :to="mapTo" :class="BACK" data-action="flow-map">지도</RouterLink>
            <button
              type="button"
              :class="[BACK, 'max-sm:hidden']"
              data-action="flow-back"
              @click="emit('back')"
            >
              흐름 목록
            </button>
          </template>
        </FlowInterviewStep>
      </section>
    </template>
  </div>
</template>
