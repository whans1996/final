import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ConceptDiagram from '@/components/concept/ConceptDiagram.vue'

describe('ConceptDiagram (UX-7 AC68)', () => {
  it('AC68 flowchart는 상자와 선을 그리고 aria-label에 선을 글로 적는다', () => {
    const w = mount(ConceptDiagram, {
      props: { source: 'flowchart LR\n  A[요청] -->|거름| B[필터] --> C[컨트롤러]', title: '필터' },
    })
    const svg = w.get('svg[data-kind="flow"]')
    expect(w.findAll('[data-diagram-node]')).toHaveLength(3)
    expect(w.findAll('[data-diagram-edge]')).toHaveLength(2)
    expect(svg.attributes('aria-label')).toBe('필터: 요청 → 필터 (거름). 필터 → 컨트롤러')
  })

  it('AC68 sequenceDiagram은 참가자 줄과 번호 붙은 메시지를 그린다', () => {
    const w = mount(ConceptDiagram, {
      props: {
        source: 'sequenceDiagram\n  participant B as 브라우저\n  B->>S: 요청\n  S-->>B: 응답',
      },
    })
    expect(w.findAll('[data-diagram-participant]')).toHaveLength(2)
    expect(w.findAll('[data-diagram-row="message"]').map((r) => r.text())).toEqual([
      '1. 요청',
      '2. 응답',
    ])
  })

  it('AC68 subgraph는 묶음 테두리와 이름을 그리고 소속을 읽어 준다 (PR #561 Codex)', () => {
    const w = mount(ConceptDiagram, {
      props: {
        title: '메모리',
        source: [
          'flowchart LR',
          '  subgraph A["스레드 A"]',
          '    S1[스택 A]',
          '  end',
          '  subgraph B["스레드 B"]',
          '    S2[스택 B]',
          '  end',
          '  S1 --> H[(힙)]',
          '  S2 --> H',
        ].join('\n'),
      },
    })
    const groups = w.findAll('[data-diagram-group]')
    expect(groups.map((g) => g.text())).toEqual(['스레드 A', '스레드 B'])
    const label = w.get('svg[data-kind="flow"]').attributes('aria-label')
    expect(label).toContain('스레드 A: 스택 A')
    expect(label).toContain('스레드 B: 스택 B')
    // 묶음 테두리는 그림 안에 있다
    const svg = w.get('svg')
    for (const g of groups) {
      const rect = g.get('rect')
      expect(Number(rect.attributes('y'))).toBeGreaterThanOrEqual(0)
      expect(Number(rect.attributes('x')) + Number(rect.attributes('width'))).toBeLessThanOrEqual(
        Number(svg.attributes('width')),
      )
    }
  })

  it('AC68 읽을 수 없는 그림은 원문을 접어 두고 그림을 그리지 않는다', () => {
    const w = mount(ConceptDiagram, { props: { source: 'pie\n  "a": 1' } })
    expect(w.find('svg').exists()).toBe(false)
    expect(w.get('[data-role="diagram-fallback"] pre').text()).toContain('pie')
  })
})
