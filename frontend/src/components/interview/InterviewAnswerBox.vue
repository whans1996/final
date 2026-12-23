<script setup>
import { isOriginalAnswer } from '@/components/interview/interviewFlow'
// 질문 하나의 "내 답 쓰기" (I-1b AC12·AC13). 답을 보내면 PENDING 답을 맨 앞에 두고 3초마다 다시 조회해
// PENDING이 아니면 멈춘다 (화면을 떠나면 unmount로 멈춤, 120회(6분) 넘으면 "상태 다시 확인").
// 최신 답이 DONE이면 피드백, FAILED면 "다시 시도", 이전 답은 접어 둔다. 답 수·진행 중 여부를 부모(탭)에 알린다.
// 부모가 다시 조회해 answers를 바꾸면 반영하고(#323), 보내는 중 고친 초안은 지우지 않는다(#324).
// 오늘 남은 피드백 횟수를 보이고 다 썼으면 "AI 피드백 받기"·"다시 시도"를 막는다. 202·429 뒤 사용량을 다시 부른다 (F-28a AC12).
// WP-9: 답마다 "버전 n"·걸린 시간(AC39), 최신 피드백은 힌트 먼저·꼬리 질문에 답하기(AC41), 타이머(AC42,
// localStorage `vibenote.interviewTimer`. 쓰기 시작하면 줄고 0이 돼도 보내기는 막지 않는다. 켰으면 걸린 초를 보낸다).
// NU-3 AC29: 타이머 선택지는 끄기·1분·2분·3분(interviewTimer.js, 옛 값 60·120 그대로 읽힘).
// NU-3 AC27: 질문 한 줄 목록의 답 상태 모양을 위해 답 목록이 바뀌면 `state`(answerState.js 키)도 알린다.
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ANSWER_MAX, ANSWER_MIN, fetchAnswer, retryAnswer, submitAnswer } from '@/api/interviews'
import { errorCode, errorMessage } from '@/api/http'
import { useAiUsageStore } from '@/stores/aiUsage'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { usePolling } from '@/composables/usePolling'
import { elapsedLabel } from '@/utils/interviewFormat'
import { LEAVE_DIALOG, useLeaveGuard } from '@/composables/useLeaveGuard'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import InterviewAnswerHistory from '@/components/interview/InterviewAnswerHistory.vue'
import InterviewFeedback from '@/components/interview/InterviewFeedback.vue'
import AnswerMatch from '@/components/interview/AnswerMatch.vue'
import VoiceAnswerRecorder from '@/components/interview/voice/VoiceAnswerRecorder.vue'
import CodeNameChips from '@/components/interview/voice/CodeNameChips.vue'
import { codeNames } from '@/utils/codeNames'
import { readInterviewDraft, writeInterviewDraft } from '@/components/interview/interviewDraft'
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

const props = defineProps({
  /** 면접 질문 (id·keyPoints·answers 최신순) */
  question: { type: Object, required: true },
  /** 이슈 460: 이전·지난 묶음이면 답 쓰기·다시 시도·꼬리 질문 없이 기록만 */
  readonly: { type: Boolean, default: false },
  /** NU-2 AC4: 목록 위에 한 번 둔 남은 피드백 줄의 id. 주면 질문마다 줄을 다시 그리지 않고 그 줄을 가리킨다 */
  noteId: { type: String, default: null },
  /** FR-1e AC54: 대조 근거 칩을 지도 방 그 줄로 잇는다. 없으면 파일:줄 글자만 */
  analysisId: { type: Number, default: null },
  /** FR-1f Codex P2: 한 문제씩 보기에서 지금 보이는 질문인가 (숨겨지면 음성 녹음을 취소한다) */
  active: { type: Boolean, default: true },
})

// 이슈 460: 꼬리 답은 꼬리 질문의 포인트로 채점한다. 옛 꼬리 답(followUpKeyPoints null)은 원래 질문 포인트
function keyPointsOf(answer) {
  return answer && !isOriginalAnswer(answer) && answer.followUpKeyPoints
    ? answer.followUpKeyPoints
    : props.question.keyPoints
}

const emit = defineEmits(['change', 'state', 'composing', 'sent'])

