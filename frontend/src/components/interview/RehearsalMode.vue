<script setup>
// 면접 리허설 (NU-3 AC32·AC33). 질문을 한 번에 하나씩(Q1→…) 보이고, 타이머(AC29 선택값, interviewTimer.js)·답 칸·
// "제출하고 다음"이 있다. 제출은 기존 답 API(submitAnswer)이고 피드백은 기존처럼 3초마다 조회(fetchAnswer)해 그 자리에서
// InterviewFeedback으로 보인다. 피드백을 기다리지 않고 "다음 질문"으로 가도 조회는 이어 가 돌아보기에 등급이 남는다.
// 꼬리 질문이 오면 "꼬리 질문 답하기"·"넘어가기"를 고른다 (꼬리 답을 보내면 바로 다음 질문). "그만하기"는 언제든 돌아보기로 간다.
// 오늘 피드백 한도를 다 썼으면(store 또는 429 INTERVIEW_002·503 LLM_001) 답을 보내지 않고 질문별 초안(sessionStorage
// `vibenote.interviewDraft.<id>`, InterviewAnswerBox가 다시 읽는 형식)으로 저장만 하고 "피드백은 한도가 풀리면 받을 수 있어요".
// 쓰던 글이 있는데 "답하지 않고 넘어가기"·"그만하기"를 누르거나, 넘어간 뒤 보내기가 실패해도 같은 초안으로 남긴다.
// AU-1 AC45: 꼬리 질문은 피드백의 followUp(원래 답 id로) → 저장한 꼬리 질문 중 빠진 요소를 파고드는 것 → 남은 저장 꼬리 순으로
// 최대 3개(interviewFlow.nextFollowUp). 꼬리 답을 보내면 그 피드백을 보이고 다음 꼬리 질문으로 대화처럼 이어 가며, 더 없으면 다음 질문.
// 한 질문에 답을 하나씩만 기다릴 수 있어(409 INTERVIEW_001) 다음 꼬리 질문은 앞 답의 피드백이 끝난 뒤에 고른다.
// 돌아보기는 질문마다 3요소 충족 수를 함께 보인다.
// 걸린 시간은 질문을 연 때부터 재서 늘 보낸다 (돌아보기 표·총 걸린 시간에 쓴다). 질문이 바뀌면 제목으로 포커스를 옮긴다.
import { computed, nextTick, onBeforeMount, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { ANSWER_MAX, ANSWER_MIN, fetchAnswer, submitAnswer } from '@/api/interviews'
import { errorCode, errorMessage } from '@/api/http'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usePolling } from '@/composables/usePolling'
import InlineCode from '@/components/common/InlineCode.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import InterviewFeedback from '@/components/interview/InterviewFeedback.vue'
import WayBar from '@/components/way/WayBar.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import RehearsalSummary from '@/components/interview/RehearsalSummary.vue'
import { answerStateKey } from '@/components/interview/answerState'
import { appendInterviewDraft } from '@/components/interview/interviewDraft'
import { elementsMet, nextFollowUp, typeLabel } from '@/components/interview/interviewFlow'
import {
  MAX_ELAPSED,
  TIMER_OPTIONS,
  clockLabel,
  saveTimer,
  storedTimer,
} from '@/components/interview/interviewTimer'

const POLL_INTERVAL_MS = 3000
const MAX_PENDING_POLLS = 120
const LIMIT_CODES = ['INTERVIEW_002', 'LLM_001']

const props = defineProps({
  /** 목록과 같은 순서(범주 순서)의 질문 */
  questions: { type: Array, required: true },
  /** 목록 위 남은 피드백 줄 id (제출 버튼이 가리킨다) */
  noteId: { type: String, default: null },
})

/** close는 이 리허설에서 보낸 답을 함께 준다. 목록을 다시 받기 전에도 남긴 꼬리 초안의 원래 답을 알 수 있게 (Codex 리뷰) */
const emit = defineEmits(['close'])

const aiUsage = useAiUsageStore()
onBeforeMount(() => aiUsage.load())

