<script setup>
// SC-08 퀴즈 풀이 (F-14 AC10). 퀴즈를 불러와 모든 문항에 답하면 제출하고, 채점 결과·해설·복습 추가 안내를 보여 준다.
// 같은 퀴즈는 여러 번 풀 수 있다. "다시 풀기"는 답을 비우고 문항마다 선지 순서를 직전과 다르게 섞는다 (L-1b AC11).
// 처음 연 화면은 저장된 순서이고, 답은 늘 저장된 위치로 들고 있어 그대로 제출한다.
// 채점 결과에는 진행 중인 퀴즈 챌린지 달성도를 함께 보인다 (#211).
// 방금 제출한 결과에는 정답 배지 튀기·만점/학습함 축하 배너·색종이를 붙인다 (U-1c AC5·AC6·AC9).
// 점수는 올라가는 숫자 없이 문장 하나를 늘 있는 role="status"에 넣어 스크린리더가 다시 풀 때마다 읽는다 (WP-7 AC15).
// 문항마다 "확신해요"를 함께 보내고(AC5), 점수 아래 "다음에 할 일"을 잇는다 (AC14).
import { computed, nextTick, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fetchAnalysisQuiz, submitQuizAttempt } from '@/api/quizzes'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import QuizNextActions from '@/components/quiz/QuizNextActions.vue'
import QuizQuestion from '@/components/quiz/QuizQuestion.vue'
import QuizCelebration from '@/components/reward/QuizCelebration.vue'
import RewardBurst from '@/components/reward/RewardBurst.vue'
import { planDateLabel } from '@/utils/quizFormat'
import { identityOrder, reshuffle } from '@/utils/quizShuffle'
import { POP_STAGGER_MS, learnedConceptCount, quizCelebration } from '@/utils/reward'

const route = useRoute()
const analysisId = computed(() => Number(route.params.id))
// 팀 공유 분석에서 들어오면(?team=T, F-20b AC13) 팀으로, 오답 노트에서 들어오면(?from=wrong-notes, L-1b AC12)
// 오답 노트로 돌아간다. 그 밖에는 분석 상세의 퀴즈 탭이다. team이 숫자가 아니면 무시한다.
const teamId = computed(() => {
  const team = route.query.team
  return typeof team === 'string' && /^\d+$/.test(team) ? Number(team) : null
})
const backLink = computed(() => {
  if (route.query.from === 'wrong-notes') return { to: '/wrong-notes', label: '오답 노트로' }
  if (teamId.value !== null) return { to: `/teams/${teamId.value}`, label: '팀으로' }
  return {
    to: { path: `/analyses/${analysisId.value}`, query: { tab: 'quiz' } },
    label: '분석으로',
  }
})

const quiz = ref(null)
const loading = ref(true)
const missing = ref(false)
const loadError = ref('')
const loadRequest = useLatestRequest()
const submitRequest = useLatestRequest()

/** questionId → 고른 선택지의 저장된 위치 */
const answers = ref({})
/** questionId → 확신해요 체크 (WP-7 AC5) */
const confident = ref({})
/** questionId → 표시 순서 (order[화면 위치] = 저장된 위치) */
const orders = ref({})
const submitting = ref(false)
const submitError = ref('')
const attempt = ref(null)

const answeredCount = computed(
  () => quiz.value?.questions.filter((q) => answers.value[q.id] !== undefined).length ?? 0,
)
const canSubmit = computed(
  () => !!quiz.value && answeredCount.value === quiz.value.questions.length && !submitting.value,
)
/**
 * 오답 복습 추가 요약. L-1c부터 카드마다 계획이 없는 가장 이른 날에 넣으므로 날짜가 다를 수 있다:
 * 하나면 그 날짜, 여럿이면 날짜순 개수를 붙인다 (PR #275 Codex 리뷰)
 */
const reviewAddedMessage = computed(() => {
  const added = attempt.value?.reviewAdded ?? []
  const counts = new Map()
  for (const { planDate } of added) counts.set(planDate, (counts.get(planDate) ?? 0) + 1)
  if (counts.size === 1) {
    return `틀린 개념 ${added.length}개를 ${planDateLabel(added[0].planDate)} 복습 계획에 추가했습니다.`
  }
  const byDate = [...counts]
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([date, n]) => `${planDateLabel(date)} ${n}개`)
    .join(', ')
  return `틀린 개념 ${added.length}개를 복습 계획에 추가했습니다 (${byDate}).`
})
/** 점수 문장 (AC15) */
const scoreSentence = computed(() =>
  attempt.value ? `${attempt.value.total}문항 중 ${attempt.value.score}문항 맞혔어요` : '',
)
const wrongCount = computed(() => (attempt.value ? attempt.value.total - attempt.value.score : 0))
/** 정답으로 복습을 마친 개념 수 (L-1c AC12). 카드가 비공개면 문항마다 하나로 센다 */
const completedCount = computed(() => learnedConceptCount(attempt.value?.results))

/** 만점·학습함 축하 (U-1c AC6) */
const celebration = computed(() => quizCelebration(attempt.value))
const burst = ref(null)
watch(celebration, async (value) => {
  if (!value) return
  await nextTick()
  burst.value?.fire()
})

/** questionId → 정답 배지 튀기 지연. 정답 문항만 문항 순서대로 POP_STAGGER_MS씩 늦춘다 (U-1c AC5) */
const popDelays = computed(() => {
  const delays = {}
  let rank = 0
  for (const q of quiz.value?.questions ?? []) {
    if (resultsById.value[q.id]?.correct) delays[q.id] = POP_STAGGER_MS * rank++
  }
  return delays
})