const answers = ref([...(props.question.answers ?? [])])
// UC-5 P1: 보내지 않은 답은 질문별로 sessionStorage에 두어 새로고침·다시 열기에도 남긴다 (탭을 닫으면 사라진다, interviewDraft.js)
// 꼬리 질문에 답하던 중이면 그 맥락({ of: 원래 답 id, question })도 함께 둔다. 원래 답이 없어졌으면 맥락은 버린다 (PR #499 Codex)
function readDraft() {
  const saved = readInterviewDraft(props.question.id)
  if (!saved) return { text: '', followUp: null, voice: null }
  const of = saved.followUp?.of
  const known = of != null && answers.value.some((a) => a.id === of)
  // FR-1e: 받아쓴 초안이면 음성 답·전달력도 되살린다 (Codex 리뷰: 새로고침 뒤 글 답으로 저장되던 문제)
  const voice = saved.voice && typeof saved.voice === 'object' ? saved.voice : null
  return { text: saved.text, followUp: known ? saved.followUp : null, voice }
}
const restored = readDraft()
const draft = ref(restored.text)
// 꼬리 질문에 답하기 (AC41): { of: 원래 답 id, question: 꼬리 질문 글 }. 리허설이 남긴 저장 꼬리 질문이면 번호 no도 있다
const followUp = ref(restored.followUp)
// FR-1e AC60·AC61: 받아쓴 글로 시작한 답이면 { delivery }. 글을 고쳐도 음성 답(source VOICE)이고, 칸을 비우면 글 답으로 돌아간다
const voice = ref(restored.voice)
watch(draft, (text) => {
  if (!text.trim()) voice.value = null
})
watch([draft, followUp, voice], ([text, context, spoken]) =>
  writeInterviewDraft(props.question.id, { text, followUp: context, voice: spoken }),
)
/** 녹음 중·받아쓰는 중이거나 보내지 못한 녹음이 있다 */
const recording = ref(false)
/** 녹음 중이거나 받아쓰는 중: 말한 내용이 빠진 답이 나가지 않게 보내기를 막는다 */
const speaking = ref(false)
// 다른 화면으로 가면 묻는다 (분석 상세 안 탭 이동은 쿼리만 바뀌어 묻지 않는다).
// 읽기 전용(보관·다시 만드는 중) 질문은 답 칸이 없어 초안을 보거나 지울 수 없으므로 묻지 않는다 (PR #499 Codex)
const {
  open: leaveOpen,
  stay: leaveStay,
  leave: leaveGo,
} = useLeaveGuard(
  () => !props.readonly && (recording.value || draft.value.trim().length > 0),
  // 글은 초안으로 남지만 녹음은 카드가 사라지면 없어지므로, 같은 화면의 탭·기준 분석을 바꿀 때도 묻는다
  { queryKeys: () => (recording.value ? ['tab', 'analysisId'] : []) },
)
// 초안은 위에서 이 탭에 남겨 두므로 "없어진다"고 하지 않는다 (강사 리뷰 15)
const leaveDialog = computed(() => ({
  ...LEAVE_DIALOG,
  ...(recording.value
    ? {
        title: '녹음이 사라져요',
        message: '아직 글로 받아쓰지 않은 녹음이 있어요. 떠나면 녹음은 되돌릴 수 없어요.',
      }
    : {
        title: '보내지 않은 답이 있어요',
        message: '쓰던 답은 이 브라우저 탭에만 남아요. 탭을 닫으면 사라져요.',
      }),
}))
// 녹음을 시작할 때의 답 칸. 받아쓰기가 오기 전에 답 칸을 고쳤으면 덮어쓰지 않는다 (Codex 리뷰: 기다리는 사이 쓴 글이 사라짐)
let draftAtRecord = null
const transcriptNote = ref('')
/** 받아쓴 글에서 잘못 적힌 이름을 바로 고칠 때 보일 코드 이름 (UX-17 AC31) */
const names = computed(() =>
  codeNames(
    (props.question.evidence ?? []).map((e) => e.path),
    props.question.question,
  ),
)
function onRecordStarted() {
  draftAtRecord = draft.value
  transcriptNote.value = ''
}
function onTranscribed({ text, delivery, sample }) {
  const edited = draftAtRecord != null && draft.value !== draftAtRecord && draft.value.trim()
  draftAtRecord = null
  // 받아쓴 글이 비었으면 답 칸을 그대로 둔다
  if (!text.trim()) {
    focusInput()
    return
  }
  if (edited) {
    // 고친 글은 그대로 두고 받아쓴 글을 아래에 붙인다. 전달력은 말한 부분으로 잰 값이다
    draft.value = `${draft.value.trimEnd()}\n${text}`
    transcriptNote.value = '받아쓰는 동안 쓴 글은 그대로 두고, 받아쓴 글을 아래에 붙였어요.'
  } else {
    draft.value = text
    transcriptNote.value =
      '말한 대로 받아쓴 글이에요. 다르게 적힌 곳이 있으면 고친 뒤 피드백을 받아 보세요.'
  }
  if (sample)
    transcriptNote.value =
      '연습용 서버라 실제 목소리 대신 예시 글을 넣었어요. 배포된 사이트에서는 말한 내용을 받아써요.'
  voice.value = { delivery }
  focusInput()
}
const sending = ref(false)
const sendError = ref('')
const pollError = ref('')
const timedOut = ref(false)
let pendingPolls = 0

