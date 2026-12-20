import { describe, expect, it } from 'vitest'
import {
  LAYER_GAP,
  NODE_GAP,
  ROW_GAP,
  ROW_SIZE,
  LAYER_COLOR_TOKENS,
  buildGraph,
  filterGraph,
  layoutGraph,
  neighborsOf,
} from '@/utils/structureGraph'

function node(fileId, layer, name = `F${fileId}.java`, role = null) {
  return { fileId, layer, name, path: `src/${name}`, role }
}

function edge(from, to, type = 'IMPORT', line = 1) {
  return { from, to, type, line }
}

function positions(graph) {
  return Object.fromEntries(graph.nodes.map((n) => [n.id, n.position]))
}

describe('buildGraph', () => {
  it('AC1 양 끝이 없는 간선은 버리고 같은 (from, to, type)은 한 번만 둔다', () => {
    const graph = buildGraph({
      nodes: [node(1, 'controller'), node(2, 'service')],
      edges: [edge(1, 2, 'IMPORT', 3), edge(1, 2, 'IMPORT', 9), edge(1, 2, 'HTTP', 4), edge(1, 99)],
    })
    expect(graph.edges.map((e) => e.id)).toEqual(['e1-2-IMPORT', 'e1-2-HTTP'])
    expect(graph.edges[0]).toMatchObject({
      source: 'f1',
      target: 'f2',
      kind: 'code',
      data: { type: 'IMPORT', line: 3 },
    })
    expect(graph.edges[1]).toMatchObject({ kind: 'api', data: { type: 'HTTP', line: 4 } })
  })

  it('AC1 간선이 있는 파일만 노드로 만들고 data에 파일 정보와 레이어 라벨을 담는다', () => {
    const graph = buildGraph({
      nodes: [
        node(1, 'controller', 'A.java', '요청을 받는다'),
        node(2, 'mapper', 'B.xml'),
        node(3, 'other', 'Alone.txt'),
      ],
      edges: [edge(1, 2, 'MYBATIS')],
    })
    expect(graph.nodes.map((n) => n.id)).toEqual(['f1', 'f2'])
    expect(graph.nodes[0].data).toEqual({
      fileId: 1,
      name: 'A.java',
      path: 'src/A.java',
      layer: 'controller',
      layerLabel: 'API 입구',
      role: '요청을 받는다',
      // WP-5 AC4: 설명 요약이 없으면 null
      summary: null,
      // WP-5 AC15·AC17: 선별 밖 여부·폴더 정보 (파일 노드는 kind 'file', 나머지 null)
      unselected: false,
      kind: 'file',
      folder: null,
      fileCount: null,
      selectedCount: null,
      layoutLayer: null,
      links: null,
    })
    expect(graph.nodes[1].data.role).toBeNull()
    expect(graph.edges[0].kind).toBe('code')
    expect(graph.edges[0].data.count).toBe(1)
  })

  it('AC1 간선이 없으면 빈 그래프다', () => {
    expect(buildGraph({ nodes: [node(1, 'vue')], edges: [] })).toEqual({ nodes: [], edges: [] })
  })

  it('WP5_AC17 keepIsolated면 간선 없는 노드도 두고 폴더·선별 밖·합친 선 수를 싣는다', () => {
    const graph = buildGraph(
      {
        nodes: [
          {
            fileId: -1,
            path: 'src/a',
            name: 'src/a',
            layer: 'folder',
            layerLabel: '폴더',
            kind: 'folder',
            folder: 'src/a',
            fileCount: 4,
            selectedCount: 1,
          },
          { ...node(3, 'other', 'Alone.txt'), selected: false },
        ],
        edges: [],
      },
      { keepIsolated: true },
    )
    expect(graph.nodes.map((n) => n.id)).toEqual(['f-1', 'f3'])
    expect(graph.nodes[0].data).toMatchObject({
      kind: 'folder',
      layerLabel: '폴더',
      fileCount: 4,
      selectedCount: 1,
    })
    expect(graph.nodes[1].data.unselected).toBe(true)

    const merged = buildGraph({
      nodes: [node(1, 'vue'), node(2, 'js')],
      edges: [{ ...edge(1, 2), count: 3 }],
    })
    expect(merged.edges[0].data.count).toBe(3)
  })
})

