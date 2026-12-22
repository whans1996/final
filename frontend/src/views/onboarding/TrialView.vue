<script setup>
// FR-1b AC15~AC17 샘플 흐름 체험 (/try): 공개 샘플 분석의 흐름 단원 하나를 4단계로 따라간다. LLM 호출·저장 없음.
// 읽기(흐름 단계) → 확인(샘플 퀴즈, 화면에서 채점) → 내 말로 → 면접. 내 말로·면접·"가입하고 이어 하기"·"내 코드 넣기"는
// 비회원이면 가입 화면으로 가고, 가입하면 같은 체험 자리(?analysis=&unit=&stage=)로 돌아온다 (redirect).
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import FlowReadStep from '@/components/analysis/flow/FlowReadStep.vue'
import SampleQuiz from '@/components/analysis/SampleQuiz.vue'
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
watch(analysisId, () => (quizOpened.value = stage.value === 'check'))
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
const signupTo = (stageKey) => ({ name: 'signup', query: { redirect: here(stageKey) } })

function goStage(key) {
  router.replace({
    query: { ...route.query, analysis: analysisId.value, unit: unit.value.id, stage: key },
  })
}
</script>

<template>
  <section
    class="mx-auto flex w-full max-w-4xl min-w-0 flex-col gap-4 px-4 py-6"
    data-view="trial"
    aria-labelledby="trial-title"
  >
    <header class="flex flex-col gap-1">
      <p class="m-0 text-sm text-text-muted">샘플 흐름 따라가 보기 · 저장되지 않아요</p>
      <h1 id="trial-title" class="m-0 text-2xl font-bold">
        {{ unit?.title ?? '샘플 흐름' }}
      </h1>
      <p v-if="unit?.oneLine" class="m-0 text-text-muted">{{ unit.oneLine }}</p>
    </header>

    <p v-if="state === 'loading'" class="m-0 text-text-muted" data-state="trial-loading">
      샘플을 불러오는 중…
    </p>
    <p v-else-if="state === 'empty'" class="m-0" data-state="trial-empty">
      지금 따라갈 샘플 흐름이 없어요.
      <RouterLink :to="{ name: 'samples' }">샘플 분석 둘러보기</RouterLink>
    </p>
    <div v-else-if="state === 'error'" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert" data-state="trial-error">
        샘플을 불러오지 못했어요. 잠시 뒤 다시 시도해 주세요.
      </p>
      <BaseButton variant="secondary" size="sm" data-action="trial-retry" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else>
      <nav aria-label="흐름 4단계">
        <ol class="m-0 flex list-none flex-wrap gap-2 p-0">
          <li v-for="(s, i) in STAGES" :key="s.key">
            <button
              type="button"
              class="cursor-pointer rounded-sm border border-border bg-surface px-3 py-1.5 text-sm aria-[current=step]:border-primary aria-[current=step]:font-bold"
              :aria-current="stage === s.key ? 'step' : undefined"
              :data-trial-stage="s.key"
              @click="goStage(s.key)"
            >
              {{ i + 1 }}. {{ s.label }}
            </button>
          </li>
        </ol>
      </nav>

      <div
        class="min-w-0 rounded-md border border-border bg-surface p-4 sm:p-6 dark:bg-surface-raised"
        :data-stage-panel="stage"
      >
        <FlowReadStep
          v-if="stage === 'read'"
          v-model:index="readIndex"
          :analysis-id="analysisId"
          :steps="unit.steps"
          :can-mark-read="true"
          @done="goStage('check')"
        />
        <div v-if="quizOpened" v-show="stage === 'check'" data-trial-check>
          <SampleQuiz :key="analysisId" :analysis-id="analysisId" :guest="!auth.isLoggedIn" />
          <BaseButton
            class="mt-3"
            variant="secondary"
            data-action="trial-next"
            @click="goStage('explain')"
          >
            다음: 내 말로
          </BaseButton>
        </div>
        <div
          v-if="stage === 'explain' || stage === 'interview'"
          class="flex flex-col gap-3"
          :data-trial-gate="stage"
        >
          <p class="m-0">
            {{
              stage === 'explain'
                ? '방금 읽은 흐름을 내 말로 설명하면 AI가 빠진 단계를 짚어 줘요.'
                : '이 흐름으로 만든 면접 질문에 답하고 근거 코드와 맞춰 봐요.'
            }}
          </p>
          <BaseButton
            v-if="!auth.isLoggedIn"
            class="self-start"
            :to="signupTo(stage)"
            :data-action="stage === 'explain' ? 'trial-explain' : 'trial-interview'"
          >
            가입하고 {{ stage === 'explain' ? '내 말로 설명하기' : '면접 질문 답하기' }}
          </BaseButton>
          <BaseButton v-else class="self-start" to="/analyses/new" data-action="trial-my-code">
            내 코드로 해 보기
          </BaseButton>
        </div>
      </div>

      <aside
        v-if="!auth.isLoggedIn"
        class="flex flex-wrap items-center gap-2 rounded-md border border-border p-3"
        aria-label="체험 다음"
      >
        <span class="text-sm text-text-muted">체험은 저장되지 않아요.</span>
        <BaseButton size="sm" variant="secondary" :to="signupTo(stage)" data-action="trial-save">
          가입하고 이어 하기
        </BaseButton>
        <BaseButton
          size="sm"
          :to="{ name: 'signup', query: { redirect: '/analyses/new' } }"
          data-action="trial-my-code"
        >
          내 코드 넣기
        </BaseButton>
      </aside>
    </template>
  </section>
</template>
