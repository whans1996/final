import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { registeredHotkeys } from '@/composables/useHotkeys'
import AnalysisStructureTab from '@/components/analysis/AnalysisStructureTab.vue'
import * as analysesApi from '@/api/analyses'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')
// WP-5 AC29: stub 그래프가 노드 패널 동작 슬롯(node-actions)을 그릴 때 쓸 "고른 노드"
const panel = vi.hoisted(() => ({ node: null }))
// U-1b: 그래프는 StructureGraphLoader가 동적 import하는 StructureGraph다. 여기서는 구조를 넘겨받는 stub으로 바꾼다.
// 준비 중·실패·다시 시도(AC14·AC15)는 components/graph/__tests__/StructureGraphLoader.spec.js가 본다
vi.mock('@/components/graph/StructureGraph.vue', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    // Vue의 async 로더는 __esModule(또는 Module 태그)을 보고 default를 꺼낸다
    __esModule: true,
    default: defineComponent({
      name: 'StructureGraph',
      props: { structure: Object, overlay: Object, keepIsolated: Boolean, zoomable: Boolean },
      emits: ['enter', 'up'],
      setup:
        (props, { slots }) =>
        () =>
          h(
            'div',
            {
              'data-role': 'structure-graph',
              'data-nodes': props.structure.nodes.map((n) => n.name).join(','),
              'data-overlay': props.overlay
                ? props.overlay.rails.map((r) => `${r.from}-${r.to}-${r.grade}`).join(',')
                : 'none',
            },
            [
              String(props.structure.edges.length),
              panel.node && slots['node-actions']
                ? h(
                    'div',
                    { 'data-role': 'panel-actions' },
                    slots['node-actions']({ node: panel.node }),
                  )
                : null,
            ],
          ),
    }),
  }
})

function node(fileId, path, layer) {
  return { fileId, path, name: path.split('/').pop(), layer, role: null }
}

const NODES = [
  node(101, 'src/main/java/com/example/todo/TodoController.java', 'controller'),
  node(102, 'src/main/java/com/example/todo/TodoService.java', 'service'),
  node(105, 'frontend/src/api/todoApi.js', 'js'),
  node(106, 'frontend/src/views/TodoView.vue', 'vue'),
  node(107, 'src/main/java/com/example/todo/TodoDto.java', 'domain'),
]

function structure(partial) {
  return {
    nodes: NODES,
    edges: [
      { from: 101, to: 102, type: 'IMPORT', line: 18 },
      { from: 105, to: 101, type: 'HTTP', line: 7 },
      { from: 106, to: 105, type: 'IMPORT', line: 3 },
    ],
    unresolved: [
      {
        fileId: 102,
        line: 5,
        kind: 'IMPORT',
        reason: 'NOT_SELECTED',
        detail: 'com.example.todo.TodoValidator',
      },
      { fileId: 105, line: 15, kind: 'HTTP_CALL', reason: 'URL_UNKNOWN', detail: 'http.get(url)' },
    ],
    edgesTruncated: false,
    unresolvedTruncated: false,
    ...partial,
  }
}

function mountTab(props = {}) {
  return mount(AnalysisStructureTab, {
    // AX-1: 기본 보기는 층 지도라 이 파일의 그래프 테스트는 '파일 관계' 보기로 연다
    props: { analysisId: 42, defaultMode: 'graph', ...props },
    global: { stubs: { RouterLink: RouterLinkStub, FullRunMap: true } },
  })
}

async function enterFolder(wrapper, folder) {
  wrapper.findComponent({ name: 'StructureGraph' }).vm.$emit('enter', { kind: 'folder', folder })
  await flushPromises()
}

// UC-4 AC5: 범례는 접혀 있어 펼친 뒤 읽는다
async function openLegend(wrapper) {
  await wrapper.find('[data-role="legend-toggle"] button').trigger('click')
  await flushPromises()
}

// UC-4 AC11: 긴 목록은 펼쳤을 때만 그린다
async function openList(details) {
  details.element.open = true
  await details.trigger('toggle')
}

function fileLink(fileId) {
  return { query: { tab: 'files', file: String(fileId) } }
}

