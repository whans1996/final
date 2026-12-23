<script setup>
// 복습 한 화면 (NU-3 AC9). 탭 3개: 오늘(기본, 쿼리 없음)·복습 계획(?tab=plans)·오답 노트(?tab=wrong, AU-1 AC40 이름).
// 각 탭은 지금의 오늘 복습(TodayReviewView)·복습 계획(ReviewPlanView)·오답 노트(WrongNoteView)를 embedded로 품는다 (h1 → h2).
// 탭 쿼리 동기화는 ProjectInterviewView와 같은 방식이고, 탭을 바꾸면 기록에 남겨(push) 뒤로 가기로 이전 탭에 돌아온다.
// 탭마다 자기 쿼리(오늘 ?plan=, 계획 ?from=&to=)는 그 탭에서만 쓰므로 다른 탭으로 옮길 때 지운다. 옛 주소 /review-plans·/wrong-notes는
// 라우터가 이 화면의 탭으로 보낸다 (AC10). ←/→ 키 이동은 BaseTabs(Reka Tabs)가 맡는다.
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { BookOpen } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import MoreText from '@/components/common/MoreText.vue'
import ReviewPlanView from '@/views/reviewplan/ReviewPlanView.vue'
import TodayReviewView from '@/views/reviewplan/TodayReviewView.vue'
import WrongNoteView from '@/views/WrongNoteView.vue'
import { REVIEW_TABS } from '@/router/routes/reviewplan'

const route = useRoute()
const router = useRouter()

const TABS = [
  { value: 'today', label: '오늘', attrs: { 'data-review-tab': 'today' } },
  { value: 'plans', label: REVIEW_TABS.plans, attrs: { 'data-review-tab': 'plans' } },
  { value: 'wrong', label: REVIEW_TABS.wrong, attrs: { 'data-review-tab': 'wrong' } },
]
// UX-8 AC45 안내 핵심 (탭 순서와 같다)
const HUB_POINTS = [
  '오늘: 오늘 다시 볼 문제를 풀어요',
  `${REVIEW_TABS.plans}: 날짜별로 잡힌 복습을 봐요`,
  `${REVIEW_TABS.wrong}: 틀린 문항을 모아 다시 봐요`,
]
const QUERY_TABS = ['plans', 'wrong']
/** 탭마다 그 탭 안에서만 쓰는 쿼리 */
const OWN_QUERY = { today: ['plan'], plans: ['from', 'to'], wrong: [] }

const tab = computed({
  get: () => (QUERY_TABS.includes(route.query.tab) ? route.query.tab : 'today'),
  set: (value) => {
    if (value === tab.value) return
    const query = { ...route.query }
    for (const key of OWN_QUERY[tab.value] ?? []) delete query[key]
    if (QUERY_TABS.includes(value)) query.tab = value
    else delete query.tab
    router.push({ query })
  },
})
</script>

<template>
  <!-- UX-18: 제목 옆에 개념 카드로 가는 버튼, 그 아래 탭. 안내 글은 맨 아래로 -->
  <section class="flex flex-col gap-10 pt-5 pb-8" data-review-hub>
    <!-- data-coach: FR-1b AC22 이 화면을 처음 열 때 한 번 뜨는 말풍선 자리 -->
    <div class="-mb-7 flex flex-wrap items-center justify-between gap-3">
      <h1 class="m-0 text-xl font-black" data-coach="review-today">복습</h1>
      <BaseButton variant="secondary" size="sm" to="/concepts" data-action="open-concepts">
        <BookOpen class="size-5" aria-hidden="true" />개념 카드
      </BaseButton>
    </div>
    <BaseTabs v-model="tab" :items="TABS" label="복습 보기">
      <template #today><TodayReviewView embedded /></template>
      <template #plans><ReviewPlanView embedded /></template>
      <template #wrong><WrongNoteView embedded /></template>
    </BaseTabs>
    <!-- UX-8 AC45: 한 줄 + 탭마다 한 점 -->
    <MoreText
      lead="퀴즈에서 틀린 개념은 다음 날 복습 계획에 저절로 들어가요."
      :points="HUB_POINTS"
    />
  </section>
</template>
