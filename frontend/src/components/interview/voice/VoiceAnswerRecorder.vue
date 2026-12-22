<script>
/** 녹음 동의를 기억하는 키 (FR-1e AC58). 한 번 동의하면 다음부터 바로 녹음한다. */
export const CONSENT_KEY = 'vibenote.voiceConsent'
/** 녹음 길이 상한(초). 서버 speech.max-seconds와 같다 (AC59). */
export const MAX_SECONDS = 180
</script>

<script setup>
// FR-1e 말하기 방 음성 답 (AC58·AC59·AC61·AC65). "음성으로 답하기"를 처음 누르면 OpenAI 전송·삭제 고지와 동의를 묻고,
// 동의하면 녹음한다. 끝내거나 3분이 되면 받아쓰기 API로 보내고 받아쓴 글·길이·전달력(말 속도·긴 침묵·군말)을
// `transcribed`로 부모에 넘긴다. 부모는 그 글을 고칠 수 있는 답 칸에 넣고 source=VOICE로 보낸다 (AC60).
// 침묵은 AudioContext로 0.1초마다 소리 크기를 재서 센다(없으면 null). 녹음을 못 하는 브라우저에서는 그리지 않는다 (AC65).
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { transcribeAnswer } from '@/api/interviews'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import { countLongPauses, deliveryOf } from '@/components/interview/voice/delivery'

const props = defineProps({
  /** 면접 질문 id */
  questionId: { type: Number, required: true },
  /** 부모가 답을 보내는 중이거나 피드백을 기다리는 중이면 막는다 */
  disabled: { type: Boolean, default: false },
  /** 이 질문이 지금 보이는가. 한 문제씩 보기에서 다른 질문으로 넘어가 숨겨지면 녹음·동의 묻기를 취소한다 (FR-1f Codex P2) */
  active: { type: Boolean, default: true },
})

// started: 녹음 버튼을 눌러 시작함(부모가 그때 답 칸을 기억해 받아쓰기 도착 때 그 사이 고친 글을 지킨다, Codex 리뷰)
const emit = defineEmits(['started', 'transcribed'])

const SAMPLE_MS = 100
/** 이보다 작은 소리 크기(RMS, 0~1)는 침묵으로 본다 */
const SILENCE_RMS = 0.02

const supported =
  typeof window !== 'undefined' &&
  typeof globalThis.MediaRecorder === 'function' &&
  typeof navigator?.mediaDevices?.getUserMedia === 'function'

/** idle | consent | recording | sending */
const state = ref('idle')
const error = ref('')
const elapsed = ref(0)

let recorder = null
let stream = null
let chunks = []
let startedAt = 0
let ticker = null
let audioContext = null
let sampler = null
let frames = null
let discarded = false
let unmounted = false
// 마이크 권한을 기다리는 start()마다 하나씩. 늦게 온 권한 응답이 지난 시도면 버린다
let attempts = 0

const elapsedLabel = computed(() => {
  const s = Math.floor(elapsed.value)
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')} / 3:00`
})

function hasConsent() {
  try {
    return localStorage.getItem(CONSENT_KEY) === '1'
  } catch {
    return false
  }
}

function begin() {
  error.value = ''
  if (hasConsent()) start()
  else state.value = 'consent'
}

function agree() {
  try {
    localStorage.setItem(CONSENT_KEY, '1')
  } catch {
    // 저장소를 못 쓰면 이번만 동의한 것으로 본다
  }
  start()
}

function cancelConsent() {
  state.value = 'idle'
}

async function start() {
  state.value = 'recording'
  discarded = false
  emit('started')
  const attempt = ++attempts
  try {
    const granted = await navigator.mediaDevices.getUserMedia({ audio: true })
    // 권한을 기다리는 사이 화면을 떠났거나 취소했거나 다시 눌렀으면 이 마이크는 끄고 녹음을 시작하지 않는다
    // (PR 리뷰·Codex 리뷰: 화면 없이 또는 취소한 녹음이 3분 뒤 전송됨)
    if (unmounted || discarded || attempt !== attempts) {
      granted.getTracks().forEach((t) => t.stop())
      return
    }
    stream = granted
  } catch {
    if (attempt !== attempts || unmounted) return
    state.value = 'idle'
    error.value = '마이크를 쓸 수 없어요. 브라우저에서 마이크를 허용하거나 글로 답해 주세요.'
    return
  }
  chunks = []
  recorder = new globalThis.MediaRecorder(stream)
  recorder.ondataavailable = (event) => {
    if (event.data?.size) chunks.push(event.data)
  }
  recorder.onstop = finish
  recorder.start()
  startedAt = Date.now()
  elapsed.value = 0
  ticker = setInterval(() => {
    elapsed.value = (Date.now() - startedAt) / 1000
    if (elapsed.value >= MAX_SECONDS) stop()
  }, 250)
  measureSilence()
}