describe('AnalysisStructureTab (F-21a)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('U-1b AC14·AC15 그래프 진입점에 구조를 넘기고, 범례·연결 목록·확인하지 못한 연결은 그 밖에 그대로 둔다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())

    const wrapper = mountTab()
    await vi.waitFor(() =>
      expect(wrapper.find('[data-role="structure-graph"]').exists()).toBe(true),
    )
    const loader = wrapper.find('[data-role="graph-loader"]')
    // WP-5 AC17: 처음은 폴더 단계라 폴더 사이(frontend/src → src/main/…/todo) HTTP 선 하나만 그린다
    expect(loader.find('[data-role="structure-graph"]').text()).toBe('1')
    for (const selector of [
      '[data-role="legend-toggle"]',
      'details[data-section="edges"]',
      'details[data-section="unresolved"]',
    ]) {
      expect(wrapper.find(selector).exists()).toBe(true)
      expect(loader.find(selector).exists()).toBe(false)
    }
  })

  it('AC14 로딩 문구 뒤 범례와 구조 그래프를 보여 주고, 간선 없는 파일은 접힌 목록에 둔다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())

    const wrapper = mountTab()
    expect(wrapper.text()).toContain('구조를 불러오는 중이에요…')
    await vi.waitFor(() =>
      expect(wrapper.find('[data-role="structure-graph"]').exists()).toBe(true),
    )

    expect(analysesApi.fetchAnalysisStructure).toHaveBeenCalledWith(42, { scope: 'all' })
    // 이슈463: 범례가 간선 종류(색·HTTP 라벨)와 확인 등급(실선·점선)을 나눠 설명한다
    expect(wrapper.find('[data-role="legend"]').exists()).toBe(false)
    await openLegend(wrapper)
    const legend = wrapper.find('[data-role="legend"]').text()
    expect(legend).toContain(
      '종류: 회색 선·닫힌 화살촉 = 코드 참조 · 진한 선·열린 화살촉 + HTTP = API 호출',
    )
    expect(legend).toContain('확인: 실선 = 코드에서 확정')
    expect(legend).not.toContain('점선 = API 호출')

    const isolated = wrapper.find('details[data-section="isolated"]')
    expect(isolated.attributes('open')).toBeUndefined()
    expect(isolated.find('summary').text()).toBe('연결 없는 파일 1개')
    expect(isolated.findAll('li')).toHaveLength(0)
    await openList(isolated)
    expect(isolated.findAll('li').map((li) => li.text())).toEqual([
      'src/main/java/com/example/todo/TodoDto.java',
    ])
    expect(wrapper.find('[data-message="edges-truncated"]').exists()).toBe(false)
  })

  it('WP5_AC15 연결 없는 파일 목록에는 선별 밖 파일(scope=all)을 넣지 않는다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(
      structure({
        nodes: [
          ...NODES,
          {
            fileId: 999,
            path: 'src/test/java/com/example/todo/TodoTest.java',
            name: 'TodoTest.java',
            layer: 'test',
            role: null,
            selected: false,
          },
        ],
      }),
    )

    const wrapper = mountTab()
    await vi.waitFor(() =>
      expect(wrapper.find('details[data-section="isolated"]').exists()).toBe(true),
    )

    expect(wrapper.find('details[data-section="isolated"] summary').text()).toBe(
      '연결 없는 파일 1개',
    )
  })

  it('AC14·AU-1 AC22 간선이 잘렸으면 몇 개만 보이는지 한 줄로 알린다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure({ edgesTruncated: true }))

    const wrapper = mountTab()
    await flushPromises()

    expect(wrapper.find('[data-message="map-truncated"]').text()).toBe('연결이 많아 3개만 보여요')
  })

  it('AC15 연결 목록은 줄마다 "파일:줄 → 파일 (종류)"이고 양쪽 파일 이름은 파일 탭 링크다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())

    const wrapper = mountTab()
    await flushPromises()

    const edges = wrapper.find('details[data-section="edges"]')
    expect(edges.attributes('open')).toBeUndefined()
    expect(edges.find('summary').text()).toBe('연결 목록')
    await openList(edges)
    const rows = edges.findAll('li')
    expect(rows.map((li) => li.text().replace(/\s+/g, ' '))).toEqual([
      'TodoController.java:18 → TodoService.java (코드 참조)',
      'todoApi.js:7 → TodoController.java (API 호출)',
      'TodoView.vue:3 → todoApi.js (코드 참조)',
    ])
    const links = rows[2].findAllComponents(RouterLinkStub)
    expect(links.map((l) => l.props('to'))).toEqual([fileLink(106), fileLink(105)])
  })

  it('AC15 확인하지 못한 연결은 "파일:줄 · 사유 · detail"로 접어 보여 주고, 없으면 그리지 않는다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())

    const wrapper = mountTab()
    await flushPromises()

    const unresolved = wrapper.find('details[data-section="unresolved"]')
    expect(unresolved.attributes('open')).toBeUndefined()
    expect(unresolved.find('summary').text()).toBe('확인하지 못한 연결 2개')
    await openList(unresolved)
    expect(unresolved.findAll('li').map((li) => li.text().replace(/\s+/g, ' '))).toEqual([
      'TodoService.java:5 · 분석에 포함되지 않은 프로젝트 파일을 참조해요 · com.example.todo.TodoValidator',
      'todoApi.js:15 · 요청 주소가 실행 중에 정해져 코드만으로 확정할 수 없어요 · http.get(url)',
    ])

    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure({ unresolved: [] }))
    const empty = mountTab()
    await flushPromises()
    expect(empty.find('details[data-section="unresolved"]').exists()).toBe(false)
  })

  it('AC15·WP5_AC17 간선이 0개여도 지도(경로 표시줄·확대)를 그리고 안내와 레이어별 파일 목록을 함께 두며 확인하지 못한 연결은 그대로 둔다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure({ edges: [] }))

    const wrapper = mountTab()
    await vi.waitFor(() =>
      expect(wrapper.find('[data-role="structure-graph"]').exists()).toBe(true),
    )

    // AU-1 AC22: 이유를 붙인 한 줄
    expect(wrapper.find('[data-message="map-no-edges"]').text()).toBe(
      '연결을 찾지 못했어요 (확인하지 못한 연결 2개는 아래 목록에 있어요)',
    )
    expect(wrapper.findAll('[data-message^="map-"]')).toHaveLength(1)
    // Codex #438 P1: 연결이 없는 분석도 폴더 → 파일 → 메서드로 들어갈 수 있다
    expect(wrapper.find('[data-role="map-trail"]').exists()).toBe(true)
    expect(wrapper.find('[data-role="legend-toggle"]').exists()).toBe(true)
    expect(wrapper.find('details[data-section="edges"]').exists()).toBe(false)
    expect(wrapper.find('details[data-section="isolated"]').exists()).toBe(false)
    const groups = wrapper.findAll('[data-layer-group]')
    expect(groups.map((g) => g.find('h3').text())).toEqual([
      'API 입구',
      '업무 처리',
      '화면',
      '화면 도우미',
      '데이터 모양',
    ])
    expect(groups[0].findAll('li').map((li) => li.text())).toEqual([
      'src/main/java/com/example/todo/TodoController.java',
    ])
    expect(wrapper.find('details[data-section="unresolved"]').exists()).toBe(true)
  })

  it('AC15 API가 실패하면 서버 메시지와 다시 시도를 보여 주고, 다시 시도하면 불러온다', async () => {
    analysesApi.fetchAnalysisStructure.mockRejectedValueOnce(
      apiError(404, { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' }),
    )
    analysesApi.fetchAnalysisStructure.mockResolvedValueOnce(structure())

    const wrapper = mountTab()
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe('분석을 찾을 수 없어요.')
    await wrapper.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()

    expect(analysesApi.fetchAnalysisStructure).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="legend-toggle"]').exists()).toBe(true)
  })

  describe('흐름 겹치기 (WP-5 AC6)', () => {
    const FLOWS = [
      {
        id: 9,
        method: 'POST',
        path: '/api/todos',
        status: 'DONE',
        steps: [
          { no: 1, fileId: 101, grade: 'CODE' },
          { no: 2, fileId: 102, grade: 'AI' },
        ],
      },
      { id: 10, method: 'GET', path: '/api/todos', status: 'DONE', steps: [] },
      { id: 11, method: 'DELETE', path: '/api/todos/{id}', status: 'PENDING', steps: null },
    ]

    it('WP5_AC6 DONE 흐름만 고를 수 있고, 고른 흐름(flowId)을 지도에 겹치며 바꾸면 select-flow를 낸다', async () => {
      analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
      analysesApi.fetchAnalysisFlows.mockResolvedValue(FLOWS)
      const w = mountTab({ flowId: 9 })
      await flushPromises()

      const select = w.find('[data-e2e="flow-overlay"]')
      expect(select.findAll('option').map((o) => o.text())).toEqual([
        '겹치지 않음',
        'POST /api/todos (정상)',
        'GET /api/todos (정상)',
      ])
      expect(select.element.value).toBe('9')
      // 폴더 단계에서는 두 단계가 같은 폴더라 선로가 없고, 그 폴더로 들어가면 파일 사이 선로가 보인다 (WP-5 AC17)
      expect(w.find('[data-role="structure-graph"]').attributes('data-overlay')).toBe('')
      await enterFolder(w, 'src/main/java/com/example/todo')
      expect(w.find('[data-role="structure-graph"]').attributes('data-overlay')).toBe('101-102-AI')
      await openLegend(w)
      expect(w.find('[data-role="legend"]').text()).toContain('굵은 선 = 흐름')

      await select.setValue('10')
      expect(w.emitted('select-flow')).toEqual([[10]])
      await select.setValue('')
      expect(w.emitted('select-flow')[1]).toEqual([null])
    })

    it('WP5_AC6 겹치지 않음이면 지금 그래프 그대로이고, DONE 흐름이 없으면 안내만 보인다', async () => {
      analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
      analysesApi.fetchAnalysisFlows.mockResolvedValue([FLOWS[2]])
      const w = mountTab()
      await flushPromises()

      expect(w.find('[data-role="structure-graph"]').attributes('data-overlay')).toBe('none')
      expect(w.find('[data-message="no-flows"]').text()).toBe(
        '흐름을 만들면 지도 위에 겹쳐 볼 수 있어요.',
      )
    })

    it('WP5_AC6 고른 흐름의 단계 파일이 지도에 없으면 겹치지 않고(흐리지 않고) 안내한다', async () => {
      analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
      analysesApi.fetchAnalysisFlows.mockResolvedValue([
        {
          id: 12,
          method: 'GET',
          path: '/x',
          status: 'DONE',
          steps: [
            { no: 1, fileId: null, grade: 'AI' },
            { no: 2, fileId: 999, grade: 'AI' },
          ],
        },
      ])
      const w = mountTab({ flowId: 12 })
      await flushPromises()

      expect(w.find('[data-role="structure-graph"]').attributes('data-overlay')).toBe('none')
      expect(w.find('[data-message="flow-off-map"]').text()).toBe('이 흐름의 파일이 지도에 없어요.')
      await openLegend(w)
      expect(w.find('[data-role="legend"]').text()).not.toContain('굵은 선')
    })

    it('WP5_AC26 같은 API의 실패 경로 흐름은 따로 고르고, 단계가 없는 실패 경로는 겹치기 목록에서 뺀다', async () => {
      analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
      analysesApi.fetchAnalysisFlows.mockResolvedValue([
        FLOWS[0],
        { ...FLOWS[0], id: 13, scenario: 'FAILURE' },
        {
          id: 14,
          method: 'GET',
          path: '/api/todos',
          scenario: 'FAILURE',
          status: 'DONE',
          steps: [],
        },
      ])
      const w = mountTab({ flowId: 9 })
      await flushPromises()

      const select = w.find('[data-e2e="flow-overlay"]')
      expect(select.findAll('option').map((o) => o.text())).toEqual([
        '겹치지 않음',
        'POST /api/todos (정상)',
        'POST /api/todos (실패 경로)',
      ])
      await select.setValue('13')
      expect(w.emitted('select-flow')).toEqual([[13]])
    })

    it('WP5_AC6 흐름 목록을 못 받아도 지도는 그대로다', async () => {
      analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
      analysesApi.fetchAnalysisFlows.mockRejectedValue(apiError(500, 'COMMON_500', '오류'))
      const w = mountTab({ flowId: 9 })
      await flushPromises()

      expect(w.find('[data-section="flow-overlay"]').exists()).toBe(false)
      expect(w.find('[data-role="structure-graph"]').exists()).toBe(true)
    })
  })
})

