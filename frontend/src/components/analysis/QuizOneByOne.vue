<script setup>
// UX-7 AC59 퀴즈 "한 문항씩" (분석 상세 퀴즈 탭 안). 한 화면에 문항 하나만 보이고, 답을 골라야 "다음"으로 간다.
// 정답·해설은 제출 응답에만 있다(GET 퀴즈는 정답을 담지 않는다). 그래서 문항마다 따로 제출하지 않고(풀이 기록·챌린지가
// 문항 수만큼 늘어난다) 마지막 문항 뒤 기존 제출 API(submitQuizAttempt)를 한 번 부르고, 정답·해설·근거 코드를 문항마다 차례로 보인다.
// 결과 끝에는 "틀린 n문항만 다시 풀기"(AC60)가 있어, 그 문항만 한 문항씩 다시 풀고 partial로 제출한다 (WP-7 AC16과 같은 API).
// 제출 전 답·확신·지금 문항은 sessionStorage 초안(utils/quizDraft.js, QuizView와 같은 키)에 두어 화면을 떠났다 와도(탭·풀이 화면을 바꿔도) 이어 풀고,
// 답을 하나라도 고른 채 다른 화면으로 가면 확인창을 띄운다 (전체 풀이 화면 QuizView AC17과 같은 보호, PR #561 Codex).
// UX-18 AC14: 흐름 확인(instant)은 답마다 바로 채점한다. 문항 하나씩 partial로 낸다. 지난 풀이 점수·챌린지·학습일은 늘지 않지만
// 퀴즈 탭 "풀이 기록"에는 문항마다 1/1·0/1 한 줄이 생긴다.
// 해설이 아래에서 올라온 뒤 다음 문항으로 간다. 채점한 문항은 초안에 함께 두어 새로 고쳐도 이어진다.
// #589: resultMemoryKey를 받으면 제출 뒤 정답 보기(채점 결과·보던 문항)를 방 메모리(useRoomMemory)에 두어, 근거 코드를 보러
// 지도 방에 다녀와도 보던 문항에서 잇는다 (분석 화면이 사는 동안만).
import { computed, nextTick, ref, useTemplateRef, watch } from 'vue'
import { getActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { submitQuizAttempt } from '@/api/quizzes'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useRoomMemory } from '@/composables/useAnalysisRoom'
import BaseButton from '@/components/common/BaseButton.vue'
import QuizQuestion from '@/components/quiz/QuizQuestion.vue'
import QuizFeedback from '@/components/quiz/QuizFeedback.vue'
import FlowBar from '@/components/analysis/flow/FlowBar.vue'
import { LEAVE_QUIZ, quizDraft } from '@/utils/quizDraft'
import { identityOrder, reshuffle } from '@/utils/quizShuffle'

const props = defineProps({
  /** 남은 초안을 잇지 않고 처음부터 푼다 (다시 풀기) */
  fresh: { type: Boolean, default: false },
  analysisId: { type: Number, required: true },
  /** fetchAnalysisQuiz 응답 { quizId, questions } */
  quiz: { type: Object, required: true },
  /** UX-8 AC30: 흐름 확인처럼 퀴즈의 일부 문항만 받았으면 늘 partial로 제출한다 */
  alwaysPartial: { type: Boolean, default: false },
  /** 풀던 답 보존 키를 나눈다 (흐름 확인 문항과 퀴즈 탭이 같은 quizId를 쓴다) */
  draftScope: { type: String, default: '' },
  /** #589: 제출 뒤 정답 보기 상태를 방 메모리에 둘 이름. 비우면 두지 않는다 (흐름 확인 단계) */
  resultMemoryKey: { type: String, default: '' },
  /** 푸는 사이 문항이 바뀌어 다시 불러온 뒤면 그 안내. 있으면 빈 문항부터 이어 푼다 */
  notice: { type: String, default: '' },
  /** 답을 고를 때마다 바로 채점해 풀이를 보인다 (흐름 확인 단계) */
  instant: { type: Boolean, default: false },
})
// submitted: 제출 응답과 일부만 풀었는지 (전체 풀이면 탭이 "지난 풀이"를 고친다)
// restart: 다시 풀기 시작 (부모가 지난 채점 표시를 비운다). stale: 제출이 QUIZ_400으로 막힘 (부모가 문항을 다시 불러온다)
// progress: { done, at, total } 채점한 문항 수·보는 문항 번호 (위쪽 진행 길)
// graded: instant에서 마지막 문항까지 채점이 끝났다 (결과를 열기 전에 나가도 부모가 진행을 다시 받게)
const emit = defineEmits(['submitted', 'restart', 'stale', 'progress', 'graded'])

