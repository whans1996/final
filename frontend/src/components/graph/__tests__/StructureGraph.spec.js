import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ref } from 'vue'
import { flushPromises, mount } from '@vue/test-utils'

const fitView = vi.fn()
const zoomIn = vi.fn()
const zoomOut = vi.fn()
const setCenter = vi.fn()
// 화면 밖 노드 포커스 (권장 1): 뷰포트와 그래프 상자 크기를 테스트가 정한다
const viewport = { x: 0, y: 0, zoom: 1 }
const dimensions = ref({ width: 600, height: 400 })

// VueFlow는 받은 nodes를 커스텀 노드 슬롯으로 그리기만 하는 stub이다. props와 이벤트는 테스트가 직접 본다
vi.mock('@vue-flow/core', async () => {
  const { defineComponent, h } = await import('vue')
  const VueFlow = defineComponent({
    name: 'VueFlow',
    inheritAttrs: false,
    props: {
      id: String,
      nodes: Array,
      edges: Array,
      minZoom: Number,
      maxZoom: Number,
      zoomOnScroll: Boolean,
      zoomOnPinch: Boolean,
      panOnScroll: Boolean,
      preventScrolling: { type: Boolean, default: undefined },
      panActivationKeyCode: { type: [String, Array], default: undefined },
      zoomActivationKeyCode: Array,
      nodesDraggable: Boolean,
      nodesFocusable: Boolean,
      disableKeyboardA11y: Boolean,
    },
    emits: ['paneClick', 'nodeDragStart', 'nodeDragStop', 'nodesInitialized'],
    setup(props, { slots }) {
      return () =>
        h('div', { 'data-role': 'vue-flow' }, [
          ...(props.nodes ?? []).map((n) =>
            h(
              'div',
              { key: n.id, class: 'vf-node' },
              slots[`node-${n.type}`]?.({ id: n.id, data: n.data }),
            ),
          ),
          slots.default?.(),
        ])
    },
  })
  return {
    VueFlow,
    Handle: defineComponent({ name: 'HandleStub', render: () => null }),
    Position: { Left: 'left', Right: 'right' },
    MarkerType: { Arrow: 'arrow', ArrowClosed: 'arrowclosed' },
    useVueFlow: () => ({
      fitView,
      zoomIn,
      zoomOut,
      setCenter,
      getViewport: () => ({ ...viewport }),
      dimensions,
    }),
  }
})
vi.mock('@vue-flow/minimap', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    MiniMap: defineComponent({
      name: 'MiniMap',
      props: { nodeClassName: Function, pannable: Boolean, width: Number, height: Number },
      setup: () => () => h('div', { 'data-role': 'minimap' }),
    }),
  }
})
vi.mock('@vue-flow/background', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    Background: defineComponent({
      name: 'BackgroundStub',
      props: { patternColor: String },
      setup: () => () => h('div', { 'data-role': 'background' }),
    }),
  }
})

const { default: StructureGraph } = await import('@/components/graph/StructureGraph.vue')

// 직접 쓴 작은 구조 (eval 데이터를 쓰지 않는다)
// 4 vue --HTTP--> 1 controller --IMPORT--> 2 service --MYBATIS--> 3 mapper
const STRUCTURE = {
  nodes: [
    {
      fileId: 1,
      name: 'TodoController.java',
      path: 'src/TodoController.java',
      layer: 'controller',
      role: '요청을 받는다',
    },
    {
      fileId: 2,
      name: 'TodoService.java',
      path: 'src/TodoService.java',
      layer: 'service',
      role: null,
    },
    { fileId: 3, name: 'TodoMapper.xml', path: 'src/TodoMapper.xml', layer: 'mapper', role: null },
    { fileId: 4, name: 'TodoView.vue', path: 'src/TodoView.vue', layer: 'vue', role: null },
  ],
  edges: [
    { from: 1, to: 2, type: 'IMPORT', line: 3 },
    { from: 2, to: 3, type: 'MYBATIS', line: 7 },
    { from: 4, to: 1, type: 'HTTP', line: 12 },
  ],
  edgesTruncated: false,
  unresolved: [],
  unresolvedTruncated: false,
}

// 간선에 닿은 노드 5개: 미니맵을 그리는 최소 수 (#382)
const STRUCTURE_5 = {
  ...STRUCTURE,
  nodes: [
    ...STRUCTURE.nodes,
    {
      fileId: 5,
      name: 'UserService.java',
      path: 'src/UserService.java',
      layer: 'service',
      role: null,
    },
  ],
  edges: [...STRUCTURE.edges, { from: 1, to: 5, type: 'IMPORT', line: 4 }],
}
// 노드 12개: UC-4 M2 미니맵을 그리는 최소 수
const STRUCTURE_12 = {
  ...STRUCTURE_5,
  nodes: [
    ...STRUCTURE_5.nodes,
    ...Array.from({ length: 7 }, (_, i) => ({
      fileId: 6 + i,
      name: `Extra${i}Service.java`,
      path: `src/Extra${i}Service.java`,
      layer: 'service',
      role: null,
    })),
  ],
  edges: [
    ...STRUCTURE_5.edges,
    ...Array.from({ length: 7 }, (_, i) => ({ from: 1, to: 6 + i, type: 'IMPORT', line: 10 + i })),
  ],
}
// 같은 줄(서비스) 연결: UC-4 AC2
const STRUCTURE_5_SAME_ROW = {
  ...STRUCTURE_5,
  edges: [...STRUCTURE.edges, { from: 2, to: 5, type: 'IMPORT', line: 8 }],
}
// 노드 2개: 작은 분석 (#382)
const STRUCTURE_2 = {
  ...STRUCTURE,
  nodes: STRUCTURE.nodes.slice(0, 2),
  edges: [{ from: 1, to: 2, type: 'IMPORT', line: 3 }],
}