const aiUsage = useAiUsageStore()
const exhausted = computed(() => aiUsage.isBlocked('INTERVIEW_FEEDBACK'))

const inputId = `interview-answer-${props.question.id}`
const remainingId = props.noteId ?? `ai-remaining-feedback-${props.question.id}`
const latestAnswer = computed(() => answers.value[0] ?? null)
const older = computed(() => answers.value.slice(1))
const length = computed(() => draft.value.trim().length)
const pending = computed(() => latestAnswer.value?.status === 'PENDING')
const canSend = computed(
  () =>
    !sending.value &&
    !speaking.value &&
    !pending.value &&
    !exhausted.value &&
    length.value >= ANSWER_MIN &&
    length.value <= ANSWER_MAX,
)

// 이미 피드백을 받은 질문을 다시 열면 빈 칸 대신 피드백부터 보인다. 쓰던 초안이 있거나 "다시 답해 보기"를 누르면 칸을 연다
const composing = ref(
  latestAnswer.value?.status !== 'DONE' || draft.value.trim().length > 0 || followUp.value != null,
)

watch(composing, (now) => emit('composing', now), { immediate: true })

const latest = useLatestRequest()

const textarea = ref(null)

function focusInput() {
  composing.value = true
  nextTick(() => textarea.value?.focus())
}

function answerAgain() {
  followUp.value = null
  focusInput()
}

function startFollowUp(text) {
  followUp.value = { of: latestAnswer.value.id, question: text }
  focusInput()
}

// 타이머 (AC42, NU-3 AC29)
const timerLimit = ref(storedTimer())
const startedAt = ref(null)
const now = ref(Date.now())
let ticker = null

function stopTicker() {
  clearInterval(ticker)
  ticker = null
}

function startTicker() {
  stopTicker()
  if (!timerLimit.value || startedAt.value == null) return
  ticker = setInterval(() => {
    now.value = Date.now()
  }, 1000)
}

watch(timerLimit, (value) => {
  saveTimer(value)
  startedAt.value = null
  stopTicker()
})

// 답을 쓰기 시작하면 잰다
watch(draft, (value) => {
  if (!timerLimit.value || startedAt.value != null || !value.trim()) return
  startedAt.value = Date.now()
  now.value = startedAt.value
  startTicker()
})

const elapsed = computed(() =>
  startedAt.value == null ? 0 : Math.floor((now.value - startedAt.value) / 1000),
)
const remaining = computed(() => Math.max(0, timerLimit.value - elapsed.value))
const remainingLabel = computed(() => clockLabel(remaining.value))

onBeforeUnmount(stopTicker)

// 요청이 받아들여졌거나(202) 한도에 걸렸으면(429) 남은 횟수를 다시 부른다
function refreshUsage(error) {
  if (!error || errorCode(error) === 'INTERVIEW_002' || errorCode(error) === 'LLM_001')
    aiUsage.refresh()
}

// 같은 id의 답만 바꾼다. 조회 중에 부모가 목록을 바꿨으면(#323) 늦게 온 응답이 다른 답을 덮지 않는다
function replaceById(answer) {
  answers.value = answers.value.map((a) => (a.id === answer.id ? answer : a))
}

async function poll(isCurrent) {
  const current = latestAnswer.value
  if (!current || current.status !== 'PENDING') return false
  const request = latest.begin()
  try {
    const result = await fetchAnswer(current.id, { signal: request.signal })
    if (!request.isCurrent() || !isCurrent()) return false
    replaceById(result)
    pollError.value = ''
    // 실패한 피드백은 세지 않아 횟수가 돌아온다 (0회로 막혀 있던 다시 시도를 풀기 위해)
    if (result.status === 'FAILED') aiUsage.refresh()
    if (result.status !== 'PENDING' || latestAnswer.value?.id !== result.id) return false
    pendingPolls += 1
    if (pendingPolls >= MAX_PENDING_POLLS) {
      timedOut.value = true
      return false
    }
    return true
  } catch (error) {
    if (!request.isCurrent()) return false
    throw error // 몇 번까지 다시 볼지는 usePolling이 정한다 (강사 리뷰 14)
  }
}

