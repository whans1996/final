<script setup>
// 처음 온 회원의 단계 (WP-7 AC26, B7). learning-summary onboarding으로 끝낸 단계 ■, 남은 단계 □를 글자와 함께 보인다.
// 둘 다 끝나면 그리지 않는다 (onboardingDone). NU-3 AC15부터 오늘의 길(TodayPath) 안의 상태라 구역(section)이 아니다.
// 이슈 466: 실제 행동 순서대로 ① 분석 요청(끝난 분석 1개) → ② 퀴즈 풀고 복습 시작(퀴즈 풀이 1개)으로 두고,
// ②는 이어서 풀 퀴즈가 있으면 그 퀴즈로 바로 간다. 개념 카드 둘러보기는 끝냄 판정이 없는 선택 줄로 내린다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps({
  /** { analyzed, quizzed, reviewed } */
  onboarding: { type: Object, required: true },
  /** 이어서 풀 퀴즈 (learning-summary continueQuizzes[0]). 없으면 null */
  continueQuiz: { type: Object, default: null },
})

const steps = computed(() => {
  const { analyzed, quizzed } = props.onboarding
  const quizTo = props.continueQuiz
    ? `/analyses/${props.continueQuiz.analysisId}/quiz`
    : '/analyses'
  return [
    { key: 'analyze', label: '내 코드 분석 요청', to: '/analyses/new', done: analyzed },
    { key: 'quiz', label: '퀴즈 풀고 복습 시작', to: quizTo, done: quizzed },
  ]
})
</script>

<template>
  <div class="rounded-md border border-border bg-surface p-4" data-part="onboarding">
    <h3 class="m-0 text-lg">처음 오셨네요</h3>
    <ol class="m-0 mt-2 flex list-none flex-col gap-2 p-0">
      <li
        v-for="(step, i) in steps"
        :key="step.key"
        class="flex items-baseline gap-2"
        :data-step="step.key"
        :data-done="step.done ? '' : undefined"
      >
        <StateIcon :state="step.done ? 'done' : 'todo'" />
        <span class="text-text-muted">{{ i + 1 }}.</span>
        <span v-if="step.done" class="text-text-muted">{{ step.label }} (했어요)</span>
        <RouterLink v-else :to="step.to">{{ step.label }}</RouterLink>
      </li>
    </ol>
    <p class="m-0 mt-2 text-sm" data-step="browse">
      <span class="text-text-muted">선택 · </span>
      <RouterLink to="/concepts">개념 카드 둘러보기</RouterLink>
    </p>
  </div>
</template>
