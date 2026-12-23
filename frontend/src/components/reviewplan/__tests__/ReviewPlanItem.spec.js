import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import ReviewPlanItem from '@/components/reviewplan/ReviewPlanItem.vue'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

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

beforeEach(() => {
  vi.useFakeTimers()
})

afterEach(() => {
  while (wrappers.length) wrappers.pop().unmount()
  vi.useRealTimers()
})

describe('ReviewPlanItem 체크 ○·줄긋기 (NU-1f AC-F3, U-1c AC7 튀기를 대신함)', () => {
  const stroke = (wrapper) =>
    wrapper.get('[data-role="check"] [data-role="pen-stroke"]').attributes('style')

  it('NU1f AC-F3 체크하면 체크칸 둘레에 ○가 그려지고 DONE 줄에 줄이 그어진다', async () => {
    const wrapper = mountItem({ item: item({ status: 'TODO', doneAt: null }), checked: false })
    expect(stroke(wrapper)).toContain('stroke-dashoffset: 1')
    expect(stroke(wrapper)).not.toContain('vn-draw')
    expect(wrapper.find('[data-role="done-line"]').exists()).toBe(false)
    expect(wrapper.get('[data-role="plan-card"]').classes()).not.toContain(
      '[&_[data-field=name]]:line-through',
    )

    await wrapper.setProps({ checked: true, item: item(), pop: 1 })

    expect(stroke(wrapper)).toContain('vn-draw')
    expect(wrapper.get('[data-role="check"] svg').classes()).toContain('text-ok')
    expect(wrapper.get('[data-role="plan-card"]').classes()).toContain(
      '[&_[data-field=name]]:line-through',
    )
    const line = wrapper.get('[data-role="done-line"]')
    expect(line.attributes('aria-hidden')).toBe('true')
    expect(line.attributes('style')).toContain('vn-rail-fill')
  })

  it('NU1f AC-F3 AC-G5 U-1c AC7 처음 불러올 때 이미 DONE인 항목은 움직이지 않고 끝 상태로 보인다', () => {
    const wrapper = mountItem({})
    expect(stroke(wrapper)).toContain('stroke-dashoffset: 0')
    expect(stroke(wrapper)).not.toContain('vn-draw')
    expect(stroke(wrapper)).not.toContain('animation')
    expect(wrapper.get('[data-role="done-line"]').attributes('style') ?? '').not.toContain(
      'vn-rail-fill',
    )
  })

  it('NU1f AC-F3 체크하면 요청 중부터 ○를 그리고, 응답으로 pop이 와도 다시 마운트하지 않아 한 번만 그린다', async () => {
    const wrapper = mountItem({ item: item({ status: 'TODO', doneAt: null }), checked: false })

    // 요청 중(낙관적 체크): 아직 TODO, pop 없음
    await wrapper.setProps({ checked: true })
    expect(stroke(wrapper)).toContain('vn-draw')
    const pen = wrapper.get('[data-role="check"] [data-role="pen-stroke"]').element
    const drawing = stroke(wrapper)

    // 응답: DONE + pop. 같은 획이 그대로 이어서 그려진다 (새로 마운트하면 처음부터 다시 그린다)
    await wrapper.setProps({ item: item(), pop: 1 })
    expect(wrapper.get('[data-role="check"] [data-role="pen-stroke"]').element).toBe(pen)
    expect(stroke(wrapper)).toBe(drawing)
    expect(wrapper.get('[data-role="done-line"]').attributes('style')).toContain('vn-rail-fill')
  })

  it('NU1f AC-F3 체크를 풀면 ○와 줄이 사라진다', async () => {
    const wrapper = mountItem({})
    await wrapper.setProps({ checked: false, item: item({ status: 'TODO', doneAt: null }) })
    expect(stroke(wrapper)).toContain('stroke-dashoffset: 1')
    expect(wrapper.find('[data-role="done-line"]').exists()).toBe(false)
  })

  it('NU1f AC-G3 동작 줄이기면 ○와 아래 선이 끝 상태로 바로 보인다', () => {
    mockMatchMedia(REDUCED)
    try {
      const wrapper = mountItem({})
      expect(stroke(wrapper)).toContain('stroke-dashoffset: 0')
      expect(stroke(wrapper)).not.toContain('animation')
      expect(wrapper.get('[data-role="done-line"]').attributes('style')).toBeUndefined()
    } finally {
      restoreBrowserMocks()
    }
  })

  it('AC7 체크 표시·학습 상태 줄은 더 이상 튀지 않고 학습 상태 글은 그대로다', async () => {
    const wrapper = mountItem({})
    await wrapper.setProps({ pop: 1 })
    await advance(wrapper, 1000)
    expect(wrapper.find('[data-pop]').exists()).toBe(false)
    expect(wrapper.get('[data-learn-state]').text()).toBe('학습함')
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

describe('ReviewPlanItem 한 줄 행 (NU-3 AC26)', () => {
  it('AC26 계획 한 건은 체크·카드 이름 링크·사유 배지·평가하기·삭제가 한 줄이고 ConceptCard 전체는 없다', () => {
    const wrapper = mountItem({
      item: item({
        status: 'TODO',
        doneAt: null,
        concept: { id: 104, name: '카드4', summary: '요약' },
      }),
      checked: false,
      gradeLink: '/review?tab=today&plan=4',
    })
    const row = wrapper.get('[data-role="plan-row"]')
    expect(row.classes()).toContain('sm:flex-nowrap') // UX-17: 640 미만은 이름이 한 줄을 다 쓴다
    expect(row.find('[data-role="check"] input[type="checkbox"]').exists()).toBe(true)
    const name = row.get('[data-field="name"]')
    expect(name.text()).toBe('카드4')
    const nameLink = wrapper
      .findAllComponents(RouterLinkStub)
      .find((c) => c.attributes('data-field') === 'name')
    expect(nameLink.props('to')).toBe('/concepts/104')
    expect(row.get('[data-reason]').text()).toBe('오답')
    expect(row.get('[data-action="grade-plan"]').text()).toBe('평가하기')
    expect(row.get('[data-action="remove"]').text()).toBe('삭제')
    // 요약·평점·찜이 든 카드는 빠졌다
    expect(wrapper.findComponent({ name: 'ConceptCard' }).exists()).toBe(false)
    expect(wrapper.text()).not.toContain('요약')
  })

  it('AC26 DONE이면 카드 이름에 초록 가운뎃줄이 있고 학습 상태 줄·삭제 되돌리기는 그대로다', async () => {
    const wrapper = mountItem({})
    expect(wrapper.get('[data-role="plan-card"]').classes()).toContain(
      '[&_[data-field=name]]:line-through',
    )
    expect(wrapper.get('[data-learn-state]').text()).toBe('학습함')
    await wrapper.setProps({ deleted: true })
    expect(wrapper.get('[data-deleted]').text()).toContain('카드4 삭제했어요')
    expect(wrapper.find('[data-action="undo-remove"]').exists()).toBe(true)
  })
})
