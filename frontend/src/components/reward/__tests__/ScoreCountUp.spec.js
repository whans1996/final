import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import ScoreCountUp from '@/components/reward/ScoreCountUp.vue'
import { COUNT_UP_MS } from '@/utils/reward'

function mockMotion(reduce) {
  window.matchMedia = vi.fn(() => ({
    matches: reduce,
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
  }))
}

const wrappers = []
function mountScore(props) {
  const wrapper = mount(ScoreCountUp, { props })
  wrappers.push(wrapper)
  return wrapper
}

async function advance(wrapper, ms) {
  vi.advanceTimersByTime(ms)
  await wrapper.vm.$nextTick()
}

beforeEach(() => {
  vi.useFakeTimers()
  mockMotion(false)
})

afterEach(() => {
  while (wrappers.length) wrappers.pop().unmount()
  delete window.matchMedia
  vi.useRealTimers()
})

describe('ScoreCountUp 점수 세어 올리기 (U-1c AC4·AC11)', () => {
  it('AC4 점수 요소는 처음부터 최종 값을 글자로 갖고, 세는 숫자는 aria-hidden 겹침으로 0부터 올라간다', async () => {
    const wrapper = mountScore({ score: 3, total: 4 })
    await wrapper.vm.$nextTick()

    expect(wrapper.get('[data-message="score"]').text()).toBe('3/4')
    const counter = wrapper.get('[data-count-up]')
    expect(counter.attributes('aria-hidden')).toBe('true')
    expect(counter.text()).toBe('0/4')

    await advance(wrapper, COUNT_UP_MS / 2)
    const middle = Number(wrapper.get('[data-count-up]').text().split('/')[0])
    expect(middle).toBeGreaterThan(0)
    expect(middle).toBeLessThanOrEqual(3)

    await advance(wrapper, COUNT_UP_MS)
    expect(wrapper.find('[data-count-up]').exists()).toBe(false)
    expect(wrapper.get('[data-message="score"]').classes()).not.toContain('opacity-0')
    expect(wrapper.get('[data-message="score"]').text()).toBe('3/4')
  })

  it('AC4 0점이면 세지 않고 바로 0이다', async () => {
    const wrapper = mountScore({ score: 0, total: 4 })
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-count-up]').exists()).toBe(false)
    expect(wrapper.get('[data-message="score"]').text()).toBe('0/4')
    expect(vi.getTimerCount()).toBe(0)
  })

  it('AC4 화면을 떠나면 애니메이션 프레임을 멈춘다', async () => {
    const wrapper = mountScore({ score: 2, total: 2 })
    await wrapper.vm.$nextTick()
    expect(vi.getTimerCount()).toBeGreaterThan(0)

    wrappers.pop().unmount()
    expect(vi.getTimerCount()).toBe(0)
  })

  it('AC11 동작 줄이기면 카운트업 없이 최종 점수다', async () => {
    mockMotion(true)
    const wrapper = mountScore({ score: 3, total: 4 })
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-count-up]').exists()).toBe(false)
    expect(wrapper.get('[data-message="score"]').text()).toBe('3/4')
  })
})
