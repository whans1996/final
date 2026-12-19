import { describe, expect, it } from 'vitest'
import { STUDY_NODE, mapNotice, middleEllipsis, studyEdges, studyLayout } from '@/utils/studyMap'

const node = (fileId, path, layer, selected = true) => ({
  fileId,
  path,
  name: path.split('/').at(-1),
  layer,
  selected,
})

describe('studyLayout (AU-1 AC19)', () => {
  const structure = {
    nodes: [
      node(1, 'be/config/AppConfig.java', 'config'),
      node(2, 'be/web/TodoController.java', 'controller'),
      node(3, 'be/service/TodoService.java', 'service'),
      node(4, 'be/mapper/TodoMapper.java', 'mapper'),
      node(5, 'fe/src/views/TodoView.vue', 'vue'),
      node(6, 'be/test/TodoTest.java', 'test', false),
    ],
    edges: [
      { from: 5, to: 2, type: 'HTTP' },
      { from: 2, to: 3, type: 'IMPORT' },
      { from: 2, to: 3, type: 'IMPORT' },
      { from: 3, to: 4, type: 'IMPORT' },
      { from: 6, to: 3, type: 'IMPORT' },
    ],
  }

  it('AC19 선별 파일만 화면 → 컨트롤러 → 서비스 → 매퍼 → 설정 열 순서로 놓고 고른 파일 사이 연결만 묶어 그린다', () => {
    const layout = studyLayout(structure)
    expect(layout.columns.map((c) => c.layer)).toEqual([
      'vue',
      'controller',
      'service',
      'mapper',
      'config',
    ])
    expect(layout.nodes.find((n) => n.fileId === 5).x).toBeLessThan(
      layout.nodes.find((n) => n.fileId === 2).x,
    )
    expect(layout.nodes.some((n) => n.fileId === 6)).toBe(false)
    expect(layout.edges).toEqual([
      { from: 5, to: 2, type: 'HTTP', count: 1 },
      { from: 2, to: 3, type: 'IMPORT', count: 2 },
      { from: 3, to: 4, type: 'IMPORT', count: 1 },
    ])
    expect(layout.total).toBe(5)
  })

  it('AC19 15개를 넘으면 연결이 많은 파일부터 15개만 고른다', () => {
    const many = {
      nodes: Array.from({ length: 30 }, (_, i) =>
        node(i + 1, `be/s/F${String(i).padStart(2, '0')}.java`, 'service'),
      ),
      edges: [{ from: 30, to: 29, type: 'IMPORT' }],
    }
    const layout = studyLayout(many)
    expect(layout.nodes).toHaveLength(15)
    expect(layout.nodes.map((n) => n.fileId)).toEqual(expect.arrayContaining([29, 30]))
    expect(layout.total).toBe(30)
  })
})

