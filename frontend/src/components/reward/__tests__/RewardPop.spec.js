import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import RewardPop from '@/components/reward/RewardPop.vue'
import { POP_MS } from '@/utils/reward'

function mockMotion(reduce) {
  window.matchMedia = vi.fn(() => ({
    matches: reduce,
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
  }))
}

const wrappers = []
function mountPop(props) {
  const wrapper = mount(RewardPop, { props, slots: { default: '<b data-inner>정답</b>' } })
  wrappers.push(wrapper)
  return wrapper
}

const popping = (w) => w.attributes('data-pop') === 'on'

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

describe('RewardPop 한 번 튀기 (U-1c AC5·AC7·AC11)', () => {
  it('AC5 play 키를 갖고 나타나면 delay 뒤 한 번 튀고 POP_MS 뒤 멈춘다', async () => {
    const wrapper = mountPop({ play: 1, delay: 160 })
    expect(wrapper.find('[data-inner]').text()).toBe('정답')
    expect(popping(wrapper)).toBe(false)

    await advance(wrapper, 160)
    expect(popping(wrapper)).toBe(true)
    await advance(wrapper, POP_MS)
    expect(popping(wrapper)).toBe(false)
  })

  it('AC7 play가 null이면 튀지 않고, 키가 바뀔 때만 튄다', async () => {
    const wrapper = mountPop({ play: null })
    await advance(wrapper, POP_MS * 2)
    expect(popping(wrapper)).toBe(false)

    await wrapper.setProps({ play: 'a' })
    await advance(wrapper, 0)
    expect(popping(wrapper)).toBe(true)
    await advance(wrapper, POP_MS)
    expect(popping(wrapper)).toBe(false)

    // 같은 키로 다시 그려도 튀지 않는다
    await wrapper.setProps({ play: 'a' })
    await advance(wrapper, 0)
    expect(popping(wrapper)).toBe(false)

    // null로 돌아가면 튀지 않고, 새 키면 다시 튄다
    await wrapper.setProps({ play: null })
    await advance(wrapper, 0)
    expect(popping(wrapper)).toBe(false)
    await wrapper.setProps({ play: 'b' })
    await advance(wrapper, 0)
    expect(popping(wrapper)).toBe(true)
  })

  it('AC5 화면을 떠나면 타이머를 지운다', async () => {
    mountPop({ play: 1, delay: 80 })
    expect(vi.getTimerCount()).toBe(1)
    wrappers.pop().unmount()
    expect(vi.getTimerCount()).toBe(0)
  })

  it('AC11 동작 줄이기면 튀지 않고 내용은 그대로다', async () => {
    mockMotion(true)
    const wrapper = mountPop({ play: 1 })
    await advance(wrapper, 0)
    expect(popping(wrapper)).toBe(false)
    expect(vi.getTimerCount()).toBe(0)
    expect(wrapper.find('[data-inner]').exists()).toBe(true)
  })
})
