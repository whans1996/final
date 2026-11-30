import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import ReviewPlanItem from '@/components/reviewplan/ReviewPlanItem.vue'

function item(partial = {}) {
  return {
    id: 4,
    planDate: '2026-11-20',
    status: 'DONE',
    reason: 'WRONG',
    doneAt: '2026-11-20T10:00:00+09:00',
    doneVia: 'CHECK',
    quizRequired: false,
    concept: { id: 104, name: '카드4' },
    ...partial,
  }
}

const wrappers = []
function mountItem(props) {
  const wrapper = mount(ReviewPlanItem, {
    props: { item: item(), checked: true, ...props },
    global: { stubs: { ConceptCard: true, RouterLink: RouterLinkStub } },
  })
  wrappers.push(wrapper)
  return wrapper
}

async function advance(wrapper, ms) {
  vi.advanceTimersByTime(ms)
  await wrapper.vm.$nextTick()
}

const popOf = (wrapper, selector) =>
  wrapper.get(selector).element.closest('[data-pop]')?.getAttribute('data-pop') ?? null

beforeEach(() => {
  vi.useFakeTimers()
})

afterEach(() => {
  while (wrappers.length) wrappers.pop().unmount()
  vi.useRealTimers()
})

describe('ReviewPlanItem 체크 튀기 (U-1c AC7)', () => {
  it('AC7 pop이 없으면 체크·학습 상태 줄이 튀지 않는다', async () => {
    const wrapper = mountItem({})
    await advance(wrapper, 1000)
    expect(wrapper.find('[data-pop]').exists()).toBe(false)
    expect(wrapper.get('[data-learn-state]').text()).toBe('학습함')
  })

  it('AC7 pop 키가 생기면 체크 표시와 학습 상태 줄이 한 번 튄다', async () => {
    const wrapper = mountItem({})
    await wrapper.setProps({ pop: 1 })
    await advance(wrapper, 0)

    expect(popOf(wrapper, 'input[type="checkbox"]')).toBe('on')
    expect(popOf(wrapper, '[data-learn-state]')).toBe('on')
  })
})
