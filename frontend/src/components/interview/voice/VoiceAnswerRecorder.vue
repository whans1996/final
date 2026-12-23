<script>
/** 녹음 동의를 기억하는 키 (FR-1e AC58). 한 번 동의하면 다음부터 바로 녹음한다. 외부 전송 동의라 회원마다 따로 둔다. */
export const consentKey = (userId) => `vibenote.voiceConsent.${userId ?? 0}`
/** 녹음 길이 상한(초). 서버 speech.max-seconds와 같다 (AC59). */
export const MAX_SECONDS = 180
</script>

<script setup>
// FR-1e 말하기 방 음성 답 (AC58·AC59·AC61·AC65). "음성으로 답하기"를 처음 누르면 OpenAI 전송·삭제 고지와 동의를 묻고,
// 동의하면 녹음한다. 끝내거나 3분이 되면 받아쓰기 API로 보내고 받아쓴 글·길이·전달력(말 속도·긴 침묵·군말)을
// `transcribed`로 부모에 넘긴다. 부모는 그 글을 고칠 수 있는 답 칸에 넣고 source=VOICE로 보낸다 (AC60).
// 마이크가 실제로 켜진 뒤에만 "녹음 중"으로 바꾸고(첫마디가 잘리지 않게), 녹음하는 동안 소리 크기를 막대로 보인다.
// 끝까지 소리가 없었으면 보내지 않는다: 받아쓰기 모델은 조용한 녹음에서 하지 않은 말을 지어낼 수 있다 (UX-17).
// 전송이 실패하면 녹음을 이 화면 메모리에만 두고 "다시 보내기"를 보인다. 새로 녹음하거나 화면을 떠나면 사라지므로,
// 녹음 중·보내는 중·보내지 못한 녹음이 있는 동안 `busy`를 알려 부모가 떠나기 전에 묻게 한다.
// 침묵은 AudioContext로 0.1초마다 소리 크기를 재서 센다(없으면 null). 녹음을 못 하는 브라우저에서는 그리지 않는다 (AC65).
import { Mic } from 'lucide-vue-next'
import { computed, onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { getActivePinia } from 'pinia'
import { transcribeAnswer } from '@/api/interviews'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import { countLongPauses, deliveryOf } from '@/components/interview/voice/delivery'

const props = defineProps({
  /** 면접 질문 id. transcribe를 주면 쓰지 않는다 */
  questionId: { type: Number, default: null },
  /** 받아쓰기 호출 (blob, 초) => Promise. 없으면 면접 질문의 받아쓰기 (UX-17 AC32 흐름 "내 말로") */
  transcribe: { type: Function, default: null },
  /** 녹음 버튼을 주 버튼(주황)으로. 답 칸이 비어 말하기가 지금 할 일일 때 */
  prominent: { type: Boolean, default: false },
  /** 녹음 버튼 글자 */
  label: { type: String, default: '음성으로 답하기' },
  /** 부모가 답을 보내는 중이거나 피드백을 기다리는 중이면 막는다 */
  disabled: { type: Boolean, default: false },
  /** 이 질문이 지금 보이는가. 한 문제씩 보기에서 다른 질문으로 넘어가 숨겨지면 녹음·동의 묻기를 취소한다 (FR-1f Codex P2) */
  active: { type: Boolean, default: true },
})

// started: 녹음 버튼을 눌러 시작함(부모가 그때 답 칸을 기억해 받아쓰기 도착 때 그 사이 고친 글을 지킨다, Codex 리뷰)
const emit = defineEmits(['started', 'transcribed', 'busy', 'working'])

const auth = getActivePinia() ? useAuthStore() : null
const memberConsentKey = () => consentKey(auth?.user?.id)

const SAMPLE_MS = 100
/** 이보다 작은 소리 크기(RMS, 0~1)는 침묵으로 본다 */
const SILENCE_RMS = 0.02
/** 녹음 내내 이보다 작으면 마이크에 아무 소리도 들어오지 않은 것으로 본다 */
const NO_SOUND_RMS = 0.004
/** 이 시간(초) 동안 목소리가 한 번도 없으면 마이크를 보라고 알린다 */
const QUIET_AFTER = 3
/** 소리 막대마다 소리 크기를 얼마나 따르는지 (가운데가 높다) */
const BARS = [0.35, 0.6, 0.85, 0.7, 1, 0.75, 0.95, 0.55, 0.8, 0.45, 0.3]

const supported =
  typeof window !== 'undefined' &&
  typeof globalThis.MediaRecorder === 'function' &&
  typeof navigator?.mediaDevices?.getUserMedia === 'function'

/** idle | consent | opening(마이크 켜는 중) | recording | sending */
const state = ref('idle')
const error = ref('')
/** 보내지 못한 녹음 { blob, seconds, longPauses }. 메모리에만 둔다 */
const unsent = shallowRef(null)
const elapsed = ref(0)
/** 지금 소리 크기 0~1. 잴 수 없으면 null */
const level = ref(null)
const heard = ref(false)
const quiet = computed(() => level.value != null && !heard.value && elapsed.value >= QUIET_AFTER)
let loudest = 0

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
    return localStorage.getItem(memberConsentKey()) === '1'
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
    localStorage.setItem(memberConsentKey(), '1')
  } catch {
    // 저장소를 못 쓰면 이번만 동의한 것으로 본다
  }
  start()
}