describe('AnalysisStructureTab 코드 지도 확대 (WP-5 AC17·AC18)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
  })

  it('WP5_AC17 처음은 폴더 단계이고 폴더로 들어가면 파일, 경로 표시줄·− 위로로 돌아온다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    const w = mountTab()
    await flushPromises()

    const graph = () => w.find('[data-role="structure-graph"]')
    expect(graph().attributes('data-nodes')).toBe('frontend/src,src/main/java/com/example/todo')
    expect(w.findComponent({ name: 'StructureGraph' }).props()).toMatchObject({
      keepIsolated: true,
      zoomable: true,
    })
    expect(w.find('[data-action="zoom-up"]').exists()).toBe(false)

    await enterFolder(w, 'src/main/java/com/example/todo')
    expect(graph().attributes('data-nodes')).toBe(
      'TodoController.java,TodoService.java,TodoDto.java',
    )
    const crumbs = w.findAll('[data-crumb]')
    expect(crumbs.map((c) => c.text())).toEqual(['전체', 'src/main/java/com/example/todo'])
    expect(crumbs[1].attributes('aria-current')).toBe('location')

    await w.find('[data-action="zoom-up"]').trigger('click')
    expect(graph().attributes('data-nodes')).toBe('frontend/src,src/main/java/com/example/todo')

    await enterFolder(w, 'frontend/src')
    await w.find('[data-crumb="0"]').trigger('click')
    expect(graph().attributes('data-nodes')).toBe('frontend/src,src/main/java/com/example/todo')
  })

  it('WP5_AC17·AU-1 AC22 선별 밖 파일이 잘렸으면 인덱스 파일 N개 중 몇 개만 보이는지 알린다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(
      structure({ nodesTruncated: true, edgesTruncated: true }),
    )
    const w = mountTab({ totalFiles: 1450 })
    await flushPromises()

    expect(w.find('[data-message="map-truncated"]').text()).toBe('파일 1450개 중 5개만 보여요')
    expect(w.findAll('[data-message^="map-"]')).toHaveLength(1)
  })

  it('WP5_AC18·AU-1 AC23 파일을 더블클릭하면 지도는 그대로 두고 옆 패널에 메서드와 코드를 보이며, 메서드를 누르면 패널 안에서 그 줄을 보인다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    analysesApi.fetchAnalysisFile.mockResolvedValue({
      content: Array.from({ length: 60 }, (_, i) => `line ${i + 1}`).join('\n'),
    })
    analysesApi.fetchFileSymbols.mockResolvedValue({
      symbols: [
        { name: 'create', kind: 'METHOD', startLine: 40, endLine: 52 },
        { name: 'TodoService', kind: 'CONSTRUCTOR', startLine: 12, endLine: 12 },
      ],
    })
    const w = mountTab()
    await flushPromises()
    await enterFolder(w, 'src/main/java/com/example/todo')

    w.findComponent({ name: 'StructureGraph' }).vm.$emit('enter', {
      kind: 'file',
      fileId: 102,
      name: 'TodoService.java',
      path: 'src/main/java/com/example/todo/TodoService.java',
    })
    await flushPromises()

    expect(analysesApi.fetchFileSymbols).toHaveBeenCalledWith(42, 102)
    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledWith(42, 102)
    // 지도를 바꾸지 않는다
    expect(w.find('[data-role="structure-graph"]').attributes('data-nodes')).toBe(
      'TodoController.java,TodoService.java,TodoDto.java',
    )
    const methods = w.get('[data-section="methods"]')
    expect(methods.text()).toContain('메서드 · L40-52')
    await methods.findAll('[data-action="open-symbol"]')[0].trigger('click')
    const preview = methods.get('[data-role="code-preview"]').text()
    expect(preview).toContain('line 40')
    expect(preview).toContain('line 52')
    // UX-7 AC11: 앞뒤 맥락 2줄까지 보이고 메서드 줄(40~52)만 칠한다
    expect(preview).toContain('line 54')
    expect(preview).not.toContain('line 55')
    const hl = methods.findAll('[data-role="code-preview"] [data-hl]').map((l) => l.text())
    expect(hl).toHaveLength(13)
    expect(hl[0]).toContain('line 40')
    expect(hl.at(-1)).toContain('line 52')
    expect(methods.getComponent(RouterLinkStub).props('to')).toEqual({
      query: { tab: 'files', file: '102', lines: '40-52' },
    })

    await w.find('[data-action="close-methods"]').trigger('click')
    expect(w.find('[data-section="methods"]').exists()).toBe(false)
  })

  it('WP5_AC18 메서드가 없으면 안내, 실패하면 다시 시도', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    analysesApi.fetchFileSymbols
      .mockRejectedValueOnce(
        apiError(404, { code: 'ANALYSIS_001', message: '파일을 찾을 수 없어요.' }),
      )
      .mockResolvedValueOnce({ symbols: [] })
    analysesApi.fetchAnalysisFile.mockResolvedValue({ content: 'x' })
    const w = mountTab()
    await flushPromises()
    w.findComponent({ name: 'StructureGraph' }).vm.$emit('enter', {
      kind: 'file',
      fileId: 105,
      name: 'todoApi.js',
      path: 'frontend/src/api/todoApi.js',
    })
    await flushPromises()

    expect(w.find('[role="alert"]').text()).toBe('파일을 찾을 수 없어요.')
    await w.find('[data-action="retry-symbols"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-message="no-symbols"]').text()).toContain('메서드를 찾지 못했어요')
  })
})

