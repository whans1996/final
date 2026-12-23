<script setup>
// UX-8 AC30 흐름 확인 단계: 확인 문항 3개를 한 문항씩(UX-7 QuizOneByOne) 풀고 기존 제출 API로 한 번(partial) 제출한다 (AC14).
// 채점 뒤 틀린 문항마다 "N단계 다시 보기"가 그 단계(stepOrder) 읽기 화면으로 간다 (go-step). 모두 맞으면 내 말로 단계로 가는 버튼.
// 문항이 0개면 "확인 문제 없음"과 바로 다음. 이미 모두 맞힌 흐름이면 결과 한 줄과 다음, "다시 풀기"를 둔다.
import { computed, ref, watch } from 'vue'
import { ArrowRight, Check } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'
import QuizOneByOne from '@/components/analysis/QuizOneByOne.vue'
import { isGroundedQuestion } from '@/utils/quizGrounding'
import { QUIZ_RELOADED } from '@/utils/quizDraft'
import FlowBar from './FlowBar.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  unitId: { type: Number, required: true },
  /** 흐름 상세 checks { available, quizId, questions } */
  checks: { type: Object, required: true },
})
const emit = defineEmits(['next', 'go-step', 'submitted', 'stale'])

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

// 푸는 사이 확인 문항이 바뀌어 제출이 막히면(QUIZ_400) 흐름을 다시 받게 하고, 새 문항이 오면 풀이를 새로 그린다.
// 고른 답은 초안에서 이어진다. 채점 뒤 흐름을 다시 받을 때는 결과가 사라지지 않게 그대로 둔다
const staleNotice = ref('')
const round = ref(0)
let waitingChecks = false
function onStale() {
  waitingChecks = true
  emit('stale')
}
watch(
  () => props.checks,
  () => {
    if (!waitingChecks) return
    waitingChecks = false
    staleNotice.value = QUIZ_RELOADED
    round.value += 1
  },
)

function onSubmitted({ attempt: result }) {
  staleNotice.value = ''
  attempt.value = result
  emit('submitted', result)
}
</script>

<template>
  <div class="flex min-w-0 flex-1 flex-col" data-section="flow-check">
    <div class="mx-auto flex w-full max-w-5xl min-w-0 flex-col gap-4 pb-4">
      <template v-if="questions.length === 0">
        <p class="m-0 text-lg font-semibold" data-message="no-checks">확인 문제 없음</p>
      </template>
      <template v-else-if="!solving">
        <p class="m-0 text-center text-2xl font-bold tracking-tight" data-message="checks-passed">
          확인 문제 {{ questions.length }}개를 모두 맞혔어요.
        </p>
        <!-- 무엇을 맞혔는지 다시 훑는다 -->
        <ol
          class="mx-auto m-0 flex w-full max-w-3xl list-none flex-col gap-2.5 p-0"
          data-role="checks-solved"
        >
          <li
            v-for="q in questions"
            :key="q.id"
            class="flex min-w-0 items-start gap-3 rounded-sm bg-surface px-5 py-4"
          >
            <Check
              class="mt-0.5 size-5 shrink-0 text-success"
              aria-hidden="true"
              stroke-width="3"
            />
            <span class="min-w-0 wrap-anywhere"
              ><span class="sr-only">맞힘: </span><InlineCode :text="q.question"
            /></span>
          </li>
        </ol>
      </template>
      <template v-else>
        <QuizOneByOne
          :key="round"
          :analysis-id="analysisId"
          :quiz="quiz"
          always-partial
          :draft-scope="`flow-${unitId}`"
          :notice="staleNotice"
          @submitted="onSubmitted"
          @restart="attempt = null"
          @stale="onStale"
        />
        <ul
          v-if="wrong.length"
          class="m-0 flex list-none flex-wrap gap-2 p-0"
          data-role="check-wrong"
        >
          <li
            v-for="w in wrong"
            :key="w.id"
            class="flex flex-wrap items-center gap-3 rounded-md bg-surface px-5 py-3"
          >
            <span>{{ w.no }}번을 틀렸어요.</span>
            <button
              v-if="w.stepOrder != null"
              type="button"
              class="min-h-11 cursor-pointer rounded-full bg-way-soft px-4.5 font-bold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
              :data-action="`go-step-${w.stepOrder}`"
              @click="emit('go-step', w.stepOrder)"
            >
              {{ w.stepOrder }}단계 다시 보기
            </button>
          </li>
        </ul>
        <!-- FR-1d AC45: 문항 글은 AI가 코드 단계를 보고 만든 것, 돌아갈 단계·예측 코드는 코드에서 -->
        <p
          class="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted"
          data-field="check-facts"
        >
          문항 <FactBadge kind="ai" /> 코드와 돌아갈 단계 <FactBadge kind="code" />
        </p>
      </template>
    </div>
    <FlowBar>
      <template #back><slot name="back" /></template>
      <button
        v-if="questions.length > 0 && !solving"
        type="button"
        class="min-h-12 cursor-pointer rounded-full bg-surface px-5 font-bold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
        data-action="check-again"
        @click="solving = true"
      >
        다시 풀기
      </button>
      <BaseButton
        v-if="questions.length === 0 || !solving || passed"
        data-action="check-next"
        @click="emit('next')"
      >
        내 말로 설명하기 <ArrowRight class="size-5" aria-hidden="true" />
      </BaseButton>
    </FlowBar>
  </div>
</template>
