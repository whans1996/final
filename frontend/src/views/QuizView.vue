<script setup>
// SC-08 퀴즈 풀이 (F-14 AC10). 퀴즈를 불러와 모든 문항에 답하면 제출하고, 채점 결과·해설·복습 추가 안내를 보여 준다.
// 같은 퀴즈는 여러 번 풀 수 있다. "다시 풀기"는 답을 비우고 문항마다 선지 순서를 직전과 다르게 섞는다 (L-1b AC11).
// 처음 연 화면은 저장된 순서이고, 답은 늘 저장된 위치로 들고 있어 그대로 제출한다.
// 채점 결과에는 진행 중인 퀴즈 챌린지 달성도를 함께 보인다 (#211).
// 방금 제출한 결과에는 만점/학습함 축하 배너를 붙인다 (U-1c AC6). NU-1f AC-F4 (시안 Q-Home-Analyze 퀴즈): 대표 연출은 빨간 펜 채점 —
// 문항마다 ○(맞음)·／(틀림)와 내 답 줄긋기를 문항 순서대로 PEN_STAGGER_MS씩 늦춰 그리고(QuizQuestion), 점수 문장에 밑줄을 한 번 긋는다.
// 정답 배지 튀기(U-1c AC5)와 색종이(AC6·AC9)는 뺐다: 물음길 금지 목록 "폭죽을 쓰지 않는다"·화면마다 대표 연출 하나 (spec 5.4·AC-G5, #519).
// 점수는 올라가는 숫자 없이 문장 하나를 늘 있는 role="status"에 넣어 스크린리더가 다시 풀 때마다 읽는다 (WP-7 AC15).
// 문항마다 "확신해요"를 함께 보내고(AC5), 점수 아래 "다음에 할 일"을 잇는다 (AC14): DOM은 점수 블록 바로 다음이라 1024 미만은
// 점수 아래(문항 앞)에 쌓이고, 1024 이상은 오른쪽 열에서 점수·문항 두 줄에 걸쳐 붙여 둔다(sticky, 17.5rem).
// ?only=12,15면 그 문항만 보이고 partial로 제출한다 (AC16, 틀린 문항만 다시 풀기). 같은 주소로 다시 누르면 새 풀이로 되돌린다. 퀴즈에 없는 id는 버리고, 남는 문항이 없으면 전체다.
// NU-3 AC4: 결과가 나오면 근거(evidence)가 없고 개념이 있는 문항을 위해 그 분석의 개념 등장 위치(/api/analyses/{id}/concepts)를
// 한 번 받아 개념마다 파일이 있는 첫 위치를 QuizQuestion에 넘긴다 ("개념이 나온 줄" 링크). 모든 문항에 근거가 있으면 부르지 않는다.
// NU-3 AC30: 분석으로 돌아갈 때 뒤로 가기는 "<분석 제목> 분석으로 돌아가기"다 (제목 → 프로젝트 이름, 못 받으면 "분석으로 돌아가기").
// 풀던 답·확신 체크는 sessionStorage vibenote.quiz.{quizId}에 두어 새로고침 뒤 돌아오고, 제출 전에 떠나면 확인창을 띄운다 (AC17).
import { roomLink } from '@/utils/codeLink'
import { computed, ref, useTemplateRef, watch } from 'vue'
import { ArrowDown } from 'lucide-vue-next'
import { RouterLink, useRoute } from 'vue-router'
import { fetchAnalysisQuiz, submitQuizAttempt } from '@/api/quizzes'
import { fetchAnalysis, fetchAnalysisConcepts } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import { useAuthStore } from '@/stores/auth'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import QuizNextActions from '@/components/quiz/QuizNextActions.vue'
import QuizQuestion from '@/components/quiz/QuizQuestion.vue'
import QuizCelebration from '@/components/reward/QuizCelebration.vue'
import QWay from '@/components/motion/QWay.vue'
import RedPen from '@/components/motion/RedPen.vue'
import { planDateLabel } from '@/utils/quizFormat'
import { identityOrder, reshuffle } from '@/utils/quizShuffle'
import { learnedConceptCount, quizCelebration } from '@/utils/reward'
import BackLink from '@/components/common/BackLink.vue'

