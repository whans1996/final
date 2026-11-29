import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import StructureNodePanel from '@/components/graph/StructureNodePanel.vue'

const stubs = {
  RouterLink: { props: ['to'], template: '<a :data-to="JSON.stringify(to)"><slot /></a>' },
}
const NODE = { fileId: 7, name: 'A.vue', path: 'src/A.vue', layerLabel: '화면(Vue)', role: null }

describe('StructureNodePanel', () => {
  it('AC6 고른 파일의 정보와 쓰는·쓰이는 파일 수, 파일 탭 링크를 보인다', () => {
    const w = mount(StructureNodePanel, {
      props: { node: NODE, outgoing: 2, incoming: 0 },
      global: { stubs },
    })
    expect(w.find('[data-field="role"]').text()).toBe('역할 설명이 없어요.')
    expect(w.find('[data-field="counts"]').text()).toBe(
      '이 파일이 쓰는 파일 2개 · 이 파일을 쓰는 파일 0개',
    )
    expect(JSON.parse(w.find('[data-action="open-file"]').attributes('data-to'))).toEqual({
      query: { tab: 'files', file: '7' },
    })
  })

  it('AC6 선택 해제를 누르면 clear를 낸다', async () => {
    const w = mount(StructureNodePanel, { props: { node: NODE }, global: { stubs } })
    await w.find('[data-action="clear-selection"]').trigger('click')
    expect(w.emitted('clear')).toHaveLength(1)
  })

  it('AC13 선택이 없어도 aria-live 영역은 남아 있다', () => {
    const w = mount(StructureNodePanel, { props: { node: null }, global: { stubs } })
    expect(w.attributes('aria-live')).toBe('polite')
    expect(w.find('[data-message="pick-node"]').exists()).toBe(true)
  })
})