/** 'answer' 푸는 중 · 'review' 문항마다 정답 보기 · 'done' 결과 정리 */
const phase = ref('answer')
/** 다시 풀 문항 id. null이면 전체 */
const onlyIds = ref(null)
const index = ref(0)
/** questionId → 고른 선택지의 저장된 위치 */
const answers = ref({})
/** questionId → 확신해요 (WP-7 AC5) */
const confident = ref({})
/** questionId → 표시 순서 */
const orders = ref(
  Object.fromEntries(props.quiz.questions.map((q) => [q.id, identityOrder(q.choices.length)])),
)
const attempt = ref(null)
/** instant: questionId → 채점 결과 (다 풀면 attempt 하나로 모은다) */
const graded = ref({})
const reviewAdded = ref([])
const justGraded = ref(false)
const goButton = useTemplateRef('go')
const submitting = ref(false)
const submitError = ref(props.notice)
const submitRequest = useLatestRequest()

const questions = computed(() => {
  const all = props.quiz.questions
  if (!onlyIds.value) return all
  const picked = all.filter((q) => onlyIds.value.has(q.id))
  return picked.length > 0 ? picked : all
})
const partial = computed(
  () => props.alwaysPartial || questions.value.length < props.quiz.questions.length,
)
const current = computed(() => questions.value[index.value] ?? null)
const isLast = computed(() => index.value === questions.value.length - 1)
const answered = computed(() => current.value && answers.value[current.value.id] !== undefined)

const resultsById = computed(() =>
  Object.fromEntries((attempt.value?.results ?? []).map((r) => [r.questionId, r])),
)
const currentResult = computed(() => {
  const id = current.value?.id
  if (id == null) return null
  if (phase.value === 'review') return resultsById.value[id] ?? null
  return props.instant ? (graded.value[id] ?? null) : null
})
const scoreSentence = computed(() =>
  attempt.value ? `${attempt.value.total}문항 중 ${attempt.value.score}문항 맞혔어요` : '',
)
const wrongIds = computed(() =>
  (attempt.value?.results ?? []).filter((r) => !r.correct).map((r) => r.questionId),
)

// ── 풀던 답 보존 ──
const auth = getActivePinia() ? useAuthStore() : null
const draft = quizDraft(auth?.user?.id, props.quiz.quizId, props.draftScope)
function saveDraft() {
  if (phase.value !== 'answer') return
  draft.save({
    answers: answers.value,
    confident: confident.value,
    index: index.value,
    onlyIds: onlyIds.value ? [...onlyIds.value] : null,
    ...(props.instant ? { graded: graded.value, reviewAdded: reviewAdded.value } : {}),
  })
}
// "한 번에 보기"에서 저장한 초안에는 index·onlyIds가 없다: 전체 문항의 첫 문항부터 보인다 (강사 리뷰 16)
function restoreDraft() {
  const ids = props.quiz.questions.map((q) => q.id)
  const saved = draft.load(ids)
  if (!saved) return
  answers.value = saved.answers
  confident.value = saved.confident
  const only = (saved.onlyIds ?? []).filter((id) => ids.includes(id))
  onlyIds.value = only.length > 0 ? new Set(only) : null
  if (props.instant) {
    graded.value = Object.fromEntries(
      Object.entries(saved.graded ?? {}).filter(([id]) => ids.includes(Number(id))),
    )
    reviewAdded.value = saved.reviewAdded ?? []
  }
  const at = Number(saved.index)
  index.value = Number.isInteger(at) && at >= 0 && at < questions.value.length ? at : 0
  if (!props.notice) return
  const empty = questions.value.findIndex((q) =>
    props.instant ? !graded.value[q.id] : answers.value[q.id] === undefined,
  )
  index.value = empty >= 0 ? empty : questions.value.length - 1
}
if (props.fresh) draft.clear()
else restoreDraft()
watch([answers, confident, index, graded], saveDraft)

