import { describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import BaseButton from '@/components/common/BaseButton.vue'

const mountButton = (props = {}, slot = '저장') =>
  mount(BaseButton, {
    props,
    slots: { default: slot },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })

// F-29a AC7: 공통 버튼
describe('BaseButton (F-29a AC7)', () => {
  it('AC7 기본은 type=button, primary·md이고 클릭하면 click을 내보낸다', async () => {
    const wrapper = mountButton()
    const button = wrapper.find('button')
    expect(button.attributes('type')).toBe('button')
    expect(button.attributes('data-variant')).toBe('primary')
    expect(button.attributes('data-size')).toBe('md')
    expect(button.classes()).toContain('bg-way')
    await button.trigger('click')
    expect(wrapper.emitted('click')).toHaveLength(1)
  })

  it.each([
    ['primary', 'bg-way'],
    ['secondary', 'bg-surface'],
    ['ghost', 'bg-transparent'],
    ['danger', 'bg-danger'],
    ['danger-outline', 'bg-danger-soft'], // UX-1 (AU-1 AC54·AC63)
  ])('AC7 variant %s이면 %s 클래스가 붙는다', (variant, cls) => {
    const button = mountButton({ variant }).find('button')
    expect(button.attributes('data-variant')).toBe(variant)
    expect(button.classes()).toContain(cls)
  })

  it('AC7 size sm은 작은 여백·글자이고 어느 폭에서나 44px이다 (UC-9 AC8, UX-17)', () => {
    const button = mountButton({ size: 'sm' }).find('button')
    expect(button.attributes('data-size')).toBe('sm')
    expect(button.classes()).toEqual(expect.arrayContaining(['min-h-11', 'text-sm']))
    expect(button.classes()).not.toContain('sm:min-h-9')
  })

  it.each(['sm', 'md'])(
    'UX-12 size %s는 높이를 고정하지 않아 긴 글이 두 줄이 되어도 옆 버튼과 겹치지 않는다',
    (size) => {
      const classes = mountButton({ size }).find('button').classes()
      expect(classes.filter((c) => /^(sm:)?h-\d/.test(c))).toEqual([])
      expect(classes.some((c) => c.startsWith('min-h-'))).toBe(true)
      expect(classes).toContain('text-center')
    },
  )

  it('AC7 type=submit을 그대로 넘긴다', () => {
    expect(mountButton({ type: 'submit' }).find('button').attributes('type')).toBe('submit')
  })

  it('AC7 disabled면 disabled가 붙고 click을 내보내지 않는다', async () => {
    const wrapper = mountButton({ disabled: true })
    const button = wrapper.find('button')
    expect(button.attributes('disabled')).toBeDefined()
    await button.trigger('click')
    expect(wrapper.emitted('click')).toBeUndefined()
  })

  it('AC7 loading이면 aria-busy가 붙고 click을 내보내지 않는다', async () => {
    const wrapper = mountButton({ loading: true })
    const button = wrapper.find('button')
    expect(button.attributes('aria-busy')).toBe('true')
    expect(button.attributes('disabled')).toBeDefined()
    expect(wrapper.text()).toContain('저장')
    await button.trigger('click')
    expect(wrapper.emitted('click')).toBeUndefined()
  })

  it('AC7 to를 주면 RouterLink로 그린다', () => {
    const wrapper = mountButton({ to: '/concepts', variant: 'secondary' }, '카드 보기')
    const link = wrapper.findComponent(RouterLinkStub)
    expect(link.exists()).toBe(true)
    expect(link.props('to')).toBe('/concepts')
    expect(link.classes()).toContain('bg-surface')
    expect(wrapper.find('button').exists()).toBe(false)
  })

  it.each([[{ disabled: true }], [{ loading: true }]])(
    'AC7 to가 있어도 %o이면 링크 대신 비활성 버튼으로 그려 이동하지 않는다',
    async (state) => {
      const wrapper = mountButton({ to: '/concepts', ...state }, '카드 보기')
      expect(wrapper.findComponent(RouterLinkStub).exists()).toBe(false)
      const button = wrapper.find('button')
      expect(button.attributes('disabled')).toBeDefined()
      await button.trigger('click')
      expect(wrapper.emitted('click')).toBeUndefined()
    },
  )

  it('AC19 loading이면 스피너 없이 글자만 "처리 중…"으로 바뀌고 원래 글자는 자리만 지킨다 (폭 그대로)', () => {
    const wrapper = mountButton({ loading: true })
    expect(wrapper.find('[data-spinner]').exists()).toBe(false)
    expect(wrapper.html()).not.toContain('animate-spin')
    const label = wrapper.find('[data-loading-label]')
    expect(label.text()).toBe('처리 중…')
    // 두 글자를 grid 같은 칸에 쌓아 폭은 둘 중 긴 쪽 (짧은 "삭제"가 "처리 중…"으로 바뀌어도 넘치지 않음, PR 리뷰)
    const content = wrapper.find('[data-content]')
    expect(content.text()).toBe('저장')
    expect(content.classes()).toEqual(expect.arrayContaining(['invisible', '[grid-area:1/1]']))
    expect(label.classes()).toContain('[grid-area:1/1]')
    expect(label.element.parentElement).toBe(content.element.parentElement)
    expect(label.element.parentElement.classList.contains('grid')).toBe(true)
  })

  it('AC19 loadingLabel로 바뀌는 글자를 정한다', () => {
    const wrapper = mountButton({ loading: true, loadingLabel: '올리는 중…' })
    expect(wrapper.find('[data-loading-label]').text()).toBe('올리는 중…')
  })

  it('AC19 loading이 아니면 바뀌는 글자가 없고 원래 글자가 보인다', () => {
    const wrapper = mountButton()
    expect(wrapper.find('[data-loading-label]').exists()).toBe(false)
    expect(wrapper.find('[data-content]').classes()).not.toContain('invisible')
    expect(wrapper.find('button').text()).toBe('저장')
  })

  it('UX-1 AU1_AC63 꺼진 주 버튼은 회색이고, 처리 중인 주 버튼과 다른 버튼은 흐리게만', () => {
    const off = mountButton({ disabled: true }).find('button').classes()
    expect(off).toEqual(expect.arrayContaining(['disabled:bg-border', 'disabled:text-text-muted']))
    expect(off).not.toContain('disabled:opacity-50')
    const busy = mountButton({ loading: true }).find('button').classes()
    expect(busy).toContain('disabled:opacity-50')
    expect(busy).not.toContain('disabled:bg-border')
    const secondary = mountButton({ variant: 'secondary', disabled: true }).find('button').classes()
    expect(secondary).toContain('disabled:opacity-50')
  })
})