// 질문 id → { answer, followUpAnswer(마지막 꼬리 답), elapsed, followUpElapsed, saved, asked(물은 꼬리: 'feedback'·번호) }
const entries = reactive({})
// 이 리허설에서 보낸 답 (다시 답해 entries에서 밀려난 것까지)
const sent = new Map()
const index = ref(0)
// 'answer' | 'feedback' | 'follow-up' | 'summary'
const phase = ref('answer')
// 돌아보기의 "다시 답하기"로 왔으면 그 질문을 끝낸 뒤 돌아보기로 돌아간다
const backToSummary = ref(false)
const draft = ref('')
// 지금 답하는 꼬리 질문 (nextFollowUp 결과)과 피드백 단계에서 꼬리 답을 보이는 중인가
const followUp = ref(null)
const showingFollowUp = ref(false)
// 쓰던 답이 있으면 다른 화면·같은 화면의 탭(?tab)·기준 분석(?analysisId)으로 갈 때와 새로고침 때 묻는다
// (리허설 중에는 질문별 답 칸이 없어 그 보호를 못 받는다, Codex P2)
const {
  open: leaveOpen,
  stay: leaveStay,
  leave: leaveGo,
  dialog: leaveDialog,
} = useLeaveGuard(() => draft.value.trim().length > 0, { queryKeys: ['tab', 'analysisId'] })
const sending = ref(false)
const submitError = ref('')
const limited = ref(false)

const current = computed(() => props.questions[index.value] ?? null)
const entry = computed(() => (current.value ? entries[current.value.id] : null))
const isLast = computed(() => index.value >= props.questions.length - 1)
const length = computed(() => draft.value.trim().length)
const canSubmit = computed(
  () => !sending.value && length.value >= ANSWER_MIN && length.value <= ANSWER_MAX,
)
const inputId = 'rehearsal-answer'

// 타이머 (AC29 값, 질문을 열 때부터 잰다)
const timerLimit = ref(storedTimer())
const startedAt = ref(Date.now())
const now = ref(Date.now())
const ticker = setInterval(() => {
  now.value = Date.now()
}, 1000)
onBeforeUnmount(() => clearInterval(ticker))

watch(timerLimit, (value) => saveTimer(value))

const elapsed = computed(() => Math.max(0, Math.floor((now.value - startedAt.value) / 1000)))
const remaining = computed(() => Math.max(0, timerLimit.value - elapsed.value))

function restartClock() {
  startedAt.value = Date.now()
  now.value = startedAt.value
}

function measured() {
  return Math.min(MAX_ELAPSED, Math.floor((Date.now() - startedAt.value) / 1000))
}

// 질문이 바뀌면 제목으로 포커스를 옮긴다
const heading = ref(null)
function focusHeading() {
  nextTick(() => heading.value?.focus())
}
const textarea = ref(null)

// 화면 차례: 질문을 열거나 그만둘 때마다 늘린다. 보내는 중에 넘어가기·그만하기를 누르면 늦게 온 응답은 그 질문 기록에만
// 남기고 지금 화면(단계·초안·다음 질문)은 바꾸지 않는다 (Codex P2)
let screen = 0

function openQuestion(target) {
  screen += 1
  index.value = target
  phase.value = 'answer'
  followUp.value = null
  showingFollowUp.value = false
  draft.value = ''
  submitError.value = ''
  restartClock()
  focusHeading()
}

function goNext() {
  if (backToSummary.value || isLast.value) {
    showSummary()
    return
  }
  openQuestion(index.value + 1)
}

function showSummary() {
  screen += 1
  backToSummary.value = false
  draft.value = ''
  phase.value = 'summary'
}

// 쓰던 글을 질문별 초안으로 남긴다. 보내는 중인 글은 남기지 않는다 (실패하면 submit이 남긴다)
function keepUnsent() {
  const text = draft.value
  if (sending.value || !text.trim() || !current.value) return
  if (phase.value !== 'answer' && phase.value !== 'follow-up') return
  keepDraft(current.value, text, phase.value === 'follow-up' ? followUp.value : null, measured())
}

function skip() {
  keepUnsent()
  goNext()
}

function stop() {
  keepUnsent()
  showSummary()
}

// 이미 보낸 답이 있으면 그 피드백이 돌아보기에 남도록 답은 그대로 두고, 없으면 "답만 저장"으로 보인다
function keepDraft(question, text, asking, seconds) {
  const target = ensureEntry(question.id)
  appendInterviewDraft(question.id, text, draftContext(target, asking))
  if (target.answer || asking) return
  target.saved = { text }
  target.elapsed = seconds
}

