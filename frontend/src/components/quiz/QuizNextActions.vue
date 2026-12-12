<script setup>
// 퀴즈 결과의 "다음에 할 일" 줄 (WP-7 AC14, G5). 틀린 문항 → 그 문항만 다시 풀기(AC16, retryTo), 오늘 복습이 있으면 → /review,
// 이어서 풀 퀴즈(지금 분석 말고)가 있으면 → 그 퀴즈. 오늘 복습 수와 이어서 풀 퀴즈는 learning-summary 한 번으로 제출할 때마다(refreshKey)
// 다시 읽는다 (#403: 오늘 복습 본문 전체를 받지 않는다). 못 읽으면 그 항목만 뺀다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchLearningSummary } from '@/api/learning'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  analysisId: { type: Number, required: true },
  wrongCount: { type: Number, default: 0 },
  /** 틀린 문항만 다시 풀 주소 (QuizView가 ?only=로 만든다). 없으면 오답 노트로 */
  retryTo: { type: Object, default: null },
  /** 제출마다 바뀌는 값 (attemptId) */
  refreshKey: { type: [Number, String], default: null },
})

const emit = defineEmits(['retry-wrong'])

const todayTotal = ref(0)
const nextQuiz = ref(null)
/** 요약을 한 번 읽었는지. 할 일이 하나도 없으면 막다른 길 대신 면접 준비·다른 분석을 권한다 (이슈 466) */
const loaded = ref(false)
const latest = useLatestRequest()

async function load() {
  const req = latest.begin()
  try {
    const summary = await fetchLearningSummary()
    if (!req.isCurrent()) return
    loaded.value = true
    todayTotal.value = summary?.todayReviewCount ?? 0
    nextQuiz.value =
      (summary?.continueQuizzes ?? []).find((q) => q.analysisId !== props.analysisId) ?? null
  } catch {
    if (!req.isCurrent()) return
    loaded.value = true
    todayTotal.value = 0
    nextQuiz.value = null
  }
}

watch(() => props.refreshKey, load, { immediate: true })

const hasAny = computed(() => props.wrongCount > 0 || todayTotal.value > 0 || nextQuiz.value)
</script>

<template>
  <div v-if="hasAny || loaded" class="flex flex-col gap-1" data-next-actions>
    <p class="text-sm font-semibold text-text">다음에 할 일</p>
    <ul class="m-0 flex list-none flex-wrap gap-x-4 gap-y-1 p-0 text-sm">
      <li v-if="wrongCount > 0">
        <RouterLink v-if="retryTo" :to="retryTo" data-next="wrong" @click="emit('retry-wrong')"
          >틀린 {{ wrongCount }}문항만 다시 풀기</RouterLink
        >
        <RouterLink v-else to="/wrong-notes" data-next="wrong"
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
      <template v-if="!hasAny">
        <li>
          <RouterLink to="/interview" data-next="interview">면접 질문에 답해 보기</RouterLink>
        </li>
        <li>
          <RouterLink to="/analyses" data-next="analyses">다른 분석 보기</RouterLink>
        </li>
      </template>
    </ul>
  </div>
</template>
