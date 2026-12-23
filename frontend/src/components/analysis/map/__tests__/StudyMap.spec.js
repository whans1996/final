import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import StudyMap from '@/components/analysis/map/StudyMap.vue'

const structure = {
  nodes: [
    {
      fileId: 1,
      path: 'backend/src/main/java/com/studymate/auth/AuthController.java',
      name: 'AuthController.java',
      layer: 'controller',
      selected: true,
    },
  ],
  edges: [],
}

describe('StudyMap (AU-1 AC19·AC20)', () => {
  it('UX-2 노드의 이름·폴더 글자는 상자 밖으로 넘치지 않고 잘린다 (전체 경로는 title)', () => {
    const w = mount(StudyMap, { props: { structure } })
    const node = w.get('[data-study-node="1"]')

    expect(node.classes()).toContain('overflow-hidden')
    expect(node.attributes('title')).toBe(structure.nodes[0].path)
    expect(node.get('[data-field="node-name"]').classes()).toContain('truncate')
    // 역할 한 줄은 두 줄까지 보이고 그 뒤를 자른다 (12-23 가독성 점검)
    expect(node.get('[data-field="node-dir"]').classes()).toContain('line-clamp-1')
  })
})

describe('StudyMap 가로 넘침 안내 (UX-2)', () => {
  let widths
  beforeEach(() => {
    widths = { scroll: 0, client: 0 }
    Object.defineProperty(HTMLElement.prototype, 'scrollWidth', {
      configurable: true,
      get: () => widths.scroll,
    })
    Object.defineProperty(HTMLElement.prototype, 'clientWidth', {
      configurable: true,
      get: () => widths.client,
    })
  })
  afterEach(() => {
    // HTMLElement.prototype에 덮은 값을 지우면 Element.prototype의 원래 값이 다시 보인다
    delete HTMLElement.prototype.scrollWidth
    delete HTMLElement.prototype.clientWidth
    vi.unstubAllGlobals()
  })

  it('UX-2 지도가 상자보다 넓으면 옆으로 밀어 보라는 안내를 보인다', async () => {
    widths = { scroll: 1344, client: 1100 }
    const w = mount(StudyMap, { props: { structure } })
    await flushPromises()
    expect(w.find('[data-role="study-scroll-hint"]').exists()).toBe(true)
  })

  it('UX-2 상자 안에 다 들어가면 안내가 없다', async () => {
    widths = { scroll: 600, client: 1100 }
    const w = mount(StudyMap, { props: { structure } })
    await w.vm.$nextTick()
    expect(w.find('[data-role="study-scroll-hint"]').exists()).toBe(false)
  })

  it('UX-2 창 크기가 아니라 옆 패널·메뉴로 상자 폭이 바뀌어도 다시 잰다 (ResizeObserver)', async () => {
    const observers = []
    vi.stubGlobal(
      'ResizeObserver',
      class {
        constructor(cb) {
          this.cb = cb
          this.targets = []
          this.disconnected = false
          observers.push(this)
        }
        observe(el) {
          this.targets.push(el)
        }
        disconnect() {
          this.disconnected = true
        }
      },
    )
    widths = { scroll: 1100, client: 1100 }
    const w = mount(StudyMap, { props: { structure } })
    await w.vm.$nextTick()
    expect(w.find('[data-role="study-scroll-hint"]').exists()).toBe(false)
    expect(observers[0].targets.length).toBeGreaterThan(0)

    // 옆 패널이 열려 상자가 716px로 줄었다
    widths = { scroll: 1100, client: 716 }
    observers[0].cb([])
    await flushPromises()
    expect(w.find('[data-role="study-scroll-hint"]').exists()).toBe(true)

    w.unmount()
    expect(observers[0].disconnected).toBe(true)
  })
})