// ── 제출 뒤 정답 보기 보존 (#589) ──
const resultMemory = props.resultMemoryKey
  ? useRoomMemory(
      `${props.resultMemoryKey}.${auth?.user?.id ?? 0}.${props.quiz.quizId}`,
      () => null,
    )
  : null
function saveResult() {
  if (!resultMemory) return
  resultMemory.value =
    phase.value === 'answer' || !attempt.value
      ? null
      : {
          // 채점했을 때의 문항 목록 (그 뒤 목록이 바뀌면 복원하지 않는다)
          questionIds: props.quiz.questions.map((q) => q.id),
          attempt: attempt.value,
          answers: answers.value,
          confident: confident.value,
          onlyIds: onlyIds.value ? [...onlyIds.value] : null,
          orders: orders.value,
          phase: phase.value,
          index: index.value,
        }
}
function restoreResult() {
  const saved = resultMemory?.value
  if (!saved) return
  // 그 사이 문항 목록이 바뀌었으면(더 만들기·숨기기·다시 보이기) 채점 결과를 버리고 새로 푼다.
  // 늘어난 문항이 채점 없이 정답 보기에 섞이면 거기서 고른 답은 제출되지 않는다 (PR #600 Codex)
  const now = props.quiz.questions.map((q) => q.id)
  const then = saved.questionIds ?? []
  if (now.length !== then.length || now.some((id, i) => id !== then[i])) {
    resultMemory.value = null
    return
  }
  attempt.value = saved.attempt
  answers.value = saved.answers
  confident.value = saved.confident
  onlyIds.value = saved.onlyIds ? new Set(saved.onlyIds) : null
  orders.value = { ...orders.value, ...saved.orders }
  phase.value = saved.phase
  const at = Number(saved.index)
  index.value = Number.isInteger(at) && at >= 0 && at < questions.value.length ? at : 0
}
restoreResult()
watch([phase, index, attempt], saveResult)

/** 하나라도 답했고 제출 전이면 다른 화면으로 떠날 때 묻는다 */
const dirty = computed(
  () =>
    phase.value === 'answer' &&
    questions.value.some((q) => answers.value[q.id] !== undefined && !graded.value[q.id]),
)
const { open: leaveOpen, stay, leave } = useLeaveGuard(dirty)
function choose(index) {
  answers.value = { ...answers.value, [current.value.id]: index }
}
function setConfident(value) {
  confident.value = { ...confident.value, [current.value.id]: value }
}

function next() {
  if (phase.value === 'answer' && !answered.value) return
  if (props.instant && phase.value === 'answer') {
    if (!currentResult.value) gradeOne()
    else if (isLast.value) finish()
    else {
      justGraded.value = false
      index.value += 1
    }
    return
  }
  if (isLast.value) {
    if (phase.value === 'answer') submit()
    else phase.value = 'done'
    return
  }
  index.value += 1
}
function prev() {
  if (index.value > 0) index.value -= 1
}

