import { describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import ConceptFlowLine from '@/components/concept/ConceptFlowLine.vue'

function mountLine(props) {
  return mount(ConceptFlowLine, {
    props: { name: 'JWT', ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

describe('ConceptFlowLine (UC-8 L4)', () => {
  it('AC8 선수 → 이 개념 → 다음 순서로 보이고 학습함에는 ✓를 붙인다', () => {
    const wrapper = mountLine({
      prerequisites: [
        { id: 12, name: 'HTTP 헤더', learned: true },
        { id: 13, name: 'Base64', learned: false },
      ],
      nextConcepts: [{ id: 40, name: 'Spring Security 필터', learned: false }],
    })

    const line = wrapper.get('[data-role="concept-flow"]')
    // 간격은 gap으로 띄우므로 글자 순서만 본다
    expect(line.text().replace(/\s+/g, '')).toBe('먼저HTTP헤더✓·Base64→JWT→다음SpringSecurity필터')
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
    expect(
      mountLine({ nextConcepts: [{ id: 40, name: '다음 카드', learned: false }] })
        .get('[data-role="concept-flow"]')
        .text()
        .replace(/\s+/g, ''),
    ).toBe('JWT→다음다음카드')
    expect(mountLine({}).find('[data-role="concept-flow"]').exists()).toBe(false)
  })
})
