import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import RewardBurst from '@/components/reward/RewardBurst.vue'
import { BURST_MS, BURST_PIECES } from '@/utils/reward'

function mockMotion(reduce) {
  window.matchMedia = vi.fn(() => ({
    matches: reduce,
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
  }))
}

const COLORS = ['bg-primary', 'bg-accent', 'bg-highlight', 'bg-success']

const wrappers = []
function mountBurst(props = {}) {
  const wrapper = mount(RewardBurst, { props: { random: () => 0.25, ...props } })
  wrappers.push(wrapper)
  return wrapper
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

describe('RewardBurst 색종이 (U-1c AC10·AC11)', () => {
  it('AC10 요청 전에는 아무것도 그리지 않는다', () => {
    const wrapper = mountBurst()
    expect(wrapper.find('[data-burst]').exists()).toBe(false)
  })

  it('AC10 fire()하면 조각 24개가 클릭·낭독을 막지 않는 고정 레이어에 나오고 1.2초 뒤 사라진다', async () => {
    const wrapper = mountBurst()
    wrapper.vm.fire()
    await wrapper.vm.$nextTick()

    const layer = wrapper.get('[data-burst]')
    expect(layer.attributes('aria-hidden')).toBe('true')
    expect(layer.classes()).toEqual(expect.arrayContaining(['fixed', 'pointer-events-none']))
    const pieces = wrapper.findAll('[data-piece]')
    expect(pieces).toHaveLength(BURST_PIECES)
    for (const piece of pieces) {
      expect(COLORS.filter((c) => piece.classes().includes(c))).toHaveLength(1)
    }

    vi.advanceTimersByTime(BURST_MS - 1)
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-burst]').exists()).toBe(true)
    vi.advanceTimersByTime(1)
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-burst]').exists()).toBe(false)
  })

  it('AC10 조각 위치·각도는 주입한 random으로 정해진다', async () => {
    const a = mountBurst({ random: () => 0.25 })
    const b = mountBurst({ random: () => 0.25 })
    const c = mountBurst({ random: () => 0.75 })
    for (const w of [a, b, c]) w.vm.fire()
    await a.vm.$nextTick()

    const style = (w) => w.findAll('[data-piece]')[3].attributes('style')
    expect(style(a)).toBe(style(b))
    expect(style(a)).not.toBe(style(c))
    expect(style(a)).toContain('--dx')
  })

  it('AC10 터지는 중에 다시 요청하면 새로 터뜨리지 않는다', async () => {
    const random = vi.fn(() => 0.5)
    const wrapper = mountBurst({ random })
    wrapper.vm.fire()
    await wrapper.vm.$nextTick()
    const calls = random.mock.calls.length

    vi.advanceTimersByTime(BURST_MS / 2)
    wrapper.vm.fire()
    await wrapper.vm.$nextTick()
    expect(random.mock.calls.length).toBe(calls)
    expect(wrapper.findAll('[data-piece]')).toHaveLength(BURST_PIECES)

    // 처음 요청의 시간에 맞춰 사라지고, 그 뒤에는 다시 터진다
    vi.advanceTimersByTime(BURST_MS / 2)
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-burst]').exists()).toBe(false)
    wrapper.vm.fire()
    await wrapper.vm.$nextTick()
    expect(wrapper.findAll('[data-piece]')).toHaveLength(BURST_PIECES)
  })

  it('AC10 화면을 떠나면 타이머를 지운다', async () => {
    const wrapper = mountBurst()
    wrapper.vm.fire()
    await wrapper.vm.$nextTick()
    expect(vi.getTimerCount()).toBe(1)

    wrappers.pop().unmount()
    expect(vi.getTimerCount()).toBe(0)
  })

  it('AC11 동작 줄이기면 색종이 DOM을 만들지 않는다', async () => {
    mockMotion(true)
    const wrapper = mountBurst()
    wrapper.vm.fire()
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-burst]').exists()).toBe(false)
    expect(vi.getTimerCount()).toBe(0)
  })
})
