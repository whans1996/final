<script setup>
// 퀴즈 결과의 "다음에 할 일" 줄 (WP-7 AC14, G5). 틀린 문항 → 오답 노트, 오늘 복습이 있으면 → /review, 이어서 풀 퀴즈(지금 분석 말고)가 있으면 → 그 퀴즈.
// 오늘 복습 수와 이어서 풀 퀴즈는 제출할 때마다(refreshKey) 다시 읽는다. 못 읽으면 그 항목만 뺀다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchTodayReview } from '@/api/reviewPlans'
import { fetchLearningSummary } from '@/api/learning'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  analysisId: { type: Number, required: true },
  wrongCount: { type: Number, default: 0 },
  /** 제출마다 바뀌는 값 (attemptId) */
  refreshKey: { type: [Number, String], default: null },
})

const todayTotal = ref(0)
const nextQuiz = ref(null)
const latest = useLatestRequest()

async function load() {
  const req = latest.begin()
  const [today, summary] = await Promise.allSettled([fetchTodayReview(), fetchLearningSummary()])
  if (!req.isCurrent()) return
  todayTotal.value = today.status === 'fulfilled' ? (today.value?.total ?? 0) : 0
  nextQuiz.value =
    summary.status === 'fulfilled'
      ? ((summary.value?.continueQuizzes ?? []).find((q) => q.analysisId !== props.analysisId) ??
        null)
      : null
}

watch(() => props.refreshKey, load, { immediate: true })

const hasAny = computed(() => props.wrongCount > 0 || todayTotal.value > 0 || nextQuiz.value)
</script>

<template>
  <div v-if="hasAny" class="flex flex-col gap-1" data-next-actions>
    <p class="text-sm font-semibold text-text">다음에 할 일</p>
    <ul class="m-0 flex list-none flex-wrap gap-x-4 gap-y-1 p-0 text-sm">
      <li v-if="wrongCount > 0">
        <RouterLink to="/wrong-notes" data-next="wrong"
          >틀린 {{ wrongCount }}문항 오답 노트에서 다시 보기</RouterLink
        >
      </li>
      <li v-if="todayTotal > 0">
        <RouterLink to="/review" data-next="review">오늘 복습 {{ todayTotal }}개 시작</RouterLink>
      </li>
      <li v-if="nextQuiz">
        <RouterLink :to="`/analyses/${nextQuiz.analysisId}/quiz`" data-next="quiz"
          >다음 퀴즈: {{ nextQuiz.analysisTitle }}</RouterLink
        >
      </li>
    </ul>
  </div>
</template>