/** 지금 문항 하나만 채점한다 (instant). 낸 뒤 그 자리에 해설이 올라온다 */
async function gradeOne() {
  if (submitting.value) return
  const req = submitRequest.begin()
  const id = current.value.id
  submitting.value = true
  submitError.value = ''
  try {
    const answer = {
      questionId: id,
      selectedIndex: answers.value[id],
      confident: confident.value[id] === true,
    }
    const result = await submitQuizAttempt(props.quiz.quizId, [answer], { partial: true })
    if (!req.isCurrent()) return
    const row = result.results.find((r) => r.questionId === id)
    justGraded.value = true
    graded.value = { ...graded.value, [id]: row }
    reviewAdded.value = [...reviewAdded.value, ...(result.reviewAdded ?? [])]
    if (questions.value.every((q) => graded.value[q.id])) emit('graded')
    await nextTick()
    goButton.value?.$el?.focus?.({ preventScroll: true })
  } catch (error) {
    if (req.isCurrent()) showSubmitError(error)
  } finally {
    if (req.isCurrent()) submitting.value = false
  }
}
/** 문항마다 받은 채점을 풀이 하나로 모은다 */
function finish() {
  const results = questions.value.map((q) => graded.value[q.id]).filter(Boolean)
  attempt.value = {
    score: results.filter((r) => r.correct).length,
    total: results.length,
    results,
    reviewAdded: reviewAdded.value,
  }
  phase.value = 'done'
  draft.clear()
  emit('submitted', { attempt: attempt.value, partial: true })
}
// 채점한 문항 수만큼 위쪽 길이 이어진다
watch(
  [() => Object.keys(graded.value).length, index, phase, () => questions.value.length],
  () => {
    if (!props.instant) return
    const done = questions.value.filter((q) => graded.value[q.id]).length
    emit('progress', {
      done: phase.value === 'done' ? questions.value.length : done,
      at: index.value + 1,
      total: questions.value.length,
    })
  },
  { immediate: true },
)
function showSubmitError(error) {
  if (errorCode(error) === 'QUIZ_400') {
    // 고른 답은 초안에 있다. 부모가 새 문항으로 이 화면을 다시 그리면 이어 푼다
    submitError.value =
      '푸는 사이 문항이 바뀌었어요. 문항을 다시 불러올게요. 그대로면 제출을 한 번 더 눌러 주세요.'
    emit('stale')
  } else submitError.value = errorMessage(error)
}

async function submit() {
  if (submitting.value) return
  const req = submitRequest.begin()
  submitting.value = true
  submitError.value = ''
  try {
    const payload = questions.value.map((q) => ({
      questionId: q.id,
      selectedIndex: answers.value[q.id],
      confident: confident.value[q.id] === true,
    }))
    const result = partial.value
      ? await submitQuizAttempt(props.quiz.quizId, payload, { partial: true })
      : await submitQuizAttempt(props.quiz.quizId, payload)
    if (!req.isCurrent()) return
    attempt.value = result
    draft.clear()
    phase.value = 'review'
    index.value = 0
    emit('submitted', { attempt: result, partial: partial.value })
  } catch (error) {
    if (req.isCurrent()) showSubmitError(error)
  } finally {
    if (req.isCurrent()) submitting.value = false
  }
}

/** 새로 풀기. ids가 있으면 그 문항만 (AC60) */
function restart(ids = null) {
  submitRequest.invalidate()
  submitting.value = false
  submitError.value = ''
  attempt.value = null
  graded.value = {}
  reviewAdded.value = []
  justGraded.value = false
  draft.clear()
  answers.value = {}
  confident.value = {}
  onlyIds.value = ids ? new Set(ids) : null
  index.value = 0
  phase.value = 'answer'
  emit('restart')
  // 다시 풀 때는 선지 순서를 섞는다. O/X는 그대로 (WP-7 AC18)
  orders.value = Object.fromEntries(
    props.quiz.questions.map((q) => {
      const order = orders.value[q.id] ?? identityOrder(q.choices.length)
      return [q.id, q.type === 'OX' ? order : reshuffle(order)]
    }),
  )
}
</script>

