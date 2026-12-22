<script setup>
// UX-7 AC59 퀴즈 "한 문항씩" (분석 상세 퀴즈 탭 안). 한 화면에 문항 하나만 보이고, 답을 골라야 "다음"으로 간다.
// 정답·해설은 제출 응답에만 있다(GET 퀴즈는 정답을 담지 않는다). 그래서 문항마다 따로 제출하지 않고(풀이 기록·챌린지가
// 문항 수만큼 늘어난다) 마지막 문항 뒤 기존 제출 API(submitQuizAttempt)를 한 번 부르고, 정답·해설·근거 코드를 문항마다 차례로 보인다.
// 결과 끝에는 "틀린 n문항만 다시 풀기"(AC60)가 있어, 그 문항만 한 문항씩 다시 풀고 partial로 제출한다 (WP-7 AC16과 같은 API).
// 제출 전 답·확신·지금 문항은 sessionStorage vibenote.quizOne.{회원 id}.{quizId}에 두어 화면을 떠났다 와도(탭을 바꿔도) 이어 풀고,
// 답을 하나라도 고른 채 다른 화면으로 가면 확인창을 띄운다 (전체 풀이 화면 QuizView AC17과 같은 보호, PR #561 Codex).
// #589: resultMemoryKey를 받으면 제출 뒤 정답 보기(채점 결과·보던 문항)를 방 메모리(useRoomMemory)에 두어, 근거 코드를 보러
// 지도 방에 다녀와도 보던 문항에서 잇는다 (분석 화면이 사는 동안만).
import { computed, ref, watch } from 'vue'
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
import { identityOrder, reshuffle } from '@/utils/quizShuffle'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** fetchAnalysisQuiz 응답 { quizId, questions } */
  quiz: { type: Object, required: true },
  /** UX-8 AC30: 흐름 확인처럼 퀴즈의 일부 문항만 받았으면 늘 partial로 제출한다 */
  alwaysPartial: { type: Boolean, default: false },
  /** 풀던 답 보존 키를 나눈다 (흐름 확인 문항과 퀴즈 탭이 같은 quizId를 쓴다) */
  draftScope: { type: String, default: '' },
  /** #589: 제출 뒤 정답 보기 상태를 방 메모리에 둘 이름. 비우면 두지 않는다 (흐름 확인 단계) */
  resultMemoryKey: { type: String, default: '' },
})
// submitted: 제출 응답과 일부만 풀었는지 (전체 풀이면 탭이 "지난 풀이"를 고친다)
const emit = defineEmits(['submitted'])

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
const submitting = ref(false)
const submitError = ref('')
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
const scoreSentence = computed(() =>
  attempt.value ? `${attempt.value.total}문항 중 ${attempt.value.score}문항 맞혔어요` : '',
)
const wrongIds = computed(() =>
  (attempt.value?.results ?? []).filter((r) => !r.correct).map((r) => r.questionId),
)

// ── 풀던 답 보존 ──
// 같은 브라우저를 다른 계정이 쓰면 섞이지 않게 회원 id로 나눈다 (QuizView와 같은 규칙. 전체 풀이 화면과는 답 형식이 달라 키를 나눈다)
const auth = getActivePinia() ? useAuthStore() : null
const storageKey = `vibenote.quizOne.${auth?.user?.id ?? 0}.${props.quiz.quizId}${props.draftScope ? `.${props.draftScope}` : ''}`
function saveDraft() {
  if (phase.value !== 'answer') return
  try {
    if (Object.keys(answers.value).length === 0) sessionStorage.removeItem(storageKey)
    else
      sessionStorage.setItem(
        storageKey,
        JSON.stringify({
          answers: answers.value,
          confident: confident.value,
          index: index.value,
          onlyIds: onlyIds.value ? [...onlyIds.value] : null,
        }),
      )
  } catch {
    // 저장소를 못 쓰면 보존만 빠진다
  }
}
function clearDraft() {
  try {
    sessionStorage.removeItem(storageKey)
  } catch {
    // 무시
  }
}
function restoreDraft() {
  try {
    const saved = JSON.parse(sessionStorage.getItem(storageKey) ?? 'null')
    if (!saved) return
    const ids = new Set(props.quiz.questions.map((q) => q.id))
    const keep = (map) =>
      Object.fromEntries(Object.entries(map ?? {}).filter(([id]) => ids.has(Number(id))))
    answers.value = keep(saved.answers)
    confident.value = keep(saved.confident)
    const only = (saved.onlyIds ?? []).filter((id) => ids.has(id))
    onlyIds.value = only.length > 0 ? new Set(only) : null
    const at = Number(saved.index)
    index.value = Number.isInteger(at) && at >= 0 && at < questions.value.length ? at : 0
  } catch {
    // 깨진 값은 무시한다
  }
}
restoreDraft()
watch([answers, confident, index], saveDraft)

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
  () => phase.value === 'answer' && questions.value.some((q) => answers.value[q.id] !== undefined),
)
const { open: leaveOpen, stay, leave } = useLeaveGuard(dirty)
const LEAVE_QUIZ = {
  title: '푼 답이 사라질 수 있어요',
  message: '제출하지 않고 떠나면 고른 답은 이 브라우저 탭에만 잠시 남아요.',
  confirmLabel: '떠나기',
  cancelLabel: '머물기',
  initialFocus: 'cancel',
}

