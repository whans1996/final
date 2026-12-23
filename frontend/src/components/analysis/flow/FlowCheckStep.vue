<script setup>
// UX-8 AC30 흐름 확인 단계: 확인 문항 3개를 한 문항씩(UX-7 QuizOneByOne) 풀고, 고를 때마다 기존 제출 API로 바로 채점한다 (UX-18 AC14).
// 채점 뒤 틀린 문항마다 "N단계 다시 보기"가 그 단계(stepOrder) 읽기 화면으로 간다 (go-step). 모두 맞으면 내 말로 단계로 가는 버튼.
// UX-18 AC15: 다 맞히면 이 흐름의 파일 순서를 맞춰 보는 놀이(FlowOrderGame)로 갈 수 있다. 기록은 남기지 않는다.
// 문항이 0개면 "확인 문제 없음"과 바로 다음. 이미 모두 맞힌 흐름이면 결과 한 줄과 다음, "다시 풀기"를 둔다.
import { computed, ref, watch } from 'vue'
import { ArrowRight, Check, X } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'
import QuizOneByOne from '@/components/analysis/QuizOneByOne.vue'
import { isGroundedQuestion } from '@/utils/quizGrounding'
import { QUIZ_RELOADED } from '@/utils/quizDraft'
import FlowBar from './FlowBar.vue'
import FlowOrderGame from './FlowOrderGame.vue'
import { orderLabels } from './railSteps'
import FactBadge from '@/components/analysis/room/FactBadge.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  unitId: { type: Number, required: true },
  /** 흐름 상세 checks { available, quizId, questions } */
  checks: { type: Object, required: true },
  /** 흐름 단계 (순서 맞추기) */
  steps: { type: Array, default: () => [] },
  title: { type: String, default: '' },
})
const emit = defineEmits(['next', 'go-step', 'submitted', 'stale', 'progress', 'graded'])

const LINK =
  'inline-flex min-h-11 cursor-pointer items-center rounded-sm px-2 text-sm font-bold text-primary hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary'

// 단계가 3개는 돼야 순서가 문제가 된다. 이름이 겹치면 어느 칸인지 가를 수 없어 내지 않는다
const orderNames = computed(() => {
  const names = orderLabels(props.steps)
  return names.length >= 3 && new Set(names).size === names.length ? names : []
})
const ordering = ref(false)

// FR-1d AC44: 돌아갈 단계(근거 줄)가 없는 AI 문항은 보이지 않는다 (QuizOneByOne은 늘 partial로 낸다)
const questions = computed(() =>
  (props.checks.questions ?? []).filter(isGroundedQuestion).map((q, i) => ({ ...q, no: i + 1 })),
)
const quiz = computed(() => ({ quizId: props.checks.quizId, questions: questions.value }))
const allCorrectBefore = computed(
  () => questions.value.length > 0 && questions.value.every((q) => q.lastResult === 'CORRECT'),
)
const solving = ref(!allCorrectBefore.value)
/** "다시 풀기"로 연 풀이: 앞서 채점까지 끝낸 초안을 잇지 않는다 */
const allOver = ref(false)
function solveAgain() {
  allOver.value = true
  solving.value = true
}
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
    <FlowOrderGame v-if="ordering" :labels="orderNames" :title="title" @next="emit('next')">
      <template #back><slot name="back" /></template>
    </FlowOrderGame>
    <QuizOneByOne
      v-else-if="questions.length > 0 && solving"
      :key="round"
      :analysis-id="analysisId"
      :quiz="quiz"
      always-partial
      instant
      :draft-scope="`flow-${unitId}`"
      :notice="staleNotice"
      :fresh="allOver && !staleNotice"
      :class="{ 'flex-none': attempt }"
      @submitted="onSubmitted"
      @graded="emit('graded')"
      @restart="attempt = null"
      @stale="onStale"
      @progress="emit('progress', $event)"
    >
      <template #back><slot name="back" /></template>
      <template #facts>
        <!-- FR-1d AC45: 문항 글은 AI가 코드 단계를 보고 만든 것, 돌아갈 단계·예측 코드는 코드에서 -->
        <p
          class="m-0 flex flex-wrap items-center gap-2 text-xs text-text-muted"
          data-field="check-facts"
        >
          문항 <FactBadge kind="ai" /> 코드와 돌아갈 단계 <FactBadge kind="code" />
        </p>
      </template>
      <template #feedback-links="{ question, result }">
        <button
          v-if="!result.correct && question.stepOrder != null"
          type="button"
          :class="LINK"
          :data-action="`go-step-${question.stepOrder}`"
          @click="emit('go-step', question.stepOrder)"
        >
          {{ question.stepOrder }}단계 다시 보기
        </button>
      </template>
      <template #done>
        <ul
          v-if="wrong.length"
          class="m-0 flex w-full list-none flex-col p-0"
          data-role="check-wrong"
        >
          <li
            v-for="w in wrong"
            :key="w.id"
            class="flex min-h-14 flex-wrap items-center gap-x-3 border-t-2 border-border py-1 last:border-b-2"
          >
            <X class="size-5 shrink-0 text-danger" aria-hidden="true" stroke-width="3" />
            <span class="font-semibold">{{ w.no }}번을 틀렸어요.</span>
            <button
              v-if="w.stepOrder != null"
              type="button"
              :class="[LINK, 'ms-auto']"
              :data-action="`go-step-${w.stepOrder}`"
              @click="emit('go-step', w.stepOrder)"
            >
              {{ w.stepOrder }}단계 다시 보기
            </button>
          </li>
        </ul>
      </template>
    </QuizOneByOne>
    <div v-else class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-5 pb-8">
      <p v-if="questions.length === 0" class="m-0 text-xl font-black" data-message="no-checks">
        확인 문제 없음
      </p>
      <template v-else>
        <p class="m-0 text-xl font-black" data-message="checks-passed">
          확인 문제 {{ questions.length }}개를 모두 맞혔어요.
        </p>
        <!-- 무엇을 맞혔는지 다시 훑는다 -->
        <ol class="m-0 flex w-full list-none flex-col p-0" data-role="checks-solved">
          <li
            v-for="q in questions"
            :key="q.id"
            class="flex min-w-0 items-start gap-3 border-t-2 border-border py-3.5 text-sm last:border-b-2"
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
    </div>
    <!-- 푸는 동안의 아래 줄은 QuizOneByOne이 그린다 -->
    <FlowBar v-if="!ordering && (questions.length === 0 || !solving || attempt)">
      <template #back><slot name="back" /></template>
      <BaseButton
        v-if="questions.length > 0 && !solving"
        variant="ghost"
        data-action="check-again"
        @click="solveAgain"
      >
        다시 풀기
      </BaseButton>
      <template v-if="questions.length === 0 || !solving || passed">
        <BaseButton
          v-if="orderNames.length > 0"
          variant="secondary"
          data-action="check-order"
          @click="ordering = true"
        >
          순서 맞추기
        </BaseButton>
        <BaseButton data-action="check-next" @click="emit('next')">
          내 말로 설명하기 <ArrowRight class="size-5" aria-hidden="true" />
        </BaseButton>
      </template>
    </FlowBar>
  </div>
</template>