<template>
  <section
    class="flex min-w-0 flex-1 flex-col"
    aria-label="한 문항씩 풀기"
    data-section="quiz-one"
    :data-phase="phase"
  >
    <div class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-4 pb-8">
      <div role="status" aria-live="polite">
        <p
          v-if="attempt"
          class="m-0 font-black text-text"
          :class="phase === 'done' ? 'text-xl' : 'text-base'"
          data-message="one-score"
        >
          {{ scoreSentence }}
        </p>
      </div>

      <template v-if="phase !== 'done' && current">
        <!-- 흐름 확인은 위쪽 길 옆에 같은 수가 보인다 -->
        <p
          class="m-0 text-xs font-semibold text-text-muted"
          :class="{ 'sr-only': instant && !onlyIds }"
          data-message="one-progress"
        >
          <span class="font-num font-bold text-text">{{ index + 1 }} / {{ questions.length }}</span>
          {{ phase === 'answer' ? '문항' : '문항 정답 보기' }}
          <template v-if="onlyIds && phase === 'answer'"> · 틀린 문항만 다시 풀기</template>
          <!-- UX-8 AC35: 퀴즈 탭에서 흐름 단원 확인 문항이면 묶음 이름 (흐름 상세 문항에는 flowUnitId가 없어 흐름 화면에서는 붙지 않는다) -->
          <span v-if="current.flowUnitId != null" data-role="flow-check-tag">
            · 흐름 확인 문항</span
          >
        </p>
        <ol class="m-0 list-none p-0">
          <QuizQuestion
            :key="`${phase}-${current.id}`"
            solo
            :question="current"
            :order="orders[current.id]"
            :model-value="answers[current.id] ?? null"
            :result="currentResult"
            :confident="confident[current.id] === true"
            :analysis-id="analysisId"
            @update:model-value="choose"
            @update:confident="setConfident"
          />
        </ol>
        <slot name="facts" />
        <p v-if="submitError" class="m-0 text-danger" role="alert">{{ submitError }}</p>
      </template>

      <div
        v-else-if="phase === 'done'"
        class="flex flex-col items-start gap-4"
        data-role="one-done"
      >
        <p
          v-if="attempt.reviewAdded?.length > 0"
          class="m-0 text-sm"
          data-message="one-review-added"
        >
          틀린 개념 {{ attempt.reviewAdded.length }}개를 복습 계획에 넣었어요.
        </p>
        <p v-if="wrongIds.length === 0" class="m-0 text-sm" data-message="one-all-correct">
          모두 맞혔어요.
        </p>
        <slot name="done" />
        <div class="flex flex-wrap items-center gap-4">
          <!-- UX-7 AC60: 틀린 문항만 다시 풀기 -->
          <BaseButton
            v-if="wrongIds.length > 0"
            data-action="retry-wrong"
            @click="restart(wrongIds)"
          >
            틀린 {{ wrongIds.length }}문항만 다시 풀기
          </BaseButton>
          <button
            type="button"
            class="min-h-11 cursor-pointer rounded-sm px-2 text-sm font-bold text-primary hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
            data-action="retry-all"
            @click="restart()"
          >
            처음부터 다시 풀기
          </button>
        </div>
      </div>
    </div>

    <!-- 채점했으면 풀이가 아래에서 올라오고, 고르는 중이면 조용한 아래 줄이다 -->
    <QuizFeedback
      v-if="phase !== 'done' && currentResult"
      :key="current.id"
      :result="currentResult"
      :analysis-id="analysisId"
      :react="phase === 'review' || justGraded"
    >
      <template #links>
        <slot name="feedback-links" :question="current" :result="currentResult" />
        <button
          v-if="index > 0 && phase === 'review'"
          type="button"
          class="min-h-11 cursor-pointer font-bold text-text-muted underline-offset-4 hover:underline"
          data-action="one-prev"
          @click="prev"
        >
          이전
        </button>
      </template>
      <BaseButton ref="go" class="max-sm:w-full" data-action="one-next" @click="next">
        <template v-if="instant">{{ isLast ? '결과 보기' : '계속' }}</template>
        <template v-else>{{ isLast ? '결과 정리 보기' : '다음 문항' }}</template>
      </BaseButton>
    </QuizFeedback>
    <FlowBar v-else-if="phase !== 'done' && current" :ask="instant">
      <template #back>
        <slot name="back" />
        <button
          v-if="index > 0 && !instant"
          type="button"
          class="min-h-11 cursor-pointer rounded-sm px-2 text-sm font-bold text-text-muted hover:bg-field focus-visible:outline-2 focus-visible:outline-primary"
          data-action="one-prev"
          @click="prev"
        >
          이전
        </button>
        <p v-if="index === 0 && !instant" class="m-0 text-xs text-text-muted max-sm:hidden">
          다 풀면 문항마다 정답과 해설을 차례로 보여 줘요.
        </p>
      </template>
      <BaseButton
        data-action="one-next"
        :disabled="!answered"
        :loading="submitting"
        loading-label="채점 중…"
        @click="next"
      >
        <template v-if="instant">확인하기</template>
        <template v-else>{{ isLast ? '제출하고 정답 보기' : '다음' }}</template>
      </BaseButton>
    </FlowBar>
    <ConfirmDialog v-model:open="leaveOpen" v-bind="LEAVE_QUIZ" @confirm="leave" @cancel="stay" />
  </section>
</template>