function cancelConsent() {
  state.value = 'idle'
}

async function start() {
  state.value = 'opening'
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
  unsent.value = null
  state.value = 'recording'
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
  level.value = null
  heard.value = false
  loudest = 0
  if (!Context) return
  try {
    audioContext = new Context()
    audioContext.resume?.()?.catch?.(() => {})
    const analyser = audioContext.createAnalyser()
    analyser.fftSize = 2048
    audioContext.createMediaStreamSource(stream).connect(analyser)
    const buffer = new Uint8Array(analyser.fftSize)
    frames = []
    sampler = setInterval(() => {
      // 브라우저가 소리 재기를 멈춰 두면 0만 나온다. 그때는 조용하다고 판단하지 않는다
      if (audioContext?.state && audioContext.state !== 'running') return
      analyser.getByteTimeDomainData(buffer)
      let sum = 0
      for (const v of buffer) sum += ((v - 128) / 128) ** 2
      const rms = Math.sqrt(sum / buffer.length)
      loudest = Math.max(loudest, rms)
      level.value = Math.min(1, rms * 6)
      if (rms >= SILENCE_RMS) heard.value = true
      frames.push(rms >= SILENCE_RMS)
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
  const longPauses = frames?.length ? countLongPauses(frames, SAMPLE_MS) : null
  const noSound = frames?.length > 0 && loudest < NO_SOUND_RMS
  const type = recorder?.mimeType || chunks[0]?.type || 'audio/webm'
  const blob = new Blob(chunks, { type })
  release()
  recorder = null
  chunks = []
  if (discarded) {
    state.value = 'idle'
    return
  }
  if (seconds < 1 || noSound) {
    state.value = 'idle'
    error.value = noSound
      ? '녹음에 소리가 들어오지 않았어요. 마이크가 꺼져 있거나 다른 마이크가 골라져 있는지 확인해 주세요.'
      : '녹음이 너무 짧아요. 다시 눌러 말해 주세요.'
    return
  }
  await send({ blob, seconds: Math.max(0.1, seconds), longPauses })
}

async function send(clip) {
  const { blob, seconds, longPauses } = clip
  error.value = ''
  state.value = 'sending'
  try {
    const result = await (props.transcribe
      ? props.transcribe(blob, seconds)
      : transcribeAnswer(props.questionId, blob, seconds))
    unsent.value = null
    const duration = result.durationSeconds ?? seconds
    if (!result.text?.trim()) {
      error.value = '알아들은 말이 없어요. 마이크에 조금 더 가까이 대고 다시 말해 주세요.'
    }
    emit('transcribed', {
      text: result.text ?? '',
      sample: result.sample === true,
      durationSeconds: duration,
      delivery: deliveryOf(result.text ?? '', duration, longPauses),
    })
  } catch (e) {
    unsent.value = clip
    error.value = errorMessage(e)
  } finally {
    state.value = 'idle'
  }
}

const working = computed(() => ['recording', 'sending'].includes(state.value))
const busy = computed(() => working.value || unsent.value !== null)
watch(busy, (now) => emit('busy', now), { flush: 'sync' })
// 보내지 못한 녹음만 남았을 때는 거짓이다: 글로 쓴 답까지 막지 않게 부모가 이 값을 본다
watch(working, (now) => emit('working', now), { flush: 'sync' })

// FR-1f Codex P2: 카드는 v-show로 숨겨질 뿐 언마운트되지 않는다. 숨겨진 질문의 마이크가 켜진 채 3분 뒤 전송되지 않게 버린다
watch(
  () => props.active,
  (active) => {
    if (active) return
    if (state.value === 'consent') cancelConsent()
    else if (['opening', 'recording'].includes(state.value)) discard()
  },
)

onBeforeUnmount(() => {
  if (working.value) emit('working', false)
  if (busy.value) emit('busy', false)
  unmounted = true
  discarded = true
  if (recorder?.state === 'recording') recorder.stop()
  release()
})
</script>

<template>
  <div
    v-if="supported"
    class="flex min-w-0 flex-col gap-2"
    :class="state !== 'idle' || error ? 'basis-full' : ''"
    data-voice
    :data-voice-state="state"
  >
    <div v-if="state === 'idle'" class="flex flex-wrap items-center gap-2">
      <BaseButton
        v-if="unsent"
        :disabled="disabled"
        data-action="voice-resend"
        @click="send(unsent)"
      >
        녹음 다시 보내기
      </BaseButton>
      <BaseButton
        :variant="prominent && !unsent ? 'primary' : 'secondary'"
        title="3분 안에 말하면 글로 받아써 드려요"
        :disabled="disabled"
        data-action="voice-start"
        @click="begin"
      >
        <Mic class="size-5.5" aria-hidden="true" />{{ unsent ? '새로 녹음하기' : label }}
      </BaseButton>
    </div>

    <div
      v-else-if="state === 'consent'"
      class="motion-drop flex flex-col gap-3 rounded-sm bg-code-bg p-5"
      role="group"
      aria-labelledby="voice-consent-title"
      data-voice-consent
    >
      <p id="voice-consent-title" class="m-0 font-bold">녹음하기 전에 확인해 주세요</p>
      <p class="m-0 text-sm" data-role="consent-notice">
        음성은 받아쓰기를 위해 OpenAI로 보내져요. 이름을 정확히 적도록 코드 이름도 함께 보내요.
        왜이코드 서버에는 음성을 저장하지 않고 받아쓴 글만 답으로 남아요. OpenAI는 자체 정책에 따라
        남용 감시를 위해 최대 30일 보관할 수 있어요.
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

    <div
      v-else-if="state === 'opening'"
      class="flex min-h-44 flex-col items-center justify-center gap-3 rounded-sm bg-code-bg p-5 text-center"
    >
      <span class="text-lg font-bold" role="status" data-voice-opening
        >마이크를 켜는 중이에요. 아직 말하지 마세요</span
      >
      <BaseButton variant="ghost" size="sm" data-action="voice-discard" @click="discard">
        취소
      </BaseButton>
    </div>

    <!-- UX-18: 녹음 중은 멀리서도 보이게 크게. 막대는 실제 소리 크기를 따라 움직인다 -->
    <div
      v-else-if="state === 'recording'"
      class="flex min-h-44 flex-col items-center justify-center gap-3 rounded-sm border-3 border-way bg-way-soft p-5 text-center"
    >
      <span
        v-if="level != null"
        class="flex h-12 items-center gap-1.5"
        aria-hidden="true"
        data-voice-level
        ><span
          v-for="(share, i) in BARS"
          :key="i"
          class="w-2 rounded-full bg-danger transition-[height] duration-100 motion-reduce:transition-none"
          :style="{ height: `${Math.round(8 + 40 * share * level)}px` }"
      /></span>
      <span class="flex flex-wrap items-baseline justify-center gap-x-4 text-lg font-bold">
        <span role="status"
          ><span class="text-danger" aria-hidden="true">●</span> 녹음 중 · 지금 말하세요</span
        >
        <span class="font-num" role="timer" data-voice-elapsed>{{ elapsedLabel }}</span>
      </span>
      <div class="flex flex-wrap items-center justify-center gap-2">
        <BaseButton data-action="voice-stop" @click="stop">녹음 끝내기</BaseButton>
        <BaseButton variant="ghost" data-action="voice-discard" @click="discard">취소</BaseButton>
      </div>
      <p v-if="quiet" class="m-0 font-semibold text-warning" role="status" data-voice-quiet>
        목소리가 잘 안 들려요. 마이크가 켜져 있는지 확인해 주세요.
      </p>
    </div>

    <p
      v-else
      class="m-0 flex min-h-44 items-center justify-center rounded-sm bg-code-bg p-5 text-lg font-bold"
      role="status"
      data-voice-sending
    >
      받아쓰는 중…
    </p>

    <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-error="voice">{{ error }}</p>
    <p v-if="state === 'idle' && unsent" class="m-0 text-sm text-text-muted" data-voice-unsent>
      녹음은 이 화면에만 남아 있어요. 떠나거나 새로 녹음하면 사라져요.
    </p>
  </div>
</template>