describe('AnalysisStructureTab 여기서 시작 (WP-5 AC29)', () => {
  const APIS = [
    { method: 'GET', path: '/api/todos', fileId: 101 },
    { method: 'POST', path: '/api/todos', fileId: 101 },
  ]
  const SERVICE = { fileId: 102, name: 'TodoService.java', path: NODES[1].path }

  beforeEach(() => {
    vi.resetAllMocks()
    panel.node = SERVICE
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
  })

  afterEach(() => {
    panel.node = null
    vi.useRealTimers()
  })

  async function startFrom(w, api, scenario = 'NORMAL') {
    if (!w.find('[data-section="start-here"]').exists()) {
      await w.get('[data-action="start-here"]').trigger('click')
    }
    await w.get(`[data-start-api="${api}"]`).setValue(true)
    await w.get(`[data-start-scenario="${scenario}"]`).setValue(true)
    await w.get('[data-action="start-flow"]').trigger('click')
    await flushPromises()
  }

  it('WP5_AC29 서비스 파일에서 간선을 거꾸로 따라 컨트롤러의 API를 보이고, 이미 DONE 흐름이면 요청 없이 겹친다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      {
        id: 9,
        method: 'POST',
        path: '/api/todos',
        status: 'DONE',
        steps: [{ no: 1, fileId: 101 }],
      },
    ])
    const w = mountTab({ mine: true, apis: APIS })
    await flushPromises()

    await w.get('[data-action="start-here"]').trigger('click')
    expect(w.findAll('[data-start-api]').map((el) => el.attributes('data-start-api'))).toEqual([
      'GET /api/todos',
      'POST /api/todos',
    ])
    await startFrom(w, 'POST /api/todos')

    expect(analysesApi.requestAnalysisFlows).not.toHaveBeenCalled()
    expect(w.emitted('select-flow')).toEqual([[9]])
  })

  it('WP5_AC29 없는 흐름이면 시나리오와 함께 만들기를 요청하고, DONE이 되면 겹친다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysisFlows.mockResolvedValueOnce([])
    const pending = {
      id: 20,
      method: 'GET',
      path: '/api/todos',
      scenario: 'FAILURE',
      status: 'PENDING',
    }
    analysesApi.requestAnalysisFlows.mockResolvedValue([pending])
    const w = mountTab({ mine: true, apis: APIS })
    await flushPromises()

    await startFrom(w, 'GET /api/todos', 'FAILURE')
    expect(analysesApi.requestAnalysisFlows).toHaveBeenCalledWith(42, [
      { method: 'GET', path: '/api/todos', scenario: 'FAILURE' },
    ])
    expect(w.get('[data-message="start-flow"]').text()).toContain('만드는 중')

    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      { ...pending, status: 'DONE', steps: [{ no: 1, fileId: 101 }] },
    ])
    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()

    expect(w.emitted('select-flow')).toEqual([[20]])
    expect(w.find('[data-message="start-flow"]').exists()).toBe(false)
  })

  it('WP5_AC29 요청이 거절되면 서버 메시지를 보인다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.requestAnalysisFlows.mockRejectedValue(
      apiError(400, {
        code: 'ANALYSIS_003',
        message: '실행 흐름은 분석 하나에 6개까지 만들 수 있어요.',
      }),
    )
    const w = mountTab({ mine: true, apis: APIS })
    await flushPromises()

    await startFrom(w, 'GET /api/todos')

    expect(w.get('[data-error="start-flow"]').text()).toBe(
      '실행 흐름은 분석 하나에 6개까지 만들 수 있어요.',
    )
  })

  it('WP5_AC30 지도에서 고르지 않은 파일을 분석에 넣으면 구조를 다시 받고 selection-changed를 낸다', async () => {
    panel.node = { ...SERVICE, unselected: true }
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const updated = { id: 102, selected: true, explainStatus: 'PENDING' }
    analysesApi.updateFileSelected.mockResolvedValue(updated)
    const w = mountTab({ mine: true, apis: APIS })
    await flushPromises()

    await w.get('[data-action="include-file"]').trigger('click')
    await flushPromises()

    expect(analysesApi.updateFileSelected).toHaveBeenCalledWith(42, 102, true)
    expect(analysesApi.fetchAnalysisStructure).toHaveBeenCalledTimes(2)
    expect(w.emitted('selection-changed')).toEqual([[updated]])
    expect(w.get('[data-message="include"]').text()).toContain('파일 탭에서 만들어지고 있어요')
  })

  it('WP5_AC30 지도에서 넣기가 거절되면 서버 메시지를 보인다', async () => {
    panel.node = { ...SERVICE, unselected: true }
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.updateFileSelected.mockRejectedValue(
      apiError(429, { code: 'ANALYSIS_011', message: '오늘 받을 수 있는 설명을 다 썼어요.' }),
    )
    const w = mountTab({ mine: true, apis: APIS })
    await flushPromises()

    await w.get('[data-action="include-file"]').trigger('click')
    await flushPromises()

    expect(w.get('[data-error="include"]').text()).toBe('오늘 받을 수 있는 설명을 다 썼어요.')
    expect(w.emitted('selection-changed')).toBeUndefined()
  })

  it('WP5_AC29 남의 분석에서는 "여기서 시작"이 없다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const w = mountTab({ mine: false, apis: APIS })
    await flushPromises()

    expect(w.find('[data-role="structure-graph"]').exists()).toBe(true)
    expect(w.find('[data-action="start-here"]').exists()).toBe(false)
  })
})

