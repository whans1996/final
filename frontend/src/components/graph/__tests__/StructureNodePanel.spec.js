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

  it('LP-1 AC9 openableFileIds에 있는 파일은 "이 파일 코드 보기" 버튼이고 누르면 open-file(fileId)을 낸다', async () => {
    const w = mount(StructureNodePanel, {
      props: { node: NODE, openableFileIds: [3, 7] },
      global: { stubs },
    })
    expect(w.find('a[data-action="open-file"]').exists()).toBe(false)
    const button = w.get('button[data-action="open-code"]')
    expect(button.text()).toBe('이 파일 코드 보기')

    await button.trigger('click')
    expect(w.emitted('open-file')).toEqual([[7]])
  })

  it('LP-1 AC9 openableFileIds에 없는 파일은 "샘플에는 이 파일 코드가 없어요"이고 버튼·링크가 없다', () => {
    const w = mount(StructureNodePanel, {
      props: { node: { ...NODE, fileId: 9 }, openableFileIds: [3, 7] },
      global: { stubs },
    })
    expect(w.find('[data-message="no-sample-code"]').text()).toBe('샘플에는 이 파일 코드가 없어요')
    expect(w.find('[data-action="open-file"]').exists()).toBe(false)
    expect(w.find('[data-action="open-code"]').exists()).toBe(false)
    expect(w.find('[data-action="clear-selection"]').exists()).toBe(true)
  })
})
