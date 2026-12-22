import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import VoiceAnswerRecorder, {
  CONSENT_KEY,
} from '@/components/interview/voice/VoiceAnswerRecorder.vue'
import { transcribeAnswer } from '@/api/interviews'

vi.mock('@/api/interviews', () => ({ transcribeAnswer: vi.fn() }))

// FR-1f Codex P2: 한 문제씩 보기에서 다른 질문으로 넘어가 카드가 숨겨지면(v-show, 언마운트 아님) 녹음을 버린다
const recorders = []
class FakeRecorder {
  constructor(stream) {
    this.stream = stream
    this.mimeType = 'audio/webm'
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

describe('VoiceAnswerRecorder 숨겨진 질문 (FR-1f Codex P2)', () => {
  beforeEach(() => {
    recorders.length = 0
    localStorage.clear()
    vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval', 'setTimeout'] })
    getUserMedia.mockReset().mockResolvedValue({ getTracks: () => [track] })
    track.stop.mockReset()
    vi.stubGlobal('MediaRecorder', FakeRecorder)
    Object.defineProperty(navigator, 'mediaDevices', {
      value: { getUserMedia },
      configurable: true,
    })
    vi.mocked(transcribeAnswer).mockReset()
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  it('AC59 녹음 중에 질문이 숨겨지면 마이크를 끄고 받아쓰기로 보내지 않는다', async () => {
    localStorage.setItem(CONSENT_KEY, '1')
    const wrapper = mount(VoiceAnswerRecorder, { props: { questionId: 7, active: true } })
    await wrapper.get('[data-action="voice-start"]').trigger('click')
    await flushPromises()
    expect(recorders[0].state).toBe('recording')

    await wrapper.setProps({ active: false })
    vi.advanceTimersByTime(200_000)
    await flushPromises()

    expect(recorders[0].state).toBe('inactive')
    expect(track.stop).toHaveBeenCalled()
    expect(transcribeAnswer).not.toHaveBeenCalled()
    expect(wrapper.emitted('transcribed')).toBeUndefined()
    expect(wrapper.get('[data-voice]').attributes('data-voice-state')).toBe('idle')
  })

  it('AC58 동의를 묻는 중에 숨겨지면 묻기를 닫는다', async () => {
    const wrapper = mount(VoiceAnswerRecorder, { props: { questionId: 7, active: true } })
    await wrapper.get('[data-action="voice-start"]').trigger('click')
    expect(wrapper.get('[data-voice]').attributes('data-voice-state')).toBe('consent')

    await wrapper.setProps({ active: false })

    expect(wrapper.get('[data-voice]').attributes('data-voice-state')).toBe('idle')
    expect(getUserMedia).not.toHaveBeenCalled()
  })
})
