<script setup>
// SC-04 대시보드 (F-16 AC8, F-25 AC14, L-1c AC14, WP-8 AC22 직무 역량 지도, WP-7 AC27 오늘 할 일·학습 달력). 오늘 복습할 카드·최근 분석·참여 중 챌린지·학습 현황과 이어서 학습·맞춤 추천을
// 절마다 따로 불러온다 (한 절이 실패해도 나머지는 보인다).
// "오늘"은 복습 계획 응답의 today로 판단한다 (브라우저 시계를 쓰지 않는다).
// "오늘 AI 사용량"은 AiUsagePanel이 직접 불러온다 (F-28a AC13).
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchReviewPlans } from '@/api/reviewPlans'
import { fetchAnalyses } from '@/api/analyses'
import { fetchMyChallenges } from '@/api/challenges'
import { fetchLearningSummary, fetchNcsProgress } from '@/api/learning'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseCard from '@/components/common/BaseCard.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import RecommendationList from '@/components/recommendation/RecommendationList.vue'
import MyChallengeList from '@/components/challenge/MyChallengeList.vue'
import LearningSummaryPanel from '@/components/dashboard/LearningSummaryPanel.vue'
import NcsProgressPanel from '@/components/dashboard/NcsProgressPanel.vue'
import OnboardingSteps from '@/components/dashboard/OnboardingSteps.vue'
import TodayPanel from '@/components/dashboard/TodayPanel.vue'
import JobMapPanel from '@/components/job/JobMapPanel.vue'
import AiUsagePanel from '@/components/usage/AiUsagePanel.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { STATUS_LABELS } from '@/utils/analysisStatus'
import { onboardingDone } from '@/utils/onboarding'
import { todayInSeoul } from '@/utils/seoulDate'

const TODAY_LIMIT = 5
const RECENT_SIZE = 3
const CHALLENGE_SIZE = 3

/** 절 하나의 로딩·에러·데이터 상태. 화면을 떠난 뒤·다시 시도 전에 온 응답은 버린다 (useLatestRequest, #250) */
function useSection(loader) {
  const data = ref(null)
  const loading = ref(true)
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
  load()
  return { data, loading, error, load }
}

const today = useSection(() => fetchReviewPlans())
const recent = useSection(() => fetchAnalyses({ page: 1, size: RECENT_SIZE }))
const learning = useSection(() => fetchLearningSummary())
// K-2b AC10 능력단위별 이해도는 학습 현황과 따로 부른다
const ncsProgress = useSection(() => fetchNcsProgress())
const challenges = useSection(() =>
  fetchMyChallenges({ status: 'ONGOING', page: 1, size: CHALLENGE_SIZE }),
)

/** 밀린 복습 + 오늘 날짜의 TODO */
const todayPlans = computed(() => {
  const data = today.data.value
  if (!data) return []
  const todays = data.items.filter((p) => p.planDate === data.today && p.status === 'TODO')
  return [...data.overdue, ...todays]
})
const todayShown = computed(() => todayPlans.value.slice(0, TODAY_LIMIT))
const todayMore = computed(() => todayPlans.value.length - todayShown.value.length)
const todayTitle = computed(() =>
  today.data.value ? `오늘 복습할 카드 ${todayPlans.value.length}개` : '오늘 복습할 카드',
)

/** 처음 시작 절 (WP-7 AC26): 학습 현황의 onboarding이 다 끝나지 않았을 때만 */
const onboarding = computed(() => learning.data.value?.onboarding ?? null)
const showOnboarding = computed(() => !onboardingDone(onboarding.value))

const analyses = computed(() => recent.data.value?.items ?? [])
const myChallenges = computed(() => challenges.data.value?.items ?? [])
// D-n은 서버가 쓰는 서울 날짜 기준이다 (F-25 AC16)
const seoulToday = todayInSeoul()

/** '2026-11-19T15:30:00+09:00' → '11월 19일' (서버가 준 날짜 그대로) */
function monthDay(value) {
  const [, m, d] = value.slice(0, 10).split('-').map(Number)
  return `${m}월 ${d}일`
}

function analysisTitle(a) {
  return a.title?.trim() ? a.title : a.projectName
}

// 절 상자. 안에 끼운 패널(학습 현황·AI 사용량·능력단위 이해도)의 h2도 대시보드 절 제목 크기로 맞춘다
const PANEL = 'min-w-0 [&_h2]:text-lg'
</script>

