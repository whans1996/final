import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import VoiceAnswerRecorder, {
  consentKey,
  MAX_SECONDS,
} from '@/components/interview/voice/VoiceAnswerRecorder.vue'
import { transcribeAnswer } from '@/api/interviews'

vi.mock('@/api/interviews', () => ({ transcribeAnswer: vi.fn() }))

// FR-1e AC58·AC59·AC60·AC61·AC65: 녹음 동의 → 녹음 → 받아쓰기 → 고칠 글과 전달력을 부모에 넘긴다
const recorders = []
class FakeRecorder {
  constructor(stream) {
    this.stream = stream
    this.mimeType = 'audio/webm;codecs=opus'
    this.state = 'inactive'
    recorders.push(this)
  }
  start() {
    this.state = 'recording'
  }
  stop() {
    this.state = 'inactive'
    this.ondataavailable?.({ data: new Blob(['소리'], { type: this.mimeType }) })
    this.onstop?.()
  }
}

const track = { stop: vi.fn() }
const getUserMedia = vi.fn()

function mountRecorder() {
  return mount(VoiceAnswerRecorder, { props: { questionId: 7 } })
}

describe('VoiceAnswerRecorder (FR-1e)', () => {
  beforeEach(() => {
    recorders.length = 0
    localStorage.clear()
    vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval', 'setTimeout'] })
    vi.setSystemTime(new Date('2026-12-22T10:00:00+09:00'))
    getUserMedia.mockReset().mockResolvedValue({ getTracks: () => [track] })
    vi.stubGlobal('MediaRecorder', FakeRecorder)
    Object.defineProperty(navigator, 'mediaDevices', {
      value: { getUserMedia },
      configurable: true,
    })
    transcribeAnswer.mockReset()
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  it('AC58 처음 누르면 OpenAI 전송·삭제 고지와 동의를 먼저 묻고 동의 전에는 마이크를 열지 않는다', async () => {
    const wrapper = mountRecorder()

    await wrapper.find('[data-action="voice-start"]').trigger('click')

    const consent = wrapper.find('[data-voice-consent]')
    expect(consent.exists()).toBe(true)
    // PR 리뷰: OpenAI API는 남용 감시로 최대 30일 보관할 수 있어 "바로 지워진다"고 쓰지 않는다
    expect(consent.text()).toContain('음성은 받아쓰기를 위해 OpenAI로 보내져요')
    expect(consent.text()).toContain('왜이코드 서버에는 음성을 저장하지 않고')
    expect(consent.text()).toContain('최대 30일')
    expect(getUserMedia).not.toHaveBeenCalled()

    await wrapper.find('[data-action="voice-consent-cancel"]').trigger('click')
    expect(wrapper.find('[data-voice-consent]').exists()).toBe(false)
    expect(getUserMedia).not.toHaveBeenCalled()

    await wrapper.find('[data-action="voice-start"]').trigger('click')
    await wrapper.find('[data-action="voice-consent-agree"]').trigger('click')
    await flushPromises()

    expect(getUserMedia).toHaveBeenCalledWith({ audio: true })
    expect(recorders[0].state).toBe('recording')
    expect(localStorage.getItem(consentKey())).toBe('1')
    expect(wrapper.find('[data-voice-state="recording"]').exists()).toBe(true)
  })

  it('AC58 한 번 동의했으면 바로 녹음한다', async () => {
    localStorage.setItem(consentKey(), '1')
    const wrapper = mountRecorder()

    await wrapper.find('[data-action="voice-start"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-voice-consent]').exists()).toBe(false)
    expect(recorders[0].state).toBe('recording')
    // 부모가 이때의 답 칸을 기억한다 (받아쓰는 동안 고친 글 지키기, Codex 리뷰)
    expect(wrapper.emitted('started')).toHaveLength(1)
  })

  it('AC59 AC60 AC61 녹음을 끝내면 받아쓰고 글·길이·전달력을 알린다', async () => {
    localStorage.setItem(consentKey(), '1')
    transcribeAnswer.mockResolvedValue({
      text: '음 컨트롤러가 이제 서비스를 부릅니다',
      durationSeconds: null,
    })
    const wrapper = mountRecorder()
    await wrapper.find('[data-action="voice-start"]').trigger('click')
    await flushPromises()

    vi.advanceTimersByTime(30_000)
    await wrapper.find('[data-action="voice-stop"]').trigger('click')
    await flushPromises()

    expect(transcribeAnswer).toHaveBeenCalledTimes(1)
    const [questionId, blob, seconds] = transcribeAnswer.mock.calls[0]
    expect(questionId).toBe(7)
    expect(blob.type).toBe('audio/webm;codecs=opus')
    expect(seconds).toBe(30)
    expect(track.stop).toHaveBeenCalled()

    const [payload] = wrapper.emitted('transcribed')[0]
    expect(payload.text).toBe('음 컨트롤러가 이제 서비스를 부릅니다')
    expect(payload.durationSeconds).toBe(30)
    // 음절 16개 / 0.5분 = 32, 군말 "음"·"이제" 2개
    expect(payload.delivery).toEqual({ syllablesPerMinute: 32, longPauses: null, fillers: 2 })
  })

  it('AC59 3분이 되면 저절로 멈추고 받아쓴다', async () => {
    localStorage.setItem(consentKey(), '1')
    transcribeAnswer.mockResolvedValue({ text: '긴 답', durationSeconds: 180 })
    const wrapper = mountRecorder()
    await wrapper.find('[data-action="voice-start"]').trigger('click')
    await flushPromises()

    vi.advanceTimersByTime(MAX_SECONDS * 1000)
    await flushPromises()

    expect(transcribeAnswer).toHaveBeenCalledTimes(1)
    expect(transcribeAnswer.mock.calls[0][2]).toBe(180)
  })

  it('AC62 받아쓰기 한도·실패는 서버 문구를 보이고 다시 녹음할 수 있다', async () => {
    localStorage.setItem(consentKey(), '1')
    transcribeAnswer.mockRejectedValue({
      response: {
        data: { code: 'SPEECH_429', message: '오늘 음성 받아쓰기 횟수(20회)를 모두 썼습니다.' },
      },
    })
    const wrapper = mountRecorder()
    await wrapper.find('[data-action="voice-start"]').trigger('click')
    await flushPromises()
    vi.advanceTimersByTime(5_000)
    await wrapper.find('[data-action="voice-stop"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="voice"]').text()).toContain('20회')
    expect(wrapper.emitted('transcribed')).toBeUndefined()
    expect(wrapper.find('[data-action="voice-start"]').exists()).toBe(true)
  })

  it('AC58 마이크를 막으면 글로 답하라고 알린다', async () => {
    localStorage.setItem(consentKey(), '1')
    getUserMedia.mockRejectedValue(new Error('NotAllowedError'))
    const wrapper = mountRecorder()

    await wrapper.find('[data-action="voice-start"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="voice"]').text()).toContain('마이크')
    expect(recorders).toHaveLength(0)
  })

  it('AC65 녹음을 못 하는 브라우저에서는 음성 버튼을 숨긴다', () => {
    vi.stubGlobal('MediaRecorder', undefined)
    const wrapper = mountRecorder()

    expect(wrapper.find('[data-action="voice-start"]').exists()).toBe(false)
  })
  it('AC58 마이크 권한을 기다리는 사이 화면을 떠나면 녹음을 시작하지 않고 마이크를 끈다', async () => {
    localStorage.setItem(consentKey(), '1')
    let grant
    getUserMedia.mockReturnValue(new Promise((resolve) => (grant = resolve)))
    track.stop.mockClear()
    const wrapper = mountRecorder()
    await wrapper.find('[data-action="voice-start"]').trigger('click')
    wrapper.unmount()
    grant({ getTracks: () => [track] })
    await flushPromises()
    expect(recorders).toHaveLength(0)
    expect(track.stop).toHaveBeenCalled()
    vi.advanceTimersByTime((MAX_SECONDS + 1) * 1000)
    await flushPromises()
    expect(transcribeAnswer).not.toHaveBeenCalled()
  })

  it('AC58 마이크 권한을 기다리는 사이 취소하면 권한을 허용해도 녹음·전송하지 않는다 (Codex 리뷰)', async () => {
    localStorage.setItem(consentKey(), '1')
    let grant
    getUserMedia.mockReturnValue(new Promise((resolve) => (grant = resolve)))
    track.stop.mockClear()
    const wrapper = mountRecorder()
    await wrapper.find('[data-action="voice-start"]').trigger('click')
    await wrapper.find('[data-action="voice-discard"]').trigger('click')
    expect(wrapper.find('[data-voice]').attributes('data-voice-state')).toBe('idle')

    grant({ getTracks: () => [track] })
    await flushPromises()
    vi.advanceTimersByTime((MAX_SECONDS + 1) * 1000)
    await flushPromises()

    expect(recorders).toHaveLength(0)
    expect(track.stop).toHaveBeenCalled()
    expect(transcribeAnswer).not.toHaveBeenCalled()
    expect(wrapper.find('[data-voice]').attributes('data-voice-state')).toBe('idle')
  })

  it('UX17 마이크가 켜지기 전에는 "녹음 중"이라고 하지 않는다 (첫마디가 잘리지 않게)', async () => {
    localStorage.setItem(consentKey(), '1')
    let grant
    getUserMedia.mockReturnValue(new Promise((resolve) => (grant = resolve)))
    const wrapper = mountRecorder()
    await wrapper.find('[data-action="voice-start"]').trigger('click')

    expect(wrapper.find('[data-voice-opening]').exists()).toBe(true)
    expect(wrapper.text()).not.toContain('녹음 중')

    grant({ getTracks: () => [track] })
    await flushPromises()
    expect(wrapper.text()).toContain('녹음 중')
  })

  // rms: 마이크 소리 크기 0~1
  function stubAudio(rms, state = 'running') {
    vi.stubGlobal(
      'AudioContext',
      class {
        state = state
        resume = () => Promise.resolve()
        close = () => Promise.resolve()
        createMediaStreamSource = () => ({ connect: () => {} })
        createAnalyser = () => ({
          getByteTimeDomainData: (buffer) => buffer.fill(128 + Math.round(rms * 128)),
        })
      },
    )
  }
  async function record(ms) {
    localStorage.setItem(consentKey(), '1')
    transcribeAnswer.mockResolvedValue({ text: '답', durationSeconds: 5, sample: true })
    const wrapper = mountRecorder()
    await wrapper.find('[data-action="voice-start"]').trigger('click')
    await flushPromises()
    vi.advanceTimersByTime(ms)
    await flushPromises()
    return wrapper
  }

  it('UX17 소리가 하나도 없으면 녹음 중에 알리고, 끝내도 보내지 않는다', async () => {
    stubAudio(0)
    const wrapper = await record(5_000)
    expect(wrapper.find('[data-voice-quiet]').exists()).toBe(true)

    await wrapper.find('[data-action="voice-stop"]').trigger('click')
    await flushPromises()

    expect(transcribeAnswer).not.toHaveBeenCalled()
    expect(wrapper.find('[data-error="voice"]').text()).toContain('소리가 들어오지 않았어요')
  })

  it('UX17 목소리가 들리면 소리 막대를 보이고 보낸다. 브라우저가 소리 재기를 멈춰 두면 조용하다고 보지 않는다', async () => {
    stubAudio(0.1)
    const loud = await record(5_000)
    expect(loud.find('[data-voice-level]').exists()).toBe(true)
    expect(loud.find('[data-voice-quiet]').exists()).toBe(false)
    await loud.find('[data-action="voice-stop"]').trigger('click')
    await flushPromises()
    expect(loud.emitted('transcribed')[0][0].sample).toBe(true)

    stubAudio(0, 'suspended')
    const paused = await record(5_000)
    await paused.find('[data-action="voice-stop"]').trigger('click')
    await flushPromises()
    expect(transcribeAnswer).toHaveBeenCalledTimes(2)
  })
})

