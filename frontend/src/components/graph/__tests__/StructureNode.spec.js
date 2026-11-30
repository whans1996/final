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

  it('AC2 레이어가 위에서 아래로 놓이므로 들어오는 간선은 위, 나가는 간선은 아래에 붙는다', () => {
    const w = mount(StructureNode, { props: { id: 'f1', data: DATA } })
    const handles = w
      .findAllComponents({ name: 'HandleStub' })
      .map((h) => [h.vm.$attrs.type, h.vm.$attrs.position])
    expect(handles).toEqual([
      ['target', 'top'],
      ['source', 'bottom'],
    ])
  })
})