describe('studyLayout·studyEdges 선 얽힘 줄이기 (UX-3)', () => {
  const rowOf = (layout, id) => layout.nodes.find((n) => n.fileId === id).y
  const edgeOf = (edges, from, to) => edges.find((e) => e.from === from && e.to === to)

  it('UX-3 열 안 순서는 경로순이 아니라 선이 덜 엇갈리게 고른다', () => {
    // 경로순이면 A→b, B→a 두 선이 X자로 엇갈린다
    const layout = studyLayout({
      nodes: [
        node(1, 'fe/A.vue', 'vue'),
        node(2, 'fe/B.vue', 'vue'),
        node(3, 'fe/a.js', 'js'),
        node(4, 'fe/b.js', 'js'),
      ],
      edges: [
        { from: 1, to: 4, type: 'IMPORT' },
        { from: 2, to: 3, type: 'IMPORT' },
      ],
    })
    expect(rowOf(layout, 1) < rowOf(layout, 2)).toBe(rowOf(layout, 4) < rowOf(layout, 3))
  })

  it('UX-3 한 노드에서 나가는 선 여럿은 한 점이 아니라 상대 노드 높이 순으로 옆면에 나눠 찍는다', () => {
    const layout = studyLayout({
      nodes: [
        node(1, 'fe/A.vue', 'vue'),
        node(2, 'fe/a.js', 'js'),
        node(3, 'fe/b.js', 'js'),
        node(4, 'fe/c.js', 'js'),
      ],
      edges: [
        { from: 1, to: 2, type: 'IMPORT' },
        { from: 1, to: 3, type: 'IMPORT' },
        { from: 1, to: 4, type: 'IMPORT' },
      ],
    })
    const edges = studyEdges(layout)
    const startY = (e) => Number(e.d.match(/^M[\d.]+,([\d.]+)/)[1])
    const ordered = [...edges].sort((p, q) => rowOf(layout, p.to) - rowOf(layout, q.to))
    const ys = ordered.map(startY)
    expect(new Set(ys).size).toBe(3)
    expect(ys).toEqual([...ys].sort((p, q) => p - q))
    expect(edges.every((e) => e.kind === 'forward')).toBe(true)
  })

  it('UX-3 거꾸로 가는 선은 back으로 왼쪽 면에서 나가 상대 오른쪽 면으로 들어가고, 같은 열 선은 same이다', () => {
    const layout = studyLayout({
      nodes: [
        node(1, 'fe/views/A.vue', 'vue'),
        node(2, 'fe/router/index.js', 'js'),
        node(3, 'fe/api/a.js', 'js'),
      ],
      edges: [
        { from: 2, to: 1, type: 'IMPORT' },
        { from: 2, to: 3, type: 'IMPORT' },
      ],
    })
    const edges = studyEdges(layout)
    const back = edgeOf(edges, 2, 1)
    const router = layout.nodes.find((n) => n.fileId === 2)
    const view = layout.nodes.find((n) => n.fileId === 1)
    expect(back.kind).toBe('back')
    expect(back.d.startsWith(`M${router.x},`)).toBe(true)
    expect(back.d).toMatch(new RegExp(` ${view.x + STUDY_NODE.width},[\\d.]+$`))
    expect(edgeOf(edges, 2, 3).kind).toBe('same')
  })

  it('UX-3 두 열 이상 건너는 선은 노드 줄 사이 틈으로 돌아 지나간다', () => {
    const layout = studyLayout({
      nodes: [
        node(1, 'be/AController.java', 'controller'),
        node(2, 'be/AService.java', 'service'),
        node(3, 'be/BService.java', 'service'),
        node(4, 'be/AMapper.java', 'mapper'),
      ],
      edges: [
        { from: 1, to: 2, type: 'IMPORT' },
        { from: 1, to: 3, type: 'IMPORT' },
        { from: 1, to: 4, type: 'IMPORT' },
      ],
    })
    const top = 28
    const long = edgeOf(studyEdges(layout, { top }), 1, 4)
    // 가로로 지나는 높이가 서비스 열 노드(높이 52, 줄 간격 76) 어느 것과도 겹치지 않는다
    const services = layout.nodes.filter((n) => n.layer === 'service')
    expect(services.some((n) => long.labelY > top + n.y && long.labelY < top + n.y + 52)).toBe(
      false,
    )
    expect(long.d).toContain(` L`)
  })

  it('UX-3 위쪽 줄끼리 잇는 긴 선도 열 이름 줄(top 위)이 아니라 첫 줄 아래 틈으로 지나간다', () => {
    const layout = studyLayout({
      nodes: [
        node(1, 'be/AController.java', 'controller'),
        node(2, 'be/AService.java', 'service'),
        node(3, 'be/BService.java', 'service'),
        node(4, 'be/AMapper.java', 'mapper'),
        node(5, 'be/BMapper.java', 'mapper'),
      ],
      edges: [
        { from: 1, to: 2, type: 'IMPORT' },
        { from: 1, to: 3, type: 'IMPORT' },
        { from: 1, to: 4, type: 'IMPORT' },
        { from: 2, to: 5, type: 'IMPORT' },
      ],
    })
    const top = 28
    const edges = studyEdges(layout, { top })
    const long = edgeOf(edges, 1, 4)
    expect(long.labelY).toBeGreaterThan(top + STUDY_NODE.height)
    // 노드 위쪽으로 가는 짧은 선이 긴 선보다 위 점에서 나가 서로 가로지르지 않는다
    const startY = (e) => Number(e.d.match(/^M[\d.]+,([\d.]+)/)[1])
    const upper = edgeOf(
      edges,
      1,
      layout.nodes.find((n) => n.layer === 'service' && n.y === 0).fileId,
    )
    expect(startY(upper)).toBeLessThan(startY(long))
  })
})

describe('mapNotice (AU-1 AC22)', () => {
  it('AC22 연결이 0개면 이유와 함께 한 줄, 잘림 안내는 함께 내지 않는다', () => {
    expect(mapNotice({ nodes: [{}, {}], edges: [], unresolved: [], edgesTruncated: true })).toEqual(
      {
        kind: 'no-edges',
        text: '연결을 찾지 못했어요 (파일끼리 import·호출하는 코드가 없어요)',
      },
    )
    expect(mapNotice({ nodes: [{}, {}], edges: [], unresolved: [{}, {}] }).text).toBe(
      '연결을 찾지 못했어요 (확인하지 못한 연결 2개는 아래 목록에 있어요)',
    )
    expect(mapNotice({ nodes: [{}], edges: [], unresolved: [] }).text).toContain('하나뿐')
  })

  it('AC22 잘렸으면 "N개 중 M개만 보여요" 한 줄, 아무 일 없으면 빈 줄', () => {
    const s = { nodes: [{}, {}, {}], edges: [{}], nodesTruncated: true, edgesTruncated: true }
    expect(mapNotice(s, { total: 1450 })).toEqual({
      kind: 'truncated',
      text: '파일 1450개 중 3개만 보여요',
    })
    expect(mapNotice(s).text).toBe('파일이 많아 3개만 보여요')
    expect(mapNotice({ nodes: [{}], edges: [{}, {}], edgesTruncated: true }).text).toBe(
      '연결이 많아 2개만 보여요',
    )
    expect(mapNotice({ nodes: [{}], edges: [{}] })).toEqual({ kind: '', text: '' })
    expect(mapNotice(null).kind).toBe('')
  })
})

describe('middleEllipsis (AU-1 AC20)', () => {
  it('AC20 같은 앞부분 대신 끝 쪽 이름을 남긴다', () => {
    expect(middleEllipsis('spring-boot-samples/sample-web', 16)).toBe('…/sample-web')
    expect(middleEllipsis('a/b/sample-web', 24)).toBe('a/b/sample-web')
    expect(middleEllipsis('src/main/java/com/demo/web/TodoController.java', 28)).toBe(
      '…/web/TodoController.java',
    )
    expect(middleEllipsis('VeryLongSingleFileNameWithoutSlashes.java', 12)).toBe('…lashes.java')
  })
})
