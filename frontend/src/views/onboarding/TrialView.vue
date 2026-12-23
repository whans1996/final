<script setup>
// FR-1b AC15~AC17 샘플 흐름 체험 (/try): 공개 샘플 분석의 흐름 단원 하나를 4단계로 따라간다. LLM 호출·저장 없음.
// 읽기(흐름 단계) → 확인(샘플 퀴즈, 화면에서 채점) → 내 말로 → 면접. 내 말로·면접은 분석 주인만 할 수 있어(UX-8 AC33) 샘플에서는
// 가입해도 할 수 없다: 그 단계는 내 코드로 하는 일이라고 알린다. 비회원이 "가입하고 이어 하기"를
// 누르면 가입 뒤 같은 체험 자리(?analysis=&unit=&stage=)로 돌아오고, "내 코드로 해 보기"·"내 코드 넣기"는 분석 요청으로 간다 (redirect).
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FlowRail from '@/components/analysis/flow/FlowRail.vue'
import FlowReadStep from '@/components/analysis/flow/FlowReadStep.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import SampleQuiz from '@/components/analysis/SampleQuiz.vue'
import { toRailSteps } from '@/components/analysis/flow/railSteps'
import { fetchFlowUnit, fetchFlowUnits } from '@/api/analyses'
import { fetchSamples } from '@/api/samples'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const latest = useLatestRequest()

const STAGES = [
  { key: 'read', label: '읽기' },
  { key: 'check', label: '확인' },
  { key: 'explain', label: '내 말로' },
  { key: 'interview', label: '면접' },
]

const analysisId = ref(null)
const unit = ref(null)
const readIndex = ref(0)
const state = ref('loading') // loading | ready | empty | error
const stage = computed(() =>
  STAGES.some((s) => s.key === route.query.stage) ? route.query.stage : 'read',
)

const positive = (v) => (Number.isInteger(Number(v)) && Number(v) > 0 ? Number(v) : null)

/** 주소의 분석·단원(없으면 첫 공개 샘플의 단계 있는 첫 단원)을 불러온다. 주소가 바뀌어 늦게 온 응답은 버린다 */
async function load() {
  const req = latest.begin()
  state.value = 'loading'
  try {
    let id = positive(route.query.analysis)
    if (id == null) id = (await fetchSamples())[0]?.analysisId ?? null
    if (!req.isCurrent()) return
    let unitId = id == null ? null : positive(route.query.unit)
    if (id != null && unitId == null) {
      const list = await fetchFlowUnits(id)
      if (!req.isCurrent()) return
      unitId = list?.units?.find((u) => u.stepCount > 0)?.id ?? null
    }
    if (unitId == null) {
      state.value = 'empty'
      return
    }
    const loaded = await fetchFlowUnit(id, unitId)
    if (!req.isCurrent()) return
    analysisId.value = id
    unit.value = loaded
    readIndex.value = 0
    state.value = loaded?.steps?.length ? 'ready' : 'empty'
  } catch {
    if (req.isCurrent()) state.value = 'error'
  }
}
// 주소의 분석·단원이 지금 보이는 것과 다를 때만 다시 부른다 (단계만 바뀌거나, 단계를 옮기며 주소에 지금 분석·단원을 적을 때는 그대로)
watch(
  [() => route.query.analysis, () => route.query.unit],
  ([analysis, unitId]) => {
    const same =
      state.value === 'ready' &&
      positive(analysis) === analysisId.value &&
      positive(unitId) === unit.value?.id
    if (!same) load()
  },
  { immediate: true },
)

// 확인 단계 퀴즈는 한 번 열면 단계를 오가도 그대로 둔다 (고른 답·채점 결과 유지, Codex 리뷰). 샘플 분석이 바뀌면 새로
const quizOpened = ref(false)
watch([analysisId, () => unit.value?.id], () => (quizOpened.value = stage.value === 'check'))
watch(
  stage,
  (key) => {
    if (key === 'check') quizOpened.value = true
  },
  { immediate: true },
)

/** 이 체험 자리 (가입 뒤 돌아올 곳) */
function here(stageKey = stage.value) {
  const q = new URLSearchParams({
    analysis: String(analysisId.value),
    unit: String(unit.value?.id),
    stage: stageKey,
  })
  return `/try?${q}`
}
// 물음표 길: 단원 화면과 같은 길. 체험이라 "왜?"를 연 기록은 이 화면에서만 기억한다
const opened = ref(new Set())
watch(
  () => unit.value?.id,
  () => (opened.value = new Set()),
)
const openWhy = (order) => (opened.value = new Set([...opened.value, order]))
const steps = computed(() => unit.value?.steps ?? [])
const railIndex = computed(() => (stage.value === 'read' ? readIndex.value : steps.value.length))
const railSteps = computed(() =>
  toRailSteps(steps.value, { index: railIndex.value, opened: opened.value }),
)
function goRail(i) {
  readIndex.value = i
  if (stage.value !== 'read') goStage('read')
}
const signupTo = (stageKey) => ({ name: 'signup', query: { redirect: here(stageKey) } })

function goStage(key) {
  router.replace({
    query: { ...route.query, analysis: analysisId.value, unit: unit.value.id, stage: key },
  })
}
</script>