/** 문항마다 채점 표시를 늦추는 간격 (시안: --i * .3s) */
const PEN_STAGGER_MS = 300

const route = useRoute()
const auth = useAuthStore()
const analysisId = computed(() => Number(route.params.id))
// 팀 공유 분석에서 들어오면(?team=T, F-20b AC13) 팀으로, 오답 노트에서 들어오면(?from=wrong-notes, L-1b AC12)
// 오답 노트로 돌아간다. 그 밖에는 분석 상세의 퀴즈 탭이다. team이 숫자가 아니면 무시한다.
const teamId = computed(() => {
  const team = route.query.team
  return typeof team === 'string' && /^\d+$/.test(team) ? Number(team) : null
})
const fromWrongNotes = computed(() => route.query.from === 'wrong-notes')
/** 분석 제목 (AC30). 분석으로 돌아갈 때만 받는다 */
const analysisTitle = ref(null)
const titleRequest = useLatestRequest()
const backLink = computed(() => {
  if (fromWrongNotes.value) return { to: '/review?tab=wrong', label: '오답 노트로' }
  if (teamId.value !== null) return { to: `/teams/${teamId.value}`, label: '팀으로' }
  return {
    to: roomLink(analysisId.value, 'LEARN', { tab: 'quiz' }),
    label: analysisTitle.value ? `${analysisTitle.value} 분석으로` : '분석으로',
  }
})

async function loadTitle() {
  analysisTitle.value = null
  if (fromWrongNotes.value || teamId.value !== null) {
    titleRequest.invalidate()
    return
  }
  const req = titleRequest.begin()
  try {
    const analysis = await fetchAnalysis(analysisId.value, { signal: req.signal })
    if (!req.isCurrent()) return
    analysisTitle.value = analysis?.title || analysis?.projectName || null
  } catch {
    // 제목 없이 "분석으로 돌아가기"
  }
}

// ── AC4 개념 등장 위치 (근거가 없는 문항의 대체 링크) ──
/** conceptId → { fileId, filePath, startLine, endLine } */
const conceptLocations = ref({})
const conceptsRequest = useLatestRequest()
/** 이 분석의 위치를 이미 받았거나 받는 중 */
let conceptsAsked = false
async function loadConceptLocations(results) {
  if (conceptsAsked || !results.some((r) => !r.evidence && r.concept)) return
  conceptsAsked = true
  const req = conceptsRequest.begin()
  try {
    const response = await fetchAnalysisConcepts(analysisId.value)
    if (!req.isCurrent()) return
    const map = {}
    for (const item of response?.items ?? []) {
      const id = item.concept?.id
      if (id == null || item.fileId == null || map[id]) continue
      const { fileId, filePath, startLine, endLine } = item
      map[id] = { fileId, filePath, startLine, endLine }
    }
    conceptLocations.value = map
  } catch {
    // 위치 없이: 근거가 없는 문항은 링크가 없다
    if (req.isCurrent()) conceptsAsked = false
  }
}
function conceptLocationFor(questionId) {
  const concept = resultsById.value[questionId]?.concept
  return concept ? (conceptLocations.value[concept.id] ?? null) : null
}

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

/** ?only=로 고른 문항 id (AC16). 없거나 숫자가 아니면 빈 집합 */
const onlyIds = computed(() => {
  const only = route.query.only
  if (typeof only !== 'string') return new Set()
  return new Set(
    only
      .split(',')
      .filter((id) => /^\d+$/.test(id))
      .map(Number),
  )
})
/** 화면에 보일 문항: only 중 퀴즈에 있는 것, 하나도 없으면 전체 */
const shownQuestions = computed(() => {
  const all = quiz.value?.questions ?? []
  const picked = all.filter((q) => onlyIds.value.has(q.id))
  return picked.length > 0 ? picked : all
})
const partial = computed(
  () => !!quiz.value && shownQuestions.value.length < quiz.value.questions.length,
)

