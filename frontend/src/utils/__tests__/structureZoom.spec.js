import { describe, expect, it } from 'vitest'
import { commonDir, projectOverlay, symbolLines, zoomView } from '@/utils/structureZoom'

function node(fileId, path, selected = true, layer = 'other') {
  return { fileId, path, name: path.split('/').at(-1), layer, role: null, summary: null, selected }
}

function edge(from, to, type = 'IMPORT', line = 3) {
  return { from, to, type, line, grade: 'CODE' }
}

const structure = {
  nodes: [
    node(1, 'backend/src/main/java/com/ex/todo/TodoController.java', true, 'controller'),
    node(2, 'backend/src/main/java/com/ex/todo/TodoService.java', true, 'service'),
    node(3, 'backend/src/main/java/com/ex/user/UserService.java', true, 'service'),
    node(4, 'backend/src/test/java/com/ex/todo/TodoServiceTest.java', false, 'test'),
    node(5, 'frontend/src/views/TodoView.vue', true, 'vue'),
    node(6, 'frontend/src/api/todo.js', false, 'js'),
    node(7, 'README.md', false, 'doc'),
  ],
  edges: [
    edge(1, 2, 'IMPORT', 4),
    edge(1, 3, 'IMPORT', 5),
    edge(4, 2, 'IMPORT', 6),
    edge(5, 6, 'IMPORT', 2),
    edge(6, 1, 'HTTP', 9),
  ],
}

describe('commonDir', () => {
  it('WP5_AC17 경로들의 공통 폴더 (없으면 빈 문자열)', () => {
    expect(commonDir(['a/b/c/X.java', 'a/b/d/Y.java'])).toBe('a/b')
    expect(commonDir(['a/b/X.java'])).toBe('a/b')
    expect(commonDir(['a/X.java', 'b/Y.java'])).toBe('')
    expect(commonDir(['README.md', 'a/X.java'])).toBe('')
    expect(commonDir([])).toBe('')
  })
})

describe('zoomView', () => {
  it('WP5_AC17 처음 단계는 공통 폴더 아래 1단계 폴더(파일 수·선별 수)와 그 자리 파일', () => {
    const view = zoomView(structure, '')

    const folders = view.nodes.filter((n) => n.kind === 'folder')
    expect(folders.map((n) => [n.folder, n.name, n.fileCount, n.selectedCount])).toEqual([
      ['backend/src', 'backend/src', 4, 3],
      ['frontend/src', 'frontend/src', 2, 1],
    ])
    expect(folders.every((n) => n.fileId < 0 && n.layer === 'folder')).toBe(true)
    const files = view.nodes.filter((n) => n.kind === 'file')
    expect(files.map((n) => n.fileId)).toEqual([7])
  })

  it('WP5_AC17 폴더 사이 선은 파일 간선 수를 합치고 종류별로 나눈다', () => {
    const view = zoomView(structure, '')
    const [be, fe] = view.nodes.filter((n) => n.kind === 'folder').map((n) => n.fileId)

    // 1→2·1→3·4→2는 같은 폴더 안이라 빠지고, 6→1(HTTP)만 폴더 사이
    expect(view.edges).toEqual([
      { from: fe, to: be, type: 'HTTP', line: null, count: 1, grade: 'CODE' },
    ])
  })

  it('WP5_AC17 폴더로 들어가면 하위 폴더(한 갈래는 끝까지 줄임)와 파일, 바깥 간선은 뺀다', () => {
    const view = zoomView(structure, 'backend/src')

    expect(view.nodes.map((n) => [n.kind, n.name])).toEqual([
      ['folder', 'main/java/com/ex'],
      ['folder', 'test/java/com/ex/todo'],
    ])
    const [main, test] = view.nodes.map((n) => n.fileId)
    expect(view.edges).toEqual([
      { from: test, to: main, type: 'IMPORT', line: null, count: 1, grade: 'CODE' },
    ])

    const inner = zoomView(structure, 'backend/src/main/java/com/ex')
    const names = inner.nodes.map((n) => n.name)
    expect(names).toEqual(['todo', 'user'])
    expect(inner.edges).toEqual([expect.objectContaining({ type: 'IMPORT', count: 1, line: null })])

    const leaf = zoomView(structure, 'backend/src/main/java/com/ex/todo')
    expect(leaf.nodes.map((n) => [n.kind, n.fileId, n.selected])).toEqual([
      ['file', 1, true],
      ['file', 2, true],
    ])
    expect(leaf.edges).toEqual([
      { from: 1, to: 2, type: 'IMPORT', line: 4, count: 1, grade: 'CODE' },
    ])
  })

  it('WP5_AC17 같은 두 폴더 사이 간선이 여럿이면 count를 더하고 줄은 비운다', () => {
    const view = zoomView(
      {
        nodes: [node(1, 'a/X.js'), node(2, 'a/Y.js'), node(3, 'b/Z.js')],
        edges: [edge(1, 3, 'IMPORT', 1), edge(2, 3, 'IMPORT', 2)],
      },
      '',
    )
    expect(view.edges).toEqual([
      {
        from: view.nodes[0].fileId,
        to: view.nodes[1].fileId,
        type: 'IMPORT',
        line: null,
        count: 2,
        grade: 'CODE',
      },
    ])
  })
})

describe('zoomView 간선 줄 (Codex #438)', () => {
  it('WP5_AC17 보낸 파일이 그대로 노드면 줄을 두고, 폴더로 묶였으면 비운다', () => {
    const view = zoomView(
      {
        nodes: [node(1, 'src/a.js'), node(2, 'main.js'), node(3, 'src/b.js')],
        edges: [edge(1, 2, 'IMPORT', 12), edge(2, 3, 'IMPORT', 7)],
      },
      '',
    )
    const folder = view.nodes.find((n) => n.kind === 'folder').fileId
    expect(view.edges).toEqual([
      { from: folder, to: 2, type: 'IMPORT', line: null, count: 1, grade: 'CODE' },
      { from: 2, to: folder, type: 'IMPORT', line: 7, count: 1, grade: 'CODE' },
    ])
  })
})

describe('projectOverlay', () => {
  it('WP5_AC17 흐름 단계를 단계가 든 폴더·파일로 옮기고 같은 칸 안 선로는 뺀다', () => {
    const view = zoomView(structure, '')
    const [be, fe] = view.nodes.filter((n) => n.kind === 'folder').map((n) => n.fileId)
    const overlay = {
      steps: new Map([
        [5, [1]],
        [1, [2]],
        [2, [3]],
      ]),
      rails: [
        { from: 5, to: 1, grade: 'CODE', no: 2 },
        { from: 1, to: 2, grade: 'AI', no: 3 },
      ],
    }

    const projected = projectOverlay(overlay, view, structure)

    expect([...projected.steps.entries()]).toEqual([
      [fe, [1]],
      [be, [2, 3]],
    ])
    expect(projected.rails).toEqual([{ from: fe, to: be, grade: 'CODE', no: 2 }])
    expect(projectOverlay(null, view, structure)).toBeNull()
  })
})

describe('symbolLines', () => {
  it('WP5_AC18 메서드 줄 범위 → lines 쿼리 값', () => {
    expect(symbolLines({ startLine: 40, endLine: 52 })).toBe('40-52')
    expect(symbolLines({ startLine: 7, endLine: 7 })).toBe('7')
  })
})
