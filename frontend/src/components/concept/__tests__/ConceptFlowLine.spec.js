import { afterEach, describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import { nextTick } from 'vue'
import ConceptFlowLine from '@/components/concept/ConceptFlowLine.vue'
import {
  mockIntersectionObserver,
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

function mountLine(props) {
  return mount(ConceptFlowLine, {
    props: { name: 'JWT', ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

const BOTH = {
  prerequisites: [
    { id: 12, name: 'HTTP 헤더', learned: true },
    { id: 13, name: 'Base64', learned: false },
  ],
  nextConcepts: [{ id: 40, name: 'Spring Security 필터', learned: false }],
}

const squash = (text) => text.replace(/\s+/g, '')

describe('ConceptFlowLine (UC-8 L4)', () => {
  afterEach(restoreBrowserMocks)

  it('AC8 선수 → 이 개념 → 다음 순서로 보이고 학습함에는 ✓를 붙인다', () => {
    const wrapper = mountLine(BOTH)

    const line = wrapper.get('[data-role="concept-flow"]')
    // NU-1f: 세 칸(먼저 보면 좋은 카드 · 지금 카드 · 다음 카드)으로 바뀌었다. 글자 순서만 본다
    expect(squash(line.text())).toBe(
      '먼저보면좋은카드✓HTTP헤더(학습함)Base64지금카드JWT다음카드SpringSecurity필터',
    )
    expect(line.get('[data-action="prerequisite"]').text()).toContain('✓')
    expect(line.get('[aria-current="page"]').text()).toContain('JWT')
    const prereqs = wrapper.findAll('[data-action="prerequisite"]')
    expect(prereqs.map((l) => l.findComponent(RouterLinkStub).props('to'))).toEqual([
      '/concepts/12',
      '/concepts/13',
    ])
    expect(
      wrapper.get('[data-action="next-concept"]').findComponent(RouterLinkStub).props('to'),
    ).toBe('/concepts/40')
  })

  it('AC8 한쪽만 있으면 그쪽만, 둘 다 없으면 그리지 않는다', () => {
    const onlyNext = mountLine({ nextConcepts: [{ id: 40, name: '다음 카드', learned: false }] })
    expect(squash(onlyNext.get('[data-role="concept-flow"]').text())).toBe(
      '지금카드JWT다음카드다음카드',
    )
    // 없는 쪽은 길 조각도 그리지 않는다
    expect(onlyNext.findAll('[data-role="flow-seg"]')).toHaveLength(1)
    expect(mountLine({}).find('[data-role="concept-flow"]').exists()).toBe(false)
  })
})

// NU-1f AC-F1 · AC-G3 · AC-G5: 상세 화면의 대표 연출. 들어올 때 한 번 길을 그리고 빛 점 하나가 한 번 지나간다
describe('ConceptFlowLine (NU-1f 연출)', () => {
  afterEach(restoreBrowserMocks)

  it('NU1f AC-F1 화면에 들어오면 선수 → 지금 → 다음 길을 한 번 그리고 빛 점 하나가 한 번 지나간다', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const wrapper = mountLine(BOTH)
    await nextTick()

    // 들어오기 전: 길 조각은 비어 있고(scaleX 0) 빛 점이 없다
    const segs = () => wrapper.findAll('[data-role="flow-seg"] > i')
    expect(segs()).toHaveLength(2)
    expect(segs()[0].attributes('style')).toContain('scaleX(0)')
    expect(wrapper.find('[data-role="flow-dot"]').exists()).toBe(false)
    expect(wrapper.get('[data-role="concept-flow"]').attributes('data-motion')).toBe('idle')

    observers[0].emit(true)
    await nextTick()

    expect(wrapper.get('[data-role="concept-flow"]').attributes('data-motion')).toBe('play')
    // 앞 조각 → 지금 카드 → 뒤 조각 순서로 늦춰 그린다 (반복 없음)
    expect(segs()[0].attributes('style')).toMatch(/vn-rail-fill .*150ms/)
    expect(segs()[1].attributes('style')).toMatch(/vn-rail-fill .*950ms/)
    expect(wrapper.get('[data-role="flow-current"]').attributes('style')).toContain('vn-rail-pop')
    const dot = wrapper.get('[data-role="flow-dot"]')
    expect(dot.attributes('aria-hidden')).toBe('true')
    expect(dot.attributes('style')).toContain('vn-glow-once')
    expect(wrapper.html()).not.toMatch(/infinite/)

    // 빛 점은 한 번 지나가면 사라진다
    await dot.trigger('animationend')
    expect(wrapper.find('[data-role="flow-dot"]').exists()).toBe(false)
  })

  it('NU1f AC-G5 화면 밖으로 나갔다 들어와도 다시 그리지 않고 빛 점도 다시 오지 않는다', async () => {
    mockMatchMedia({})
    const observers = mockIntersectionObserver()
    const wrapper = mountLine(BOTH)
    await nextTick()
    observers[0].emit(true)
    await nextTick()
    await wrapper.get('[data-role="flow-dot"]').trigger('animationend')

    observers[0].emit(false)
    await nextTick()
    observers[0].emit(true)
    await nextTick()

    expect(wrapper.find('[data-role="flow-dot"]').exists()).toBe(false)
    expect(wrapper.get('[data-role="concept-flow"]').attributes('data-motion')).toBe('play')
  })

  it('NU1f AC-G3 동작 줄이기면 들어오기 전에도 길이 다 그려진 끝 상태이고 빛 점이 없다', async () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver() // 들어왔다는 알림이 없어도 끝 상태다
    const wrapper = mountLine(BOTH)
    await nextTick()

    expect(wrapper.get('[data-role="concept-flow"]').attributes('data-motion')).toBe('reduced')
    for (const seg of wrapper.findAll('[data-role="flow-seg"] > i')) {
      expect(seg.attributes('style') ?? '').not.toMatch(/animation|scaleX\(0\)/)
    }
    expect(wrapper.get('[data-role="flow-current"]').attributes('style') ?? '').not.toMatch(
      /animation|scale\(/,
    )
    expect(wrapper.find('[data-role="flow-dot"]').exists()).toBe(false)
  })
})
