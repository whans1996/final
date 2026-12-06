<script setup>
// 처음 온 회원의 세 단계 (WP-7 AC26, B7). learning-summary onboarding으로 끝낸 단계 ■, 남은 단계 □를 글자와 함께 보인다.
// 셋 다 끝나면 부모가 이 절을 그리지 않는다 (onboardingDone).
// ① 카드 둘러보기는 어떤 기록이든 하나 있으면, ② 분석 요청은 분석 1개, ③ 퀴즈·복습은 퀴즈 풀이 1개로 끝난 것으로 본다.
// 회원은 랜딩의 샘플 분석을 볼 수 없어 ①은 "개념 카드 둘러보기"로 둔다 (spec AC26 구현 중 바뀜).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps({
  /** { analyzed, quizzed, reviewed } */
  onboarding: { type: Object, required: true },
})

const steps = computed(() => {
  const { analyzed, quizzed, reviewed } = props.onboarding
  return [
    {
      key: 'browse',
      label: '개념 카드 둘러보기',
      to: '/concepts',
      done: analyzed || quizzed || reviewed,
    },
    { key: 'analyze', label: '내 코드 분석 요청', to: '/analyses/new', done: analyzed },
    { key: 'quiz', label: '퀴즈 풀고 복습 시작', to: '/analyses', done: quizzed },
  ]
})
</script>

<template>
  <section class="rounded-md border border-border bg-surface p-4" data-section="onboarding">
    <h2 class="text-lg">처음 오셨네요</h2>
    <ol class="m-0 mt-2 flex list-none flex-col gap-2 p-0">
      <li
        v-for="(step, i) in steps"
        :key="step.key"
        class="flex items-baseline gap-2"
        :data-step="step.key"
        :data-done="step.done ? '' : undefined"
      >
        <span aria-hidden="true">{{ step.done ? '■' : '□' }}</span>
        <span class="text-text-muted">{{ i + 1 }}.</span>
        <span v-if="step.done" class="text-text-muted">{{ step.label }} (했어요)</span>
        <RouterLink v-else :to="step.to">{{ step.label }}</RouterLink>
      </li>
    </ol>
  </section>
</template>
