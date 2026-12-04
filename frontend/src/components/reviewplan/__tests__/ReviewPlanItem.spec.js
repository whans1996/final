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

describe('ReviewPlanItem 사유 배지 (I-1b AC15)', () => {
  it.each([
    ['WRONG', '오답', 'danger'],
    ['WISH', '찜', 'warning'],
    ['MANUAL', '직접', 'primary'],
    ['INTERVIEW', '면접', 'info'],
    ['NCS', '능력단위', 'success'], // K-2b AC13
  ])('AC15 사유 %s는 "%s" 배지이고 사유마다 다른 색(%s)이다', (reason, label, tone) => {
    const wrapper = mountItem({ item: item({ reason }) })
    const badge = wrapper.get('[data-reason]')
    expect(badge.text()).toBe(label)
    expect(badge.attributes('data-reason')).toBe(reason)
    expect(badge.attributes('data-tone')).toBe(tone)
  })
})
