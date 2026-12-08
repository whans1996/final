import { describe, expect, it } from 'vitest'
import { buildGraph, firstSentences, flowOverlay } from '@/utils/structureGraph'

describe('flowOverlay 흐름 겹치기 (WP-5 AC6)', () => {
  it('WP5_AC6 파일별 단계 번호와 이어진 두 단계 사이 선로(뒤 단계 등급)를 만든다', () => {
    const overlay = flowOverlay({
      steps: [
        { no: 1, fileId: 101, grade: 'CODE' },
        { no: 2, fileId: 102, grade: 'CODE' },
        { no: 3, fileId: 102, grade: 'CODE' },
        { no: 4, fileId: 103, grade: 'AI' },
        { no: 5, fileId: null, grade: 'AI' },
        { no: 6, fileId: 101 },
      ],
    })

    expect([...overlay.steps.entries()]).toEqual([
      [101, [1, 6]],
      [102, [2, 3]],
      [103, [4]],
    ])
    // 같은 파일에 머무는 단계(2→3)와 fileId 없는 단계 앞뒤(4→5→6)는 선로가 없다
    expect(overlay.rails).toEqual([
      { from: 101, to: 102, grade: 'CODE', no: 2 },
      { from: 102, to: 103, grade: 'AI', no: 4 },
    ])
  })

  it('WP5_AC6 흐름이 없거나 단계가 없으면 null', () => {
    expect(flowOverlay(null)).toBeNull()
    expect(flowOverlay({ steps: null })).toBeNull()
  })
})

describe('buildGraph 요약 (WP-5 AC4·AC7)', () => {
  it('WP5_AC7 노드 data에 summary를 넣고, 없으면 null (랜딩 sample.json)', () => {
    const graph = buildGraph({
      nodes: [
        { fileId: 1, name: 'A', path: 'A', layer: 'service', role: null, summary: '요약.' },
        { fileId: 2, name: 'B', path: 'B', layer: 'mapper', role: null },
      ],
      edges: [{ from: 1, to: 2, type: 'IMPORT', line: 3 }],
    })
    expect(graph.nodes.map((n) => n.data.summary)).toEqual(['요약.', null])
  })
})

describe('firstSentences (WP-5 AC7)', () => {
  it('WP5_AC7 앞 세 문장만 남긴다', () => {
    expect(firstSentences('하나. 둘! 셋? 넷. 다섯.')).toBe('하나. 둘! 셋?')
    expect(firstSentences('줄 하나\n줄 둘\n줄 셋\n줄 넷', 3)).toBe('줄 하나 줄 둘 줄 셋')
    expect(firstSentences('마침표 없음')).toBe('마침표 없음')
    expect(firstSentences(null)).toBe('')
  })
})
