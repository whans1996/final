import { afterEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import BaseTabs from '@/components/common/BaseTabs.vue'

const items = [
  { value: 'easy', label: '쉬움' },
  { value: 'normal', label: '보통' },
  { value: 'hard', label: '어려움' },
]

let wrapper
function mountTabs(modelValue = 'easy') {
  wrapper = mount(BaseTabs, {
    attachTo: document.body,
    props: {
      items,
      modelValue,
      'onUpdate:modelValue': (v) => wrapper.setProps({ modelValue: v }),
    },
    slots: {
      easy: '<p>쉬운 설명</p>',
      normal: '<p>보통 설명</p>',
      hard: '<p>어려운 설명</p>',
    },
  })
  return wrapper
}

afterEach(() => wrapper?.unmount())

const tabs = () => wrapper.findAll('[role="tab"]')
const selected = () => tabs().map((t) => t.attributes('aria-selected'))

// F-29a AC11: Reka UI Tabs를 감싼 공통 탭
describe('BaseTabs (F-29a AC11)', () => {
  it('UX-17 AC36 fill이면 탭 줄은 고정되고 내용이 남은 높이에서 스크롤되며 #end를 줄 오른쪽에 둔다', () => {
    wrapper = mount(BaseTabs, {
      props: { items, modelValue: 'easy', fill: true },
      slots: { easy: '<p>쉬운 설명</p>', end: '<button data-end>닫기</button>' },
    })
    expect(wrapper.classes()).toEqual(expect.arrayContaining(['min-h-0', 'flex-1']))
    expect(wrapper.get('[role="tabpanel"]').classes()).toContain('overflow-y-auto')
    const row = wrapper.get('[data-tabs-fill]')
    expect(row.classes()).toContain('shrink-0')
    expect(row.find('[data-end]').exists()).toBe(true)
  })

  it('UX-17 AC36 fill이 아니면 내용 칸은 스크롤 상자가 아니다', () => {
    mountTabs()
    expect(wrapper.get('[role="tabpanel"]').classes()).not.toContain('overflow-y-auto')
    expect(wrapper.find('[data-tabs-fill]').exists()).toBe(false)
  })

  it('AC11 tablist·tab·tabpanel 역할과 aria-selected가 맞다', () => {
    mountTabs('normal')
    expect(wrapper.find('[role="tablist"]').exists()).toBe(true)
    expect(tabs().map((t) => t.text())).toEqual(['쉬움', '보통', '어려움'])
    expect(selected()).toEqual(['false', 'true', 'false'])
    const panel = wrapper.find('[role="tabpanel"][data-state="active"]')
    expect(panel.text()).toBe('보통 설명')
    expect(panel.attributes('aria-labelledby')).toBe(tabs()[1].attributes('id'))
  })

  it('UC-5 AC9 탭 줄이 넘치면 더 있는 쪽 끝에 흐림 표시를 둔다', async () => {
    mountTabs()
    const list = wrapper.find('[role="tablist"]').element
    expect(wrapper.find('[data-tabs-fade]').exists()).toBe(false)

    Object.defineProperty(list, 'scrollWidth', { configurable: true, value: 600 })
    Object.defineProperty(list, 'clientWidth', { configurable: true, value: 300 })
    list.scrollLeft = 0
    await wrapper.find('[role="tablist"]').trigger('scroll')
    expect(wrapper.find('[data-tabs-fade="end"]').exists()).toBe(true)
    expect(wrapper.find('[data-tabs-fade="start"]').exists()).toBe(false)

    list.scrollLeft = 300
    await wrapper.find('[role="tablist"]').trigger('scroll')
    expect(wrapper.find('[data-tabs-fade="start"]').exists()).toBe(true)
    expect(wrapper.find('[data-tabs-fade="end"]').exists()).toBe(false)
  })

  it('UC-5 AC4 keepMounted면 숨긴 탭 내용을 지우지 않는다', async () => {
    mountTabs()
    await wrapper.setProps({ keepMounted: true })
    await wrapper.findAll('[role="tab"]')[1].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(wrapper.text()).toContain('쉬운 설명')
    expect(wrapper.text()).toContain('보통 설명')
  })

  it('AC11 탭을 누르면 선택이 바뀌고 update:modelValue가 나간다', async () => {
    mountTabs('easy')
    await tabs()[2].trigger('mousedown', { button: 0 })
    expect(wrapper.emitted('update:modelValue')).toEqual([['hard']])
    expect(selected()).toEqual(['false', 'false', 'true'])
    expect(wrapper.find('[role="tabpanel"][data-state="active"]').text()).toBe('어려운 설명')
  })

  it('AC11 →/← 키로 옆 탭으로 옮겨 선택한다', async () => {
    mountTabs('easy')
    await flushPromises() // Reka가 마운트 뒤에 탭 항목을 등록한다
    tabs()[0].element.focus()
    await tabs()[0].trigger('keydown', { key: 'ArrowRight' })
    await flushPromises()
    expect(selected()).toEqual(['false', 'true', 'false'])
    await tabs()[1].trigger('keydown', { key: 'ArrowLeft' })
    await flushPromises()
    expect(selected()).toEqual(['true', 'false', 'false'])
    expect(wrapper.emitted('update:modelValue')).toEqual([['normal'], ['easy']])
  })

  it('CD-1a AC5 #trigger 슬롯으로 탭 이름 칸을 바꿀 수 있고, 없으면 label을 쓴다', () => {
    wrapper = mount(BaseTabs, {
      props: { items, modelValue: 'easy' },
      slots: { trigger: '<template #trigger="{ item }">{{ item.label }}!</template>' },
    })
    expect(tabs().map((t) => t.text())).toEqual(['쉬움!', '보통!', '어려움!'])
  })

  it('UX-17 알약 묶음: 지금 탭만 잉크 바탕이고 밑줄이 없으며 44px이다', () => {
    mountTabs('normal')
    for (const tab of tabs()) {
      expect(tab.classes()).toEqual(
        expect.arrayContaining([
          'min-h-11',
          'rounded-full',
          'data-[state=active]:bg-ink',
          'data-[state=active]:text-bg',
        ]),
      )
      expect(tab.classes()).not.toContain('border-b-2')
    }
    expect(wrapper.find('[role="tablist"]').classes()).toEqual(
      expect.arrayContaining(['rounded-full', 'bg-field']),
    )
  })
})
