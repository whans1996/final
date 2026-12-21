import { describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import { h } from 'vue'
import RowList from '@/components/common/RowList.vue'
import RowItem from '@/components/common/RowItem.vue'

const mountItem = (props = {}, slot = '첫 글') =>
  mount(RowItem, {
    props,
    slots: { default: slot },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })

const row = (wrapper) => wrapper.find('[data-row]')

// WP-12a AC1: 선으로 나눈 행 목록
describe('RowList·RowItem (WP-12a AC1)', () => {
  it('AC1 행은 아래 1px 선으로만 나뉘고 반경·그림자가 없다', () => {
    const list = mount(RowList, {
      slots: { default: () => [h(RowItem, () => '하나'), h(RowItem, () => '둘')] },
    })
    expect(list.element.tagName).toBe('UL')
    const items = list.findAll('li')
    expect(items).toHaveLength(2)
    for (const li of items) {
      expect(li.classes()).toEqual(expect.arrayContaining(['border-b', 'border-border']))
      const all = [...li.classes(), ...li.find('[data-row]').classes()]
      expect(all.filter((c) => /(?:^|:)(?:rounded|shadow)/.test(c))).toEqual([])
    }
  })

  it('AC1 누를 수 있는 행: 올림 bg-primary-soft, 누름 bg-border, 포커스는 :focus-visible 2px 잉크 테두리', () => {
    const wrapper = mountItem({ as: 'button' })
    expect(row(wrapper).element.tagName).toBe('BUTTON')
    expect(row(wrapper).attributes('type')).toBe('button')
    expect(row(wrapper).classes()).toEqual(
      expect.arrayContaining([
        'hover:bg-primary-soft',
        'active:bg-border',
        'focus-visible:outline-2',
        'focus-visible:outline-text',
      ]),
    )
    expect(
      row(wrapper)
        .classes()
        .filter((c) => /scale|translate/.test(c)),
    ).toEqual([])
  })

  it('AC1 to가 있으면 RouterLink다', () => {
    const wrapper = mountItem({ to: '/community/1' })
    const link = wrapper.findComponent(RouterLinkStub)
    expect(link.exists()).toBe(true)
    expect(link.props('to')).toBe('/community/1')
  })

  it('AC1 selected는 왼쪽 3px 잉크 줄·굵게·aria-current="true"다 (선택 안 된 행은 투명 줄로 자리만)', () => {
    const on = mountItem({ as: 'button', selected: true })
    const off = mountItem({ as: 'button' })
    expect(row(on).attributes('aria-current')).toBe('true')
    expect(row(on).classes()).toEqual(
      expect.arrayContaining(['border-l-[3px]', 'border-l-text', 'font-bold', 'bg-primary-soft']),
    )
    expect(row(off).attributes('aria-current')).toBeUndefined()
    expect(row(off).classes()).toEqual(
      expect.arrayContaining(['border-l-[3px]', 'border-l-transparent']),
    )
  })

  it('AC1 disabled는 글자 40%와 disabledReason 한 줄이고 클릭·이동하지 않는다', async () => {
    const wrapper = mountItem({
      to: '/community/1',
      disabled: true,
      disabledReason: '분석이 끝나면 열려요',
    })
    expect(wrapper.findComponent(RouterLinkStub).exists()).toBe(false)
    expect(row(wrapper).attributes('aria-disabled')).toBe('true')
    expect(wrapper.find('[data-row-content]').classes()).toContain('opacity-40')
    expect(wrapper.find('[data-disabled-reason]').text()).toBe('분석이 끝나면 열려요')
    await row(wrapper).trigger('click')
    expect(wrapper.emitted('click')).toBeUndefined()

    const button = mountItem({ as: 'button', disabled: true })
    expect(row(button).attributes('disabled')).toBeDefined()
  })

  it('AC1 속성(href·aria-label·data-*)은 li가 아니라 행 요소에 붙는다 (PR 리뷰)', () => {
    const linkRow = mount(RowItem, {
      props: { as: 'a' },
      attrs: { href: '/x', 'aria-label': '행', 'data-testid': 'row-x' },
      slots: { default: '행' },
    })
    expect(row(linkRow).attributes('href')).toBe('/x')
    expect(row(linkRow).attributes('aria-label')).toBe('행')
    expect(row(linkRow).attributes('data-testid')).toBe('row-x')
    expect(linkRow.find('li').attributes('href')).toBeUndefined()
  })

  it('AC1 누를 수 있는 행을 누르면 click을 내보낸다', async () => {
    const wrapper = mountItem({ as: 'button' })
    await row(wrapper).trigger('click')
    expect(wrapper.emitted('click')).toHaveLength(1)
  })
})

// WP-12a AC2: 로딩·오류·빈 목록 (U13 모양)
describe('RowList 상태 (WP-12a AC2)', () => {
  const mountList = (props) =>
    mount(RowList, { props, slots: { default: () => h(RowItem, () => '본문 행') } })

  it('AC2 loading이면 스피너·깜빡이 없이 "불러오는 중" 한 줄이다', () => {
    const wrapper = mountList({ loading: true })
    expect(wrapper.find('[role="status"]').text()).toBe('불러오는 중')
    expect(wrapper.html()).not.toMatch(/animate-|data-spinner/)
    expect(wrapper.text()).not.toContain('본문 행')
  })

  it('AC2 error면 빨간 글자 한 줄과 "다시 시도" 버튼이고 누르면 retry를 내보낸다', async () => {
    const wrapper = mountList({ error: '목록을 불러오지 못했어요.' })
    const alert = wrapper.find('[role="alert"]')
    expect(alert.find('p').text()).toBe('목록을 불러오지 못했어요.')
    expect(alert.find('p').classes()).toContain('text-danger')
    await alert.find('button').trigger('click')
    expect(alert.find('button').text()).toBe('다시 시도')
    expect(wrapper.emitted('retry')).toHaveLength(1)
  })

  it('AC2 empty면 emptyMessage 한 줄이다', () => {
    const wrapper = mountList({ empty: true, emptyMessage: '아직 글이 없어요' })
    expect(wrapper.find('[data-empty]').text()).toBe('아직 글이 없어요')
    expect(wrapper.text()).not.toContain('본문 행')
  })

  it('AC2 우선순위는 loading > error > empty이다', () => {
    expect(mountList({ loading: true, error: 'x', empty: true }).text()).toBe('불러오는 중')
    expect(mountList({ error: 'x', empty: true }).find('[role="alert"]').exists()).toBe(true)
  })
  it('UX-9 framed면 목록을 흰 틀(테두리·그림자) 안에 넣고, 기본은 틀이 없다', () => {
    const framed = mountList({ framed: true }).find('ul')
    expect(framed.attributes('data-framed')).toBe('')
    expect(framed.classes()).toEqual(expect.arrayContaining(['border', 'bg-surface', 'shadow-1']))
    const plain = mountList().find('ul')
    expect(plain.attributes('data-framed')).toBeUndefined()
    expect(plain.classes()).not.toContain('shadow-1')
  })
})
