// 챌린지 상세 진행 길 (NU-1h AC-H1 → UX-18 AC18, 시안 challenge)
import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ChallengeProgressPath from '@/components/challenge/ChallengeProgressPath.vue'

const mountPath = (props) => mount(ChallengeProgressPath, { props })
const labels = (wrapper) =>
  wrapper.findAll('[data-role="road-stop"]').map((s) => s.text().match(/^(출발|[\d,]+회)/)[0])

describe('ChallengeProgressPath (UX-18 AC18)', () => {
  it('UX18 AC18 progressbar "달성도" 속성과 "13 / 20회", 큰 길에 지난 정류장과 지금 자리·도착 문을 보인다', () => {
    const wrapper = mountPath({ progress: 13, goalValue: 20 })
    const bar = wrapper.find('[role="progressbar"]')
    expect(bar.attributes('aria-label')).toBe('달성도')
    expect(bar.attributes('aria-valuenow')).toBe('13')
    expect(bar.attributes('aria-valuemax')).toBe('20')
    expect(bar.attributes('aria-valuetext')).toBe('13 / 20회')
    // 그림은 장식이다
    expect(bar.element.firstElementChild.getAttribute('aria-hidden')).toBe('true')
    // 15회는 지금(13회)과 너무 붙어 뺀다
    expect(labels(wrapper)).toEqual(['출발', '5회', '10회', '13회'])
    const stops = wrapper.findAll('[data-role="road-stop"]')
    expect(stops.map((s) => s.attributes('data-known'))).toEqual(['true', 'true', 'true', 'true'])
    expect(stops[3].attributes('aria-current')).toBe('step')
    expect(wrapper.find('[data-role="remaining"]').text()).toBe('7번 남았어요.')
    expect(wrapper.text()).toContain('13 / 20회')
  })

  it('UX18 AC18 시작 전이면 출발에, 다 채우면 마지막 정류장에 서고 길 전체가 진하다', () => {
    const zero = mountPath({ progress: 0, goalValue: 10 })
    expect(zero.find('[data-way="road"]').attributes('data-at')).toBe('0')
    expect(labels(zero)).toEqual(['출발', '3회', '6회', '9회'])
    const full = mountPath({ progress: 10, goalValue: 10 })
    expect(full.find('[data-way="road"]').attributes('data-at')).toBe(
      String(labels(full).length - 1),
    )
    expect(labels(full)).not.toContain('10회')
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
})
