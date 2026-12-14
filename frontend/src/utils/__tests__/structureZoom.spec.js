import { describe, expect, it } from 'vitest'
import {
  commonDir,
  linksOf,
  projectOverlay,
  startTrail,
  symbolLines,
  zoomView,
} from '@/utils/structureZoom'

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

describe('UC-4 코드 지도 개선', () => {
  it('UC-4 AC4 폴더 안 파일의 links는 폴더 밖 연결까지 분석 전체에서 모으고 폴더 밖 이름에 폴더를 붙인다', () => {
    const todo = 'backend/src/main/java/com/ex/todo'
    const view = zoomView(structure, todo)
    const controller = view.nodes.find((n) => n.fileId === 1)

    expect(controller.links).toEqual([
      {
        direction: 'out',
        otherFileId: 2,
        otherName: 'TodoService.java',
        type: 'IMPORT',
        fromFileId: 1,
        line: 4,
      },
      {
        direction: 'out',
        otherFileId: 3,
        otherName: 'UserService.java · ex/user',
        type: 'IMPORT',
        fromFileId: 1,
        line: 5,
      },
      {
        direction: 'in',
        otherFileId: 6,
        otherName: 'todo.js · src/api',
        type: 'HTTP',
        fromFileId: 6,
        line: 9,
      },
    ])
    // 화면의 간선은 폴더 안 것만 (지도는 그대로)
    expect(view.edges.every((e) => e.from > 0 && e.to > 0)).toBe(true)
  })

  it('UC-4 AC4 자기 자신 연결과 같은 연결 중복은 links에서 뺀다', () => {
    const s = {
      nodes: structure.nodes,
      edges: [edge(1, 1), edge(1, 2, 'IMPORT', 4), edge(1, 2, 'IMPORT', 8)],
    }
    expect(linksOf(1, s).map((l) => l.otherFileId)).toEqual([2])
  })

  it('UC-4 AC6 선별 파일 4분의 3 넘게 든 하위 폴더가 있으면 그 폴더까지 들어간 trail을 준다', () => {
    const base = 'src/main/java/io/spring'
    const s = {
      nodes: [
        node(1, `${base}/api/ArticleApi.java`),
        node(2, `${base}/api/UserApi.java`),
        node(3, `${base}/core/Article.java`),
        node(4, `${base}/core/User.java`),
        node(5, `${base}/infra/ArticleMapper.java`),
        node(6, `${base}/App.java`),
        node(7, 'build.gradle', false),
        node(8, 'src/test/java/io/spring/AppTest.java', false),
      ],
      edges: [],
    }
    // 위치 줄은 눌러서 들어간 것과 같다 (src → 한 갈래로 줄인 src/main/java/io/spring)
    expect(startTrail(s)).toEqual(['src', 'src/main/java/io/spring'])
  })

  it('UC-4 AC7 선별 파일이 여러 폴더에 고르게 퍼졌으면(풀스택 BE·FE) 맨 위에서 시작한다', () => {
    expect(startTrail(structure)).toEqual([])
    expect(startTrail({ nodes: [], edges: [] })).toEqual([])
  })

  it('UC-4 AC8 폴더 노드는 안에 든 파일의 주된 레이어를 layoutLayer로 갖는다', () => {
    const view = zoomView(structure, '')
    const backend = view.nodes.find((n) => n.kind === 'folder' && n.name.startsWith('backend'))
    expect(backend.layer).toBe('folder')
    expect(backend.layoutLayer).toBe('service')
  })
})