// 답 칸이 다시 읽는 꼬리 질문 맥락. 저장한 꼬리 질문이면 번호(no)로 보낸다
function draftContext(target, asking) {
  if (!asking || target.answer?.id == null) return null
  const context = { of: target.answer.id, question: asking.question }
  return asking.kind === 'stored' ? { ...context, no: asking.no } : context
}

function retry(target) {
  backToSummary.value = true
  openQuestion(target)
}

function ensureEntry(id) {
  if (!entries[id])
    entries[id] = { answer: null, followUpAnswer: null, elapsed: null, saved: null, asked: [] }
  return entries[id]
}

// 한도: 보내지 않고 질문별 초안으로 저장한다 (InterviewAnswerBox의 readDraft 형식)
function saveOnly(question, text, followUpOf, seconds, stored = false) {
  saveDraftOnly(question, text, followUpOf, seconds, stored)
  limited.value = true
  // 저장한 꼬리 질문의 답은 지우지 않고 그 자리에 둔다 (Codex #549). "넘어가기"로 나가면 초안으로 남는다
  if (stored) return
  draft.value = ''
  goNext()
}

// 기록만 남긴다 (화면은 그대로). 이미 다른 질문으로 넘어간 뒤 한도 응답이 왔을 때도 쓴다
function saveDraftOnly(question, text, followUpOf, seconds, stored = false) {
  const target = ensureEntry(question.id)
  // 저장한 꼬리 질문의 답은 답 칸에 그대로 있고, 나갈 때 초안으로 남긴다 (saveOnly)
  if (stored) {
    target.followUpElapsed = (target.followUpElapsed ?? 0) + seconds
    limited.value = true
    return
  }
  appendInterviewDraft(
    question.id,
    text,
    followUpOf == null ? null : { of: followUpOf, question: target.answer?.feedback?.followUp },
  )
  if (followUpOf == null) {
    target.answer = null
    target.saved = { text }
    target.elapsed = seconds
  } else {
    target.followUpElapsed = seconds
  }
  limited.value = true
}

async function submit() {
  if (!canSubmit.value || !current.value) return
  const question = current.value
  const target = ensureEntry(question.id)
  const asking = phase.value === 'follow-up' ? followUp.value : null
  const followUpOf = asking?.kind === 'feedback' ? (target.answer?.id ?? null) : null
  const followUpNo = asking?.kind === 'stored' ? asking.no : null
  const text = draft.value
  const seconds = measured()
  submitError.value = ''
  if (aiUsage.isBlocked('INTERVIEW_FEEDBACK')) {
    saveOnly(question, text, followUpOf, seconds, followUpNo != null)
    return
  }
  sending.value = true
  const sentOn = screen
  const stillHere = () => screen === sentOn
  try {
    const created = await submitAnswer(question.id, text, {
      followUpOf,
      ...(followUpNo != null ? { followUpNo } : {}),
      elapsedSeconds: seconds,
    })
    sent.set(created.id, created)
    aiUsage.refresh()
    if (asking) {
      target.followUpAnswer = created
      target.followUpElapsed = (target.followUpElapsed ?? 0) + seconds
      startPolling()
      if (stillHere()) {
        draft.value = ''
        // 더 물을 꼬리 질문이 있으면 이 꼬리 답의 피드백을 보이고 이어 간다 (AC45), 없으면 바로 다음 질문
        if (nextFollowUp(question, target.answer?.feedback, target.asked)) {
          showingFollowUp.value = true
          phase.value = 'feedback'
        } else {
          goNext()
        }
      }
      return
    }
    target.answer = created
    target.saved = null
    target.followUpAnswer = null
    target.asked = []
    target.elapsed = seconds
    startPolling()
    if (stillHere()) {
      draft.value = ''
      phase.value = 'feedback'
    }
  } catch (error) {
    if (LIMIT_CODES.includes(errorCode(error))) {
      aiUsage.refresh()
      if (stillHere()) saveOnly(question, text, followUpOf, seconds, followUpNo != null)
      else {
        saveDraftOnly(question, text, followUpOf, seconds, followUpNo != null)
        if (followUpNo != null) keepDraft(question, text, asking, seconds)
      }
      return
    }
    if (stillHere()) submitError.value = errorMessage(error)
    else keepDraft(question, text, asking, seconds)
  } finally {
    sending.value = false
  }
}

