import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import CodeMapTable from '@/components/analysis/map/CodeMapTable.vue'

const node = (fileId, path, layer, extra = {}) => ({
  fileId,
  path,
  name: path.split('/').at(-1),
  layer,
  role: null,
  summary: null,
  tags: [],
  selected: true,
  ...extra,
})

// GET /api/analyses/{id}/structure 응답 모양
const STRUCTURE = {
  nodes: [
    node(1, 'src/main/java/todo/TodoController.java', 'controller'),
    node(2, 'src/main/java/todo/TodoService.java', 'service'),
    node(3, 'src/main/java/todo/TodoMapper.java', 'mapper'),
    node(4, 'frontend/src/api/todos.js', 'js'),
    node(5, 'src/main/java/todo/Todo.java', 'domain', { selected: false }),
  ],
  edges: [
    { from: 1, to: 2, type: 'IMPORT', line: 10, grade: 'CODE' },
    { from: 1, to: 5, type: 'IMPORT', line: 11, grade: 'CODE' },
    { from: 2, to: 3, type: 'IMPORT', line: 8, grade: 'CODE' },
    { from: 2, to: 5, type: 'IMPORT', line: 9, grade: 'CODE' },
    { from: 3, to: 5, type: 'MYBATIS', line: 3, grade: 'CODE' },
    { from: 4, to: 1, type: 'HTTP', line: 5, grade: 'CODE' },
  ],
  unresolved: [
    { fileId: 4, line: 12, kind: 'HTTP', reason: 'URL_UNKNOWN', detail: 'fetch(url)' },
    { fileId: 4, line: 20, kind: 'HTTP', reason: 'NO_MATCHING_API', detail: '/api/x' },
    { fileId: 2, line: 30, kind: 'IMPORT', reason: 'NOT_SELECTED', detail: 'Util' },
  ],
  edgesTruncated: false,
  unresolvedTruncated: false,
  nodesTruncated: false,
}

function mountTable(props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:any(.*)*', component: { template: '<div />' } }],
  })
  return mount(CodeMapTable, {
    props: { structure: STRUCTURE, ...props },
    global: { plugins: [router] },
  })
}

const names = (w) => w.findAll('tbody tr [data-field="name"]').map((c) => c.text())
const header = (w, key) => w.get(`th[data-sort-key="${key}"]`)

describe('CodeMapTable (NU-3 AC38)', () => {
  it('AC38 표(<table>)로 파일·층·나가는 연결·들어오는 연결·미확인 연결 열을 보인다', () => {
    const w = mountTable()

    const table = w.get('table')
    expect(table.findAll('thead th [data-label]').map((th) => th.text())).toEqual([
      '파일',
      '층',
      '나가는 연결',
      '들어오는 연결',
      '미확인 연결',
    ])
    expect(table.findAll('tbody tr')).toHaveLength(5)
    const row = w.get('tr[data-file-id="2"]')
    expect(row.get('[data-field="name"]').text()).toBe('TodoService.java')
    expect(row.get('[data-field="layer"]').text()).toBe('업무 처리')
    expect(row.get('[data-field="out"]').text()).toContain('2')
    expect(row.get('[data-field="in"]').text()).toContain('1')
    expect(row.get('[data-field="unresolved"]').text()).toBe('1')
    // 연결 종류를 글자로 함께 보인다 (utils/structure.js edgeTypeLabel)
    expect(w.get('tr[data-file-id="4"] [data-field="out"]').text()).toContain('API 호출 1')
    expect(w.get('tr[data-file-id="5"] [data-field="in"]').text()).toContain('MyBatis 매핑 1')
  })

  it('AC38 기본은 층 순서(컨트롤러 → 서비스 → …)이고 그 열이 aria-sort=ascending이다', () => {
    const w = mountTable()

    expect(names(w)).toEqual([
      'TodoController.java',
      'TodoService.java',
      'TodoMapper.java',
      'todos.js',
      'Todo.java',
    ])
    expect(header(w, 'layer').attributes('aria-sort')).toBe('ascending')
    expect(header(w, 'out').attributes('aria-sort')).toBe('none')
  })

  it('AC38 열 머리 버튼을 누르면 그 열로 정렬하고(숫자는 큰 것부터) 다시 누르면 방향을 바꾼다', async () => {
    const w = mountTable()

    const button = header(w, 'in').get('button')
    expect(button.attributes('type')).toBe('button')
    await button.trigger('click')
    expect(header(w, 'in').attributes('aria-sort')).toBe('descending')
    expect(header(w, 'layer').attributes('aria-sort')).toBe('none')
    expect(names(w)[0]).toBe('Todo.java')

    await button.trigger('click')
    expect(header(w, 'in').attributes('aria-sort')).toBe('ascending')
    expect(names(w).at(-1)).toBe('Todo.java')

    await header(w, 'name').get('button').trigger('click')
    expect(header(w, 'name').attributes('aria-sort')).toBe('ascending')
    expect(names(w)).toEqual([
      'Todo.java',
      'TodoController.java',
      'TodoMapper.java',
      'todos.js',
      'TodoService.java',
    ])
  })

  it('AC38 미확인 연결 열로 정렬하면 미확인이 많은 파일이 먼저다', async () => {
    const w = mountTable()

    await header(w, 'unresolved').get('button').trigger('click')

    expect(names(w).slice(0, 2)).toEqual(['todos.js', 'TodoService.java'])
  })

  it('AC38 파일 이름 검색으로 행을 거르고 남은 수를 알린다', async () => {
    const w = mountTable()

    await w.get('input[type="search"]').setValue('mapper')

    expect(names(w)).toEqual(['TodoMapper.java'])
    expect(w.get('[data-role="table-count"]').text()).toContain('5개 중 1개')

    await w.get('input[type="search"]').setValue('없는파일')
    expect(w.findAll('tbody tr[data-file-id]')).toHaveLength(0)
    expect(w.get('tbody').text()).toContain('맞는 파일이 없어요')
  })

  it('AC38 파일 이름은 파일 탭 링크(?tab=files&file=<id>)이고 전체 경로를 함께 보인다', () => {
    const w = mountTable({ baseQuery: { level: 'JUNIOR' } })

    const link = w.get('tr[data-file-id="3"] a')
    expect(link.attributes('href')).toBe('/?level=JUNIOR&tab=files&file=3')
    expect(w.get('tr[data-file-id="3"]').text()).toContain('src/main/java/todo/TodoMapper.java')
  })

  it('AC38 선별 밖 파일은 글자로 알리고, 연결이 잘렸으면 안내한다', () => {
    const w = mountTable({ structure: { ...STRUCTURE, edgesTruncated: true } })

    expect(w.get('tr[data-file-id="5"]').text()).toContain('선별 밖')
    expect(
      w.get('tr[data-file-id="5"] [data-role="unselected-mark"]').attributes('title'),
    ).toContain('핵심 파일로 고르지 않은')
    expect(w.text()).toContain('연결이 많아 일부만 셌어요')
  })

  it('AC38 파일이 없으면 빈 안내를 보인다', () => {
    const w = mountTable({ structure: { nodes: [], edges: [], unresolved: [] } })

    expect(w.find('table').exists()).toBe(false)
    expect(w.text()).toContain('표로 보일 파일이 없어요')
  })
})