<template>
  <section class="mx-auto flex max-w-[960px] flex-col gap-4">
    <h1>대시보드</h1>

    <OnboardingSteps
      v-if="showOnboarding"
      :onboarding="onboarding"
      :continue-quiz="learning.data.value?.continueQuizzes?.[0] ?? null"
    />

    <!-- WP-7 AC27 오늘 할 일: 학습 현황과 같은 응답을 쓰고, 달력은 스스로 불러온다 -->
    <BaseCard as="section" :class="PANEL" data-section="today-panel">
      <TodayPanel
        :summary="learning.data.value"
        :loading="learning.loading.value"
        :error="learning.error.value"
        @retry="learning.load"
      />
    </BaseCard>

    <!-- 이전 전 배치를 지키려고 720px 기준을 그대로 둔다 (sm·lg와 다름, CD-1b와 같은 예외) -->
    <div class="grid grid-cols-1 gap-4 min-[721px]:grid-cols-2">
      <BaseCard as="section" :class="PANEL" data-section="today">
        <div class="flex flex-wrap items-baseline justify-between gap-2">
          <h2>{{ todayTitle }}</h2>
          <span class="flex gap-3">
            <RouterLink to="/wrong-notes" class="text-sm" data-action="wrong-notes"
              >오답 노트</RouterLink
            >
            <RouterLink to="/review-plans" class="text-sm">복습 계획 보기</RouterLink>
          </span>
        </div>
        <p v-if="today.loading.value" class="text-text-muted">불러오는 중…</p>
        <div v-else-if="today.error.value">
          <p class="mb-2 text-danger" role="alert">{{ today.error.value }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-today" @click="today.load">
            다시 시도
          </BaseButton>
        </div>
        <div v-else-if="todayPlans.length === 0" class="flex flex-col items-start gap-2">
          <p class="text-text-muted">오늘 복습할 카드가 없습니다.</p>
          <BaseButton variant="secondary" size="sm" to="/concepts" data-action="browse-concepts">
            개념 카드 둘러보기
          </BaseButton>
        </div>
        <template v-else>
          <ul class="m-0 flex list-none flex-col gap-3 p-0">
            <li v-for="item in todayShown" :key="item.id">
              <ConceptCard :concept="item.concept" />
            </li>
          </ul>
          <p v-if="todayMore > 0" class="text-text-muted" data-message="more">
            외 {{ todayMore }}개
          </p>
          <BaseButton size="sm" class="self-start" to="/review" data-action="start-review">
            오늘 복습 시작
          </BaseButton>
        </template>
      </BaseCard>

      <BaseCard as="section" :class="PANEL" data-section="recent">
        <div class="flex flex-wrap items-baseline justify-between gap-2">
          <h2>최근 분석</h2>
          <RouterLink to="/analyses" class="text-sm">전체 보기</RouterLink>
        </div>
        <p v-if="recent.loading.value" class="text-text-muted">불러오는 중…</p>
        <div v-else-if="recent.error.value">
          <p class="mb-2 text-danger" role="alert">{{ recent.error.value }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-recent" @click="recent.load">
            다시 시도
          </BaseButton>
        </div>
        <div v-else-if="analyses.length === 0" class="flex flex-col items-start gap-3">
          <p class="text-text-muted">아직 분석한 코드가 없습니다.</p>
          <BaseButton to="/analyses/new">분석 요청</BaseButton>
        </div>
        <ul v-else class="m-0 flex list-none flex-col gap-3 p-0">
          <li v-for="a in analyses" :key="a.id">
            <!-- 줄 전체가 링크인 목록 항목이라 BaseCard 대신 테두리 링크로 그린다 -->
            <RouterLink
              :to="`/analyses/${a.id}`"
              class="flex flex-col gap-1 rounded-sm border border-border p-3 text-text no-underline transition-colors hover:border-primary"
              :data-analysis-id="a.id"
            >
              <strong class="wrap-anywhere">{{ analysisTitle(a) }}</strong>
              <span class="text-sm text-text-muted">
                <span :class="{ 'text-danger': a.status === 'FAILED' }" :data-status="a.status">{{
                  STATUS_LABELS[a.status] ?? a.status
                }}</span>
                · {{ monthDay(a.createdAt) }}
              </span>
            </RouterLink>
          </li>
        </ul>
      </BaseCard>
    </div>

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
        <p class="text-text-muted">참여 중인 챌린지가 없습니다.</p>
        <BaseButton to="/challenges" data-action="browse-challenges">챌린지 둘러보기</BaseButton>
      </div>
      <MyChallengeList v-else :items="myChallenges" :today="seoulToday" />
    </BaseCard>

    <BaseCard as="section" :class="PANEL" data-section="learning">
      <LearningSummaryPanel
        :summary="learning.data.value"
        :loading="learning.loading.value"
        :error="learning.error.value"
        :no-analyses="!!recent.data.value && analyses.length === 0"
        @retry="learning.load"
      />
    </BaseCard>

    <BaseCard as="section" :class="PANEL" data-section="ai-usage-panel">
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
    <BaseCard as="section" :class="PANEL" data-section="job-map-card">
      <JobMapPanel />
    </BaseCard>

    <BaseCard as="section" :class="PANEL" data-section="recommendations">
      <RecommendationList title="맞춤 추천" :size="5" />
    </BaseCard>
  </section>
</template>
