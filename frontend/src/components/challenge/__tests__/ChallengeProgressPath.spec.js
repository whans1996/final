// 챌린지 상세 진행 길 (NU-1h AC-H1, 시안 Q-Social 챌린지 상세)
import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import ChallengeProgressPath from '@/components/challenge/ChallengeProgressPath.vue'
import {
  mockIntersectionObserver,
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

const mountPath = (props) => mount(ChallengeProgressPath, { props })

describe('ChallengeProgressPath (NU-1h AC-H1)', () => {
  afterEach(restoreBrowserMocks)

  it('NU1h AC-H1 progressbar "달성도" 속성과 "3 / 10회", 5번마다 정거장(지난 곳 채움)과 "n번 남았어요"', () => {
    const wrapper = mountPath({ progress: 13, goalValue: 20 })
    const bar = wrapper.find('[role="progressbar"]')
    expect(bar.attributes('aria-label')).toBe('달성도')
    expect(bar.attributes('aria-valuenow')).toBe('13')
    expect(bar.attributes('aria-valuemax')).toBe('20')
    expect(bar.find('svg').attributes('aria-hidden')).toBe('true')
    const stops = wrapper.findAll('[data-role="path-stop"]')
    expect(stops.map((s) => s.text())).toEqual(['5', '10', '15', '20'])
    expect(stops.map((s) => s.attributes('data-on'))).toEqual(['true', 'true', 'false', 'false'])
    expect(wrapper.find('[data-role="remaining"]').text()).toBe('7번 남았어요.')
    expect(wrapper.text()).toContain('13 / 20회')
  })

  it('NU1h AC-H1 남은 횟수가 0 이하거나 showRemaining이 거짓이면 "n번 남았어요"가 없다', () => {
    expect(
      mountPath({ progress: 10, goalValue: 10 }).find('[data-role="remaining"]').exists(),
    ).toBe(false)
    expect(
      mountPath({ progress: 3, goalValue: 10, showRemaining: false })
        .find('[data-role="remaining"]')
        .exists(),
    ).toBe(false)
  })

  it('NU1h AC-H1 화면에 들어오면 고리 → 지나온 선을 한 번 그린다', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const wrapper = mountPath({ progress: 3, goalValue: 10 })
    const hook = () => wrapper.find('[data-role="path-hook"]').attributes('style')
    expect(hook()).toContain('stroke-dashoffset: 1')
    await nextTick()
    observers.forEach((io) => io.emit(true))
    await nextTick()
    expect(hook()).toContain('vn-draw 600ms')
    expect(wrapper.find('[data-role="path-done"]').attributes('style')).toContain('vn-draw 1300ms')
  })

  it('NU1h AC-H1 동작 줄이기면 다 그린 채로 보인다', () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    const wrapper = mountPath({ progress: 3, goalValue: 10 })
    const hook = wrapper.find('[data-role="path-hook"]').attributes('style')
    expect(hook).toContain('stroke-dashoffset: 0')
    expect(hook).not.toContain('animation')
  })
})
