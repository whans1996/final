<script setup>
// SC-04 대시보드. FR-1g AC85 순서: 주 지표 "설명할 수 있는 흐름 n/5"(ExplainableFlowsCard) → 연속 기록(StreakCard) → 이어서 하기
// → 오늘의 길(TodayPath, 학습 현황 응답 하나, 첫 여정 5칸 포함) → 내 프로젝트(MyProjectsPanel, 설명 준비도) → 나머지는 접힘.
// 기록 더 보기(details, 기본 접힘): 왜이코드 길·목표 직무 준비도·학습 현황·이번 달 달력·AI 사용량·능력단위 이해도·직무 역량 지도·참여 중 챌린지·맞춤 추천.
// 분석이 하나도 끝나지 않은 새 회원은 0만 있는 주 지표·연속 기록을 그리지 않는다 (NU-3 AC15).
// ③의 패널은 처음 펼칠 때 마운트해 그때 불러오고(접어도 남긴다), 주소가 #job-map이면 펼친 채로 연다 (JobFocusNote 링크).
// 구역마다 따로 불러와 한 구역이 실패해도 나머지는 보인다. "오늘 AI 사용량"은 AiUsagePanel이 직접 불러온다 (F-28a AC13).
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { Plus } from 'lucide-vue-next'
import { fetchLearningPath } from '@/api/analyses'
import { fetchMyChallenges } from '@/api/challenges'
import { fetchLearningSummary, fetchNcsProgress } from '@/api/learning'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseCard from '@/components/common/BaseCard.vue'
import RecommendationList from '@/components/recommendation/RecommendationList.vue'
import MyChallengeList from '@/components/challenge/MyChallengeList.vue'
import LearningCalendar from '@/components/dashboard/LearningCalendar.vue'
import LearningHeatmap from '@/components/dashboard/LearningHeatmap.vue'
import LearningSummaryPanel from '@/components/dashboard/LearningSummaryPanel.vue'
import MyProjectsPanel from '@/components/dashboard/MyProjectsPanel.vue'
import NcsProgressPanel from '@/components/dashboard/NcsProgressPanel.vue'
import TodayPath from '@/components/dashboard/TodayPath.vue'
import ExplainableFlowsCard from '@/components/dashboard/ExplainableFlowsCard.vue'
import StreakCard from '@/components/dashboard/StreakCard.vue'
import WayFeatureMap from '@/components/brand/WayFeatureMap.vue'
import WayRoute from '@/components/dashboard/WayRoute.vue'
import ProjectChooser from '@/components/dashboard/ProjectChooser.vue'
import FilterTabs from '@/components/common/FilterTabs.vue'
import { newlyDone, readChosenProject, writeChosenProject } from '@/utils/chosenProject'
import ContinueCard from '@/components/dashboard/ContinueCard.vue'
import CareerReadinessPanel from '@/components/dashboard/CareerReadinessPanel.vue'
import StartGuideCard from '@/components/dashboard/StartGuideCard.vue'
import JobMapPanel from '@/components/job/JobMapPanel.vue'
import AiUsagePanel from '@/components/usage/AiUsagePanel.vue'
import { useAiUsageStore } from '@/stores/aiUsage'
import { useAuthStore } from '@/stores/auth'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { todayInSeoul } from '@/utils/seoulDate'
import { loadJourney, useJourney } from '@/composables/useJourney'
import { journeyAction } from '@/utils/journeyNext'

const CHALLENGE_SIZE = 3
const JOB_MAP_HASH = '#job-map'

/** 절 하나의 로딩·에러·데이터 상태. 화면을 떠난 뒤·다시 시도 전에 온 응답은 버린다 (useLatestRequest, #250) */
function useSection(loader, { immediate = true } = {}) {
  const data = ref(null)
  const loading = ref(immediate)
  const error = ref('')
  const latest = useLatestRequest()
  async function load() {
    const request = latest.begin()
    loading.value = true
    error.value = ''
    try {
      const result = await loader()
      if (!request.isCurrent()) return
      data.value = result
    } catch (e) {
      if (!request.isCurrent()) return
      error.value = errorMessage(e)
    } finally {
      if (request.isCurrent()) loading.value = false
    }
  }
  if (immediate) load()
  return { data, loading, error, load }
}

