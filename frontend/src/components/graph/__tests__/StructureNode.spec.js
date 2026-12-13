import { describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'

vi.mock('@vue-flow/core', async () => {
  const { defineComponent } = await import('vue')
  return {
    Handle: defineComponent({ name: 'HandleStub', render: () => null }),
    Position: { Left: 'left', Right: 'right', Top: 'top', Bottom: 'bottom' },
  }
})

const { default: StructureNode } = await import('@/components/graph/StructureNode.vue')

const DATA = {
  fileId: 1,
  name: 'TodoService.java',
  path: 'src/TodoService.java',
  layer: 'service',
  layerLabel: '서비스',
  role: null,
  colorToken: 'accent',
  selected: false,
  dimmed: false,
  animate: true,
}

describe('StructureNode', () => {
  it('AC5 이름·레이어 라벨·레이어 색 띠를 그리고 경로를 title로 단다', () => {
    const w = mount(StructureNode, { props: { id: 'f1', data: DATA } })
    expect(w.text()).toContain('TodoService.java')
    expect(w.text()).toContain('서비스')
    expect(w.find('button').attributes('title')).toBe('src/TodoService.java')
    expect(w.find('[data-role="layer-stripe"]').attributes('style')).toContain(
      'var(--color-accent)',
    )
  })

  it('AC6 누르면 select를 id와 함께 내고, 흐림 상태를 data-dimmed로 보인다', async () => {
    const w = mount(StructureNode, { props: { id: 'f1', data: { ...DATA, dimmed: true } } })
    await w.find('button').trigger('click')
    expect(w.emitted('select')).toEqual([['f1']])
    expect(w.find('button').attributes('data-dimmed')).toBe('true')
    expect(w.find('button').classes()).toContain('opacity-40')
  })

  it('AC13 aria-label은 "{파일 이름}, {레이어 라벨}"이다', () => {
    const w = mount(StructureNode, { props: { id: 'f1', data: DATA } })
    expect(w.find('button').attributes('aria-label')).toBe('TodoService.java, 서비스')
  })

  it('AC13 포커스를 받으면 focus를 id와 함께 낸다 (화면 밖 노드를 보이게 옮기는 데 쓴다)', async () => {
    const w = mount(StructureNode, { props: { id: 'f1', data: DATA } })
    await w.find('button').trigger('focus')
    expect(w.emitted('focus')).toEqual([['f1']])
  })

  it('AC2·UC-4 AC2 들어오는 간선은 위, 나가는 간선은 아래가 기본(DOM 먼저)이고, 같은 줄·되돌아가는 선용 옆·아래 연결점을 id로 둔다', () => {
    const w = mount(StructureNode, { props: { id: 'f1', data: DATA } })
    const handles = w
      .findAllComponents({ name: 'HandleStub' })
      .map((h) => [h.vm.$attrs.type, h.vm.$attrs.position, h.vm.$attrs.id ?? null])
    expect(handles).toEqual([
      ['target', 'top', null],
      ['source', 'bottom', null],
      ['target', 'left', 'tl'],
      ['target', 'right', 'tr'],
      ['target', 'bottom', 'tb'],
      ['source', 'left', 'sl'],
      ['source', 'right', 'sr'],
    ])
  })

  it('WP5_AC17 폴더 노드는 폴더 아이콘·파일 수·설명 수, 선별 밖 파일은 점선 테두리·설명 없음', () => {
    const folder = mount(StructureNode, {
      props: {
        id: 'f-1',
        data: { ...DATA, kind: 'folder', name: 'src/api', fileCount: 4, selectedCount: 1 },
      },
    })
    expect(folder.text()).toContain('파일 4개 · 설명 1개')
    expect(folder.find('[data-role="layer-stripe"]').exists()).toBe(false)
    expect(folder.find('button').attributes('aria-label')).toBe(
      'src/api 폴더, 파일 4개, 설명한 파일 1개',
    )

    const outside = mount(StructureNode, {
      props: { id: 'f2', data: { ...DATA, unselected: true } },
    })
    const button = outside.find('button')
    expect(button.classes()).toContain('border-dashed')
    expect(button.attributes('data-unselected')).toBe('true')
    expect(outside.text()).toContain('서비스 · 설명 없음')
  })

  it('WP5_AC17 더블클릭·+는 enter, -는 up을 내고, 확대 화면이 아니면 +·-를 막지 않는다', async () => {
    const plain = mount(StructureNode, { props: { id: 'f1', data: DATA } })
    const keyEvent = new KeyboardEvent('keydown', { key: '-', cancelable: true })
    plain.find('button').element.dispatchEvent(keyEvent)
    expect(keyEvent.defaultPrevented).toBe(false)
    expect(plain.emitted('up')).toBeUndefined()

    const w = mount(StructureNode, { props: { id: 'f1', data: { ...DATA, zoomable: true } } })
    const button = w.find('button')
    await button.trigger('dblclick')
    await button.trigger('keydown', { key: '+' })
    await button.trigger('keydown', { key: '-' })
    expect(w.emitted('enter')).toEqual([['f1'], ['f1']])
    expect(w.emitted('up')).toHaveLength(1)
  })
})