const answeredCount = computed(
  () => shownQuestions.value.filter((q) => answers.value[q.id] !== undefined).length,
)
const canSubmit = computed(
  () => !!quiz.value && answeredCount.value === shownQuestions.value.length && !submitting.value,
)

// ── AC17 풀던 답 보존 ──
// 같은 브라우저를 다른 계정이 쓰면 섞이지 않게 회원 id로 나눈다 (Codex P2)
const storageKey = computed(() =>
  quiz.value ? `vibenote.quiz.${auth.user?.id ?? 0}.${quiz.value.quizId}` : null,
)
function saveDraft() {
  if (!storageKey.value || attempt.value) return
  try {
    if (Object.keys(answers.value).length === 0) sessionStorage.removeItem(storageKey.value)
    else
      sessionStorage.setItem(
        storageKey.value,
        JSON.stringify({ answers: answers.value, confident: confident.value }),
      )
  } catch {
    // 저장소를 못 쓰면 보존만 빠진다
  }
}
function restoreDraft() {
  try {
    const saved = JSON.parse(sessionStorage.getItem(storageKey.value) ?? 'null')
    if (!saved) return
    const ids = new Set(quiz.value.questions.map((q) => q.id))
    const keep = (map) =>
      Object.fromEntries(Object.entries(map ?? {}).filter(([id]) => ids.has(Number(id))))
    answers.value = keep(saved.answers)
    confident.value = keep(saved.confident)
  } catch {
    // 깨진 값은 무시한다
  }
}
function clearDraft() {
  try {
    if (storageKey.value) sessionStorage.removeItem(storageKey.value)
  } catch {
    // 무시
  }
}
watch([answers, confident], saveDraft)

/** 하나라도 답했고 제출 전이면 떠날 때 묻는다 */
const dirty = computed(
  () => !attempt.value && shownQuestions.value.some((q) => answers.value[q.id] !== undefined),
)
const { open: leaveOpen, stay, leave } = useLeaveGuard(dirty)
const LEAVE_QUIZ = {
  title: '푼 답이 사라져요',
  message: '제출하지 않고 떠나면 이 화면에서 고른 답이 없어져요.',
  confirmLabel: '떠나기',
  cancelLabel: '머물기',
  initialFocus: 'cancel',
}
/**
 * 오답 복습 추가 요약. L-1c부터 카드마다 계획이 없는 가장 이른 날에 넣으므로 날짜가 다를 수 있다:
 * 하나면 그 날짜, 여럿이면 날짜순 개수를 붙인다 (PR #275 Codex 리뷰)
 */
const reviewAddedMessage = computed(() => {
  const added = attempt.value?.reviewAdded ?? []
  const counts = new Map()
  for (const { planDate } of added) counts.set(planDate, (counts.get(planDate) ?? 0) + 1)
  if (counts.size === 1) {
    return `틀린 개념 ${added.length}개를 ${planDateLabel(added[0].planDate)} 복습 계획에 추가했어요.`
  }
  const byDate = [...counts]
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([date, n]) => `${planDateLabel(date)} ${n}개`)
    .join(', ')
  return `틀린 개념 ${added.length}개를 복습 계획에 추가했어요 (${byDate}).`
})
/** 점수 문장 (AC15) */
const scoreSentence = computed(() =>
  attempt.value ? `${attempt.value.total}문항 중 ${attempt.value.score}문항 맞혔어요` : '',
)
const wrongCount = computed(() => (attempt.value ? attempt.value.total - attempt.value.score : 0))
/** "틀린 n문항만 다시 풀기" 주소 (AC16): 지금 쿼리(team·from)를 지키고 only만 바꾼다 */
const retryWrongTo = computed(() => {
  const ids = (attempt.value?.results ?? []).filter((r) => !r.correct).map((r) => r.questionId)
  if (ids.length === 0) return null
  return { path: route.path, query: { ...route.query, only: ids.join(',') } }
})
/** 정답으로 복습을 마친 개념 수 (L-1c AC12). 카드가 비공개면 문항마다 하나로 센다 */
const completedCount = computed(() => learnedConceptCount(attempt.value?.results))

/** 만점·학습함 축하 (U-1c AC6) */
const celebration = computed(() => quizCelebration(attempt.value))