const learning = useSection(() => fetchLearningSummary())
// K-2b AC10 능력단위별 이해도·F-25 AC14 참여 중 챌린지는 기록 더 보기를 펼칠 때 부른다
const ncsProgress = useSection(() => fetchNcsProgress(), { immediate: false })
// AU-1 AC59: 한도 면제 계정이면 AI 사용량 카드를 숨긴다 (AiUsagePanel이 같은 store를 채운다)
const aiUsage = useAiUsageStore()
const challenges = useSection(
  () => fetchMyChallenges({ status: 'ONGOING', page: 1, size: CHALLENGE_SIZE }),
  { immediate: false },
)

const route = useRoute()
const moreOpen = ref(route.hash === JOB_MAP_HASH)
// 한 번 펼치면 패널을 남긴다 (다시 펼칠 때 또 부르지 않게)
const moreMounted = ref(false)
watch(
  moreOpen,
  (open) => {
    if (!open || moreMounted.value) return
    moreMounted.value = true
    ncsProgress.load()
    challenges.load()
  },
  { immediate: true },
)
// 같은 화면에서 #job-map으로 오면 펼친다 (스크롤은 라우터 scrollBehavior가 한다)
watch(
  () => route.hash,
  (hash) => {
    if (hash === JOB_MAP_HASH) moreOpen.value = true
  },
)
function onToggle(event) {
  moreOpen.value = event.target.open
}

// 분석이 하나도 끝나지 않았으면(onboarding.analyzed=false) 빈 이어서 학습에 분석 요청 링크를 보인다 (NU-2 AC3)
const noAnalyses = computed(() => learning.data.value?.onboarding?.analyzed === false)
// UX-7 AC62: 최근 분석 = 내 프로젝트(최근 분석순)에서 끝난 분석이 있는 첫 행. 없으면(실패 포함) 학습 현황의
// 이어 풀 퀴즈·다음 개념 분석 중 가장 최근(ID가 큰) 것. 내 프로젝트가 행과 학습 길을 다 부른 뒤에 정한다
const projectRows = ref(null)
function onProjectsLoaded(rows) {
  projectRows.value = rows ?? []
}
const auth = useAuthStore()
const userId = computed(() => auth.user?.id ?? null)
// UX-17 AC35: 끝난 분석이 둘 이상이면 공부할 프로젝트를 먼저 고른다. 고른 것은 이 브라우저에 남고,
// 새 분석이 끝나거나 고른 분석이 없어지면 다시 묻는다
const studyRows = computed(() =>
  (projectRows.value ?? []).filter((p) => p.analysisStatus === 'DONE' && p.analysisId != null),
)
const chosen = ref(readChosenProject(userId.value))
const newIds = computed(() => newlyDone(chosen.value, studyRows.value))
const chosenRow = computed(() =>
  newIds.value.length
    ? undefined
    : studyRows.value.find(
        (p) => p.projectId === chosen.value?.projectId && p.analysisId === chosen.value.analysisId,
      ),
)
const askReason = computed(() => {
  if (!chosen.value) return ''
  if (newIds.value.length) return '새로 끝난 분석이 있어요. 이어서 공부할 것을 골라 주세요.'
  return '전에 고른 분석이 없어졌거나 다시 분석하는 중이에요. 다른 것을 골라 주세요.'
})
const mustChoose = computed(() => studyRows.value.length > 1 && !chosenRow.value)
const projectTabs = computed(() =>
  studyRows.value.map((p) => ({ value: String(p.projectId), label: p.projectName })),
)
const projectTab = computed({
  get: () => String(chosenRow.value?.projectId ?? ''),
  set: (value) => choose(Number(value)),
})
function choose(projectId) {
  chosen.value = writeChosenProject(userId.value, projectId, projectRows.value ?? [])
}
const recent = computed(() => {
  if (projectRows.value === null || mustChoose.value) return null
  const row = chosenRow.value ?? studyRows.value[0]
  if (row) return { analysisId: row.analysisId, projectId: row.projectId, title: row.projectName }
  const s = learning.data.value
  const candidates = [s?.continueQuizzes?.[0], s?.nextConcept].filter((c) => c?.analysisId != null)
  if (candidates.length === 0) return null
  const pick = candidates.reduce((a, b) => (b.analysisId > a.analysisId ? b : a))
  return { analysisId: pick.analysisId, projectId: null, title: pick.analysisTitle }
})
const recentId = computed(() => recent.value?.analysisId ?? null)
const { journey: recentJourney } = useJourney(recentId)
const journeyLoading = ref(false)
watch(
  recentId,
  async (id) => {
    // 내 프로젝트가 이미 불렀으면 같은 저장소 값을 쓴다
    if (id == null || recentJourney.value) return
    journeyLoading.value = true
    try {
      await loadJourney(id)
    } catch {
      // 못 불러오면 퀴즈·개념 카드로 돌아간다
    } finally {
      journeyLoading.value = false
    }
  },
  { immediate: true },
)
// UX-17 AC35: 서버의 "다음 개념"은 가장 최근 분석 것이라, 프로젝트가 여럿이면 고른 프로젝트의 학습 경로에서 다시 찾는다
const ownNext = ref(null)
const nextRequest = useLatestRequest()
const summary = computed(() => {
  const s = learning.data.value
  if (!s || studyRows.value.length < 2) return s
  return {
    ...s,
    nextConcept: s.nextConcept?.analysisId === recentId.value ? s.nextConcept : ownNext.value,
  }
})
watch(
  () => (studyRows.value.length > 1 ? recentId.value : null),
  async (id) => {
    const request = nextRequest.begin()
    ownNext.value = null
    if (id == null) return
    try {
      const path = await fetchLearningPath(id)
      if (!request.isCurrent()) return
      const step = path?.steps.find((s) => s.concept.id === path.nextConceptId)
      if (step) ownNext.value = { ...step, analysisId: id, analysisTitle: recent.value.title }
    } catch {
      // 못 불러오면 개념 카드로 가는 링크만 남는다
    }
  },
)
const journeyHasNext = computed(
  () =>
    !!recentJourney.value &&
    !!journeyAction(recentId.value, recentJourney.value.next, recent.value?.projectId),
)
// UX-7 AC1·AC62: 학습 길 다음 할 일, 또는 이어 할 퀴즈·다음 개념이 있을 때만 카드를 그린다
// (최근 분석을 정하고 학습 길을 다 불러온 뒤에 그려 버튼이 바뀌지 않게)
const continueVisible = computed(() => {
  if (projectRows.value === null || mustChoose.value) return false
  if (journeyLoading.value || noAnalyses.value) return false
  if (journeyHasNext.value) return true
  const s = summary.value
  return !!(s && (s.continueQuizzes?.length || s.nextConcept?.concept))
})
const myChallenges = computed(() => challenges.data.value?.items ?? [])
// UX-17: 이어서 하기를 정하는 동안 주황 판 자리를 비워 둔다 (오른쪽 칸이 넓어졌다 줄지 않게)
const continuePending = computed(
  () => showProgress.value && (projectRows.value === null || journeyLoading.value),
)
// D-n은 서버가 쓰는 서울 날짜 기준이다 (F-25 AC16)
const seoulToday = todayInSeoul()