function choose(index) {
  answers.value = { ...answers.value, [current.value.id]: index }
}
function setConfident(value) {
  confident.value = { ...confident.value, [current.value.id]: value }
}

function next() {
  if (phase.value === 'answer' && !answered.value) return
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
    clearDraft()
    phase.value = 'review'
    index.value = 0
    emit('submitted', { attempt: result, partial: partial.value })
  } catch (error) {
    if (!req.isCurrent()) return
    submitError.value =
      errorCode(error) === 'QUIZ_400'
        ? '푸는 사이 문항이 바뀌었어요. 탭을 다시 열어 새로 풀어 주세요.'
        : errorMessage(error)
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
  clearDraft()
  answers.value = {}
  confident.value = {}
  onlyIds.value = ids ? new Set(ids) : null
  index.value = 0
  phase.value = 'answer'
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
  <section class="flex min-w-0 flex-col gap-4" aria-label="한 문항씩 풀기" data-section="quiz-one">
    <div role="status" aria-live="polite">
      <p v-if="attempt" class="m-0 text-xl font-black text-text" data-message="one-score">
        {{ scoreSentence }}
      </p>
    </div>

    <template v-if="phase !== 'done' && current">
      <p class="m-0 text-sm text-text-muted" data-message="one-progress">
        <span class="font-num font-bold text-text">{{ index + 1 }} / {{ questions.length }}</span>
        {{ phase === 'answer' ? '문항' : '문항 정답 보기' }}
        <template v-if="onlyIds && phase === 'answer'"> · 틀린 문항만 다시 풀기</template>
        <!-- UX-8 AC35: 퀴즈 탭에서 흐름 단원 확인 문항이면 묶음 이름 (흐름 상세 문항에는 flowUnitId가 없어 흐름 화면에서는 붙지 않는다) -->
        <span v-if="current.flowUnitId != null" data-role="flow-check-tag"> · 흐름 확인 문항</span>
      </p>
      <ol class="m-0 list-none p-0">
        <QuizQuestion
          :key="`${phase}-${current.id}`"
          :question="current"
          :order="orders[current.id]"
          :model-value="answers[current.id] ?? null"
          :result="phase === 'review' ? (resultsById[current.id] ?? null) : null"
          :pop-delay="phase === 'review' ? 0 : null"
          :confident="confident[current.id] === true"
          :analysis-id="analysisId"
          @update:model-value="choose"
          @update:confident="setConfident"
        />
      </ol>
      <p v-if="phase === 'answer' && index === 0" class="m-0 text-xs text-text-muted">
        다 풀면 한 번에 채점하고, 문항마다 정답과 해설을 차례로 보여 줘요.
      </p>
      <p v-if="submitError" class="m-0 text-danger" role="alert">{{ submitError }}</p>
      <div class="flex flex-wrap items-center gap-4">
        <BaseButton
          data-action="one-next"
          :disabled="phase === 'answer' && !answered"
          :loading="submitting"
          loading-label="채점 중…"
          @click="next"
        >
          <template v-if="phase === 'answer'">{{
            isLast ? '제출하고 정답 보기' : '다음'
          }}</template>
          <template v-else>{{ isLast ? '결과 정리 보기' : '다음 문항' }}</template>
        </BaseButton>
        <button
          v-if="index > 0"
          type="button"
          class="text-sm text-text-muted underline"
          data-action="one-prev"
          @click="prev"
        >
          이전
        </button>
      </div>
    </template>

    <div v-else-if="phase === 'done'" class="flex flex-col items-start gap-3" data-role="one-done">
      <p v-if="attempt.reviewAdded?.length > 0" class="m-0 text-sm" data-message="one-review-added">
        틀린 개념 {{ attempt.reviewAdded.length }}개를 복습 계획에 넣었어요.
      </p>
      <p v-if="wrongIds.length === 0" class="m-0 text-sm" data-message="one-all-correct">
        모두 맞혔어요.
      </p>
      <div class="flex flex-wrap items-center gap-4">
        <!-- UX-7 AC60: 틀린 문항만 다시 풀기 -->
        <BaseButton v-if="wrongIds.length > 0" data-action="retry-wrong" @click="restart(wrongIds)">
          틀린 {{ wrongIds.length }}문항만 다시 풀기
        </BaseButton>
        <button
          type="button"
          class="text-sm text-text-muted underline"
          data-action="retry-all"
          @click="restart()"
        >
          처음부터 다시 풀기
        </button>
      </div>
    </div>
    <ConfirmDialog v-model:open="leaveOpen" v-bind="LEAVE_QUIZ" @confirm="leave" @cancel="stay" />
  </section>
</template>
