import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'

const fitView = vi.fn()
const zoomIn = vi.fn()
const zoomOut = vi.fn()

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
    MarkerType: { ArrowClosed: 'arrowclosed' },
    useVueFlow: () => ({ fitView, zoomIn, zoomOut }),
  }
})
vi.mock('@vue-flow/minimap', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    MiniMap: defineComponent({
      name: 'MiniMap',
      props: { nodeClassName: Function, pannable: Boolean },
      setup: () => () => h('div', { 'data-role': 'minimap' }),
    }),
  }
})
vi.mock('@vue-flow/background', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    Background: defineComponent({
      name: 'BackgroundStub',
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
})

afterEach(() => {
  vi.useRealTimers()
})

function mountGraph(structure = STRUCTURE) {
  return mount(StructureGraph, {
    props: { structure },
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
  it('AC5 파일 이름·레이어 라벨 노드와 경로 title, code 실선·api 점선 HTTP 라벨 간선을 그린다', () => {
    const w = mountGraph()
    const btn = nodeButton(w, 'f1')
    expect(btn.text()).toContain('TodoController.java')
    expect(btn.text()).toContain('컨트롤러')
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
    expect(nodeButton(w, 'f1').text()).toContain('<img src=x onerror=alert(1)>')
  })

  it('AC6 노드를 누르면 이웃만 진하고 나머지는 흐리며 상세 패널이 나온다', async () => {
    const w = mountGraph()
    await nodeButton(w, 'f1').trigger('click')
    expect(nodeButton(w, 'f1').attributes('data-dimmed')).toBe('false')
    expect(nodeButton(w, 'f2').attributes('data-dimmed')).toBe('false')
    expect(nodeButton(w, 'f4').attributes('data-dimmed')).toBe('false')
    expect(nodeButton(w, 'f3').attributes('data-dimmed')).toBe('true')
    expect(nodeButton(w, 'f3').classes()).toContain('opacity-25')
    expect(nodeButton(w, 'f1').attributes('aria-pressed')).toBe('true')
    expect(flowEdge(w, 'e2-3-MYBATIS').class).toContain('is-dimmed')
    expect(flowEdge(w, 'e1-2-IMPORT').class).toContain('is-active')

    const panel = w.find('[data-role="node-panel"]')
    expect(panel.text()).toContain('TodoController.java')
    expect(panel.find('[data-field="path"]').text()).toBe('src/TodoController.java')
    expect(panel.find('[data-field="layer"]').text()).toBe('컨트롤러')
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
    expect(flowNode(w, 'f3').position).toEqual({ x: 560, y: 0 })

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

  it('AC9 640px 이상이면 미니맵(끌기 가능, 레이어 색 클래스)과 점 배경을 그린다', () => {
    const w = mountGraph()
    const minimap = w.findComponent({ name: 'MiniMap' })
    expect(minimap.exists()).toBe(true)
    expect(minimap.props('pannable')).toBe(true)
    expect(minimap.props('nodeClassName')({ data: { colorToken: 'accent' } })).toContain(
      'layer-accent',
    )
    expect(w.find('[data-role="background"]').exists()).toBe(true)
  })

  it('AC9 640px 미만이면 미니맵을 그리지 않는다', () => {
    setMedia({ wide: false })
    const w = mountGraph()
    expect(w.findComponent({ name: 'MiniMap' }).exists()).toBe(false)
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
    expect(box.classes()).toContain('h-[420px]')
    expect(box.classes()).toContain('sm:h-[560px]')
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
    expect(nodeButton(w, 'f1').attributes('aria-label')).toBe('TodoController.java, 컨트롤러')
    expect(flow(w).props('nodesFocusable')).toBe(false)
    expect(w.find('[data-role="node-panel"]').attributes('aria-live')).toBe('polite')

    await w.find('[data-kind-toggle="api"]').trigger('click')
    expect(box.attributes('aria-label')).toBe('파일 의존 그래프 (노드 4개, 연결 2개)')
  })
})