// FR-1g 주 지표·연속 기록: 분석이 끝난 회원에게만 (새 회원은 0만 있는 칸을 그리지 않는다)
const showProgress = computed(() => !!learning.data.value && !noAnalyses.value)

// 절 상자. 안에 끼운 패널(학습 현황·AI 사용량·능력단위 이해도)의 h2도 대시보드 절 제목 크기로 맞춘다
const PANEL = 'min-w-0 [&_h2]:text-lg'
</script>

<template>
  <section
    class="grid grid-cols-[minmax(0,1fr)_auto] items-start gap-5 py-6 lg:grid-cols-24 lg:py-9"
    :data-coach-ready="learning.data.value ? '' : undefined"
  >
    <!-- UX-17 (시안 Today): 1024 이상은 24칸 격자. 첫 줄 = 설명할 수 있는 흐름과 길 · 연속 기록 · 새 분석,
         둘째 줄 = 주황 "이어서 하기"(지금 할 일 하나) · 오늘 복습·목표·다음 개념. 나머지는 그 아래 -->
    <!-- FR-1b AC21 data-coach-ready: 학습 현황을 받아 화면을 다 그렸다는 표시. CoachHost가 이 표시를 보고 따라가는 도움말을 시작한다 -->
    <h1 class="sr-only">대시보드</h1>

    <div
      v-if="chosenRow && projectTabs.length > 1"
      class="col-span-2 flex min-w-0 flex-wrap items-center gap-x-4 gap-y-2 lg:col-span-24"
      data-section="switch-project"
    >
      <h2 class="m-0 text-base font-bold">공부할 프로젝트</h2>
      <FilterTabs v-model="projectTab" :items="projectTabs" label="공부할 프로젝트" />
    </div>

    <!-- FR-1g AC78~AC80 주 지표 -->
    <section
      v-if="showProgress"
      class="min-w-0 col-span-2 lg:col-span-15"
      data-section="explainable-flows"
    >
      <ExplainableFlowsCard :summary="learning.data.value" :user-id="userId" />
    </section>

    <!-- FR-1g AC82 연속 기록 -->
    <section
      v-if="showProgress"
      class="min-w-0 self-center lg:col-span-4 lg:ps-2"
      data-section="streak"
    >
      <StreakCard :summary="learning.data.value" />
    </section>

    <!-- UX-7 AC4: 분석이 있어도 새 분석을 바로 시작할 수 있게 (새 회원은 오늘의 길 주 버튼 하나) -->
    <div v-if="showProgress" class="flex justify-end self-center lg:col-span-5">
      <BaseButton
        variant="secondary"
        class="min-h-14 px-5! whitespace-nowrap lg:min-h-16 lg:px-7!"
        to="/analyses/new"
        data-action="dashboard-new-analysis"
      >
        <Plus class="size-5 shrink-0" aria-hidden="true" />새 프로젝트 분석
      </BaseButton>
    </div>

    <!-- UX-17 AC35: 프로젝트가 둘 이상이면 먼저 고른다 -->
    <section
      v-if="mustChoose"
      class="col-span-2 min-w-0 self-stretch rounded-md bg-surface p-6 ring-3 ring-way sm:p-8 lg:col-span-13"
      data-section="choose-project"
    >
      <ProjectChooser
        :projects="studyRows"
        :reason="askReason"
        :new-ids="newIds"
        @choose="choose"
      />
    </section>

    <!-- UX-7 AC1: 이어서 하기 = 지금 할 일 하나 -->
    <section
      v-else-if="continueVisible"
      class="min-w-0 self-stretch rounded-md bg-way p-6 text-on-way sm:p-8 col-span-2 lg:col-span-13"
      data-section="continue-card"
    >
      <ContinueCard
        :summary="summary"
        :journey="recentJourney"
        :analysis-id="recentId"
        :project-id="recent?.projectId ?? null"
        :title="recent?.title ?? ''"
      />
    </section>
    <div
      v-else-if="continuePending"
      class="min-h-80 self-stretch rounded-md bg-way-soft col-span-2 lg:col-span-13"
      data-role="continue-placeholder"
      aria-hidden="true"
    />

    <!-- ① 오늘의 길 (시연 6장면이 이 선택자를 기다린다). 새 회원이면 판 없이 첫 여정 길을 크게 -->
    <section
      class="min-w-0 self-stretch"
      :class="[
        noAnalyses ? 'py-2' : 'rounded-md bg-surface p-6 sm:p-8',
        mustChoose || continueVisible || continuePending
          ? 'col-span-2 lg:col-span-11'
          : 'col-span-2 lg:col-span-24',
      ]"
      data-section="today-panel"
    >
      <TodayPath
        :summary="summary"
        :loading="learning.loading.value"
        :error="learning.error.value"
        :analysis-id="recentId"
        @retry="learning.load"
      />
    </section>

    <!-- FR-1b AC18·AC19: 3질문에 답하지 않았고 목표도 없으면 3질문(/welcome)으로 가는 시작 안내 (건너뛸 수 있다) -->
    <StartGuideCard class="col-span-2 lg:col-span-24" />

    <!-- ② 내 프로젝트 (설명 준비도, 스스로 불러옴) -->
    <BaseCard as="section" :class="[PANEL, 'col-span-2 lg:col-span-24']" data-section="my-projects">
      <MyProjectsPanel @loaded="onProjectsLoaded" />
    </BaseCard>

    <!-- UX-10: 아직 분석이 없는 첫 방문이면 할 수 있는 일을 한눈에 (기능 지도) -->
    <WayFeatureMap
      v-if="noAnalyses"
      empty
      class="col-span-2 lg:col-span-24"
      title="처음이라면, 이 길을 따라가요"
    />

    <!-- ③ 기록 더 보기: 기본 접힘, 펼칠 때 마운트 -->
    <details
      class="group min-w-0 rounded-md bg-surface col-span-2 lg:col-span-24"
      data-section="more-records"
      :open="moreOpen"
      @toggle="onToggle"
    >
      <summary
        class="flex min-h-16 cursor-pointer list-none flex-wrap items-center gap-x-2 gap-y-0.5 rounded-md px-5 py-3 font-semibold hover:bg-primary-soft focus-visible:outline-3 focus-visible:outline-primary sm:px-7 [&::-webkit-details-marker]:hidden"
      >
        <!-- UX-5: 좁은 화면에서 "기록 더 보기"가 두 줄로 꺾여 옆 설명과 엉켰다 → 제목은 한 줄로 두고 설명은 자리가 없으면 아래 줄로 -->
        <span
          class="inline-flex shrink-0 items-center gap-2 whitespace-nowrap"
          data-field="more-title"
        >
          <span aria-hidden="true" class="font-num">
            <span class="group-open:hidden">▸</span><span class="hidden group-open:inline">▾</span>
          </span>
          기록 더 보기
        </span>
        <span
          class="min-w-0 basis-full pl-5 text-sm font-normal text-text-muted sm:basis-auto sm:pl-0"
          >왜이코드 길 · 직무 준비도 · 학습 현황 · AI 사용량 · 능력단위 · 직무 지도 · 챌린지 ·
          추천</span
        >
      </summary>

      <div
        v-if="moreMounted"
        class="motion-drop flex flex-col gap-5 rounded-b-md bg-surface-2 p-4 sm:p-7"
      >
        <!-- UX-9 왜이코드 길: 최근 분석의 다섯 정거장 노선과 "지금 여기" (FR-1g AC85로 접힘 안으로) -->
        <WayRoute :journey="recentJourney" :title="recent?.title ?? ''" />

        <!-- 높이가 다른 판들이라 두 단으로 흘려 빈칸이 생기지 않게 한다 -->
        <div class="gap-5 lg:columns-2 *:mb-5 *:break-inside-avoid">
          <!-- UX-7 AC83·AC86 목표 직무 준비도 (스스로 불러옴) -->
          <BaseCard as="section" :class="PANEL" data-section="career-readiness">
            <CareerReadinessPanel />
          </BaseCard>

          <BaseCard as="section" :class="PANEL" data-section="learning">
            <LearningSummaryPanel
              :summary="learning.data.value"
              :loading="learning.loading.value"
              :error="learning.error.value"
              :no-analyses="noAnalyses"
              @retry="learning.load"
            />
          </BaseCard>

          <!-- WP-7 AC27 이번 달 학습 달력 (스스로 불러온다) -->
          <BaseCard as="section" :class="PANEL" data-section="calendar">
            <h2 class="m-0">이번 달 학습</h2>
            <LearningCalendar />
          </BaseCard>

          <!-- AU-1 AC50 최근 12주 학습 히트맵 (스스로 불러온다) -->
          <BaseCard as="section" :class="PANEL" data-section="learning-heatmap">
            <h2 class="m-0">최근 12주</h2>
            <LearningHeatmap />
          </BaseCard>

          <!-- AU-1 AC59: 한도 면제 계정은 사용량 절을 그리지 않는다 -->
          <BaseCard
            v-if="!aiUsage.usage?.exempt"
            as="section"
            :class="PANEL"
            data-section="ai-usage-panel"
          >
            <AiUsagePanel />
          </BaseCard>

          <BaseCard as="section" :class="PANEL" data-section="ncs-progress">
            <NcsProgressPanel
              :items="ncsProgress.data.value"
              :loading="ncsProgress.loading.value"
              :error="ncsProgress.error.value"
              @retry="ncsProgress.load"
            />
          </BaseCard>

          <!-- WP-8 AC22·AC23·AC26 직무 역량 지도 (스스로 불러오고 실패해도 다른 절은 그대로) -->
          <BaseCard as="section" id="job-map" :class="PANEL" data-section="job-map-card">
            <JobMapPanel />
          </BaseCard>

          <BaseCard as="section" :class="PANEL" data-section="challenges">
            <div class="flex flex-wrap items-baseline justify-between gap-2">
              <h2>참여 중 챌린지</h2>
              <RouterLink to="/challenges?status=MY" class="text-sm" data-action="all-challenges">
                전체 보기
              </RouterLink>
            </div>
            <p v-if="challenges.loading.value" class="text-text-muted">불러오는 중…</p>
            <div v-else-if="challenges.error.value">
              <p class="mb-2 text-danger" role="alert">{{ challenges.error.value }}</p>
              <BaseButton
                variant="secondary"
                size="sm"
                data-action="retry-challenges"
                @click="challenges.load"
              >
                다시 시도
              </BaseButton>
            </div>
            <div v-else-if="myChallenges.length === 0" class="flex flex-col items-start gap-3">
              <p class="text-text-muted">참여 중인 챌린지가 없어요.</p>
              <BaseButton variant="secondary" to="/challenges" data-action="browse-challenges">
                챌린지 둘러보기
              </BaseButton>
            </div>
            <MyChallengeList v-else :items="myChallenges" :today="seoulToday" />
          </BaseCard>
        </div>

        <BaseCard as="section" :class="PANEL" data-section="recommendations">
          <RecommendationList title="맞춤 추천" :size="5" />
        </BaseCard>
      </div>
    </details>
  </section>
</template>