let media
function setMedia({ reduce = false, wide = true } = {}) {
  media = { '(prefers-reduced-motion: reduce)': reduce, '(min-width: 640px)': wide }
}

beforeEach(() => {
  setMedia()
  window.matchMedia = vi.fn((query) => ({
    matches: Boolean(media[query]),
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
  }))
  fitView.mockClear()
  zoomIn.mockClear()
  zoomOut.mockClear()
  setCenter.mockClear()
  Object.assign(viewport, { x: 0, y: 0, zoom: 1 })
})

afterEach(() => {
  vi.useRealTimers()
})

function mountGraph(structure = STRUCTURE, props = {}) {
  return mount(StructureGraph, {
    props: { structure, ...props },
    attachTo: document.body,
    global: {
      stubs: {
        RouterLink: {
          props: ['to'],
          template: '<a :data-to="JSON.stringify(to)"><slot /></a>',
        },
      },
    },
  })
}

const flow = (w) => w.findComponent({ name: 'VueFlow' })
const nodeButton = (w, id) => w.find(`[data-node-id="${id}"]`)
const flowNode = (w, id) =>
  flow(w)
    .props('nodes')
    .find((n) => n.id === id)
const flowEdge = (w, id) =>
  flow(w)
    .props('edges')
    .find((e) => e.id === id)

