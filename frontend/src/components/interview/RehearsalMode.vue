<script setup>
// 면접 리허설 (NU-3 AC32·AC33). 질문을 한 번에 하나씩(Q1→…) 보이고, 타이머(AC29 선택값, interviewTimer.js)·답 칸·
// "제출하고 다음"이 있다. 제출은 기존 답 API(submitAnswer)이고 피드백은 기존처럼 3초마다 조회(fetchAnswer)해 그 자리에서
// InterviewFeedback으로 보인다. 피드백을 기다리지 않고 "다음 질문"으로 가도 조회는 이어 가 돌아보기에 등급이 남는다.
// 꼬리 질문이 오면 "꼬리 질문 답하기"·"넘어가기"를 고른다 (꼬리 답을 보내면 바로 다음 질문). "그만하기"는 언제든 돌아보기로 간다.
// 오늘 피드백 한도를 다 썼으면(store 또는 429 INTERVIEW_002·503 LLM_001) 답을 보내지 않고 질문별 초안(sessionStorage
// `vibenote.interviewDraft.<id>`, InterviewAnswerBox가 다시 읽는 형식)으로 저장만 하고 "피드백은 한도가 풀리면 받을 수 있어요".
// 걸린 시간은 질문을 연 때부터 재서 늘 보낸다 (돌아보기 표·총 걸린 시간에 쓴다). 질문이 바뀌면 제목으로 포커스를 옮긴다.
import { computed, nextTick, onBeforeMount, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { ANSWER_MAX, ANSWER_MIN, fetchAnswer, submitAnswer } from '@/api/interviews'
import { errorCode, errorMessage } from '@/api/http'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usePolling } from '@/composables/usePolling'
import { categoryLabel } from '@/utils/interviewFormat'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import InterviewFeedback from '@/components/interview/InterviewFeedback.vue'
import RehearsalSummary from '@/components/interview/RehearsalSummary.vue'
import { answerStateKey } from '@/components/interview/answerState'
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

const emit = defineEmits(['close'])

const aiUsage = useAiUsageStore()
onBeforeMount(() => aiUsage.load())

// 질문 id → { answer, followUpAnswer, elapsed, followUpElapsed, saved }
const entries = reactive({})
const index = ref(0)
// 'answer' | 'feedback' | 'follow-up' | 'summary'
const phase = ref('answer')
// 돌아보기의 "다시 답하기"로 왔으면 그 질문을 끝낸 뒤 돌아보기로 돌아간다
const backToSummary = ref(false)
const draft = ref('')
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
  draft.value = ''
  submitError.value = ''
  restartClock()
  focusHeading()
}

function goNext() {
  if (backToSummary.value || isLast.value) {
    backToSummary.value = false
    phase.value = 'summary'
    return
  }
  openQuestion(index.value + 1)
}

function stop() {
  screen += 1
  backToSummary.value = false
  phase.value = 'summary'
}

function retry(target) {
  backToSummary.value = true
  openQuestion(target)
}

function ensureEntry(id) {
  if (!entries[id]) entries[id] = { answer: null, followUpAnswer: null, elapsed: null, saved: null }
  return entries[id]
}

// 한도: 보내지 않고 질문별 초안으로 저장한다 (InterviewAnswerBox의 readDraft 형식)
function saveOnly(question, text, followUpOf, seconds) {
  saveDraftOnly(question, text, followUpOf, seconds)
  limited.value = true
  draft.value = ''
  goNext()
}