describe('layoutGraph', () => {
  it('AC2 노드가 있는 레이어만 LAYER_ORDER 순서로 위에서 아래로 행을 만든다', () => {
    const graph = buildGraph({
      nodes: [node(5, 'mapper'), node(1, 'controller'), node(3, 'vue')],
      edges: [edge(3, 1, 'HTTP'), edge(1, 5)],
    })
    const pos = positions(graph)
    expect(pos.f1).toEqual({ x: 0, y: 0 })
    expect(pos.f5).toEqual({ x: 0, y: LAYER_GAP })
    expect(pos.f3).toEqual({ x: 0, y: LAYER_GAP * 2 })
    expect(NODE_GAP).toBe(240)
    expect(ROW_GAP).toBe(72)
    expect(LAYER_GAP).toBe(140)
    expect(ROW_SIZE).toBe(3)
  })

  it('AC2 첫 행은 fileId 순, 다음 행은 앞 행 이웃 순번 평균이 작은 순으로 왼쪽부터 둔다', () => {
    // controller: 1, 2, 3 (순번 0, 1, 2) / service: 10 → 3 (평균 2), 11 → 1 (0), 12 → 1·3 (1)
    const graph = buildGraph({
      nodes: [
        node(1, 'controller'),
        node(2, 'controller'),
        node(3, 'controller'),
        node(10, 'service'),
        node(11, 'service'),
        node(12, 'service'),
      ],
      edges: [edge(3, 10), edge(1, 11), edge(1, 12), edge(3, 12), edge(2, 2)],
    })
    const pos = positions(graph)
    expect([pos.f1.x, pos.f2.x, pos.f3.x]).toEqual([0, NODE_GAP, NODE_GAP * 2])
    expect(pos.f11).toEqual({ x: 0, y: LAYER_GAP })
    expect(pos.f12).toEqual({ x: NODE_GAP, y: LAYER_GAP })
    expect(pos.f10).toEqual({ x: NODE_GAP * 2, y: LAYER_GAP })
  })

  it('AC2 한 레이어가 ROW_SIZE개를 넘으면 그 레이어 안에서 다음 줄로 넘기고 다음 레이어는 그 아래에 둔다', () => {
    const graph = buildGraph({
      nodes: [
        node(1, 'controller'),
        node(2, 'controller'),
        node(3, 'controller'),
        node(4, 'controller'),
        node(10, 'service'),
      ],
      edges: [edge(1, 10), edge(2, 10), edge(3, 10), edge(4, 10)],
    })
    const pos = positions(graph)
    expect(pos.f3).toEqual({ x: NODE_GAP * 2, y: 0 })
    expect(pos.f4).toEqual({ x: 0, y: ROW_GAP })
    expect(pos.f10).toEqual({ x: 0, y: ROW_GAP + LAYER_GAP })
  })

  it('AC2 무게중심이 같으면 fileId 순이고, 앞 행과 연결이 없는 노드는 맨 뒤에 fileId 순으로 둔다', () => {
    const graph = buildGraph({
      nodes: [
        node(1, 'controller'),
        node(21, 'service'),
        node(20, 'service'),
        node(31, 'service'),
        node(30, 'service'),
        node(40, 'mapper'),
      ],
      // 20·21은 1에 이어짐(평균 0), 30·31은 서로 같은 레이어 또는 뒤 레이어와만 이어짐
      edges: [edge(1, 21), edge(1, 20), edge(31, 40), edge(30, 31)],
    })
    const pos = positions(graph)
    // service 순서: 20, 21, 30 | 31 (ROW_SIZE 3에서 줄바꿈)
    expect(pos.f20).toEqual({ x: 0, y: LAYER_GAP })
    expect(pos.f21).toEqual({ x: NODE_GAP, y: LAYER_GAP })
    expect(pos.f30).toEqual({ x: NODE_GAP * 2, y: LAYER_GAP })
    expect(pos.f31).toEqual({ x: 0, y: LAYER_GAP + ROW_GAP })
    // mapper는 service 두 줄 아래
    expect(pos.f40).toEqual({ x: 0, y: LAYER_GAP + ROW_GAP + LAYER_GAP })
  })

  it('AC2 앞의 모든 행의 이웃을 본다 (바로 앞 행만이 아님)', () => {
    // controller 1, 2 / service 10 / mapper 20 → 2(순번 1), 21 → 10(순번 0) : 20은 21 뒤
    const graph = buildGraph({
      nodes: [
        node(1, 'controller'),
        node(2, 'controller'),
        node(10, 'service'),
        node(20, 'mapper'),
        node(21, 'mapper'),
      ],
      edges: [edge(1, 10), edge(2, 20), edge(10, 21), edge(2, 1)],
    })
    const pos = positions(graph)
    expect(pos.f21.x).toBe(0)
    expect(pos.f20.x).toBe(NODE_GAP)
  })

  it('AC2 위치는 정수 px이고 입력 순서가 달라도 같은 위치를 준다', () => {
    const nodes = [node(1, 'controller'), node(2, 'service'), node(3, 'service'), node(4, 'js')]
    const edges = [edge(1, 2), edge(1, 3, 'HTTP'), edge(4, 2), edge(4, 3)]
    const a = buildGraph({ nodes, edges })
    const b = buildGraph({ nodes: [...nodes].reverse(), edges: [...edges].reverse() })
    expect(positions(a)).toEqual(positions(b))
    for (const { x, y } of Object.values(positions(a))) {
      expect(Number.isInteger(x)).toBe(true)
      expect(Number.isInteger(y)).toBe(true)
    }
  })

  it('AC2 layoutGraph는 위치 없는 그래프에 위치를 붙인 새 그래프를 돌려준다', () => {
    const graph = buildGraph({
      nodes: [node(1, 'controller'), node(2, 'service')],
      edges: [edge(1, 2)],
    })
    const bare = {
      nodes: graph.nodes.map((n) => ({ id: n.id, data: n.data })),
      edges: graph.edges,
    }
    const laid = layoutGraph(bare)
    expect(laid).not.toBe(bare)
    expect(positions(laid)).toEqual(positions(graph))
  })
})