function measureSilence() {
  const Context = globalThis.AudioContext ?? globalThis.webkitAudioContext
  frames = null
  if (!Context) return
  try {
    audioContext = new Context()
    const analyser = audioContext.createAnalyser()
    analyser.fftSize = 2048
    audioContext.createMediaStreamSource(stream).connect(analyser)
    const buffer = new Uint8Array(analyser.fftSize)
    frames = []
    sampler = setInterval(() => {
      analyser.getByteTimeDomainData(buffer)
      let sum = 0
      for (const v of buffer) sum += ((v - 128) / 128) ** 2
      frames.push(Math.sqrt(sum / buffer.length) >= SILENCE_RMS)
    }, SAMPLE_MS)
  } catch {
    frames = null
  }
}

function release() {
  clearInterval(ticker)
  clearInterval(sampler)
  ticker = null
  sampler = null
  stream?.getTracks().forEach((t) => t.stop())
  stream = null
  audioContext?.close?.().catch(() => {})
  audioContext = null
}

function stop() {
  if (recorder?.state === 'recording') recorder.stop()
}

function discard() {
  discarded = true
  // 아직 권한을 기다리는 중이면 녹음기가 없다: 바로 처음 상태로 (권한 응답은 start()가 버린다)
  if (!recorder) state.value = 'idle'
  stop()
}

async function finish() {
  const seconds = Math.min(MAX_SECONDS, Math.round((Date.now() - startedAt) / 100) / 10)
  const longPauses = frames ? countLongPauses(frames, SAMPLE_MS) : null
  const type = recorder?.mimeType || chunks[0]?.type || 'audio/webm'
  const blob = new Blob(chunks, { type })
  release()
  recorder = null
  chunks = []
  if (discarded) {
    state.value = 'idle'
    return
  }
  state.value = 'sending'
  try {
    const result = await transcribeAnswer(props.questionId, blob, Math.max(0.1, seconds))
    const duration = result.durationSeconds ?? Math.max(0.1, seconds)
    emit('transcribed', {
      text: result.text ?? '',
      durationSeconds: duration,
      delivery: deliveryOf(result.text ?? '', duration, longPauses),
    })
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    state.value = 'idle'
  }
}

// FR-1f Codex P2: 카드는 v-show로 숨겨질 뿐 언마운트되지 않는다. 숨겨진 질문의 마이크가 켜진 채 3분 뒤 전송되지 않게 버린다
watch(
  () => props.active,
  (active) => {
    if (active) return
    if (state.value === 'consent') cancelConsent()
    else if (state.value === 'recording') discard()
  },
)

onBeforeUnmount(() => {
  unmounted = true
  discarded = true
  if (recorder?.state === 'recording') recorder.stop()
  release()
})
</script>

<template>
  <div v-if="supported" class="flex flex-col gap-2" data-voice :data-voice-state="state">
    <div v-if="state === 'idle'" class="flex flex-wrap items-center gap-2">
      <BaseButton
        variant="secondary"
        size="sm"
        :disabled="disabled"
        data-action="voice-start"
        @click="begin"
      >
        음성으로 답하기
      </BaseButton>
      <span class="text-xs text-text-muted">3분 안에 말하면 글로 받아써 드려요</span>
    </div>

    <div
      v-else-if="state === 'consent'"
      class="flex flex-col gap-2 rounded-sm border border-border bg-surface p-3"
      role="group"
      aria-labelledby="voice-consent-title"
      data-voice-consent
    >
      <p id="voice-consent-title" class="m-0 text-sm font-semibold">녹음하기 전에 확인해 주세요</p>
      <p class="m-0 text-sm" data-role="consent-notice">
        음성은 받아쓰기를 위해 OpenAI로 보내져요. 왜이코드 서버에는 음성을 저장하지 않고 받아쓴 글만
        답으로 남아요. OpenAI는 자체 정책에 따라 남용 감시를 위해 최대 30일 보관할 수 있어요.
      </p>
      <div class="flex flex-wrap gap-2">
        <BaseButton size="sm" data-action="voice-consent-agree" @click="agree">
          동의하고 녹음
        </BaseButton>
        <BaseButton
          variant="ghost"
          size="sm"
          data-action="voice-consent-cancel"
          @click="cancelConsent"
        >
          글로 답할게요
        </BaseButton>
      </div>
    </div>

    <div v-else-if="state === 'recording'" class="flex flex-wrap items-center gap-2">
      <span class="text-sm font-semibold" role="status">● 녹음 중</span>
      <span class="font-num text-sm" role="timer" data-voice-elapsed>{{ elapsedLabel }}</span>
      <BaseButton size="sm" data-action="voice-stop" @click="stop">녹음 끝내기</BaseButton>
      <BaseButton variant="ghost" size="sm" data-action="voice-discard" @click="discard">
        취소
      </BaseButton>
    </div>

    <p v-else class="m-0 text-sm text-text-muted" role="status" data-voice-sending>받아쓰는 중…</p>

    <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-error="voice">{{ error }}</p>
  </div>
</template>
