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
    const rows = w.findAll('[data-diagram-row="message"]')
    expect(rows.map((r) => r.get('[data-part="no"]').text())).toEqual(['1', '2'])
    expect(rows.map((r) => r.get('[data-part="text"]').text())).toEqual(['요청', '응답'])
    expect(w.get('[data-role="diagram-guide"]').text()).toContain('점선은 돌려주기')
  })

  it('번호는 메시지만 세고, 문법 낱말(alt·else) 대신 쉬운 말을 보인다', () => {
    const w = mount(ConceptDiagram, {
      props: {
        source:
          'sequenceDiagram\n  A->>B: 부탁\n  alt 성공\n  B-->>A: 결과\n  else 실패\n  B-->>A: 오류\n  end',
      },
    })
    expect(w.findAll('[data-part="no"]').map((n) => n.text())).toEqual(['1', '2', '3'])
    expect(w.text()).toContain('갈림길: 성공')
    expect(w.text()).toContain('아니면: 실패')
    expect(w.text()).not.toMatch(/\balt\b/)
  })

  it('flowchart는 그림과 같은 번호로 길을 설명하고, 누르면 그 길만 진하게 남는다', async () => {
    const w = mount(ConceptDiagram, {
      props: { source: 'flowchart LR\n  A[요청] -->|거름| B[필터] --> C[컨트롤러]' },
    })
    const steps = w.findAll('[data-diagram-step]')
    expect(steps.map((s) => s.text().replace(/\s+/g, ' '))).toEqual([
      '1거름요청 →다음 필터',
      '2필터 →다음 컨트롤러',
    ])
    await steps[0].trigger('click')
    expect(steps[0].attributes('aria-pressed')).toBe('true')
    const edges = w.findAll('[data-diagram-edge]')
    expect(edges[0].classes()).not.toContain('opacity-25')
    expect(edges[1].classes()).toContain('opacity-25')
  })

  it('이름 붙은 길이 없는 그림은 같은 말을 되풀이하지 않는다', () => {
    const w = mount(ConceptDiagram, {
      props: { source: 'flowchart LR\n  A[하나] --> B[둘] --> C[셋]' },
    })
    expect(w.find('[data-role="diagram-steps"]').exists()).toBe(false)
    expect(w.get('[data-role="diagram-guide"]').text()).toContain('번호 순서대로')
  })

  it('카드 폭보다 긴 가로 그림은 세로로 세워 잘리지 않는다 (12-23 가독성 점검)', () => {
    const chain = (n) =>
      [
        'flowchart LR',
        ...Array.from({ length: n }, (_, i) => `  A${i}[상자 ${i}] --> A${i + 1}[상자 ${i + 1}]`),
      ].join('\n')
    const widthOf = (n) =>
      Number(
        mount(ConceptDiagram, { props: { title: '길', source: chain(n) } })
          .get('svg')
          .attributes('width'),
      )
    expect(widthOf(2)).toBeGreaterThan(400)
    expect(widthOf(5)).toBeLessThan(400)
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