describe('AnalysisStructureTab 단축키 정리 (PR #501 Codex)', () => {
  it('UC-5 AC4 숨겼다 다시 연 뒤 화면을 떠나면 "-" 단축키 등록이 남지 않는다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue({ nodes: [], edges: [], unresolved: [] })
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const label = '코드 지도 한 단계 위로'
    // 앞 테스트가 남긴 지도 등록이 있을 수 있어 처음 수와 비교한다
    const count = () => registeredHotkeys().filter((h) => h.label === label).length
    const base = count()
    const wrapper = mountTab({ active: true })
    await flushPromises()
    expect(count()).toBe(base + 1)
    await wrapper.setProps({ active: false })
    expect(count()).toBe(base)
    await wrapper.setProps({ active: true })
    expect(count()).toBe(base + 1)
    wrapper.unmount()
    expect(count()).toBe(base)
  })
})

describe('AnalysisStructureTab 겹친 갱신 (PR 499 Codex)', () => {
  it('UC-5 AC4 다른 탭 변경으로 갱신이 겹치면 늦게 끝난 이전 응답이 최신 지도를 덮지 않는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    const w = mountTab({ dataVersion: 0 })
    await flushPromises()

    let resolveOld
    const old = new Promise((r) => (resolveOld = r))
    const latest = structure({ nodes: NODES.slice(0, 1) })
    analysesApi.fetchAnalysisStructure.mockReturnValueOnce(old).mockResolvedValueOnce(latest)
    await w.setProps({ dataVersion: 1 })
    await w.setProps({ dataVersion: 2 })
    await flushPromises()
    resolveOld(structure())
    await flushPromises()

    const graph = w.findComponent({ name: 'StructureGraph' })
    expect(graph.props('structure').nodes).toHaveLength(1)
    w.unmount()
  })
})

describe('AnalysisStructureTab 처음 조회를 대신한 갱신 (PR 499 Codex)', () => {
  it('UC-5 AC4 처음 조회 중에 갱신이 들어와도 갱신이 끝나면 지도를 보인다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    let resolveFirst
    analysesApi.fetchAnalysisStructure
      .mockReturnValueOnce(new Promise((r) => (resolveFirst = r)))
      .mockResolvedValueOnce(structure())
    const w = mountTab({ dataVersion: 0 })
    await w.setProps({ dataVersion: 1 })
    await flushPromises()
    resolveFirst(structure())
    await flushPromises()
    expect(w.findComponent({ name: 'StructureGraph' }).exists()).toBe(true)
    w.unmount()
  })

  it('UC-5 AC4 처음 조회를 대신한 갱신이 실패하면 에러를 보인다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchAnalysisStructure
      .mockReturnValueOnce(new Promise(() => {}))
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '지도 실패' }))
    const w = mountTab({ dataVersion: 0 })
    await w.setProps({ dataVersion: 1 })
    await flushPromises()
    expect(w.text()).toContain('지도 실패')
    w.unmount()
  })
})