const resultsById = computed(() =>
  Object.fromEntries((attempt.value?.results ?? []).map((r) => [r.questionId, r])),
)

async function load() {
  const req = loadRequest.begin()
  loading.value = true
  missing.value = false
  loadError.value = ''
  try {
    const result = await fetchAnalysisQuiz(analysisId.value)
    if (!req.isCurrent()) return
    quiz.value = result
    orders.value = Object.fromEntries(
      result.questions.map((q) => [q.id, identityOrder(q.choices.length)]),
    )
  } catch (error) {
    if (!req.isCurrent()) return
    if (errorCode(error) === 'QUIZ_404') missing.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

function choose(questionId, index) {
  answers.value = { ...answers.value, [questionId]: index }
}

function setConfident(questionId, value) {
  confident.value = { ...confident.value, [questionId]: value }
}

async function submit() {
  if (!canSubmit.value) return
  const req = submitRequest.begin()
  submitting.value = true
  submitError.value = ''
  try {
    const result = await submitQuizAttempt(
      quiz.value.quizId,
      quiz.value.questions.map((q) => ({
        questionId: q.id,
        selectedIndex: answers.value[q.id],
        confident: confident.value[q.id] === true,
      })),
    )
    if (!req.isCurrent()) return
    attempt.value = result
    window.scrollTo?.({ top: 0 })
  } catch (error) {
    if (!req.isCurrent()) return
    submitError.value = errorMessage(error)
  } finally {
    if (req.isCurrent()) submitting.value = false
  }
}

function clearAnswers() {
  attempt.value = null
  answers.value = {}
  confident.value = {}
  submitError.value = ''
}

function retry() {
  clearAnswers()
  orders.value = Object.fromEntries(
    Object.entries(orders.value).map(([id, order]) => [id, reshuffle(order)]),
  )
  window.scrollTo?.({ top: 0 })
}

watch(
  analysisId,
  (id) => {
    if (!Number.isInteger(id)) return
    submitRequest.invalidate()
    submitting.value = false
    quiz.value = null
    orders.value = {}
    clearAnswers()
    load()
  },
  { immediate: true },
)
</script>

<template>
  <section class="mx-auto flex max-w-[720px] flex-col gap-4 py-8">
    <RouterLink :to="backLink.to" class="self-start text-sm" data-action="back"
      >← {{ backLink.label }} 돌아가기</RouterLink
    >
    <h1 class="break-words">코드 이해 퀴즈</h1>

    <EmptyState v-if="!loading && missing" message="이 분석은 퀴즈를 만들지 못했습니다." />

    <AsyncState v-else :loading="loading" :error="loadError" @retry="load">
      <template v-if="quiz">
        <div role="status" aria-live="polite">
          <p v-if="attempt" class="text-xl font-bold text-text" data-message="score">
            {{ scoreSentence }}
          </p>
        </div>
        <div v-if="attempt" class="flex flex-col gap-2">
          <QuizCelebration v-if="celebration" :celebration="celebration" />
          <p
            v-if="attempt.reviewAdded.length > 0"
            class="rounded-md bg-bg px-4 py-3"
            data-message="review-added"
          >
            {{ reviewAddedMessage }}
          </p>
          <p
            v-if="completedCount > 0"
            class="rounded-md bg-success-soft px-4 py-3"
            data-message="review-completed"
          >
            복습 완료 {{ completedCount }}개
          </p>
          <RouterLink
            v-if="attempt.reviewAdded.length > 0 || completedCount > 0"
            to="/review-plans"
            class="self-start text-sm"
            data-action="review-plans"
            >복습 계획 보기</RouterLink
          >
          <QuizNextActions
            :analysis-id="analysisId"
            :wrong-count="wrongCount"
            :refresh-key="attempt.attemptId"
          />
          <ChallengeProgressNotice
            goal-type="QUIZ_COUNT"
            :refresh-key="attempt.attemptId"
            :since="attempt.createdAt"
            @just-completed="burst?.fire()"
          />
        </div>
        <p v-else class="text-text-muted" data-message="progress">
          {{ answeredCount }}/{{ quiz.questions.length }} 답함
        </p>

        <ol class="m-0 flex list-none flex-col gap-4 p-0">
          <QuizQuestion
            v-for="q in quiz.questions"
            :key="q.id"
            :question="q"
            :order="orders[q.id]"
            :model-value="answers[q.id] ?? null"
            :result="attempt ? resultsById[q.id] : null"
            :pop-delay="attempt ? (popDelays[q.id] ?? null) : null"
            :confident="confident[q.id] === true"
            @update:model-value="(index) => choose(q.id, index)"
            @update:confident="(value) => setConfident(q.id, value)"
          />
        </ol>

        <div class="mt-2 flex flex-col items-start gap-3">
          <BaseButton v-if="attempt" data-action="retry-quiz" @click="retry">다시 풀기</BaseButton>
          <template v-else>
            <p v-if="submitError" class="text-danger" role="alert">{{ submitError }}</p>
            <BaseButton
              data-action="submit"
              :disabled="!canSubmit"
              :loading="submitting"
              @click="submit"
            >
              {{ submitting ? '채점 중…' : '제출' }}
            </BaseButton>
          </template>
        </div>
      </template>
    </AsyncState>
    <RewardBurst ref="burst" />
  </section>
</template>
