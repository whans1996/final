import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import SideDrawer from '@/components/analysis/room/SideDrawer.vue'

function render(props = {}) {
  return mount(SideDrawer, {
    props: { open: true, tab: 'ask', canAsk: true, ...props },
    slots: { ask: '<textarea name="q" />', card: '<p>카드</p>' },
    global: { stubs: { RouterLink: { template: '<a><slot /></a>' } } },
  })
}

describe('SideDrawer (UX-17 AC36)', () => {
  it('UX-17 AC36 묻기 탭은 휴대폰에서도 높이가 정해져 쓰는 칸이 아래에 있고, 카드 탭은 내용만큼만 연다', async () => {
    const wrapper = render()
    expect(wrapper.get('aside').classes()).toContain('h-[85dvh]')
    await wrapper.setProps({ tab: 'card' })
    expect(wrapper.get('aside').classes()).not.toContain('h-[85dvh]')
  })

  it('UX-17 AC36 Esc로 닫되 한글을 조합하는 중의 Esc는 닫지 않는다', async () => {
    const wrapper = render()
    await wrapper.get('textarea').trigger('keydown', { key: 'Escape', isComposing: true })
    expect(wrapper.emitted('close')).toBeUndefined()
    await wrapper.get('textarea').trigger('keydown', { key: 'Escape' })
    expect(wrapper.emitted('close')).toHaveLength(1)
  })

  it('UX-17 AC36 비회원은 카드 탭만 있고 가입 안내를 보인다', () => {
    const wrapper = render({ canAsk: false })
    expect(wrapper.findAll('[data-drawer-tab]').map((t) => t.text())).toEqual(['개념 카드'])
    expect(wrapper.get('[data-message="drawer-signup"]').text()).toContain('가입하고 물어보기')
  })
})