describe('AnalysisStructureTab UC-4 코드 지도', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('UC-4 AC5·AU-1 AC21 그림 범례는 늘 보이고 자세한 글 범례는 접혀 있어 "범례 자세히"로 펼친다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    const w = mountTab()
    await flushPromises()

    expect(w.find('[data-role="map-hint"]').text()).toContain('폴더를 누르면 안으로')
    expect(w.find('[data-role="map-legend"]').text()).toContain('A가 B를 불러 씀')
    expect(w.find('[data-role="map-legend"]').text()).toContain('선 위 숫자 = 호출 수')
    const toggle = w.find('[data-role="legend-toggle"] button')
    expect(toggle.text()).toContain('범례 자세히')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    expect(w.find('[data-role="legend"]').exists()).toBe(false)

    await openLegend(w)
    expect(w.find('[data-role="legend"]').text()).toContain('종류:')
  })

  it('UC-4 AC6 선별 파일 대부분이 한 폴더 아래면 처음부터 그 폴더에 들어가 있고 "− 위로"로 나간다', async () => {
    const base = 'src/main/java/io/spring'
    analysesApi.fetchAnalysisStructure.mockResolvedValue(
      structure({
        nodes: [
          node(1, `${base}/api/ArticleApi.java`, 'controller'),
          node(2, `${base}/api/UserApi.java`, 'controller'),
          node(3, `${base}/core/ArticleService.java`, 'service'),
          node(4, `${base}/core/UserService.java`, 'service'),
          node(5, `${base}/App.java`, 'other'),
          { ...node(6, 'build.gradle', 'other'), selected: false },
        ],
        edges: [{ from: 1, to: 3, type: 'IMPORT', line: 4 }],
        unresolved: [],
      }),
    )
    const w = mountTab()
    await flushPromises()

    const crumbs = () => w.findAll('[data-crumb]').map((c) => c.text())
    expect(crumbs().at(-1)).toBe('src/main/java/io/spring')
    await w.find('[data-action="zoom-up"]').trigger('click')
    expect(w.find('[data-action="zoom-up"]').exists()).toBe(false)
  })

  it('UC-4 AC10 생성 코드 때문에 못 찾은 연결은 따로 접어 묶고, 나머지는 원래 목록에 남는다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(
      structure({
        unresolved: [
          {
            fileId: 101,
            line: 9,
            kind: 'IMPORT',
            reason: 'NOT_SELECTED',
            detail: 'DgsConstants.ARTICLE',
          },
          {
            fileId: 102,
            line: 5,
            kind: 'IMPORT',
            reason: 'NOT_SELECTED',
            detail: 'com.example.todo.TodoValidator',
          },
        ],
      }),
    )
    const w = mountTab()
    await flushPromises()

    const others = w.find('details[data-section="unresolved"]')
    expect(others.find('summary').text()).toBe('확인하지 못한 연결 1개')
    const generated = w.find('details[data-section="unresolved-generated"]')
    expect(generated.attributes('open')).toBeUndefined()
    expect(generated.find('summary').text()).toBe('생성 코드 때문에 확인하지 못한 연결 1개')
    await openList(generated)
    expect(generated.findAll('li').map((li) => li.text().replace(/\s+/g, ' '))).toEqual([
      'TodoController.java:9 · DgsConstants.ARTICLE',
    ])
  })

  it('UC-4 AC11 접힌 목록은 항목을 그리지 않고, 펼치면 그리며 다시 접으면 지운다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    const w = mountTab()
    await flushPromises()

    const edges = w.find('details[data-section="edges"]')
    expect(edges.findAll('li')).toHaveLength(0)
    await openList(edges)
    expect(edges.findAll('li')).toHaveLength(3)
    edges.element.open = false
    await edges.trigger('toggle')
    expect(edges.findAll('li')).toHaveLength(0)
  })

  it('AU-1 AC19 기본 보기는 공부용 지도(선별 파일을 층 순서로)이고 "층 지도"·"폴더로 보기"는 보조 보기다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    const wrapper = mount(AnalysisStructureTab, {
      props: { analysisId: 42 },
      global: { stubs: { RouterLink: RouterLinkStub, FullRunMap: true } },
    })
    await flushPromises()
    expect(wrapper.find('[data-view-panel="study"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-study-node]').length).toBeGreaterThan(0)
    expect(wrapper.findAll('[data-study-edge]').length).toBeGreaterThan(0)
    expect(wrapper.get('[data-view="graph"]').text()).toBe('폴더로 보기')
    expect(wrapper.findComponent({ name: 'FullRunMap' }).exists()).toBe(false)

    await wrapper.find('[data-view="layers"]').trigger('click')
    expect(wrapper.findComponent({ name: 'FullRunMap' }).exists()).toBe(true)
    await wrapper.find('[data-view="graph"]').trigger('click')
    expect(wrapper.findComponent({ name: 'FullRunMap' }).exists()).toBe(false)
    expect(wrapper.find('[data-view-panel="study"]').exists()).toBe(false)
  })

  it('AX-1 AC42·AU-1 AC19 예전 바뀐 부분 주소(initialChanged)로 오면 공부용 지도 대신 비교를 받는 층 지도로 연다 (Codex #549)', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    localStorage.setItem('vibenote.mapView', 'table')
    const wrapper = mount(AnalysisStructureTab, {
      props: { analysisId: 42, initialChanged: true, initialBase: 7 },
      global: { stubs: { RouterLink: RouterLinkStub, FullRunMap: true } },
    })
    await flushPromises()
    localStorage.removeItem('vibenote.mapView')

    const map = wrapper.findComponent({ name: 'FullRunMap' })
    expect(map.exists()).toBe(true)
    expect(map.attributes('initial-changed')).toBe('true')
    expect(map.attributes('initial-base')).toBe('7')
    expect(wrapper.find('[data-view-panel="study"]').exists()).toBe(false)
  })

  it('AU-1 AC23 공부용 지도에서 파일을 누르면 지도는 그대로 두고 옆 패널을 연다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    analysesApi.fetchFileSymbols.mockResolvedValue({ symbols: [] })
    analysesApi.fetchAnalysisFile.mockResolvedValue({ content: 'class A {}' })
    const wrapper = mount(AnalysisStructureTab, {
      props: { analysisId: 42 },
      global: { stubs: { RouterLink: RouterLinkStub, FullRunMap: true } },
    })
    await flushPromises()
    const node = wrapper.get('[data-study-node="102"]')
    await node.trigger('dblclick')
    await flushPromises()
    expect(wrapper.find('[data-view-panel="study"]').exists()).toBe(true)
    expect(wrapper.get('[data-section="methods"]').text()).toContain('TodoService.java')
    expect(node.attributes('aria-pressed')).toBe('true')
  })
})