describe('StudyMap 선 얽힘 줄이기 (UX-3)', () => {
  const file = (fileId, path, layer) => ({
    fileId,
    path,
    name: path.split('/').at(-1),
    layer,
    selected: true,
  })
  const linked = {
    nodes: [
      file(1, 'fe/views/A.vue', 'vue'),
      file(2, 'fe/views/B.vue', 'vue'),
      file(3, 'fe/router/index.js', 'js'),
      file(4, 'fe/api/a.js', 'js'),
    ],
    edges: [
      { from: 3, to: 1, type: 'IMPORT' },
      { from: 3, to: 2, type: 'IMPORT' },
      { from: 1, to: 4, type: 'IMPORT' },
    ],
  }
  const edge = (w, from, to) =>
    w.findAll('[data-study-edge]').find((g) => g.attributes('data-key') === `${from}-${to}`)

  it('UX-7 AC29 같은 이름 파일의 선은 대체 글에서 폴더 한 단계로 구분한다', () => {
    const w = mount(StudyMap, {
      props: {
        structure: {
          nodes: [file(1, 'fe/stores/auth.js', 'js'), file(2, 'fe/api/auth.js', 'js')],
          edges: [{ from: 1, to: 2, type: 'IMPORT' }],
        },
      },
    })
    expect(w.get('.sr-only').text()).toContain('stores/auth.js → api/auth.js')
  })

  it('UX-3 거꾸로 가는 선(라우터 → 화면)은 점선이고 범례에 점선 뜻이 보인다', async () => {
    const w = mount(StudyMap, { props: { structure: linked } })
    await w.get('[data-action="toggle-all-lines"]').trigger('click')
    const back = edge(w, 3, 1)
    expect(back.attributes('data-kind')).toBe('back')
    expect(back.get('path').attributes('stroke-dasharray')).toBe('6 4')
    expect(edge(w, 1, 4).get('path').attributes('stroke-dasharray')).toBeUndefined()
    await w.get('[data-role="legend-fold"] button').trigger('click')
    expect(w.find('[data-role="legend-back"]').exists()).toBe(true)
  })

  it('UX-3 파일에 마우스를 올리면 그 파일의 선만 진하게, 나머지 선과 이어지지 않은 파일은 흐리게 한다', async () => {
    const w = mount(StudyMap, { props: { structure: linked } })
    await w.get('[data-action="toggle-all-lines"]').trigger('click')
    expect(w.findAll('[data-state="normal"]')).toHaveLength(3)

    await w.get('[data-study-node="4"]').trigger('mouseenter')
    expect(edge(w, 1, 4).attributes('data-state')).toBe('on')
    expect(edge(w, 3, 1).attributes('data-state')).toBe('off')
    expect(w.get('[data-study-node="2"]').classes()).toContain('opacity-40')
    expect(w.get('[data-study-node="1"]').classes()).not.toContain('opacity-40')

    await w.get('[data-study-node="4"]').trigger('mouseleave')
    expect(w.findAll('[data-state="normal"]')).toHaveLength(3)
  })

  it('UX-17 AC30 처음에는 연결이 가장 많은 파일의 길만 그리고, "모든 연결 보기"를 켜면 나머지도 그린다', async () => {
    const w = mount(StudyMap, { props: { structure: linked } })
    const keys = () => w.findAll('[data-study-edge]').map((e) => e.attributes('data-key'))
    const few = keys()
    expect(few.length).toBeGreaterThan(0)
    expect(w.findAll('[data-study-edge][data-state="on"]')).toHaveLength(few.length)
    await w.get('[data-action="toggle-all-lines"]').trigger('click')
    expect(keys()).toHaveLength(linked.edges.length)
    // 파일에 올리면 그 파일의 길만 남긴다
    await w.get('[data-action="toggle-all-lines"]').trigger('click')
    await w.get('[data-study-node="4"]').trigger('mouseenter')
    expect(keys()).toEqual(['1-4'])
  })

  it('UX-17 파일마다 하는 일을 상자와 지도 아래에 보이고, 올린 파일의 부르는 곳·불리는 곳을 알린다', async () => {
    const structure = {
      ...linked,
      nodes: linked.nodes.map((n) =>
        n.fileId === 4
          ? { ...n, role: '요청을 처음 받는 곳', summary: '주소를 보고 나눠요.\n- 둘째 줄' }
          : n,
      ),
    }
    const w = mount(StudyMap, { props: { structure } })
    expect(w.get('[data-study-node="4"] [data-field="node-dir"]').text()).toBe(
      '요청을 처음 받는 곳',
    )
    await w.get('[data-study-node="4"]').trigger('mouseenter')
    const told = w.get('[data-section="study-told"]')
    expect(told.attributes('data-told')).toBe('4')
    expect(told.text()).toContain('주소를 보고 나눠요.')
    expect(told.text()).not.toContain('둘째 줄')
    expect(told.text()).toContain('이 파일을 부르는 곳')
  })

  it('UX-3 옆 패널에 연 파일이 있으면 그 파일의 선을 강조하고, 키보드 초점도 같다', async () => {
    const w = mount(StudyMap, { props: { structure: linked, openFileId: 3 } })
    await w.get('[data-action="toggle-all-lines"]').trigger('click')
    expect(edge(w, 3, 1).attributes('data-state')).toBe('on')
    expect(edge(w, 3, 2).attributes('data-state')).toBe('on')
    expect(edge(w, 1, 4).attributes('data-state')).toBe('off')

    await w.get('[data-study-node="4"]').trigger('focus')
    expect(edge(w, 1, 4).attributes('data-state')).toBe('on')

    // 키보드 초점을 둔 채 마우스가 다른 파일을 지나가도 초점 파일 강조로 돌아온다
    await w.get('[data-study-node="2"]').trigger('mouseenter')
    expect(edge(w, 3, 2).attributes('data-state')).toBe('on')
    await w.get('[data-study-node="2"]').trigger('mouseleave')
    expect(edge(w, 1, 4).attributes('data-state')).toBe('on')
  })
})

describe('StudyMap 해설 연동 (UX-7 AC48)', () => {
  it('AC48 해설 속 파일에 마우스를 올리면(useMapHover) 그 노드의 선만 진하고 나머지 노드는 흐리다', async () => {
    const { useMapHover } = await import('@/composables/useMapHover')
    const { hoverFile, clearHover } = useMapHover()
    const two = {
      nodes: [
        { fileId: 1, path: 'src/a/A.java', name: 'A.java', layer: 'controller', selected: true },
        { fileId: 2, path: 'src/a/B.java', name: 'B.java', layer: 'service', selected: true },
        { fileId: 3, path: 'src/a/C.java', name: 'C.java', layer: 'mapper', selected: true },
      ],
      edges: [{ from: 1, to: 2, type: 'IMPORT' }],
    }
    const w = mount(StudyMap, { props: { structure: two } })
    const first = 1
    hoverFile(first)
    await w.vm.$nextTick()
    const dim = w.findAll('[data-study-node]').filter((n) => n.classes().includes('opacity-40'))
    expect(dim.length).toBeGreaterThan(0)
    expect(w.get(`[data-study-node="${first}"]`).classes()).not.toContain('opacity-40')
    expect(w.get('[data-study-node="3"]').classes()).toContain('opacity-40')
    clearHover()
    await w.vm.$nextTick()
    expect(w.findAll('[data-study-node]').some((n) => n.classes().includes('opacity-40'))).toBe(
      false,
    )
  })
})