// 기록만 남긴다 (화면은 그대로). 이미 다른 질문으로 넘어간 뒤 한도 응답이 왔을 때도 쓴다
function saveDraftOnly(question, text, followUpOf, seconds) {
  const target = ensureEntry(question.id)
  try {
    const followUp =
      followUpOf == null ? null : { of: followUpOf, question: target.answer?.feedback?.followUp }
    sessionStorage.setItem(
      `vibenote.interviewDraft.${question.id}`,
      JSON.stringify({ text, followUp }),
    )
  } catch {
    // 저장소를 못 쓰면 돌아보기에 "답만 저장"으로만 남는다
  }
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
  const followUpOf = phase.value === 'follow-up' ? (target.answer?.id ?? null) : null
  const text = draft.value
  const seconds = measured()
  submitError.value = ''
  if (aiUsage.isBlocked('INTERVIEW_FEEDBACK')) {
    saveOnly(question, text, followUpOf, seconds)
    return
  }
  sending.value = true
  const sentOn = screen
  const stillHere = () => screen === sentOn
  try {
    const created = await submitAnswer(question.id, text, {
      followUpOf,
      elapsedSeconds: seconds,
    })
    aiUsage.refresh()
    if (followUpOf != null) {
      target.followUpAnswer = created
      target.followUpElapsed = seconds
      startPolling()
      if (stillHere()) {
        draft.value = ''
        goNext()
      }
      return
    }
    target.answer = created
    target.saved = null
    target.followUpAnswer = null
    target.elapsed = seconds
    startPolling()
    if (stillHere()) {
      draft.value = ''
      phase.value = 'feedback'
    }
  } catch (error) {
    if (LIMIT_CODES.includes(errorCode(error))) {
      aiUsage.refresh()
      if (stillHere()) saveOnly(question, text, followUpOf, seconds)
      else saveDraftOnly(question, text, followUpOf, seconds)
      return
    }
    if (stillHere()) submitError.value = errorMessage(error)
  } finally {
    sending.value = false
  }
}

function answerFollowUp() {
  phase.value = 'follow-up'
  draft.value = ''
  submitError.value = ''
  restartClock()
  nextTick(() => textarea.value?.focus())
}

// 피드백 조회: 기다리는 답(원래 답·꼬리 답)을 모두 3초마다 다시 부른다. 다 끝나면 멈춘다
let pendingPolls = 0
const pollError = ref('')

function pendingAnswers() {
  return Object.values(entries)
    .flatMap((e) => [e.answer, e.followUpAnswer])
    .filter((a) => a?.status === 'PENDING')
}

function replace(answer) {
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
  return pendingAnswers().length > 0 && pendingPolls < MAX_PENDING_POLLS
}

const polling = usePolling(poll, { interval: POLL_INTERVAL_MS })

function startPolling() {
  if (!pendingAnswers().length) return
  pendingPolls = 0
  polling.start({ delay: POLL_INTERVAL_MS })
}

const latestAnswer = computed(() => entry.value?.answer ?? null)
const followUpQuestion = computed(() => latestAnswer.value?.feedback?.followUp ?? null)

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
      elapsedSeconds: e && (e.answer || e.saved) ? seconds : null,
    }
  }),
)
const totalSeconds = computed(() => rows.value.reduce((sum, r) => sum + (r.elapsedSeconds ?? 0), 0))

focusHeading()
</script>