function answerFollowUp() {
  const next = nextQuestionFollowUp.value
  if (!next || !current.value) return
  ensureEntry(current.value.id).asked.push(next.kind === 'feedback' ? 'feedback' : next.no)
  followUp.value = next
  showingFollowUp.value = false
  phase.value = 'follow-up'
  draft.value = ''
  submitError.value = ''
  restartClock()
  nextTick(() => textarea.value?.focus())
}

// 피드백 조회: 기다리는 답(원래 답·꼬리 답)을 모두 3초마다 다시 부른다. 다 끝나면 멈춘다
let pendingPolls = 0
const pollError = ref('')
// 오래 걸려 조회를 멈췄다: 표시와 "상태 다시 확인"을 보인다 (강사 리뷰 14)
const timedOut = ref(false)

function pendingAnswers() {
  return Object.values(entries)
    .flatMap((e) => [e.answer, e.followUpAnswer])
    .filter((a) => a?.status === 'PENDING')
}

function replace(answer) {
  if (sent.has(answer.id)) sent.set(answer.id, answer)
  const target =
    entries[answer.questionId] ??
    Object.values(entries).find(
      (e) => e.answer?.id === answer.id || e.followUpAnswer?.id === answer.id,
    )
  if (!target) return
  if (target.answer?.id === answer.id) target.answer = answer
  else if (target.followUpAnswer?.id === answer.id) target.followUpAnswer = answer
}

async function poll(isCurrent) {
  const waiting = pendingAnswers()
  if (!waiting.length) return false
  for (const answer of waiting) {
    try {
      const result = await fetchAnswer(answer.id)
      if (!isCurrent()) return false
      replace(result)
      if (result.status === 'FAILED') aiUsage.refresh()
      pollError.value = ''
    } catch (error) {
      if (!isCurrent()) return false
      pollError.value = errorMessage(error)
    }
  }
  pendingPolls += 1
  if (!pendingAnswers().length) return false
  if (pendingPolls < MAX_PENDING_POLLS) return true
  timedOut.value = true
  return false
}

const polling = usePolling(poll, { interval: POLL_INTERVAL_MS })

// 방금 보낸 답은 한 주기 뒤부터, "상태 다시 확인"은 바로 조회한다
function startPolling({ delay = POLL_INTERVAL_MS } = {}) {
  if (!pendingAnswers().length) return
  pendingPolls = 0
  timedOut.value = false
  pollError.value = ''
  polling.start({ delay })
}

const latestAnswer = computed(() => entry.value?.answer ?? null)
// 피드백 단계에 보이는 답: 꼬리 답을 보낸 뒤면 그 꼬리 답, 아니면 대표 질문 답
const shownAnswer = computed(() =>
  showingFollowUp.value ? (entry.value?.followUpAnswer ?? null) : latestAnswer.value,
)
const shownKeyPoints = computed(() =>
  showingFollowUp.value && shownAnswer.value?.followUpKeyPoints
    ? shownAnswer.value.followUpKeyPoints
    : (current.value?.keyPoints ?? []),
)
// 다음 꼬리 질문: 대표 답 피드백이 끝났고 보이는 답(꼬리 답 포함)이 더 기다리지 않을 때 고른다
const nextQuestionFollowUp = computed(() => {
  if (latestAnswer.value?.status !== 'DONE' || !current.value) return null
  if (shownAnswer.value?.status === 'PENDING') return null
  return nextFollowUp(current.value, latestAnswer.value.feedback, entry.value?.asked ?? [])
})

// 돌아보기 표
const rows = computed(() =>
  props.questions.map((q, i) => {
    const e = entries[q.id]
    const answer = e?.answer ?? null
    const fb = answer?.status === 'DONE' ? answer.feedback : null
    let state = 'NONE'
    if (e?.saved) state = 'SAVED'
    else if (answer) state = answerStateKey([answer])
    const seconds = e ? (e.elapsed ?? 0) + (e.followUpElapsed ?? 0) : 0
    return {
      id: q.id,
      number: i + 1,
      question: q.question,
      state,
      covered: fb ? (fb.coveredPoints?.length ?? 0) : null,
      missed: fb ? (fb.missedPoints?.length ?? 0) : null,
      elements: fb ? elementsMet(fb) : null,
      elapsedSeconds: e && (e.answer || e.saved) ? seconds : null,
    }
  }),
)
const totalSeconds = computed(() => rows.value.reduce((sum, r) => sum + (r.elapsedSeconds ?? 0), 0))

