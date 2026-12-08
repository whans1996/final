import { describe, expect, it } from 'vitest'
import { reachingControllers, startApis } from '@/utils/flowStart'

function node(fileId, layer) {
  return { fileId, layer }
}

// from이 to를 쓴다: 컨트롤러 1 → 서비스 2 → 매퍼 3, 컨트롤러 4 → 서비스 2, 화면 5 → 컨트롤러 1(HTTP)
const STRUCTURE = {
  nodes: [
    node(1, 'controller'),
    node(2, 'service'),
    node(3, 'mapper'),
    node(4, 'controller'),
    node(5, 'vue'),
    node(6, 'domain'),
  ],
  edges: [
    { from: 1, to: 2, type: 'IMPORT' },
    { from: 2, to: 3, type: 'IMPORT' },
    { from: 4, to: 2, type: 'IMPORT' },
    { from: 5, to: 1, type: 'HTTP' },
  ],
}

describe('reachingControllers (WP-5 AC29)', () => {
  it('WP5_AC29 컨트롤러 파일이면 그 파일 하나다', () => {
    expect(reachingControllers(STRUCTURE, 1)).toEqual([1])
  })

  it('WP5_AC29 아니면 간선을 거꾸로 따라 이 파일에 닿는 컨트롤러들을 가까운 순으로 준다', () => {
    expect(reachingControllers(STRUCTURE, 2)).toEqual([1, 4])
    expect(reachingControllers(STRUCTURE, 3)).toEqual([1, 4])
  })

  it('WP5_AC29 닿는 컨트롤러가 없거나 모르는 파일이면 빈 배열', () => {
    expect(reachingControllers(STRUCTURE, 6)).toEqual([])
    expect(reachingControllers(STRUCTURE, 5)).toEqual([])
    expect(reachingControllers(STRUCTURE, 999)).toEqual([])
    expect(reachingControllers(null, 1)).toEqual([])
  })

  it('WP5_AC29 최대 6단계까지만 거슬러 올라가고 순환에서 멈춘다', () => {
    // 컨트롤러 10 → 11 → 12 → … → 17 (7단계), 17 → 11 순환
    const nodes = [node(10, 'controller')]
    const edges = []
    for (let id = 11; id <= 17; id++) {
      nodes.push(node(id, 'service'))
      edges.push({ from: id - 1, to: id, type: 'IMPORT' })
    }
    edges.push({ from: 17, to: 11, type: 'IMPORT' })
    const chain = { nodes, edges }

    expect(reachingControllers(chain, 16)).toEqual([10])
    expect(reachingControllers(chain, 17)).toEqual([])
  })
})

describe('startApis (WP-5 AC29)', () => {
  it('WP5_AC29 개요 apis 중 그 컨트롤러 파일의 API만 컨트롤러 순서대로 준다', () => {
    const apis = [
      { method: 'GET', path: '/a', fileId: 4 },
      { method: 'POST', path: '/b', fileId: 1 },
      { method: 'GET', path: '/c', fileId: 9 },
      { method: 'GET', path: '/d', fileId: 1 },
    ]

    expect(startApis(apis, [1, 4]).map((a) => a.path)).toEqual(['/b', '/d', '/a'])
    expect(startApis(apis, [])).toEqual([])
  })
})
