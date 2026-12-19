import { describe, expect, it } from 'vitest'
import { mapNotice, middleEllipsis, studyLayout } from '@/utils/studyMap'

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