focusHeading()
</script>

<template>
  <section class="flex min-w-0 flex-col gap-5" data-section="rehearsal">
    <!-- UX-18: 질문마다 한 걸음씩 걷는다 -->
    <div v-if="phase !== 'summary'" class="flex pt-6">
      <WayBar
        :value="index + 1"
        :max="questions.length"
        :buddy="64"
        label="리허설 진행"
        :value-text="`${questions.length}개 가운데 ${index + 1}번째`"
      />
    </div>
    <div class="flex flex-wrap items-center justify-between gap-3">
      <p class="text-lg font-bold">
        리허설
        <span v-if="phase !== 'summary'" class="ms-1 font-num text-text-muted" data-role="progress"
          >{{ index + 1 }} / {{ questions.length }}</span
        >
      </p>
      <div class="flex flex-wrap items-center gap-2 text-sm text-text-muted">
        <template v-if="phase !== 'summary'">
          <label for="rehearsal-timer">타이머</label>
          <select
            id="rehearsal-timer"
            v-model.number="timerLimit"
            class="min-h-11 rounded-sm border-2 border-border bg-bg px-2.5 text-sm font-semibold text-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            data-input="timer"
          >
            <option v-for="o in TIMER_OPTIONS" :key="o.value" :value="o.value">
              {{ o.label }}
            </option>
          </select>
          <template v-if="timerLimit && (phase === 'answer' || phase === 'follow-up')">
            <span
              v-if="remaining > 0"
              role="timer"
              class="font-num text-xl font-black text-text"
              data-timer
              >{{ clockLabel(remaining) }}</span
            >
            <span v-else class="font-semibold text-warning" role="status" data-message="time-up"
              >시간이 다 됐어요</span
            >
          </template>
          <BaseButton variant="ghost" size="sm" data-action="stop-rehearsal" @click="stop">
            그만하기
          </BaseButton>
        </template>
      </div>
    </div>

    <p
      v-if="limited && phase !== 'summary'"
      class="rounded-sm bg-code-bg px-5 py-3 text-sm"
      role="status"
      data-message="feedback-limit"
    >
      피드백은 한도가 풀리면 받을 수 있어요
    </p>

    <!-- 돌아보기에서도 기다리던 피드백 조회가 멈췄으면 알리고 다시 확인하게 한다 (강사 리뷰 14) -->
    <div
      v-if="timedOut && phase === 'summary'"
      class="flex flex-wrap items-center gap-3 rounded-sm bg-code-bg px-5 py-3"
    >
      <p class="text-sm text-warning" role="status" data-message="timeout">
        피드백이 예상보다 오래 걸리고 있어요.
      </p>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="recheck"
        @click="startPolling({ delay: 0 })"
      >
        상태 다시 확인
      </BaseButton>
    </div>

    <RehearsalSummary
      v-if="phase === 'summary'"
      :rows="rows"
      :total-seconds="totalSeconds"
      :limited="limited"
      @retry="retry"
      @close="emit('close', [...sent.values()])"
    />

    <template v-else-if="current">
      <div class="flex flex-col gap-1">
        <span class="text-sm text-text-muted" data-role="question-type">{{
          typeLabel(current)
        }}</span>
        <h3
          ref="heading"
          tabindex="-1"
          class="m-0 flex gap-3 text-xl leading-tight font-black focus:outline-none"
          data-part="rehearsal-question"
        >
          <span class="shrink-0 font-num">Q{{ index + 1 }}.</span>
          <span class="min-w-0 wrap-anywhere"><InlineCode :text="current.question" /></span>
        </h3>
      </div>

      <div v-if="phase === 'answer' || phase === 'follow-up'" class="flex flex-col gap-3">
        <div
          v-if="phase === 'follow-up'"
          class="motion-drop flex flex-col gap-1 rounded-sm bg-primary-soft px-5 py-4"
          data-section="rehearsal-follow-up"
        >
          <span class="text-sm text-text-muted">꼬리 질문</span>
          <p class="font-bold wrap-anywhere">{{ followUp?.question }}</p>
        </div>
        <label :for="inputId" class="text-lg font-bold">{{
          phase === 'follow-up' ? '꼬리 질문에 답하기' : '내 답'
        }}</label>
        <textarea
          :id="inputId"
          ref="textarea"
          v-model="draft"
          :readonly="sending"
          :aria-busy="sending ? 'true' : undefined"
          rows="6"
          :maxlength="ANSWER_MAX + 200"
          class="block w-full resize-y rounded-sm border-2 border-border-input bg-bg px-4.5 py-3.5 text-lg leading-relaxed placeholder:text-base placeholder:text-text-muted focus-visible:outline-3 focus-visible:outline-primary"
          placeholder="면접관에게 말하듯 답해 보세요."
          data-input="rehearsal-answer"
        />
        <div class="flex flex-wrap items-center justify-between gap-2">
          <span
            class="font-num text-sm"
            :class="length > ANSWER_MAX ? 'text-danger' : 'text-text-muted'"
            data-count
            >{{ length }}/{{ ANSWER_MAX }}</span
          >
          <div class="flex flex-wrap items-center gap-2">
            <BaseButton
              v-if="phase === 'answer' || (phase === 'follow-up' && limited)"
              variant="ghost"
              size="sm"
              data-action="skip"
              @click="skip"
            >
              답하지 않고 넘어가기
            </BaseButton>
            <BaseButton
              :loading="sending"
              :disabled="!canSubmit"
              :aria-describedby="noteId ?? undefined"
              data-action="submit-next"
              @click="submit"
            >
              제출하고 다음
            </BaseButton>
          </div>
        </div>
        <p v-if="submitError" class="text-sm text-danger" role="alert" data-error="submit">
          {{ submitError }}
        </p>
      </div>

      <div
        v-else-if="phase === 'feedback' && shownAnswer"
        class="flex flex-col gap-5"
        data-section="rehearsal-feedback"
      >
        <p
          v-if="showingFollowUp && followUp"
          class="text-sm wrap-anywhere"
          data-role="answered-follow-up"
        >
          <span class="text-sm text-text-muted">꼬리 질문</span>
          <span class="ms-1 font-semibold">{{ followUp.question }}</span>
        </p>
        <p
          class="m-0 rounded-sm bg-primary-soft px-5 py-4 text-[17px] leading-relaxed wrap-anywhere"
          data-my-answer
        >
          {{ shownAnswer.answer }}
        </p>
        <template v-if="shownAnswer.status === 'PENDING'">
          <WayBuddy :size="110" mood="think" pose="tilt" prop="scarf" />
          <p role="status" class="m-0 text-text-muted">
            피드백을 만드는 중이에요… 기다리지 않고 다음 질문으로 가도 돌아보기에 남아요.
          </p>
          <p v-if="pollError" class="text-sm text-danger" role="alert" data-error="poll">
            {{ pollError }}
          </p>
          <template v-if="timedOut">
            <p class="text-sm text-warning" data-message="timeout">예상보다 오래 걸리고 있어요.</p>
            <BaseButton
              variant="secondary"
              size="sm"
              class="self-start"
              data-action="recheck"
              @click="startPolling({ delay: 0 })"
            >
              상태 다시 확인
            </BaseButton>
          </template>
        </template>
        <InterviewFeedback
          v-else-if="shownAnswer.status === 'DONE' && shownAnswer.feedback"
          :feedback="shownAnswer.feedback"
          :key-points="shownKeyPoints"
        />
        <p
          v-else-if="shownAnswer.status === 'FAILED'"
          class="text-sm text-danger"
          data-error="failed"
        >
          {{ shownAnswer.errorMessage }}
        </p>

        <div class="flex flex-wrap items-center gap-2">
          <template v-if="nextQuestionFollowUp">
            <p class="w-full text-sm" data-role="next-follow-up">
              꼬리 질문: <span class="font-semibold">{{ nextQuestionFollowUp.question }}</span>
            </p>
            <BaseButton data-action="answer-follow-up" @click="answerFollowUp">
              꼬리 질문 답하기
            </BaseButton>
            <BaseButton variant="ghost" size="sm" data-action="skip-follow-up" @click="goNext">
              넘어가기
            </BaseButton>
          </template>
          <BaseButton v-else data-action="next" @click="goNext">
            {{ isLast || backToSummary ? '돌아보기' : '다음 질문' }}
          </BaseButton>
        </div>
      </div>
    </template>
    <ConfirmDialog
      v-model:open="leaveOpen"
      v-bind="leaveDialog"
      @confirm="leaveGo"
      @cancel="leaveStay"
    />
  </section>
</template>
