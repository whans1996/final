import { describe, expect, it } from 'vitest'
import { flowRanks, parseDiagram } from '@/utils/miniDiagram'

describe('miniDiagram (UX-7 AC67·AC70)', () => {
  it('AC67 flowchart: 노드 모양·선 글·점선·한 줄 연쇄·subgraph를 읽는다', () => {
    const d = parseDiagram(`flowchart LR
  %% 요청 흐름
  U((사용자)) -->|HTTP 요청| F[필터]
  F --> C["컨트롤러"] --> S{검사}
  S -.-> DB[(MySQL)]
  subgraph spring [스프링 안]
    C
  end
  style F fill:#fff`)
    expect(d.kind).toBe('flow')
    expect(d.direction).toBe('LR')
    expect(d.nodes.map((n) => [n.id, n.label, n.shape])).toEqual([
      ['U', '사용자', 'circle'],
      ['F', '필터', 'box'],
      ['C', '컨트롤러', 'box'],
      ['S', '검사', 'diamond'],
      ['DB', 'MySQL', 'db'],
    ])
    expect(d.edges).toEqual([
      { from: 'U', to: 'F', label: 'HTTP 요청', style: 'solid', arrow: true },
      { from: 'F', to: 'C', label: null, style: 'solid', arrow: true },
      { from: 'C', to: 'S', label: null, style: 'solid', arrow: true },
      { from: 'S', to: 'DB', label: null, style: 'dotted', arrow: true },
    ])
    expect(d.groups).toEqual([{ id: 'spring', label: '스프링 안' }])
  })

  it('AC67 "A -- 글 --> B" 형식의 선 글도 읽는다', () => {
    const d = parseDiagram('graph TD\n  A -- 만든다 --> B')
    expect(d.edges[0]).toMatchObject({ from: 'A', to: 'B', label: '만든다' })
  })

  it('AC67 sequenceDiagram: 참가자·메시지·점선 응답·메모·구간을 읽는다', () => {
    const d = parseDiagram(`sequenceDiagram
  participant B as 브라우저
  participant S as 서버
  B->>S: 로그인 요청
  alt 비밀번호 맞음
    S-->>B: 토큰
  else 틀림
    S-->>B: 401
  end
  Note over B,S: 토큰은 메모리에만`)
    expect(d.kind).toBe('sequence')
    expect(d.participants).toEqual([
      { id: 'B', label: '브라우저' },
      { id: 'S', label: '서버' },
    ])
    expect(d.items.filter((i) => i.type === 'message')).toEqual([
      { type: 'message', from: 'B', to: 'S', text: '로그인 요청', dashed: false },
      { type: 'message', from: 'S', to: 'B', text: '토큰', dashed: true },
      { type: 'message', from: 'S', to: 'B', text: '401', dashed: true },
    ])
    expect(d.items.at(-1)).toEqual({ type: 'note', over: ['B', 'S'], text: '토큰은 메모리에만' })
  })

  it('AC70 모르는 종류·읽을 수 없는 줄·짝 없는 end는 이유와 함께 error다', () => {
    expect(parseDiagram('pie\n  "a": 1').error).toContain('지원하는 그림 종류가 아니에요')
    expect(parseDiagram('flowchart LR\n  A ==>> B').error).toContain('2번 줄')
    expect(parseDiagram('sequenceDiagram\n  A->>B: x\n  end').error).toContain('짝이 없는 end')
    expect(parseDiagram('flowchart XY\n  A --> B').error).toContain('방향')
    expect(parseDiagram('').error).toBeTruthy()
  })

  it('AC68 flowRanks: 선을 따라 단계가 늘고, 돌아가는 선이 있어도 멈춘다', () => {
    const d = parseDiagram('flowchart LR\n  A --> B --> C\n  C --> A\n  A --> C')
    expect(Object.fromEntries(flowRanks(d))).toEqual({ A: 0, B: 1, C: 2 })
  })
})