describe('AnalysisStructureTab 표로 보기 (NU-3 AC39)', () => {
  const KEY = 'vibenote.mapView'

  function mountDefault(props = {}) {
    return mount(AnalysisStructureTab, {
      props: { analysisId: 42, ...props },
      global: { stubs: { RouterLink: RouterLinkStub, FullRunMap: true } },
    })
  }

  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.clear()
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
  })

  afterEach(() => {
    vi.restoreAllMocks()
    localStorage.clear()
  })

  it('NU3_AC39 "표로 보기"를 누르면 층 지도·그래프 대신 CodeMapTable이 보이고 선택을 localStorage에 남긴다', async () => {
    const wrapper = mountDefault()
    await flushPromises()
    expect(wrapper.get('[data-view="table"]').text()).toBe('표로 보기')
    expect(wrapper.findComponent({ name: 'CodeMapTable' }).exists()).toBe(false)

    await wrapper.get('[data-view="table"]').trigger('click')
    await flushPromises()
    const table = wrapper.findComponent({ name: 'CodeMapTable' })
    expect(table.exists()).toBe(true)
    expect(table.props('structure').nodes).toHaveLength(NODES.length)
    expect(wrapper.findComponent({ name: 'FullRunMap' }).exists()).toBe(false)
    expect(wrapper.findComponent({ name: 'StructureGraph' }).exists()).toBe(false)
    expect(localStorage.getItem(KEY)).toBe('table')

    await wrapper.get('[data-view="layers"]').trigger('click')
    expect(wrapper.findComponent({ name: 'FullRunMap' }).exists()).toBe(true)
    expect(localStorage.getItem(KEY)).toBe('layers')
  })

  it('NU3_AC39 저장해 둔 표 보기로 다시 열고, 흐름을 겹쳐 열면 그래프가 먼저다', async () => {
    localStorage.setItem(KEY, 'table')
    const wrapper = mountDefault()
    await flushPromises()
    expect(wrapper.findComponent({ name: 'CodeMapTable' }).exists()).toBe(true)
    // 흐름 겹치기로 그래프가 되어도 사람이 고른 저장값은 그대로다
    await wrapper.setProps({ flowId: 7 })
    await flushPromises()
    expect(wrapper.findComponent({ name: 'StructureGraph' }).exists()).toBe(true)
    expect(localStorage.getItem(KEY)).toBe('table')

    const withFlow = mountDefault({ flowId: 7 })
    await flushPromises()
    expect(withFlow.findComponent({ name: 'CodeMapTable' }).exists()).toBe(false)
    expect(withFlow.findComponent({ name: 'StructureGraph' }).exists()).toBe(true)
  })

  it('NU3_AC39 저장값이 표가 아니면 화면이 정한 기본 보기(공부용 지도, AU-1 AC19)를 따른다', async () => {
    localStorage.setItem(KEY, 'graph')
    const wrapper = mountDefault()
    await flushPromises()
    expect(wrapper.find('[data-view-panel="study"]').exists()).toBe(true)
  })

  it('NU3_AC39 저장소가 막혀도 이번 방문에서는 표 보기로 바뀐다', async () => {
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('blocked')
    })
    const wrapper = mountDefault()
    await flushPromises()
    expect(wrapper.find('[data-view-panel="study"]').exists()).toBe(true)

    await wrapper.get('[data-view="table"]').trigger('click')
    await flushPromises()
    expect(wrapper.findComponent({ name: 'CodeMapTable' }).exists()).toBe(true)
  })
})