/** questionId → 채점 표시 지연. 모든 문항을 화면 순서대로 PEN_STAGGER_MS씩 늦춘다 (NU-1f AC-F4) */
const popDelays = computed(() =>
  Object.fromEntries(shownQuestions.value.map((q, i) => [q.id, PEN_STAGGER_MS * i])),
)

const resultsById = computed(() =>
  Object.fromEntries((attempt.value?.results ?? []).map((r) => [r.questionId, r])),
)

// ── UX-17 위에 붙는 길 ──
/** 물음표 길로 보일 최대 문항 수 (넘으면 칸으로 나눈 길) */
const WAY_MAX = 10
const STOP_TEXT = { done: '했어요', now: '지금', todo: '남음' }
/** 아직 답하지 않은 첫 문항 */
const firstOpen = computed(
  () => shownQuestions.value.find((q) => answers.value[q.id] === undefined) ?? null,
)
const stops = computed(() =>
  shownQuestions.value.map((q) => {
    let state = answers.value[q.id] !== undefined ? 'done' : 'todo'
    if (attempt.value) state = resultsById.value[q.id]?.correct ? 'done' : 'todo'
    else if (q.id === firstOpen.value?.id) state = 'now'
    return { label: `${q.no}번 문항`, state }
  }),
)
const list = useTemplateRef('list')
const reduced = useReducedMotion()
/** 그 문항을 위로 끌어오고 첫 보기에 포커스를 둔다 (키보드로 이어 풀 수 있게) */
function goTo(questionId) {
  const el = list.value?.querySelector(`[data-question="${questionId}"]`)
  if (!el) return
  el.scrollIntoView?.({ block: 'start', behavior: reduced.value ? 'auto' : 'smooth' })
  el.querySelector('input[type="radio"]')?.focus({ preventScroll: true })
}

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
    restoreDraft()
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
    const payload = shownQuestions.value.map((q) => ({
      questionId: q.id,
      selectedIndex: answers.value[q.id],
      confident: confident.value[q.id] === true,
    }))
    const result = partial.value
      ? await submitQuizAttempt(quiz.value.quizId, payload, { partial: true })
      : await submitQuizAttempt(quiz.value.quizId, payload)
    if (!req.isCurrent()) return
    attempt.value = result
    loadConceptLocations(result.results ?? [])
    clearDraft()
    window.scrollTo?.({ top: 0 })
  } catch (error) {
    if (!req.isCurrent()) return
    if (errorCode(error) === 'QUIZ_400') {
      // 푸는 사이 주인이 문항을 숨기거나 덧붙였다: 다시 불러오면 남은 문항의 답은 보존본에서 돌아온다 (WP-7 AC17·AC19)
      submitting.value = false
      await load()
      submitError.value = '문항이 바뀌었어요. 퀴즈를 다시 불러왔으니 확인하고 제출해 주세요.'
      return
    }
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
  // O/X는 "맞다·아니다" 순서를 그대로 둔다 (WP-7 AC18)
  const ox = new Set(
    (quiz.value?.questions ?? []).filter((q) => q.type === 'OX').map((q) => String(q.id)),
  )
  orders.value = Object.fromEntries(
    Object.entries(orders.value).map(([id, order]) => [id, ox.has(id) ? order : reshuffle(order)]),
  )
  window.scrollTo?.({ top: 0 })
}

/** "틀린 문항만 다시 풀기"가 지금 주소와 같으면(같은 문항을 또 틀림) 라우터가 움직이지 않으니 여기서 새 풀이로 되돌린다 (Codex P1) */
function onRetryWrong() {
  if (retryWrongTo.value?.query.only === route.query.only) retry()
}

// 다음에 할 일의 "틀린 문항만 다시 풀기"로 같은 화면의 ?only=가 바뀌면 새 풀이로 시작한다
watch(
  () => route.query.only,
  () => {
    if (!quiz.value) return
    submitRequest.invalidate()
    submitting.value = false
    clearAnswers()
  },
)