<template>
  <section
    class="flex min-h-[calc(100dvh-5rem)] w-full min-w-0 flex-col gap-3 pt-5"
    :class="auth.isLoggedIn ? '' : '[--bar-bottom:0px]'"
    data-view="trial"
    aria-labelledby="trial-title"
  >
    <header class="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
      <div class="min-w-0">
        <p class="m-0 text-sm text-text-muted">샘플 흐름 따라가 보기</p>
        <h1
          id="trial-title"
          class="m-0 text-xl leading-tight font-black tracking-[-0.03em] wrap-anywhere sm:text-xl"
        >
          {{ unit?.title ?? '샘플 흐름' }}
        </h1>
        <p v-if="unit?.oneLine" class="m-0 text-sm wrap-anywhere text-text-muted">
          {{ unit.oneLine }}
        </p>
      </div>
      <nav v-if="state === 'ready'" aria-label="흐름 4단계" class="max-w-full self-start">
        <ol class="m-0 flex list-none gap-0.5 p-0">
          <li v-for="s in STAGES" :key="s.key">
            <button
              type="button"
              class="lane-mark flex min-h-12 cursor-pointer items-center rounded-sm border-0 bg-transparent px-3 text-base font-bold whitespace-nowrap text-text-muted hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=step]:text-text sm:px-4"
              :aria-current="stage === s.key ? 'step' : undefined"
              :data-trial-stage="s.key"
              @click="goStage(s.key)"
            >
              {{ s.label }}
            </button>
          </li>
        </ol>
      </nav>
    </header>

    <p v-if="state === 'loading'" class="m-0 text-text-muted" data-state="trial-loading">
      샘플을 불러오는 중…
    </p>
    <EmptyState
      v-else-if="state === 'empty'"
      message="지금 따라갈 샘플 흐름이 없어요."
      data-state="trial-empty"
    >
      <template #action>
        <BaseButton :to="{ name: 'samples' }">샘플 분석 둘러보기</BaseButton>
      </template>
    </EmptyState>
    <div v-else-if="state === 'error'" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert" data-state="trial-error">
        샘플을 불러오지 못했어요. 잠시 뒤 다시 시도해 주세요.
      </p>
      <BaseButton variant="secondary" size="sm" data-action="trial-retry" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else>
      <FlowRail :steps="railSteps" :index="railIndex" @go="goRail" />

      <div class="flex min-w-0 flex-1 flex-col" :data-stage-panel="stage">
        <FlowReadStep
          v-if="stage === 'read'"
          v-model:index="readIndex"
          :analysis-id="analysisId"
          :steps="unit.steps"
          :can-mark-read="true"
          :opened="opened"
          @why="openWhy"
          @done="goStage('check')"
        />
        <div v-if="quizOpened" v-show="stage === 'check'" data-trial-check>
          <SampleQuiz
            :key="`${analysisId}-${unit.id}`"
            :analysis-id="analysisId"
            :unit-id="unit.id"
            :guest="!auth.isLoggedIn"
          />
          <div class="flex justify-end py-4">
            <BaseButton
              class="min-h-14 px-8 text-lg"
              data-action="trial-next"
              @click="goStage('explain')"
            >
              내 말로 설명하기
            </BaseButton>
          </div>
        </div>
        <div
          v-if="stage === 'explain' || stage === 'interview'"
          class="flex flex-1 flex-col items-center justify-center gap-4 py-10 text-center"
          :data-trial-gate="stage"
        >
          <WayBuddy :size="150" :pose="stage === 'explain' ? 'tilt' : 'q'" mood="smile" />
          <h2 class="m-0 text-xl leading-tight font-black tracking-[-0.03em] break-keep">
            {{ stage === 'explain' ? '내 말로 설명하기는' : '면접 질문 답하기는' }} 내 코드로 해요
          </h2>
          <p class="m-0 max-w-[34em] text-lg break-keep">
            샘플은 읽기와 확인까지예요.
            {{
              stage === 'explain'
                ? '내 프로젝트를 분석하면 흐름을 내 말로 설명하고, AI가 빠진 단계를 짚어 줘요.'
                : '내 프로젝트를 분석하면 그 흐름으로 만든 면접 질문에 답하고 근거 코드와 맞춰 봐요.'
            }}
          </p>
          <BaseButton
            v-if="!auth.isLoggedIn"
            class="min-h-14 px-8 text-lg"
            :to="{ name: 'signup', query: { redirect: '/analyses/new' } }"
            :data-action="stage === 'explain' ? 'trial-explain' : 'trial-interview'"
          >
            가입하고 내 코드로 해 보기
          </BaseButton>
          <BaseButton
            v-else
            class="min-h-14 px-8 text-lg"
            to="/analyses/new"
            data-action="trial-my-code"
          >
            내 코드로 해 보기
          </BaseButton>
        </div>
      </div>

      <aside
        v-if="!auth.isLoggedIn"
        class="mt-2 mb-6 flex flex-wrap items-center gap-2 border-t-2 border-border pt-4"
        aria-label="체험 다음"
      >
        <span class="me-auto text-sm text-text-muted">체험은 저장되지 않아요.</span>
        <BaseButton variant="secondary" :to="signupTo(stage)" data-action="trial-save">
          가입하고 이어 하기
        </BaseButton>
        <BaseButton
          variant="ghost"
          :to="{ name: 'signup', query: { redirect: '/analyses/new' } }"
          data-action="trial-my-code"
        >
          내 코드 넣기
        </BaseButton>
      </aside>
    </template>
  </section>
</template>