const polling = usePolling(poll, {
  interval: POLL_INTERVAL_MS,
  onError: (error, { stopped }) => {
    if (stopped) pollError.value = errorMessage(error)
  },
})

function startPolling(options) {
  pendingPolls = 0
  timedOut.value = false
  pollError.value = ''
  polling.start(options)
}

async function send() {
  if (!canSend.value) return
  sending.value = true
  sendError.value = ''
  const sent = draft.value
  const options = {
    ...(followUp.value?.no != null
      ? { followUpOf: null, followUpNo: followUp.value.no }
      : { followUpOf: followUp.value?.of ?? null }),
    elapsedSeconds:
      timerLimit.value && startedAt.value != null
        ? Math.min(MAX_ELAPSED, Math.floor((Date.now() - startedAt.value) / 1000))
        : null,
  }
  if (voice.value) {
    options.source = 'VOICE'
    options.delivery = voice.value.delivery
  }
  try {
    const created = await submitAnswer(props.question.id, sent, options)
    followUp.value = null
    startedAt.value = null
    stopTicker()
    // 응답 전에 부모의 다시 조회가 이 답을 먼저 넣었으면 한 번만 둔다 (#323)
    answers.value = [created, ...answers.value.filter((a) => a.id !== created.id)]
    // 기다리는 사이 입력란을 고쳤으면 그 내용과 음성 정보는 남긴다 (#324, Codex 리뷰)
    if (draft.value === sent) {
      draft.value = ''
      voice.value = null
      transcriptNote.value = ''
      // UX-18: 보낸 뒤에는 빈 답 칸을 접고 결과만 크게 보인다. 보내지 못한 녹음이 있으면 그대로 둔다
      if (!recording.value) composing.value = false
      emit('sent')
    }
    refreshUsage()
    // 방금 받은 응답이 최신이므로 다음 조회는 한 주기 뒤에 한다
    startPolling({ delay: POLL_INTERVAL_MS })
  } catch (error) {
    sendError.value = errorMessage(error)
    refreshUsage(error)
  } finally {
    sending.value = false
  }
}

async function retry() {
  if (!latestAnswer.value || exhausted.value) return
  sending.value = true
  sendError.value = ''
  try {
    replaceById(await retryAnswer(latestAnswer.value.id))
    refreshUsage()
    startPolling({ delay: POLL_INTERVAL_MS })
  } catch (error) {
    sendError.value = errorMessage(error)
    refreshUsage(error)
  } finally {
    sending.value = false
  }
}

watch(
  answers,
  (list) => {
    emit('change', { pending: list[0]?.status === 'PENDING', count: list.length })
    emit('state', answerStateKey(list))
  },
  { immediate: true },
)

// 부모가 같은 질문을 다시 조회하면 서버 목록을 받아 들인다 (#323). 방금 보내 서버 목록보다 새 답(id가 더 큼)은
// 남긴다. 진행 중인 조회는 무효로 해 늦게 온 응답이 받아 들인 목록(이전 답의 완료 상태 등)을 덮지 않게 하고(Codex P1),
// 새 최신 답이 PENDING이면 조회를 다시 시작한다 (이미 조회 중이던 같은 답이면 한 주기 뒤부터 이어서).
watch(
  () => props.question.answers,
  (serverList) => {
    if (!serverList) return
    const before = latestAnswer.value
    const known = new Set(serverList.map((a) => a.id))
    const newest = serverList.reduce((max, a) => Math.max(max, a.id), 0)
    const localNewer = answers.value.filter((a) => !known.has(a.id) && a.id > newest)
    answers.value = [...localNewer, ...serverList]
    const after = latestAnswer.value
    const wasPolling =
      before?.id === after?.id &&
      before?.status === 'PENDING' &&
      !timedOut.value &&
      !pollError.value
    polling.stop()
    latest.invalidate()
    if (after?.status !== 'PENDING') return
    startPolling(wasPolling ? { delay: POLL_INTERVAL_MS } : undefined)
  },
)

onMounted(() => {
  if (pending.value) startPolling()
})
</script>

