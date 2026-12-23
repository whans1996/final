<script setup>
// 랜딩 샘플 퀴즈 1문항 (LP-1 AC10). 서버를 부르지 않고 sample.json의 answerIndex로 FE에서 채점한다.
// 문항 그리기는 A의 QuizQuestion(SC-08)을 그대로 쓴다 (import만). 비회원이라 결과를 저장하거나 복습에 넣지 않고,
// 결과에 관련 카드(concept)를 넘기지 않는다 (샘플 개념에는 카드 id가 없다).
// 정답 배지는 QuizQuestion의 popDelay로 한 번 튄다 (RewardPop이 동작 줄이기면 끈다).
import { computed, ref } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import QuizQuestion from '@/components/quiz/QuizQuestion.vue'
import { SIGNUP_TO } from './links'

const props = defineProps({
  // sample.json quiz { no, question, choices, answerIndex, explanation }
  quiz: { type: Object, required: true },
})

const question = computed(() => ({
  id: 'landing-sample',
  no: props.quiz.no,
  question: props.quiz.question,
  choices: props.quiz.choices,
}))
const selected = ref(null)
const result = ref(null)

function grade() {
  if (selected.value === null) return
  result.value = {
    correct: selected.value === props.quiz.answerIndex,
    answerIndex: props.quiz.answerIndex,
    selectedIndex: selected.value,
    explanation: props.quiz.explanation,
    choices: props.quiz.choices,
  }
}

function retry() {
  selected.value = null
  result.value = null
}
</script>

<template>
  <section class="flex flex-col gap-3" aria-labelledby="landing-quiz-title" data-role="quiz">
    <h3 id="landing-quiz-title" class="m-0 text-lg">샘플 퀴즈</h3>
    <p class="m-0 text-sm text-text-muted">
      분석이 끝나면 내 코드에서 나온 개념으로 이런 퀴즈를 만들어 드려요.
    </p>
    <ol class="m-0 list-none p-0">
      <QuizQuestion v-model="selected" :question="question" :result="result" :pop-delay="0" />
    </ol>
    <div class="flex flex-wrap gap-2">
      <BaseButton v-if="!result" :disabled="selected === null" data-action="grade" @click="grade">
        채점하기
      </BaseButton>
      <template v-else>
        <BaseButton variant="secondary" data-action="retry-quiz" @click="retry">
          다시 풀기
        </BaseButton>
        <BaseButton :to="SIGNUP_TO" data-action="quiz-signup">내 코드로 퀴즈 만들기</BaseButton>
      </template>
    </div>
  </section>
</template>