describe('AnalysisStructureTab 코드 지도 2차 (UX-7 7b)', () => {
  function mountStudy() {
    analysesApi.fetchAnalysisStructure.mockResolvedValue(structure())
    analysesApi.fetchAnalysisFlows.mockResolvedValue([
      {
        id: 9,
        status: 'DONE',
        method: 'GET',
        path: '/api/todos',
        scenario: 'NORMAL',
        steps: [
          { no: 1, fileId: 106, title: '목록 화면' },
          { no: 2, fileId: 105, title: '요청 보내기' },
          { no: 3, fileId: 101, title: '요청 받기' },
        ],
      },
    ])
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [{ concept: { id: 7, name: 'REST API' }, fileId: 101 }],
    })
    analysesApi.fetchFileSymbols.mockResolvedValue({ symbols: [] })
    analysesApi.fetchAnalysisFile.mockResolvedValue({
      content: Array.from({ length: 20 }, (_, i) =>
        i === 17 ? '    todoService.findAll();' : `// ${i + 1}`,
      ).join('\n'),
    })
    return mount(AnalysisStructureTab, {
      props: { analysisId: 42, defaultMode: 'study' },
      global: { stubs: { RouterLink: RouterLinkStub, FullRunMap: true } },
    })
  }

  beforeEach(() => localStorage.clear())

  it('AC38 보기 탭은 "그림"·"목록"(UX-17 AC29)이고 나머지 보기는 "다른 보기 ▾" 안에 있다', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    expect(wrapper.findAll('[role="tab"]').map((t) => t.text())).toEqual(['그림', '목록'])
    const other = wrapper.get('[data-role="other-views"]')
    expect(other.get('summary').text()).toContain('다른 보기')
    expect(other.findAll('[data-view]').map((b) => b.text())).toEqual([
      '층별로 보기',
      '폴더로 보기',
      '표로 보기',
    ])
  })

  it('AC32·AC33·AC35 파일을 고르면 패널이 역할 → 부르는 곳 → 불리는 곳 → 메서드 → 관련 개념 → 코드(접힘) 순서이고, 그 파일 선에 이름표가 붙는다', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    await wrapper.get('[data-study-node="101"]').trigger('click')
    await flushPromises()
    const panel = wrapper.get('[data-section="methods"]')
    const order = panel
      .findAll('[data-section], [data-fold]')
      .map((el) => el.attributes('data-section') ?? el.attributes('data-fold'))
    expect(order).toEqual(['calls', 'called-by', 'symbols', 'file-concepts', 'code'])
    expect(panel.get('[data-section="calls"]').text()).toContain('TodoService.java')
    expect(panel.get('[data-section="called-by"]').text()).toContain('todoApi.js')
    expect(panel.get('[data-section="file-concepts"]').text()).toContain('REST API')
    expect(panel.get('[data-fold="code"]').attributes('open')).toBeUndefined()
    // AC35 근거 줄(18번째)의 호출 이름
    expect(wrapper.get('[data-key="101-102"] [data-role="edge-label"]').text()).toBe(
      'findAll() 호출',
    )
    // AC33 연결 항목을 누르면 그 파일이 고른 파일이 된다
    await panel.get('[data-section="called-by"] [data-action="select-connection"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-section="methods"] h3').text()).toBe('todoApi.js')
  })

  it('AC34·AC36 선 종류마다 모양이 다르고, 선을 누르면 "왜 연결됐나" 카드가 근거 줄·쉬운 문장·관련 개념을 보인다', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    await wrapper.get('[data-action="toggle-all-lines"]').trigger('click')
    const http = wrapper.get('[data-key="105-101"] path[data-type="HTTP"]')
    expect(http.classes()).toContain('stroke-info')
    expect(wrapper.get('[data-key="101-102"] path[data-type="IMPORT"]').classes()).toContain(
      'stroke-border-input',
    )
    await wrapper.get('[data-key="105-101"] [data-action="edge-why"]').trigger('click')
    await flushPromises()
    const why = wrapper.get('[data-section="why-edge"]')
    expect(why.text()).toContain('HTTP 요청')
    expect(why.get('[data-action="why-evidence"]').text()).toContain('todoApi.js:7')
    expect(why.findComponent('[data-action="why-concept"]').props('to')).toEqual({
      path: '/concepts',
      query: { keyword: 'REST' },
    })
  })

  it('AC39 지도 따라 읽기는 단계마다 노드와 선 하나를 밝히고 이전·다음·끝이 있다', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    await wrapper.get('[data-action="start-tour"]').trigger('click')
    await flushPromises()
    const step = wrapper.get('[data-role="tour-step"]')
    expect(step.text()).toContain('1/')
    expect(step.text()).toContain('화면 · TodoView.vue')
    await wrapper.get('[data-action="tour-next"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-key="106-105"]').attributes('data-state')).toBe('on')
    // UX-17 AC30: 그 단계의 선 말고는 그리지 않는다
    expect(wrapper.findAll('[data-study-edge]')).toHaveLength(1)
    await wrapper.get('[data-action="tour-end"]').trigger('click')
    expect(wrapper.find('[data-role="tour-step"]').exists()).toBe(false)
  })

  it('AC40·AC41 실행 흐름을 투어 순서로 고를 수 있고, 공부용 지도에 흐름 번호 배지를 겹친다', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    await wrapper.get('[data-role="tour-source"]').setValue('9')
    await wrapper.get('[data-action="start-tour"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-role="tour-step"]').text()).toContain('1단계 · TodoView.vue')

    await wrapper.setProps({ flowId: 9 })
    await flushPromises()
    expect(wrapper.find('[data-view-panel="study"]').exists()).toBe(true)
    expect(wrapper.get('[data-step-badge="105"]').text()).toBe('2')
  })

  it('AC50 투어 끝까지 읽으면 tour-done을 알리고, ?tour=1이면 지도 따라 읽기를 바로 연다', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    await wrapper.setProps({ autoTour: true })
    await flushPromises()
    expect(wrapper.find('[data-role="tour-step"]').exists()).toBe(true)
    for (let i = 0; i < 10 && wrapper.find('[data-action="tour-next"]').exists(); i++) {
      await wrapper.get('[data-action="tour-next"]').trigger('click')
    }
    await wrapper.get('[data-action="tour-done"]').trigger('click')
    expect(wrapper.emitted('tour-done')).toHaveLength(1)
    expect(wrapper.find('[data-role="tour-step"]').exists()).toBe(false)
  })

  it('개념 연결이 바뀌면(conceptsVersion) 파일 패널의 관련 개념을 다시 받는다 (PR #561 Codex)', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledTimes(1)
    await wrapper.setProps({ conceptsVersion: 1 })
    await flushPromises()
    expect(analysesApi.fetchAnalysisConcepts).toHaveBeenCalledTimes(2)
  })

  it('AC42 목록 보기는 층별 접힘 목록에 연결을 글로 적는다', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    await wrapper.get('[role="tab"][data-view="list"]').trigger('click')
    await flushPromises()
    const list = wrapper.get('[data-view-panel="list"]')
    expect(list.findAll('summary').map((s) => s.text().split(' ')[0])).toContain('API')
    expect(
      list
        .findAll('li')
        .find((li) => li.text().startsWith('todoApi.js'))
        .text(),
    ).toContain('부르는 곳: TodoController.java (HTTP 호출)')
  })

  it('AC47 처음 방문이면 "파일 상자 하나를 눌러 보세요" 도움말이 한 번 보이고 닫으면 다시 안 보인다', async () => {
    const wrapper = mountStudy()
    await flushPromises()
    expect(wrapper.get('[data-role="map-tip"]').text()).toContain('파일 상자 하나를 눌러 보세요')
    await wrapper.get('[data-action="close-map-tip"]').trigger('click')
    expect(wrapper.find('[data-role="map-tip"]').exists()).toBe(false)
    const again = mountStudy()
    await flushPromises()
    expect(again.find('[data-role="map-tip"]').exists()).toBe(false)
  })
})