describe('StructureGraph', () => {
  it('AC5 파일 이름·레이어 라벨 노드와 경로 title, code 회색·api 진한 선 열린 화살촉 HTTP 라벨 실선 간선을 그린다 (이슈463)', () => {
    const w = mountGraph()
    const btn = nodeButton(w, 'f1')
    expect(btn.text()).toContain('TodoController.java')
    expect(btn.text()).toContain('API 입구')
    expect(btn.attributes('title')).toBe('src/TodoController.java')
    expect(w.find('[data-role="layer-stripe"]').attributes('style')).toContain(
      'var(--color-primary)',
    )

    const code = flowEdge(w, 'e1-2-IMPORT')
    expect(code.class).toContain('is-code')
    expect(code.label).toBeUndefined()
    expect(code.markerEnd.type).toBe('arrowclosed')
    const api = flowEdge(w, 'e4-1-HTTP')
    expect(api.class).toContain('is-api')
    expect(api.label).toBe('HTTP')
    // 이슈463: 확정 HTTP 간선은 점선이 아니라 강조색 실선 (점선은 AI 선로에만)
    expect(api.markerEnd.color).toBe('var(--color-accent)')
    expect(api.markerEnd.type).toBe('arrow')
    expect(code.markerEnd.color).toBe('var(--color-text-muted)')
  })

  it('UC-5 AC10 640px 미만에서는 전체 맞추기를 0.6배 아래로 줄이지 않고, 넓으면 하한을 두지 않는다', async () => {
    setMedia({ wide: false })
    const narrow = mountGraph()
    flow(narrow).vm.$emit('nodesInitialized')
    expect(fitView).toHaveBeenLastCalledWith(expect.objectContaining({ minZoom: 0.6 }))
    narrow.unmount()

    setMedia({ wide: true })
    const wide = mountGraph()
    flow(wide).vm.$emit('nodesInitialized')
    expect(fitView.mock.calls.at(-1)[0]).not.toHaveProperty('minZoom')
    wide.unmount()
  })

  it('AC5 노드가 준비되면 fitView로 전체를 보인다', async () => {
    const w = mountGraph()
    flow(w).vm.$emit('nodesInitialized')
    expect(fitView).toHaveBeenCalledWith(expect.objectContaining({ duration: 300 }))
    w.unmount()
  })

  it('AC4·AC5 fitView는 처음 한 번만이고, 필터로 노드를 다시 켜도 화면이 전체 보기로 튀지 않는다', async () => {
    const w = mountGraph()
    flow(w).vm.$emit('nodesInitialized')
    expect(fitView).toHaveBeenCalledTimes(1)
    const chip = w.find('[data-layer-chip="service"]')
    await chip.trigger('click')
    await chip.trigger('click')
    flow(w).vm.$emit('nodesInitialized')
    expect(fitView).toHaveBeenCalledTimes(1)
    await w.setProps({ structure: { ...STRUCTURE, nodes: [...STRUCTURE.nodes] } })
    flow(w).vm.$emit('nodesInitialized')
    expect(fitView).toHaveBeenCalledTimes(2)
    w.unmount()
  })

  it('AC5 노드 이름은 텍스트로만 넣는다 (v-html 없음)', () => {
    const w = mountGraph({
      ...STRUCTURE,
      nodes: STRUCTURE.nodes.map((n) =>
        n.fileId === 1 ? { ...n, name: '<img src=x onerror=alert(1)>' } : n,
      ),
    })
    expect(w.find('img').exists()).toBe(false)
    // AU-1 AC20: 긴 이름은 끝 쪽을 남겨 줄인다 (글자로만)
    expect(nodeButton(w, 'f1').text()).toContain('onerror=alert(1)>')
  })

  it('LP-1 AC9 openableFileIds를 주면 패널의 "이 파일 코드 보기"가 open-file(fileId)을 낸다', async () => {
    const w = mountGraph(STRUCTURE, { openableFileIds: [1] })
    await nodeButton(w, 'f1').trigger('click')
    await w.get('[data-action="open-code"]').trigger('click')
    expect(w.emitted('open-file')).toEqual([[1]])

    await nodeButton(w, 'f2').trigger('click')
    expect(w.find('[data-message="no-sample-code"]').exists()).toBe(true)
  })

  it('AC6 노드를 누르면 이웃만 진하고 나머지는 흐리며 상세 패널이 나온다', async () => {
    const w = mountGraph()
    await nodeButton(w, 'f1').trigger('click')
    expect(nodeButton(w, 'f1').attributes('data-dimmed')).toBe('false')
    expect(nodeButton(w, 'f2').attributes('data-dimmed')).toBe('false')
    expect(nodeButton(w, 'f4').attributes('data-dimmed')).toBe('false')
    expect(nodeButton(w, 'f3').attributes('data-dimmed')).toBe('true')
    expect(nodeButton(w, 'f3').classes()).toContain('opacity-40')
    expect(nodeButton(w, 'f1').attributes('aria-pressed')).toBe('true')
    expect(flowEdge(w, 'e2-3-MYBATIS').class).toContain('is-dimmed')
    expect(flowEdge(w, 'e1-2-IMPORT').class).toContain('is-active')

    const panel = w.find('[data-role="node-panel"]')
    expect(panel.text()).toContain('TodoController.java')
    expect(panel.find('[data-field="path"]').text()).toBe('src/TodoController.java')
    expect(panel.find('[data-field="layer"]').text()).toBe('API 입구')
    expect(panel.find('[data-field="role"]').text()).toBe('요청을 받는다')
    expect(panel.find('[data-field="counts"]').text()).toBe(
      '이 파일이 쓰는 파일 1개 · 이 파일을 쓰는 파일 1개',
    )
    expect(JSON.parse(panel.find('[data-action="open-file"]').attributes('data-to'))).toEqual({
      query: { tab: 'files', file: '1' },
    })
  })

  it('AC6 역할이 없으면 "역할 설명이 없어요."를 보인다', async () => {
    const w = mountGraph()
    await nodeButton(w, 'f2').trigger('click')
    expect(w.find('[data-field="role"]').text()).toBe('역할 설명이 없어요.')
  })

  it('AC6 같은 노드 다시 누르기·빈 배경·Esc·선택 해제로 선택이 풀린다', async () => {
    const w = mountGraph()
    const allBright = () =>
      ['f1', 'f2', 'f3', 'f4'].every(
        (id) => nodeButton(w, id).attributes('data-dimmed') === 'false',
      )

    await nodeButton(w, 'f1').trigger('click')
    await nodeButton(w, 'f1').trigger('click')
    expect(allBright()).toBe(true)

    await nodeButton(w, 'f1').trigger('click')
    flow(w).vm.$emit('paneClick', new MouseEvent('click'))
    await flushPromises()
    expect(allBright()).toBe(true)

    await nodeButton(w, 'f1').trigger('click')
    await nodeButton(w, 'f1').trigger('keydown', { key: 'Escape' })
    expect(allBright()).toBe(true)

    await nodeButton(w, 'f1').trigger('click')
    await w.find('[data-action="clear-selection"]').trigger('click')
    expect(allBright()).toBe(true)
    expect(w.find('[data-message="pick-node"]').exists()).toBe(true)
    w.unmount()
  })

  it('AC6 노드는 button이라 Enter·Space로 고를 수 있다', () => {
    const w = mountGraph()
    expect(nodeButton(w, 'f1').element.tagName).toBe('BUTTON')
    expect(nodeButton(w, 'f1').attributes('type')).toBe('button')
  })

  it('AC7 레이어 칩을 끄면 그 레이어 노드와 닿은 간선이 빠지고 aria-pressed가 false가 된다', async () => {
    const w = mountGraph()
    const chips = w.findAll('[data-layer-chip]').map((c) => c.attributes('data-layer-chip'))
    expect(chips).toEqual(['controller', 'service', 'mapper', 'vue'])

    const chip = w.find('[data-layer-chip="service"]')
    expect(chip.attributes('aria-pressed')).toBe('true')
    await chip.trigger('click')
    expect(chip.attributes('aria-pressed')).toBe('false')
    expect(flowNode(w, 'f2')).toBeUndefined()
    expect(
      flow(w)
        .props('edges')
        .map((e) => e.id),
    ).toEqual(['e4-1-HTTP'])
    // 남은 노드는 자리를 지킨다
    expect(flowNode(w, 'f3').position).toEqual({ x: 0, y: 280 })

    await chip.trigger('click')
    expect(flowNode(w, 'f2')).toBeDefined()
    expect(flow(w).props('edges')).toHaveLength(3)
  })

  it('AC7 API 호출 토글은 api 간선이 있을 때만 보이고 끄면 api 간선이 빠진다', async () => {
    const w = mountGraph()
    await w.find('[data-kind-toggle="api"]').trigger('click')
    expect(flowEdge(w, 'e4-1-HTTP')).toBeUndefined()
    expect(flowNode(w, 'f4')).toBeDefined()

    const noApi = mountGraph({
      ...STRUCTURE,
      edges: STRUCTURE.edges.filter((e) => e.type !== 'HTTP'),
    })
    expect(noApi.find('[data-kind-toggle="api"]').exists()).toBe(false)
    expect(noApi.find('[data-kind-toggle="code"]').exists()).toBe(true)
  })

  it('AC7 선택한 노드가 숨겨지면 선택을 푼다', async () => {
    const w = mountGraph()
    await nodeButton(w, 'f2').trigger('click')
    await w.find('[data-layer-chip="service"]').trigger('click')
    await w.find('[data-layer-chip="service"]').trigger('click')
    expect(nodeButton(w, 'f2').attributes('aria-pressed')).toBe('false')
    expect(nodeButton(w, 'f3').attributes('data-dimmed')).toBe('false')
  })

  it('AC7 보이는 간선이 0개면 안내와 필터 초기화를 보이고, 누르면 모두 켠다', async () => {
    const w = mountGraph()
    expect(w.find('[data-message="filter-empty"]').exists()).toBe(false)
    await w.find('[data-kind-toggle="code"]').trigger('click')
    await w.find('[data-kind-toggle="api"]').trigger('click')
    const empty = w.find('[data-message="filter-empty"]')
    expect(empty.text()).toContain('선택한 조건에 맞는 연결이 없어요.')
    await w.find('[data-action="reset-filters"]').trigger('click')
    expect(w.find('[data-message="filter-empty"]').exists()).toBe(false)
    expect(flow(w).props('edges')).toHaveLength(3)
    expect(
      w.findAll(
        '[aria-pressed="false"][data-layer-chip], [aria-pressed="false"][data-kind-toggle]',
      ),
    ).toHaveLength(0)
  })

  it('AC8 노드를 끌면 위치가 바뀌고 배치 되돌리기로 AC2 위치와 fitView로 돌아간다', async () => {
    const w = mountGraph()
    const original = flowNode(w, 'f1').position
    expect(w.find('[data-action="reset-layout"]').exists()).toBe(false)

    flow(w).vm.$emit('nodeDragStart', { nodes: [] })
    flow(w).vm.$emit('nodeDragStop', { nodes: [{ id: 'f1', position: { x: 500, y: 90 } }] })
    await flushPromises()
    expect(flowNode(w, 'f1').position).toEqual({ x: 500, y: 90 })

    fitView.mockClear()
    await w.find('[data-action="reset-layout"]').trigger('click')
    await flushPromises()
    expect(flowNode(w, 'f1').position).toEqual(original)
    expect(fitView).toHaveBeenCalledTimes(1)
    expect(w.find('[data-action="reset-layout"]').exists()).toBe(false)
  })

  it('AC8 끌기 직후의 click은 선택으로 치지 않는다', async () => {
    vi.useFakeTimers()
    const w = mountGraph()
    flow(w).vm.$emit('nodeDragStart', { nodes: [] })
    flow(w).vm.$emit('nodeDragStop', { nodes: [{ id: 'f1', position: { x: 10, y: 10 } }] })
    await nodeButton(w, 'f1').trigger('click')
    expect(nodeButton(w, 'f1').attributes('aria-pressed')).toBe('false')
    vi.runAllTimers()
    await nodeButton(w, 'f1').trigger('click')
    expect(nodeButton(w, 'f1').attributes('aria-pressed')).toBe('true')
  })

  it('AC9 확대·축소·전체 보기 버튼은 한국어 이름을 갖고 Vue Flow를 부른다', async () => {
    const w = mountGraph()
    const zin = w.find('[data-action="zoom-in"]')
    expect(zin.attributes('aria-label')).toBe('확대')
    expect(zin.attributes('title')).toBe('확대')
    await zin.trigger('click')
    expect(zoomIn).toHaveBeenCalledWith({ duration: 300 })
    await w.find('[data-action="zoom-out"]').trigger('click')
    expect(zoomOut).toHaveBeenCalledWith({ duration: 300 })
    const fit = w.find('[data-action="fit-view"]')
    expect(fit.attributes('aria-label')).toBe('전체 보기')
    await fit.trigger('click')
    expect(fitView).toHaveBeenCalledWith(expect.objectContaining({ duration: 300 }))
  })

  it('AC9·UC-4 AC3·AU-1 AC21 640px 이상이고 노드가 12개 이상이면 미니맵은 접혀 있고 단추로 펼치면 작은 미니맵(120×80, 끌기 가능, 왼쪽 아래)과 점 배경을 그린다', async () => {
    const w = mountGraph(STRUCTURE_12)
    expect(w.findComponent({ name: 'MiniMap' }).exists()).toBe(false)
    const toggle = w.get('[data-action="toggle-minimap"]')
    expect(toggle.attributes('aria-pressed')).toBe('false')
    await toggle.trigger('click')
    const minimap = w.findComponent({ name: 'MiniMap' })
    expect(minimap.attributes('position')).toBe('bottom-left')
    expect(minimap.exists()).toBe(true)
    expect(minimap.props('pannable')).toBe(true)
    expect(minimap.props('width')).toBe(120)
    expect(minimap.props('height')).toBe(80)
    expect(minimap.props('nodeClassName')({ data: { colorToken: 'accent' } })).toContain(
      'layer-accent',
    )
    expect(w.find('[data-role="background"]').exists()).toBe(true)
  })

  it('AC9 640px 미만이면 미니맵을 그리지 않는다', () => {
    setMedia({ wide: false })
    const w = mountGraph(STRUCTURE_12)
    expect(w.findComponent({ name: 'MiniMap' }).exists()).toBe(false)
  })

  it('#382·UC-4 AC3 노드가 11개 이하면 640px 이상이어도 미니맵 단추가 없다 (작은 그래프를 가리지 않게)', () => {
    expect(mountGraph(STRUCTURE).find('[data-action="toggle-minimap"]').exists()).toBe(false)
    expect(mountGraph(STRUCTURE_2).find('[data-action="toggle-minimap"]').exists()).toBe(false)
    expect(mountGraph(STRUCTURE_5).find('[data-action="toggle-minimap"]').exists()).toBe(false)
    expect(mountGraph(STRUCTURE_12).find('[data-action="toggle-minimap"]').exists()).toBe(true)
  })

  it('#382 미니맵 기준은 그려진 전체 노드 수라 필터로 노드를 숨겨도 미니맵이 사라지지 않는다', async () => {
    const w = mountGraph(STRUCTURE_12)
    await w.get('[data-action="toggle-minimap"]').trigger('click')
    await w.find('[data-layer-chip="service"]').trigger('click')
    expect(flow(w).props('nodes').length).toBeLessThan(12)
    expect(w.findComponent({ name: 'MiniMap' }).exists()).toBe(true)
    w.unmount()
  })

  it('#382 처음 전체 보기·전체 보기 버튼은 1배보다 크게 확대하지 않는다', async () => {
    const w = mountGraph(STRUCTURE_2)
    flow(w).vm.$emit('nodesInitialized')
    expect(fitView).toHaveBeenLastCalledWith(expect.objectContaining({ maxZoom: 1 }))
    await w.find('[data-action="fit-view"]').trigger('click')
    expect(fitView).toHaveBeenLastCalledWith(expect.objectContaining({ maxZoom: 1 }))
    expect(fitView).toHaveBeenCalledTimes(2)
    w.unmount()
  })

  it('AC10 휠은 페이지에 두고 Ctrl·⌘ + 휠·핀치로만 확대하며 0.2~2배, 상자 높이는 고정이다', () => {
    const w = mountGraph()
    const p = flow(w).props()
    expect(p.zoomOnScroll).toBe(false)
    expect(p.panOnScroll).toBe(false)
    // 기본값(true)을 둔다: false면 macOS ⌘ + 휠(ctrlKey 아님)이 무시된다. 키 없는 휠은 Vue Flow가 preventDefault 없이 넘긴다
    expect(p.preventScrolling).toBeUndefined()
    // Space를 문서 전체에서 막지 않게 끈다 (페이지 스크롤·<summary> 여닫기)
    expect(p.panActivationKeyCode).toBeNull()
    expect(p.zoomOnPinch).toBe(true)
    expect(p.zoomActivationKeyCode).toEqual(['Meta', 'Control'])
    expect(p.minZoom).toBe(0.2)
    expect(p.maxZoom).toBe(2)
    const box = w.find('[data-role="graph-box"]')
    expect(box.classes()).toContain('h-[60vh]') // UC-4 AC12 640px 미만은 화면 높이의 60%
    expect(box.classes()).toContain('sm:h-[560px]')
    // 세로 배치(1024 미만)에서 flex-1(basis 0)이 높이를 0으로 접지 않게 가로 배치에서만 늘린다 (#274)
    expect(box.classes()).not.toContain('flex-1')
    expect(box.classes()).toContain('lg:flex-1')
  })

  it('AC12 동작 줄이기면 duration 0이고 강조 전환이 없다', async () => {
    setMedia({ reduce: true })
    const w = mountGraph()
    await w.find('[data-action="zoom-in"]').trigger('click')
    expect(zoomIn).toHaveBeenCalledWith({ duration: 0 })
    await w.find('[data-action="fit-view"]').trigger('click')
    expect(fitView).toHaveBeenCalledWith(expect.objectContaining({ duration: 0 }))
    expect(nodeButton(w, 'f1').classes()).not.toContain('transition-opacity')
    expect(flowEdge(w, 'e1-2-IMPORT').class).not.toContain('is-animated')
  })

  it('AC12 어느 쪽에서도 간선 animated를 쓰지 않고, 줄이지 않으면 300ms 전환이다', () => {
    const w = mountGraph()
    expect(
      flow(w)
        .props('edges')
        .every((e) => e.animated === false),
    ).toBe(true)
    expect(nodeButton(w, 'f1').classes()).toContain('duration-300')
  })

  it('AC13 그래프 상자와 노드에 이름을 달고, 노드 포커스는 버튼이 받으며 패널은 aria-live다', async () => {
    const w = mountGraph()
    const box = w.find('[data-role="graph-box"]')
    expect(box.attributes('role')).toBe('group')
    expect(box.attributes('aria-label')).toBe('파일 의존 그래프 (노드 4개, 연결 3개)')
    expect(nodeButton(w, 'f1').attributes('aria-label')).toBe('TodoController.java, API 입구')
    expect(flow(w).props('nodesFocusable')).toBe(false)
    expect(w.find('[data-role="node-panel"]').attributes('aria-live')).toBe('polite')

    await w.find('[data-kind-toggle="api"]').trigger('click')
    expect(box.attributes('aria-label')).toBe('파일 의존 그래프 (노드 4개, 연결 2개)')
  })

  it('AC13 간선은 한국어 이름(보내는 파일 → 받는 파일, 연결 종류)을 갖고 Vue Flow 영어 안내는 끈다', () => {
    const w = mountGraph()
    expect(flowEdge(w, 'e1-2-IMPORT').ariaLabel).toBe(
      'TodoController.java → TodoService.java (코드 참조)',
    )
    expect(flowEdge(w, 'e4-1-HTTP').ariaLabel).toBe('TodoView.vue → TodoController.java (API 호출)')
    expect(flow(w).props('disableKeyboardA11y')).toBe(true)
    w.unmount()
  })

  it('AC13 Tab 순서는 화면 배치(레이어 행 위에서 아래 → 왼쪽에서 오른쪽) 순이고 노드를 끌어도 바뀌지 않는다', async () => {
    const structure = {
      ...STRUCTURE,
      nodes: [
        ...STRUCTURE.nodes,
        {
          fileId: 0,
          name: 'TodoRepo.java',
          path: 'src/TodoRepo.java',
          layer: 'mapper',
          role: null,
        },
      ],
      edges: [...STRUCTURE.edges, { from: 2, to: 0, type: 'IMPORT', line: 9 }],
    }
    const w = mountGraph(structure)
    const order = () =>
      flow(w)
        .props('nodes')
        .map((n) => n.id)
    // controller → service → mapper(f0·f3 같은 행, 무게중심 같아 fileId 순) → vue. fileId 순(f0 먼저)이 아니다
    expect(order()).toEqual(['f1', 'f2', 'f0', 'f3', 'f4'])
    const before = order()
    flow(w).vm.$emit('nodeDragStart', { nodes: [] })
    flow(w).vm.$emit('nodeDragStop', { nodes: [{ id: before[0], position: { x: 9999, y: 9999 } }] })
    await flushPromises()
    expect(order()).toEqual(before)
    expect(w.findAll('[data-node-id]').map((b) => b.attributes('data-node-id'))).toEqual(before)
    w.unmount()
  })

  it('AC13 화면 밖 노드에 포커스가 가면 그 노드를 가운데로 옮기고, 보이는 노드면 그대로 둔다', async () => {
    const w = mountGraph()
    // 첫 레이어 첫 노드 (0, 0)은 600×400 상자 안이다
    const first = flow(w).props('nodes')[0]
    expect(first.position).toEqual({ x: 0, y: 0 })
    await nodeButton(w, first.id).trigger('focus')
    expect(setCenter).not.toHaveBeenCalled()

    Object.assign(viewport, { x: -2000, y: 0, zoom: 0.5 })
    await nodeButton(w, first.id).trigger('focus')
    expect(setCenter).toHaveBeenCalledWith(
      first.position.x + 100,
      first.position.y + 22,
      expect.objectContaining({ zoom: 0.5, duration: 300 }),
    )
    w.unmount()
  })

  it('AC13 포커스 때 브라우저가 그래프 상자 안을 직접 스크롤하면 0으로 되돌린다 (좌표 어긋남 방지)', async () => {
    const w = mountGraph()
    const inner = w.find('[data-role="vue-flow"]').element
    inner.scrollTop = 120
    inner.scrollLeft = 80
    inner.dispatchEvent(new Event('scroll'))
    expect(inner.scrollTop).toBe(0)
    expect(inner.scrollLeft).toBe(0)
    w.unmount()
  })

  it('WP5_AC6 흐름을 겹치면 단계 배지·선로(CODE 실선·AI 점선)가 붙고 흐름 밖 노드는 흐리지만 누를 수 있다', async () => {
    const overlay = {
      steps: new Map([
        [1, [1]],
        [2, [2]],
        [3, [3]],
      ]),
      rails: [
        { from: 1, to: 2, grade: 'CODE', no: 2 },
        { from: 2, to: 3, grade: 'AI', no: 3 },
        // 그래프에 없는 파일로 가는 선로는 그리지 않는다
        { from: 3, to: 99, grade: 'AI', no: 4 },
      ],
    }
    const w = mountGraph(STRUCTURE, { overlay })

    expect(nodeButton(w, 'f1').find('[data-step-badge]').text()).toBe('1')
    expect(nodeButton(w, 'f1').attributes('aria-label')).toContain('흐름 1단계')
    expect(nodeButton(w, 'f4').find('[data-step-badge]').exists()).toBe(false)
    expect(nodeButton(w, 'f4').attributes('data-dimmed')).toBe('true')
    expect(nodeButton(w, 'f1').attributes('data-dimmed')).toBe('false')
    expect(flowEdge(w, 'rail-2').class).toContain('structure-rail is-code')
    expect(flowEdge(w, 'rail-3').class).toContain('structure-rail is-ai')
    expect(flowEdge(w, 'rail-4')).toBeUndefined()

    await nodeButton(w, 'f4').trigger('click')
    expect(nodeButton(w, 'f4').attributes('aria-pressed')).toBe('true')
  })

  it('WP5_AC6 겹치지 않으면 지금 그래프 그대로다', () => {
    const w = mountGraph()
    expect(w.find('[data-step-badge]').exists()).toBe(false)
    expect(
      flow(w)
        .props('edges')
        .some((e) => e.id.startsWith('rail-')),
    ).toBe(false)
    expect(nodeButton(w, 'f4').attributes('data-dimmed')).toBe('false')
  })

  it('WP5_AC7 고른 파일 패널에 이어진 간선의 근거 줄이 나오고 누르면 그 줄로 간다', async () => {
    const w = mountGraph()
    await nodeButton(w, 'f1').trigger('click')
    const items = w.findAll('[data-evidence-item]')
    expect(items.map((i) => i.text())).toEqual([
      expect.stringContaining('TodoService.java'),
      expect.stringContaining('TodoView.vue'),
    ])
    const links = w.findAll('[data-action="open-line"]')
    // 1 → 2 IMPORT는 1번 파일 3줄, 4 → 1 HTTP는 4번 파일 12줄
    expect(JSON.parse(links[0].attributes('data-to'))).toEqual({
      query: { tab: 'files', file: '1', lines: '3' },
    })
    expect(JSON.parse(links[1].attributes('data-to'))).toEqual({
      query: { tab: 'files', file: '4', lines: '12' },
    })
  })

  describe('WP-5 AC17·AC22 확대 단계', () => {
    const ZOOM = {
      nodes: [
        {
          fileId: -1,
          path: 'src/api',
          name: 'src/api',
          layer: 'folder',
          layerLabel: '폴더',
          kind: 'folder',
          folder: 'src/api',
          fileCount: 3,
          selectedCount: 2,
        },
        {
          fileId: 9,
          path: 'README.md',
          name: 'README.md',
          layer: 'other',
          role: null,
          selected: false,
        },
        { fileId: 10, path: 'Alone.md', name: 'Alone.md', layer: 'other', role: null },
      ],
      edges: [{ from: 9, to: -1, type: 'IMPORT', line: null, count: 4 }],
      unresolved: [],
    }

    it('WP5_AC17 keepIsolated면 간선 없는 노드도 그리고, 합친 선은 수만큼 굵고 수를 라벨로 단다', () => {
      const w = mountGraph(ZOOM, { keepIsolated: true, zoomable: true })
      expect(nodeButton(w, 'f10').exists()).toBe(true)
      const edge = flowEdge(w, 'e9--1-IMPORT')
      expect(edge.label).toBe('4')
      expect(edge.style.strokeWidth).toBeGreaterThan(1.5)
      expect(edge.ariaLabel).toContain('4개')
    })

    it('WP5_AC17 폴더 노드를 누르면 enter(폴더 data), 파일 노드는 고르고 더블클릭이면 enter', async () => {
      const w = mountGraph(ZOOM, { keepIsolated: true, zoomable: true })
      await nodeButton(w, 'f-1').trigger('click')
      expect(w.emitted('enter')[0][0]).toMatchObject({ kind: 'folder', folder: 'src/api' })
      expect(w.find('[data-role="node-panel"] h3').exists()).toBe(false)

      await nodeButton(w, 'f9').trigger('click')
      expect(w.find('[data-role="node-panel"] h3').text()).toBe('README.md')
      await nodeButton(w, 'f9').trigger('dblclick')
      expect(w.emitted('enter')[1][0]).toMatchObject({ kind: 'file', fileId: 9, unselected: true })
      await nodeButton(w, 'f9').trigger('keydown', { key: '-' })
      expect(w.emitted('up')).toHaveLength(1)
    })

    it('WP5_AC22 zoomable이 아니면(랜딩) 640px 미만에서도 패널을 시트로 띄우지 않는다', async () => {
      setMedia({ wide: false })
      const w = mountGraph(ZOOM, { keepIsolated: true })
      await nodeButton(w, 'f9').trigger('click')
      expect(w.find('[data-role="node-panel"]').classes()).not.toContain('fixed')
    })

    it('WP5_AC17 zoomable이 아니면(랜딩) 폴더도 고르기만 하고 enter를 내지 않는다', async () => {
      const w = mountGraph(ZOOM, { keepIsolated: true })
      await nodeButton(w, 'f-1').trigger('click')
      await nodeButton(w, 'f9').trigger('dblclick')
      expect(w.emitted('enter')).toBeUndefined()
    })

    it('WP5_AC22 640px 미만에서 고른 노드 패널은 하단 탭(z-30) 위 아래 시트로 연다', async () => {
      setMedia({ wide: false })
      const w = mountGraph(ZOOM, { keepIsolated: true, zoomable: true })
      const panel = () => w.find('[data-role="node-panel"]')
      expect(panel().classes()).not.toContain('fixed')
      await nodeButton(w, 'f9').trigger('click')
      expect(panel().classes()).toEqual(expect.arrayContaining(['fixed', 'bottom-0', 'z-40']))
    })
  })
})

