import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import MapNodeActions from '@/components/analysis/MapNodeActions.vue'

const NODE = { fileId: 102, name: 'TodoService.java', path: 'src/TodoService.java' }
const APIS = [
  { method: 'GET', path: '/api/todos', fileId: 101 },
  { method: 'POST', path: '/api/todos', fileId: 101 },
]

describe('MapNodeActions 여기서 시작 (WP-5 AC29)', () => {
  it('WP5_AC29 "여기서 시작"을 누르면 API 목록과 시나리오가 나오고, 고르면 start를 낸다', async () => {
    const w = mount(MapNodeActions, { props: { node: NODE, apis: APIS } })
    expect(w.find('[data-section="start-here"]').exists()).toBe(false)

    await w.get('[data-action="start-here"]').trigger('click')
    expect(w.get('[data-action="start-here"]').attributes('aria-expanded')).toBe('true')
    expect(w.findAll('[data-start-api]')).toHaveLength(2)

    await w.get('[data-start-api="POST /api/todos"]').setValue(true)
    await w.get('[data-start-scenario="FAILURE"]').setValue(true)
    await w.get('[data-action="start-flow"]').trigger('click')

    expect(w.emitted('start')).toEqual([
      [{ method: 'POST', path: '/api/todos', scenario: 'FAILURE' }],
    ])
  })

  it('WP5_AC29 처음에는 첫 API·정상이 골라져 있고, busy면 버튼을 끈다', async () => {
    const w = mount(MapNodeActions, { props: { node: NODE, apis: APIS } })
    await w.get('[data-action="start-here"]').trigger('click')
    await w.get('[data-action="start-flow"]').trigger('click')
    expect(w.emitted('start')).toEqual([
      [{ method: 'GET', path: '/api/todos', scenario: 'NORMAL' }],
    ])

    await w.setProps({ busy: true })
    expect(w.get('[data-action="start-flow"]').attributes('disabled')).toBeDefined()
  })

  it('WP5_AC29 시작하는 API가 없으면 찾지 못했다고 알린다', async () => {
    const w = mount(MapNodeActions, { props: { node: NODE, apis: [] } })
    await w.get('[data-action="start-here"]').trigger('click')

    expect(w.get('[data-message="no-start-apis"]').text()).toBe(
      '이 파일에서 시작하는 API를 찾지 못했어요',
    )
    expect(w.find('[data-action="start-flow"]').exists()).toBe(false)
  })

  it('WP5_AC30 고르지 않은 파일에만 "분석에 넣기"가 있고 누르면 include를 낸다', async () => {
    const outside = { ...NODE, unselected: true }
    const w = mount(MapNodeActions, { props: { node: outside, apis: APIS } })
    const plain = mount(MapNodeActions, { props: { node: NODE, apis: APIS } })

    await w.get('[data-action="include-file"]').trigger('click')
    expect(w.emitted('include')).toEqual([[outside]])
    expect(plain.find('[data-action="include-file"]').exists()).toBe(false)
  })

  it('WP5_AC29 다른 파일을 고르면 펼침을 닫는다', async () => {
    const w = mount(MapNodeActions, { props: { node: NODE, apis: APIS } })
    await w.get('[data-action="start-here"]').trigger('click')
    await w.setProps({ node: { ...NODE, fileId: 103 } })

    expect(w.find('[data-section="start-here"]').exists()).toBe(false)
  })
})
