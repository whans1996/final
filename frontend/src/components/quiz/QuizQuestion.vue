<script setup>
// SC-08 문항 하나 (F-14 AC10). result가 없으면 풀이(라디오), 있으면 결과(정오·내 답·정답·해설·관련 카드)를 보여 준다.
// 제출 결과에 review가 있으면 복습 처리 한 줄을 붙인다 (L-1c AC12. 지난 풀이 상세는 review가 null).
// order는 표시 순서다: order[화면 위치] = 저장된 선지 위치 (L-1b AC11 선지 다시 섞기). 라디오 값·v-model과
// result의 selectedIndex·answerIndex는 모두 저장된 위치라, 섞어 보여도 제출·정답 강조가 맞는 선지에 붙는다.
// 풀이 모드에는 "확신해요" 체크가 있다 (WP-7 AC5, v-model:confident). 확신하고 틀리면 그 카드 복습을 내일로 당긴다.
// popDelay를 받으면(방금 제출한 결과) 정답 배지와 "복습을 마쳤어요" 줄을 그 지연 뒤 한 번 튀긴다 (U-1c AC5).
// 유형(WP-7 AC18): OX는 "맞다"·"아니다" 두 칸을 한 줄에, CODE_BLANK는 질문 아래 코드 상자(빈칸 ____)를 보인다.
// 결과 모드에는 "문항 신고"를 붙인다 (UC-2 R1 AC14).
import { computed } from 'vue'
import CodeBlock from '@/components/common/CodeBlock.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import QuizQuestionReport from '@/components/quiz/QuizQuestionReport.vue'
import RewardPop from '@/components/reward/RewardPop.vue'
import { reviewLabel } from '@/utils/quizFormat'
import { identityOrder } from '@/utils/quizShuffle'

const props = defineProps({
  /** { id, no, question, choices, type?, code? } */
  question: { type: Object, required: true },
  /** 고른 선택지의 저장된 위치 (0~3). 풀이 모드에서 v-model로 쓴다 */
  modelValue: { type: Number, default: null },
  /** 제출 응답·풀이 상세의 results 항목. 있으면 결과 모드 */
  result: { type: Object, default: null },
  /** 표시 순서 (저장된 위치의 순열). 없으면 저장된 순서 */
  order: { type: Array, default: null },
  /** 정답 배지를 튀기기 전 지연 (ms, U-1c AC5). null이면 튀지 않는다 (지난 풀이 상세) */
  popDelay: { type: Number, default: null },
  /** 확신해요 체크 (WP-7 AC5) */
  confident: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue', 'update:confident'])

/** 정답일 때만 튄다. 오답에는 벌주는 연출을 넣지 않는다 */
// UC-2: 저장된 문항(숫자 id)만 신고한다. 랜딩 샘플 퀴즈(B, id 'landing-sample')는 비회원·저장 안 된 문항이라 신고 버튼이 없다
const reportId = computed(() => {
  const id = props.result?.questionId ?? props.question.id
  return Number.isInteger(id) ? id : null
})
const popKey = computed(() => (props.popDelay !== null && props.result?.correct ? 1 : null))

const choices = computed(() => props.result?.choices ?? props.question.choices)
const isOx = computed(() => (props.result?.type ?? props.question.type) === 'OX')
const blankCode = computed(() => {
  const type = props.result?.type ?? props.question.type
  return type === 'CODE_BLANK' ? (props.result?.code ?? props.question.code ?? null) : null
})
/** [{ index: 저장된 위치, text }] 화면 순서 */
const shown = computed(() =>
  (props.order ?? identityOrder(choices.value.length)).map((index) => ({
    index,
    text: choices.value[index],
  })),
)

function choiceClass(index) {
  const { answerIndex, selectedIndex, correct } = props.result
  if (index === answerIndex) return 'border-success bg-success-soft'
  if (index === selectedIndex && !correct) return 'border-danger bg-danger-soft'
  return 'border-border'
}
</script>

<template>
  <li
    class="flex min-w-0 flex-col gap-3 rounded-md border border-border bg-surface p-4"
    :data-question="question.id"
  >
    <p class="flex items-center gap-2 font-bold">
      <span>{{ question.no }}.</span>
      <RewardPop v-if="result" :play="popKey" :delay="popDelay ?? 0">
        <span
          class="rounded-sm border px-2 text-sm"
          :class="result.correct ? 'border-success text-success' : 'border-danger text-danger'"
          data-result
          >{{ result.correct ? '정답' : '오답' }}</span
        >
      </RewardPop>
    </p>
    <p class="whitespace-pre-wrap break-words" data-part="question">{{ question.question }}</p>
    <CodeBlock v-if="blankCode" :code="blankCode" data-part="code" />

    <fieldset v-if="!result" class="m-0 flex min-w-0 flex-col gap-2 border-0 p-0">
      <legend class="sr-only">{{ question.no }}번 선택지</legend>
      <div
        :class="isOx ? 'grid grid-cols-2 gap-2' : 'flex min-w-0 flex-col gap-2'"
        :data-ox="isOx ? '' : undefined"
      >
        <label
          v-for="choice in shown"
          :key="choice.index"
          class="flex min-w-0 cursor-pointer items-start gap-2 rounded-md border border-border px-3 py-2 break-words hover:bg-bg has-[:checked]:border-primary has-[:checked]:bg-primary-soft"
          :data-choice="choice.index"
        >
          <input
            type="radio"
            class="mt-1 shrink-0 accent-primary"
            :name="`q-${question.id}`"
            :value="choice.index"
            :checked="modelValue === choice.index"
            @change="emit('update:modelValue', choice.index)"
          />
          <span>{{ choice.text }}</span>
        </label>
      </div>
      <label class="mt-1 flex cursor-pointer items-center gap-2 self-start text-sm text-text-muted">
        <input
          type="checkbox"
          class="accent-primary"
          :checked="confident"
          data-confident
          @change="emit('update:confident', $event.target.checked)"
        />
        확신해요
      </label>
    </fieldset>

    <template v-else>
      <ol class="m-0 flex min-w-0 list-none flex-col gap-2 p-0">
        <li
          v-for="choice in shown"
          :key="choice.index"
          class="flex min-w-0 items-start gap-2 rounded-md border px-3 py-2 break-words"
          :class="choiceClass(choice.index)"
          :data-choice="choice.index"
          :data-answer="choice.index === result.answerIndex ? '' : undefined"
          :data-selected="choice.index === result.selectedIndex ? '' : undefined"
        >
          <span class="min-w-0">{{ choice.text }}</span>
          <span class="ms-auto flex shrink-0 gap-2 text-sm">
            <span v-if="choice.index === result.answerIndex" class="text-success">정답</span>
            <span
              v-if="choice.index === result.selectedIndex"
              :class="result.correct ? 'text-success' : 'text-danger'"
              >내 답</span
            >
          </span>
        </li>
      </ol>
      <p class="break-words" data-part="explanation">{{ result.explanation }}</p>
      <RewardPop
        v-if="reviewLabel(result.review)"
        as="p"
        class="origin-left self-start text-sm"
        :class="result.review.action === 'COMPLETED' ? 'text-success' : 'text-text-muted'"
        :data-review="result.review.action"
        :play="result.review.action === 'COMPLETED' ? popKey : null"
        :delay="popDelay ?? 0"
      >
        {{ reviewLabel(result.review) }}
      </RewardPop>
      <ConceptCard v-if="result.concept" :concept="result.concept" />
      <QuizQuestionReport v-if="reportId !== null" :question-id="reportId" />
    </template>
  </li>
</template>
