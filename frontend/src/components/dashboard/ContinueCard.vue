<script setup>
// UX-7 AC1 대시보드 첫 카드 "이어서 하기". 학습 현황 한 응답으로 그린다.
// 아직 풀지 않은 내 분석 퀴즈가 있으면 그 퀴즈, 없으면 학습 경로의 다음 개념 카드 하나를 가리킨다.
// 둘 다 없으면(새 회원·모두 끝냄) 그리지 않는다. "기록 더 보기" 안의 이어서 학습 목록은 그대로 둔다.
import { computed } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  /** LearningSummaryResponse. 불러오기 전이면 null */
  summary: { type: Object, default: null },
})

const item = computed(() => {
  const s = props.summary
  if (!s) return null
  const quiz = s.continueQuizzes?.[0]
  if (quiz) {
    return {
      kind: 'quiz',
      title: quiz.analysisTitle,
      what: quiz.questionCount ? `퀴즈 ${quiz.questionCount}개가 기다려요` : '퀴즈가 기다려요',
      to: `/analyses/${quiz.analysisId}/quiz`,
      action: '퀴즈 풀기',
    }
  }
  const next = s.nextConcept
  if (next?.concept) {
    return {
      kind: 'concept',
      title: next.analysisTitle,
      what: `다음 개념: ${next.concept.name}`,
      to: `/concepts/${next.concept.id}`,
      action: '카드 보기',
    }
  }
  return null
})
</script>

<template>
  <div
    v-if="item"
    class="flex flex-wrap items-center justify-between gap-3"
    data-role="continue-card"
    :data-kind="item.kind"
  >
    <div class="min-w-0">
      <h2 class="m-0 text-lg">이어서 하기</h2>
      <p class="m-0 mt-1 min-w-0 truncate">
        <strong>{{ item.title }}</strong>
        <span class="text-text-muted"> · {{ item.what }}</span>
      </p>
    </div>
    <BaseButton :to="item.to" data-action="continue">{{ item.action }}</BaseButton>
  </div>
</template>