describe('neighborsOf', () => {
  const graph = buildGraph({
    nodes: [node(1, 'controller'), node(2, 'service'), node(3, 'mapper'), node(4, 'vue')],
    edges: [edge(1, 2), edge(2, 3, 'MYBATIS'), edge(4, 1, 'HTTP')],
  })

  it('AC3 그 노드와 들어오는·나가는 간선 하나로 이어진 노드·간선을 준다', () => {
    const { nodeIds, edgeIds } = neighborsOf(graph, 'f1')
    expect([...nodeIds].sort()).toEqual(['f1', 'f2', 'f4'])
    expect([...edgeIds].sort()).toEqual(['e1-2-IMPORT', 'e4-1-HTTP'])
  })

  it('AC3 두 단계 떨어진 노드는 넣지 않는다', () => {
    expect(neighborsOf(graph, 'f3').nodeIds.has('f1')).toBe(false)
  })

  it('AC3 없는 id면 빈 집합이다', () => {
    const { nodeIds, edgeIds } = neighborsOf(graph, 'f999')
    expect(nodeIds.size).toBe(0)
    expect(edgeIds.size).toBe(0)
  })
})

describe('filterGraph', () => {
  const graph = buildGraph({
    nodes: [node(1, 'controller'), node(2, 'service'), node(3, 'mapper'), node(4, 'vue')],
    edges: [edge(1, 2), edge(2, 3, 'MYBATIS'), edge(4, 1, 'HTTP')],
  })

  it('AC4 숨긴 레이어의 노드와 그 노드에 닿은 간선을 뺀다', () => {
    const out = filterGraph(graph, { hiddenLayers: new Set(['service']), hiddenKinds: new Set() })
    expect(out.nodes.map((n) => n.id)).toEqual(['f1', 'f3', 'f4'])
    expect(out.edges.map((e) => e.id)).toEqual(['e4-1-HTTP'])
  })

  it('AC4 숨긴 종류의 간선을 빼고, 간선이 없어진 노드는 원래 자리에 남는다', () => {
    const out = filterGraph(graph, { hiddenLayers: new Set(), hiddenKinds: new Set(['api']) })
    expect(out.edges.map((e) => e.id)).toEqual(['e1-2-IMPORT', 'e2-3-MYBATIS'])
    const f4 = out.nodes.find((n) => n.id === 'f4')
    expect(f4.position).toEqual(graph.nodes.find((n) => n.id === 'f4').position)
  })

  it('AC4 배열도 받고, 아무것도 숨기지 않으면 원래와 같고 원래 그래프는 바꾸지 않는다', () => {
    const before = JSON.stringify(graph)
    filterGraph(graph, { hiddenLayers: ['controller'], hiddenKinds: ['code'] })
    expect(JSON.stringify(graph)).toBe(before)
    expect(filterGraph(graph, { hiddenLayers: [], hiddenKinds: [] })).toEqual(graph)
    expect(filterGraph(graph, {})).toEqual(graph)
  })
})

describe('LAYER_COLOR_TOKENS', () => {
  it('AC5 모든 레이어에 토큰 이름을 준다', () => {
    for (const layer of [
      'controller',
      'service',
      'mapper',
      'vue',
      'js',
      'config',
      'domain',
      'other',
    ]) {
      expect(LAYER_COLOR_TOKENS[layer]).toMatch(/^[a-z-]+$/)
    }
  })

  it('UV1 레이어마다 색이 다르다 (v2에서 primary·accent가 같은 잉크라 accent는 쓰지 않는다)', () => {
    const tokens = Object.values(LAYER_COLOR_TOKENS)
    expect(new Set(tokens).size).toBe(tokens.length)
    expect(tokens).not.toContain('accent')
  })
})

describe('layoutGraph UC-4', () => {
  it('UC-4 AC8 폴더 노드는 layoutLayer(안에 든 파일의 주된 레이어) 줄에 놓는다', () => {
    const folder = (fileId, layoutLayer) => ({
      fileId,
      path: `p${fileId}`,
      name: `p${fileId}`,
      layer: 'folder',
      layoutLayer,
      role: null,
      kind: 'folder',
    })
    const graph = buildGraph({
      nodes: [folder(-1, 'mapper'), folder(-2, 'controller'), folder(-3, 'service')],
      edges: [edge(-2, -3), edge(-3, -1)],
    })
    const pos = positions(graph)
    expect(pos['f-2'].y).toBe(0)
    expect(pos['f-3'].y).toBe(LAYER_GAP)
    expect(pos['f-1'].y).toBe(LAYER_GAP * 2)
  })
})