describe('StructureGraph UC-4 코드 지도', () => {
  it('UC-4 AC1·AU-1 AC21 일반 선은 화살촉 20px(예전의 2배)이고 합친 선도 4px를 넘지 않는다', () => {
    const w = mountGraph()
    const edge = flowEdge(w, 'e1-2-IMPORT')
    expect(edge.markerEnd).toMatchObject({ width: 20, height: 20 })
    expect(edge.style).toBeUndefined()

    const many = mountGraph({
      ...STRUCTURE,
      edges: [{ from: 1, to: 2, type: 'IMPORT', line: null, count: 500 }],
    })
    expect(flowEdge(many, 'e1-2-IMPORT').style.strokeWidth).toBe(4)
  })

  it('UC-4 AC2 A→B·B→A가 함께 있으면 뒤쪽 하나는 꺾인 선이고, 자기 자신 연결은 그리지 않는다', () => {
    const w = mountGraph({
      ...STRUCTURE,
      edges: [
        ...STRUCTURE.edges,
        { from: 2, to: 1, type: 'IMPORT', line: 9 },
        { from: 3, to: 3, type: 'IMPORT', line: 2 },
      ],
    })
    expect(flowEdge(w, 'e1-2-IMPORT').type).toBe('default')
    expect(flowEdge(w, 'e2-1-IMPORT').type).toBe('smoothstep')
    expect(flowEdge(w, 'e2-3-MYBATIS').type).toBe('default')
    expect(flowEdge(w, 'e3-3-IMPORT')).toBeUndefined()
  })

  it('UC-4 AC2 같은 줄은 옆 연결점끼리 곧게, 위 줄로 되돌아가는 선은 오른쪽으로 돌아 노드 위로 휘지 않는다', () => {
    const w = mountGraph(STRUCTURE_5_SAME_ROW)
    // 아래 줄로 가는 선은 기본 연결점(아래 → 위)
    expect(flowEdge(w, 'e1-2-IMPORT')).toMatchObject({ type: 'default' })
    expect(flowEdge(w, 'e1-2-IMPORT').sourceHandle).toBeUndefined()
    // 같은 서비스 줄: 2(왼쪽) → 5(오른쪽)
    expect(flowEdge(w, 'e2-5-IMPORT')).toMatchObject({
      type: 'default',
      sourceHandle: 'sr',
      targetHandle: 'tl',
    })
    // 화면(Vue)은 맨 아래 줄이라 4 → 1 HTTP는 위로 되돌아간다
    expect(flowEdge(w, 'e4-1-HTTP')).toMatchObject({
      type: 'smoothstep',
      sourceHandle: 'sr',
      targetHandle: 'tr',
    })
  })

  it('UC-4 AC2 같은 줄이라도 사이에 다른 노드가 있으면 가로선이 그 노드를 뚫지 않게 아래로 돈다 (Codex #497)', () => {
    const svc = (fileId) => ({
      fileId,
      name: `S${fileId}.java`,
      path: `src/S${fileId}.java`,
      layer: 'service',
      role: null,
    })
    // 서비스 줄 x=0·240·480: 1 → 3은 가운데 2를 건너뛴다, 1 → 2는 바로 옆
    const w = mountGraph({
      nodes: [svc(1), svc(2), svc(3)],
      edges: [
        { from: 1, to: 3, type: 'IMPORT', line: 1 },
        { from: 1, to: 2, type: 'IMPORT', line: 2 },
      ],
      unresolved: [],
    })
    expect(flowEdge(w, 'e1-3-IMPORT')).toMatchObject({ type: 'smoothstep', targetHandle: 'tb' })
    expect(flowEdge(w, 'e1-3-IMPORT').sourceHandle).toBeUndefined()
    expect(flowEdge(w, 'e1-2-IMPORT')).toMatchObject({ sourceHandle: 'sr', targetHandle: 'tl' })
  })

  it('UC-4 AC4 파일 노드에 분석 전체 연결(links)이 있으면 패널 수와 근거 줄을 그것으로 보인다', async () => {
    const w = mountGraph(
      {
        nodes: [
          {
            fileId: 1,
            name: 'TodoController.java',
            path: 'app/todo/TodoController.java',
            layer: 'controller',
            role: null,
            kind: 'file',
            links: [
              {
                direction: 'out',
                otherFileId: 7,
                otherName: 'UserService.java · app/user',
                type: 'IMPORT',
                fromFileId: 1,
                line: 5,
              },
              {
                direction: 'in',
                otherFileId: 8,
                otherName: 'todo.js · src/api',
                type: 'HTTP',
                fromFileId: 8,
                line: 9,
              },
            ],
          },
        ],
        edges: [],
        unresolved: [],
      },
      { keepIsolated: true, zoomable: true },
    )
    await nodeButton(w, 'f1').trigger('click')

    expect(w.find('[data-role="node-panel"]').text()).toContain(
      '이 파일이 쓰는 파일 1개 · 이 파일을 쓰는 파일 1개',
    )
    const items = w.findAll('[data-evidence-item]')
    expect(items.map((i) => i.text())).toEqual([
      expect.stringContaining('UserService.java · app/user'),
      expect.stringContaining('todo.js · src/api'),
    ])
    const links = w.findAll('[data-action="open-line"]')
    expect(JSON.parse(links[1].attributes('data-to'))).toEqual({
      query: { tab: 'files', file: '8', lines: '9' },
    })
  })
})

describe('StructureGraph AU-1 지도 칩', () => {
  it('AU-1 AC24 칩은 aria-pressed 토글이고 꺼지면 점선·취소선이다. 연결 종류를 모두 끄면 "모두 보기"가 나와 되돌린다', async () => {
    const w = mountGraph()
    const code = w.get('[data-kind-toggle="code"]')
    expect(code.attributes('aria-pressed')).toBe('true')
    expect(w.find('[data-action="show-all-kinds"]').exists()).toBe(false)
    await code.trigger('click')
    expect(code.attributes('aria-pressed')).toBe('false')
    expect(code.classes()).toEqual(expect.arrayContaining(['border-dashed', 'line-through']))
    const api = w.find('[data-kind-toggle="api"]')
    if (api.exists()) await api.trigger('click')
    await w.get('[data-action="show-all-kinds"]').trigger('click')
    expect(code.attributes('aria-pressed')).toBe('true')
    expect(w.find('[data-action="show-all-kinds"]').exists()).toBe(false)
    w.unmount()
  })
})