describe('VoiceAnswerRecorder 다시 보내기·회원별 동의 (화면 점검 3·9)', () => {
  beforeEach(() => {
    recorders.length = 0
    localStorage.clear()
    vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval', 'setTimeout'] })
    getUserMedia.mockReset().mockResolvedValue({ getTracks: () => [track] })
    vi.stubGlobal('MediaRecorder', FakeRecorder)
    Object.defineProperty(navigator, 'mediaDevices', {
      value: { getUserMedia },
      configurable: true,
    })
    transcribeAnswer.mockReset()
  })
  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
    setActivePinia(undefined)
  })

  async function recordFor(wrapper, ms = 5_000) {
    await wrapper.get('[data-action="voice-start"]').trigger('click')
    await flushPromises()
    vi.advanceTimersByTime(ms)
    await wrapper.get('[data-action="voice-stop"]').trigger('click')
    await flushPromises()
  }

  it('점검3 전송이 실패하면 녹음을 메모리에 두고 "다시 보내기"로 같은 녹음을 보낸다', async () => {
    localStorage.setItem(consentKey(), '1')
    transcribeAnswer.mockRejectedValueOnce(new Error('Network Error'))
    const wrapper = mountRecorder()
    await recordFor(wrapper)
    const stored = JSON.stringify([{ ...localStorage }, { ...sessionStorage }])

    transcribeAnswer.mockResolvedValue({ text: '다시 보낸 답', durationSeconds: 5 })
    await wrapper.get('[data-action="voice-resend"]').trigger('click')
    await flushPromises()

    const [first, second] = transcribeAnswer.mock.calls
    expect(second[1]).toBe(first[1])
    expect(second[2]).toBe(first[2])
    expect(wrapper.emitted('transcribed')[0][0].text).toBe('다시 보낸 답')
    expect(wrapper.find('[data-action="voice-resend"]').exists()).toBe(false)
    expect(wrapper.find('[data-error="voice"]').exists()).toBe(false)
    // 녹음은 브라우저 저장소에 남기지 않는다
    expect(JSON.stringify([{ ...localStorage }, { ...sessionStorage }])).toBe(stored)
  })

  it('점검3 새로 녹음하면 보내지 못한 녹음은 버린다', async () => {
    localStorage.setItem(consentKey(), '1')
    transcribeAnswer.mockRejectedValueOnce(new Error('Network Error'))
    const wrapper = mountRecorder()
    await recordFor(wrapper)
    transcribeAnswer.mockResolvedValue({ text: '새 녹음', durationSeconds: 8 })
    await recordFor(wrapper, 8_000)
    expect(transcribeAnswer.mock.calls[1][2]).toBe(8)
    expect(wrapper.find('[data-action="voice-resend"]').exists()).toBe(false)
  })

  it('점검3 녹음 중·보내는 중·보내지 못한 녹음이 있는 동안 busy를 알린다', async () => {
    localStorage.setItem(consentKey(), '1')
    transcribeAnswer.mockRejectedValueOnce(new Error('Network Error'))
    const wrapper = mountRecorder()
    const busy = () => wrapper.emitted('busy')?.at(-1)?.[0]
    await wrapper.get('[data-action="voice-start"]').trigger('click')
    await flushPromises()
    expect(busy()).toBe(true)
    vi.advanceTimersByTime(5_000)
    await wrapper.get('[data-action="voice-stop"]').trigger('click')
    await flushPromises()
    expect(busy()).toBe(true)
    // 보내지 못한 녹음만 남았으면 일하는 중은 아니다 (UX-17 AC32: 글로 쓴 답을 막지 않는다)
    expect(wrapper.emitted('working').at(-1)[0]).toBe(false)
    transcribeAnswer.mockResolvedValue({ text: '답', durationSeconds: 5 })
    await wrapper.get('[data-action="voice-resend"]').trigger('click')
    await flushPromises()
    expect(busy()).toBe(false)
  })

  it('점검9 동의는 회원마다 따로 기억한다', async () => {
    setActivePinia(createPinia())
    const login = (id) =>
      useAuthStore().setSession({
        accessToken: 'a',
        user: { id, nickname: 'n', level: 'BEGINNER', role: 'USER' },
      })
    login(1)
    const first = mountRecorder()
    await first.get('[data-action="voice-start"]').trigger('click')
    await first.get('[data-action="voice-consent-agree"]').trigger('click')
    await flushPromises()
    first.unmount()

    login(2)
    const second = mountRecorder()
    await second.get('[data-action="voice-start"]').trigger('click')
    expect(second.find('[data-voice-consent]').exists()).toBe(true)
    second.unmount()

    login(1)
    const again = mountRecorder()
    await again.get('[data-action="voice-start"]').trigger('click')
    await flushPromises()
    expect(again.find('[data-voice-consent]').exists()).toBe(false)
    again.unmount()
  })
})
