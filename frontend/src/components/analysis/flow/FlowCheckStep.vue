<script setup>
// UX-8 AC30 흐름 확인 단계: 확인 문항 3개를 한 문항씩(UX-7 QuizOneByOne) 풀고 기존 제출 API로 한 번(partial) 제출한다 (AC14).
// 채점 뒤 틀린 문항마다 "N단계 다시 보기"가 그 단계(stepOrder) 읽기 화면으로 간다 (go-step). 모두 맞으면 내 말로 단계로 가는 버튼.
// 문항이 0개면 "확인 문제 없음"과 바로 다음. 이미 모두 맞힌 흐름이면 결과 한 줄과 다음, "다시 풀기"를 둔다.
import { computed, ref } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import QuizOneByOne from '@/components/analysis/QuizOneByOne.vue'
import { isGroundedQuestion } from '@/utils/quizGrounding'
import FactBadge from '@/components/analysis/room/FactBadge.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  unitId: { type: Number, required: true },
  /** 흐름 상세 checks { available, quizId, questions } */
  checks: { type: Object, required: true },
})
const emit = defineEmits(['next', 'go-step', 'submitted'])

// FR-1d AC44: 돌아갈 단계(근거 줄)가 없는 AI 문항은 보이지 않는다 (QuizOneByOne은 늘 partial로 낸다)
const questions = computed(() =>
  (props.checks.questions ?? []).filter(isGroundedQuestion).map((q, i) => ({ ...q, no: i + 1 })),
)
const quiz = computed(() => ({ quizId: props.checks.quizId, questions: questions.value }))
const allCorrectBefore = computed(
  () => questions.value.length > 0 && questions.value.every((q) => q.lastResult === 'CORRECT'),
)
const solving = ref(!allCorrectBefore.value)
const attempt = ref(null)

const wrong = computed(() => {
  const byId = Object.fromEntries(questions.value.map((q) => [q.id, q]))
  return (attempt.value?.results ?? [])
    .filter((r) => !r.correct)
    .map((r) => ({
      id: r.questionId,
      no: byId[r.questionId]?.no,
      stepOrder: byId[r.questionId]?.stepOrder ?? null,
    }))
})
const passed = computed(() => attempt.value != null && wrong.value.length === 0)

function onSubmitted({ attempt: result }) {
  attempt.value = result
  emit('submitted', result)
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4" data-section="flow-check">
    <!-- FR-1d AC45: 문항 글은 AI가 코드 단계를 보고 만든 것, 돌아갈 단계·예측 코드는 코드에서 -->
    <p
      v-if="questions.length > 0"
      class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
      data-field="check-facts"
    >
      문항은 AI가 이 흐름의 단계를 보고 만들었어요 <FactBadge kind="ai" /> · 틀리면 돌아갈 단계와
      예측 문제 코드는 내 코드 그대로예요 <FactBadge kind="code" />
    </p>
    <template v-if="questions.length === 0">
      <p class="m-0 text-text-muted" data-message="no-checks">확인 문제 없음</p>
      <BaseButton class="self-start" data-action="check-next" @click="emit('next')">
        내 말로 설명하기
      </BaseButton>
    </template>
    <template v-else-if="!solving">
      <p class="m-0 font-semibold" data-message="checks-passed">
        확인 문제 {{ questions.length }}개를 모두 맞혔어요.
      </p>
      <div class="flex flex-wrap items-center gap-4">
        <BaseButton data-action="check-next" @click="emit('next')">내 말로 설명하기</BaseButton>
        <button
          type="button"
          class="text-sm text-text-muted underline"
          data-action="check-again"
          @click="solving = true"
        >
          다시 풀기
        </button>
      </div>
    </template>
    <template v-else>
      <p class="m-0 text-sm text-text-muted">
        이 흐름을 제대로 읽었는지 {{ questions.length }}문항으로 확인해요. 틀리면 그 단계로 돌아가
        다시 볼 수 있어요.
      </p>
      <QuizOneByOne
        :analysis-id="analysisId"
        :quiz="quiz"
        always-partial
        :draft-scope="`flow-${unitId}`"
        @submitted="onSubmitted"
      />
      <ul v-if="wrong.length" class="m-0 flex list-none flex-col gap-2 p-0" data-role="check-wrong">
        <li v-for="w in wrong" :key="w.id" class="flex flex-wrap items-center gap-2 text-sm">
          <span>{{ w.no }}번을 틀렸어요.</span>
          <button
            v-if="w.stepOrder != null"
            type="button"
            class="font-semibold text-primary underline-offset-4 hover:underline"
            :data-action="`go-step-${w.stepOrder}`"
            @click="emit('go-step', w.stepOrder)"
          >
            {{ w.stepOrder }}단계 다시 보기
          </button>
        </li>
      </ul>
      <BaseButton v-if="passed" class="self-start" data-action="check-next" @click="emit('next')">
        모두 맞혔어요 · 내 말로 설명하기
      </BaseButton>
    </template>
  </div>
</template>