<template>
  <div class="flex min-w-0 flex-col gap-5" data-section="answer">
    <template v-if="readonly">
      <p v-if="!latestAnswer" class="text-sm text-text-muted" data-message="no-answer">
        이 질문에는 답을 쓰지 않았어요.
      </p>
      <div v-if="$slots.tools" class="-ms-3 flex flex-wrap"><slot name="tools" /></div>
      <slot name="points" />
    </template>
    <BaseButton
      v-if="!readonly && !composing && !pending && !latestAnswer?.feedback"
      variant="secondary"
      class="self-start"
      data-action="open-composer"
      @click="answerAgain"
    >
      다시 답해 보기
    </BaseButton>
    <div v-if="!readonly" v-show="composing" class="flex flex-col gap-3">
      <div
        v-if="followUp"
        class="motion-drop flex flex-col items-start gap-1 rounded-sm bg-way-soft px-5 py-4"
        data-section="follow-up-question"
      >
        <span class="text-sm font-bold text-text-muted">꼬리 질문</span>
        <p class="m-0 text-lg leading-snug font-bold wrap-anywhere">{{ followUp.question }}</p>
        <BaseButton
          variant="ghost"
          size="sm"
          class="-ms-4"
          data-action="cancel-follow-up"
          @click="followUp = null"
        >
          원래 질문에 답하기
        </BaseButton>
      </div>
      <div class="flex flex-wrap items-center justify-between gap-2">
        <label :for="inputId" class="text-base font-bold">{{
          followUp ? '꼬리 질문에 답하기' : '내 답 쓰기'
        }}</label>
        <div class="flex items-center gap-2 text-sm text-text-muted">
          <span
            v-if="timerLimit && startedAt != null && remaining > 0"
            class="font-num"
            role="timer"
            data-timer
            >{{ remainingLabel }}</span
          >
          <span
            v-else-if="timerLimit && startedAt != null"
            class="font-semibold text-warning"
            role="status"
            data-message="time-up"
            >시간이 다 됐어요</span
          >
          <label :for="`${inputId}-timer`">타이머</label>
          <select
            :id="`${inputId}-timer`"
            v-model.number="timerLimit"
            class="min-h-11 rounded-sm border-2 border-border bg-bg px-2.5 text-sm font-semibold text-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            data-input="timer"
          >
            <option v-for="o in TIMER_OPTIONS" :key="o.value" :value="o.value">
              {{ o.label }}
            </option>
          </select>
        </div>
      </div>
      <p
        v-if="transcriptNote"
        class="m-0 text-sm text-text-muted"
        role="status"
        data-message="transcript-merged"
      >
        {{ transcriptNote }}
      </p>
      <!-- 말하는 동안에는 빈 답 칸 자리에 녹음 상태를 크게 보인다 (쓰던 글이 있으면 그대로 둔다) -->
      <textarea
        v-show="!speaking || draft.trim()"
        :id="inputId"
        ref="textarea"
        v-model="draft"
        rows="4"
        :maxlength="ANSWER_MAX + 200"
        class="field-sizing-content block max-h-96 min-h-32 w-full resize-y rounded-sm border-2 border-border-input bg-bg px-4.5 py-3.5 text-lg leading-relaxed text-text placeholder:text-base placeholder:text-text-muted focus-visible:border-primary focus-visible:outline-2 focus-visible:outline-primary"
        placeholder="면접관에게 말하듯 답을 써 보세요. 근거 코드의 클래스·메서드 이름을 넣으면 좋아요."
        :aria-invalid="length > ANSWER_MAX ? 'true' : undefined"
        data-input="answer"
      />
      <CodeNameChips v-if="transcriptNote" v-model="draft" :names="names" :input="textarea" />
      <div class="flex flex-wrap items-center gap-x-3 gap-y-2">
        <VoiceAnswerRecorder
          :question-id="question.id"
          :disabled="sending || pending"
          :active="active"
          :prominent="!draft.trim()"
          @started="onRecordStarted"
          @transcribed="onTranscribed"
          @busy="recording = $event"
          @working="speaking = $event"
        />
        <slot name="tools" />
        <div class="ms-auto flex flex-wrap items-center justify-end gap-3">
          <span
            class="font-num text-sm"
            :class="length > ANSWER_MAX ? 'font-semibold text-danger' : 'text-text-muted'"
            data-count
            >{{ length }}/{{ ANSWER_MAX }}</span
          >
          <AiRemainingNote v-if="!noteId" :id="remainingId" kind="INTERVIEW_FEEDBACK" />
          <BaseButton
            :loading="sending"
            :disabled="!canSend"
            :aria-describedby="remainingId"
            data-action="send"
            @click="send"
          >
            AI 피드백 받기
          </BaseButton>
        </div>
      </div>
      <p v-if="sendError" class="text-sm text-danger" role="alert" data-error="send">
        {{ sendError }}
      </p>
      <slot name="points" />
    </div>

    <div
      v-if="latestAnswer"
      class="flex flex-col gap-5"
      :class="composing || readonly ? 'border-t-2 border-border pt-5' : ''"
      data-latest
      :data-status="latestAnswer.status"
    >
      <div class="flex flex-col gap-1.5 rounded-sm bg-primary-soft px-5 py-4">
        <p class="m-0 flex flex-wrap gap-2 text-sm text-text-muted" data-answer-meta>
          <span class="font-bold">내 답</span>
          <span data-version>{{
            isOriginalAnswer(latestAnswer)
              ? `버전 ${latestAnswer.version}`
              : `꼬리 답 버전 ${latestAnswer.version}`
          }}</span>
          <span v-if="latestAnswer.elapsedSeconds != null" data-elapsed>{{
            elapsedLabel(latestAnswer.elapsedSeconds)
          }}</span>
        </p>
        <p
          v-if="latestAnswer.followUpQuestion"
          class="m-0 text-sm text-text-muted wrap-anywhere"
          data-follow-up-of
        >
          꼬리 질문: {{ latestAnswer.followUpQuestion }}
        </p>
        <p class="m-0 text-[17px] leading-relaxed wrap-anywhere" data-my-answer>
          {{ latestAnswer.answer }}
        </p>
      </div>
      <template v-if="latestAnswer.status === 'PENDING'">
        <!-- UX-18: 기다리는 동안은 조용하게. 질문 옆 캐릭터가 생각하는 자세로 바뀐다 (InterviewQuestionCard) -->
        <div class="flex flex-col gap-1 py-4 text-center">
          <p role="status" class="m-0 text-xl font-bold">피드백을 만드는 중이에요…</p>
          <p class="m-0 text-text-muted">내 답을 내 코드와 한 줄씩 견주고 있어요.</p>
        </div>
        <template v-if="timedOut">
          <p class="text-sm text-warning" data-message="timeout">예상보다 오래 걸리고 있어요.</p>
          <BaseButton
            variant="secondary"
            size="sm"
            class="self-start"
            data-action="recheck"
            @click="startPolling()"
          >
            상태 다시 확인
          </BaseButton>
        </template>
        <template v-if="pollError">
          <p class="text-sm text-danger" role="alert" data-error="poll">{{ pollError }}</p>
          <BaseButton
            variant="secondary"
            size="sm"
            class="self-start"
            data-action="retry-poll"
            @click="startPolling()"
          >
            다시 시도
          </BaseButton>
        </template>
      </template>
      <InterviewFeedback
        v-else-if="latestAnswer.status === 'DONE' && latestAnswer.feedback"
        :feedback="latestAnswer.feedback"
        :key-points="keyPointsOf(latestAnswer)"
        :summary-first="!readonly"
        :can-follow-up="!readonly && isOriginalAnswer(latestAnswer)"
        @answer-again="answerAgain"
        @follow-up="startFollowUp"
      >
        <!-- FR-1e AC54·AC56·AC57·AC64: 내 말 ↔ 내 코드 대조와 항목 점수 -->
        <template #match>
          <AnswerMatch
            :answer="latestAnswer"
            :question="question"
            :analysis-id="analysisId"
            :readonly="readonly"
          />
        </template>
      </InterviewFeedback>
      <div v-else-if="latestAnswer.status === 'FAILED'" class="flex flex-col items-start gap-3">
        <p class="m-0 text-danger" data-error="failed">{{ latestAnswer.errorMessage }}</p>
        <BaseButton
          v-if="!readonly"
          variant="secondary"
          :loading="sending"
          :disabled="exhausted"
          :aria-describedby="remainingId"
          data-action="retry-answer"
          @click="retry"
        >
          다시 시도
        </BaseButton>
      </div>
    </div>

    <InterviewAnswerHistory
      v-if="older.length"
      :answers="older"
      :all-answers="answers"
      :key-points="question.keyPoints"
      :question="question"
      :analysis-id="analysisId"
    />
    <ConfirmDialog
      v-model:open="leaveOpen"
      v-bind="leaveDialog"
      @confirm="leaveGo"
      @cancel="leaveStay"
    />
  </div>
</template>