<template>
  <section
    class="flex flex-col gap-4 rounded-md border border-border bg-surface p-4"
    data-section="rehearsal"
  >
    <div class="flex flex-wrap items-center justify-between gap-3">
      <p class="text-sm font-semibold">
        리허설
        <span v-if="phase !== 'summary'" class="ms-1 font-num text-text-muted" data-role="progress"
          >{{ index + 1 }} / {{ questions.length }}</span
        >
      </p>
      <div class="flex flex-wrap items-center gap-2 text-xs text-text-muted">
        <template v-if="phase !== 'summary'">
          <label for="rehearsal-timer">타이머</label>
          <select
            id="rehearsal-timer"
            v-model.number="timerLimit"
            class="rounded-sm border border-border bg-bg px-1 py-0.5 text-xs"
            data-input="timer"
          >
            <option v-for="o in TIMER_OPTIONS" :key="o.value" :value="o.value">
              {{ o.label }}
            </option>
          </select>
          <template v-if="timerLimit && (phase === 'answer' || phase === 'follow-up')">
            <span v-if="remaining > 0" role="timer" class="font-num" data-timer>{{
              clockLabel(remaining)
            }}</span>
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
      class="rounded-sm border border-border px-3 py-2 text-sm text-text-muted"
      role="status"
      data-message="feedback-limit"
    >
      피드백은 한도가 풀리면 받을 수 있어요
    </p>

    <RehearsalSummary
      v-if="phase === 'summary'"
      :rows="rows"
      :total-seconds="totalSeconds"
      :limited="limited"
      @retry="retry"
      @close="emit('close')"
    />

    <template v-else-if="current">
      <div class="flex flex-col gap-1">
        <span class="text-sm text-text-muted">{{ categoryLabel(current.category) }}</span>
        <h3
          ref="heading"
          tabindex="-1"
          class="flex gap-2 text-lg focus:outline-none"
          data-part="rehearsal-question"
        >
          <span class="shrink-0 font-num text-primary">Q{{ index + 1 }}.</span>
          <span class="min-w-0 wrap-anywhere">{{ current.question }}</span>
        </h3>
      </div>

      <div v-if="phase === 'answer' || phase === 'follow-up'" class="flex flex-col gap-2">
        <div
          v-if="phase === 'follow-up'"
          class="flex flex-col gap-1 rounded-sm border border-border px-3 py-2"
          data-section="rehearsal-follow-up"
        >
          <span class="text-xs text-text-muted">꼬리 질문</span>
          <p class="text-sm font-semibold wrap-anywhere">{{ followUpQuestion }}</p>
        </div>
        <label :for="inputId" class="text-sm font-semibold">{{
          phase === 'follow-up' ? '꼬리 질문에 답하기' : '내 답'
        }}</label>
        <textarea
          :id="inputId"
          ref="textarea"
          v-model="draft"
          :readonly="sending"
          :aria-busy="sending ? 'true' : undefined"
          rows="5"
          :maxlength="ANSWER_MAX + 200"
          class="w-full rounded-sm border border-border bg-bg px-3 py-2 text-sm"
          placeholder="면접관에게 말하듯 답해 보세요."
          data-input="rehearsal-answer"
        />
        <div class="flex flex-wrap items-center justify-between gap-2">
          <span
            class="text-xs"
            :class="length > ANSWER_MAX ? 'text-danger' : 'text-text-muted'"
            data-count
            >{{ length }}/{{ ANSWER_MAX }}</span
          >
          <div class="flex flex-wrap items-center gap-2">
            <BaseButton
              v-if="phase === 'answer'"
              variant="ghost"
              size="sm"
              data-action="skip"
              @click="goNext"
            >
              답하지 않고 넘어가기
            </BaseButton>
            <BaseButton
              size="sm"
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
        v-else-if="phase === 'feedback' && latestAnswer"
        class="flex flex-col gap-3"
        data-section="rehearsal-feedback"
      >
        <p class="rounded-sm bg-bg px-3 py-2 text-sm wrap-anywhere" data-my-answer>
          {{ latestAnswer.answer }}
        </p>
        <template v-if="latestAnswer.status === 'PENDING'">
          <p role="status" class="text-sm text-text-muted">
            피드백을 만드는 중이에요… 기다리지 않고 다음 질문으로 가도 돌아보기에 남아요.
          </p>
          <p v-if="pollError" class="text-sm text-danger" role="alert" data-error="poll">
            {{ pollError }}
          </p>
        </template>
        <InterviewFeedback
          v-else-if="latestAnswer.status === 'DONE' && latestAnswer.feedback"
          :feedback="latestAnswer.feedback"
          :key-points="current.keyPoints"
        />
        <p
          v-else-if="latestAnswer.status === 'FAILED'"
          class="text-sm text-danger"
          data-error="failed"
        >
          {{ latestAnswer.errorMessage }}
        </p>

        <div class="flex flex-wrap items-center gap-2">
          <template v-if="latestAnswer.status === 'DONE' && followUpQuestion">
            <p class="w-full text-sm">
              꼬리 질문: <span class="font-semibold">{{ followUpQuestion }}</span>
            </p>
            <BaseButton size="sm" data-action="answer-follow-up" @click="answerFollowUp">
              꼬리 질문 답하기
            </BaseButton>
            <BaseButton variant="ghost" size="sm" data-action="skip-follow-up" @click="goNext">
              넘어가기
            </BaseButton>
          </template>
          <BaseButton v-else size="sm" data-action="next" @click="goNext">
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