watch(
  analysisId,
  (id) => {
    if (!Number.isInteger(id)) return
    submitRequest.invalidate()
    submitting.value = false
    quiz.value = null
    orders.value = {}
    conceptsRequest.invalidate()
    conceptsAsked = false
    conceptLocations.value = {}
    clearAnswers()
    load()
    loadTitle()
  },
  { immediate: true },
)
</script>

<template>
  <section class="flex flex-col gap-3 pt-5 pb-8">
    <div class="flex flex-wrap items-center justify-between gap-x-5 gap-y-1">
      <h1 class="m-0 text-lg break-words">코드 이해 퀴즈</h1>
      <BackLink :to="backLink.to" data-action="back">{{ backLink.label }} 돌아가기</BackLink>
    </div>

    <EmptyState v-if="!loading && missing" message="이 분석은 퀴즈를 만들지 못했어요." />

    <AsyncState v-else :loading="loading" :error="loadError" @retry="load">
      <!-- UX-17 (시안 Quiz): 한 문항이 한 화면을 쓴다. 문항은 모두 이어져 있고(시연이 차례로 누른다) "다음 문항"이 다음 것을 끌어온다.
           위에 붙는 길은 답한 문항만큼 펴지고, 채점 뒤에는 맞힌 문항만 펴진 채다. aside는 17.5rem으로 고정한다.
           AU-1 AC33: 풀기 전에는 오른쪽 열(다음에 할 일)이 없으니 2열을 만들지 않고 문항이 본문 폭을 쓴다 -->
      <div
        v-if="quiz"
        class="grid items-start gap-x-8 gap-y-4"
        :class="
          attempt
            ? 'lg:grid-cols-[minmax(0,1fr)_17.5rem] lg:grid-rows-[auto_1fr]'
            : 'w-full grid-cols-1'
        "
        data-role="quiz-layout"
      >
        <div
          class="flex min-w-0 flex-col gap-4 lg:col-start-1 lg:row-start-1"
          :class="attempt ? '' : 'sticky top-16 z-20 bg-bg py-2'"
        >
          <div role="status" aria-live="polite">
            <p v-if="attempt" class="m-0 text-2xl font-black text-text" data-message="score">
              <RedPen :key="attempt.attemptId" variant="underline" play>{{ scoreSentence }}</RedPen>
            </p>
          </div>
          <div v-if="attempt" class="flex flex-col gap-2">
            <QuizCelebration v-if="celebration" :celebration="celebration" />
            <p
              v-if="attempt.reviewAdded.length > 0"
              class="m-0 rounded-sm bg-surface px-5 py-3"
              data-message="review-added"
            >
              {{ reviewAddedMessage }}
            </p>
            <p
              v-if="completedCount > 0"
              class="m-0 rounded-sm bg-success-soft px-5 py-3"
              data-message="review-completed"
            >
              복습 완료 {{ completedCount }}개
            </p>
            <RouterLink
              v-if="attempt.reviewAdded.length > 0 || completedCount > 0"
              to="/review?tab=plans"
              class="inline-flex min-h-11 items-center self-start text-sm"
              data-action="review-plans"
              >복습 계획 보기</RouterLink
            >
            <ChallengeProgressNotice
              goal-type="QUIZ_COUNT"
              :refresh-key="attempt.attemptId"
              :since="attempt.createdAt"
            />
          </div>
          <div class="flex min-w-0 items-center gap-4" data-role="quiz-way">
            <p
              v-if="!attempt"
              class="m-0 shrink-0 rounded-full bg-ink px-4 py-1.5 font-num text-sm font-bold text-bg"
              data-message="progress"
            >
              {{ answeredCount }}/{{ shownQuestions.length }} 답함
              <template v-if="partial"> · 고른 문항만 다시 풀기</template>
            </p>
            <QWay
              v-if="stops.length <= WAY_MAX"
              class="min-w-0 flex-1"
              :stops="stops"
              label="퀴즈 길"
            />
            <!-- 문항이 많으면 물음표가 겹치므로 칸으로 나눈 길 -->
            <ol v-else class="m-0 flex min-w-0 flex-1 list-none gap-1 p-0" aria-label="퀴즈 길">
              <li
                v-for="stop in stops"
                :key="stop.label"
                class="h-2.5 min-w-0 flex-1 rounded-full transition-colors duration-300"
                :class="{
                  'bg-way': stop.state === 'done',
                  'bg-primary': stop.state === 'now',
                  'bg-rail': stop.state === 'todo',
                }"
                :aria-current="stop.state === 'now' ? 'step' : undefined"
              >
                <span class="sr-only">{{ stop.label }} ({{ STOP_TEXT[stop.state] }})</span>
              </li>
            </ol>
          </div>
        </div>

        <!-- 제출 뒤 "다음에 할 일" (시안 q-next, WP-7 AC14 "점수 아래"). 1024 미만은 점수 바로 아래, 이상은 오른쪽 열 -->
        <aside
          v-if="attempt"
          class="min-w-0 rounded-md bg-surface p-5 lg:sticky lg:top-18 lg:col-start-2 lg:row-span-2 lg:row-start-1"
          aria-label="다음에 할 일"
          data-section="quiz-next"
        >
          <QuizNextActions
            :analysis-id="analysisId"
            :wrong-count="wrongCount"
            :retry-to="retryWrongTo"
            :refresh-key="attempt.attemptId"
            @retry-wrong="onRetryWrong"
          />
        </aside>

        <div class="flex min-w-0 flex-col gap-4 lg:col-start-1 lg:row-start-2">
          <ol ref="list" class="m-0 flex list-none flex-col p-0" :class="attempt ? 'gap-14' : ''">
            <QuizQuestion
              v-for="(q, i) in shownQuestions"
              :key="q.id"
              :class="
                attempt
                  ? ''
                  : [
                      'scroll-mt-40 pt-2 pb-10',
                      i < shownQuestions.length - 1 ? 'min-h-[calc(100svh-11rem)]' : '',
                    ]
              "
              :question="q"
              :order="orders[q.id]"
              :model-value="answers[q.id] ?? null"
              :result="attempt ? resultsById[q.id] : null"
              :pop-delay="attempt ? (popDelays[q.id] ?? null) : null"
              :confident="confident[q.id] === true"
              :analysis-id="analysisId"
              :concept-location="attempt ? conceptLocationFor(q.id) : null"
              @update:model-value="(index) => choose(q.id, index)"
              @update:confident="(value) => setConfident(q.id, value)"
            >
              <template v-if="!attempt && i < shownQuestions.length - 1" #after>
                <div class="mt-3 flex justify-end">
                  <BaseButton
                    :variant="answers[q.id] === undefined ? 'secondary' : 'primary'"
                    class="min-h-14 px-7! max-sm:w-full"
                    data-action="next-question"
                    @click="goTo(shownQuestions[i + 1].id)"
                    >{{ answers[q.id] === undefined ? '건너뛰기' : '다음 문항'
                    }}<ArrowDown class="size-5 shrink-0" aria-hidden="true"
                  /></BaseButton>
                </div>
              </template>
            </QuizQuestion>
          </ol>

          <div class="mt-2 flex flex-wrap items-center justify-end gap-x-5 gap-y-3">
            <BaseButton v-if="attempt" variant="secondary" data-action="retry-quiz" @click="retry"
              >다시 풀기</BaseButton
            >
            <template v-else>
              <p v-if="submitError" class="m-0 text-danger" role="alert">{{ submitError }}</p>
              <button
                v-if="firstOpen && answeredCount > 0"
                type="button"
                class="min-h-11 cursor-pointer text-sm font-semibold text-primary underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                data-action="go-open"
                @click="goTo(firstOpen.id)"
              >
                안 푼 {{ shownQuestions.length - answeredCount }}문항으로 가기
              </button>
              <BaseButton
                class="min-h-16 px-10! max-sm:w-full"
                data-action="submit"
                :disabled="!canSubmit"
                :loading="submitting"
                loading-label="채점 중…"
                @click="submit"
              >
                제출
              </BaseButton>
            </template>
          </div>
        </div>
      </div>
    </AsyncState>
    <ConfirmDialog v-model:open="leaveOpen" v-bind="LEAVE_QUIZ" @confirm="leave" @cancel="stay" />
  </section>
</template>
