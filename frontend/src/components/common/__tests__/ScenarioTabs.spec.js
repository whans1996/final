import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ScenarioTabs from '@/components/common/ScenarioTabs.vue'

const items = [
  { value: 'signup', label: '회원가입', meta: '파일 4' },
  { value: 'login', label: '로그인', meta: '파일 3' },
  { value: 'post', label: '글쓰기' },
]

let wrapper
function mountTabs(modelValue = 'signup') {
  wrapper = mount(ScenarioTabs, {
    attachTo: document.body,
    props: {
      items,
      label: '시나리오',
      modelValue,
      'onUpdate:modelValue': (v) => wrapper.setProps({ modelValue: v }),
    },
  })
  return wrapper
}

const options = () => wrapper.findAll('[role="option"]')
const press = (el, key) => el.trigger('keydown', { key })

afterEach(() => wrapper?.unmount())

// WP-12a AC5: 시나리오 목록
describe('ScenarioTabs (WP-12a AC5)', () => {
  it('AC5 세로 목록이고 지금 것은 왼쪽 3px 잉크 세로줄·굵게·aria-selected다', () => {
    mountTabs('login')
    const list = wrapper.find('[role="listbox"]')
    expect(list.attributes('aria-orientation')).toBe('vertical')
    expect(list.attributes('aria-label')).toBe('시나리오')
    expect(options().map((o) => o.attributes('aria-selected'))).toEqual(['false', 'true', 'false'])
    expect(options()[1].classes()).toEqual(
      expect.arrayContaining(['border-l-[3px]', 'border-l-text', 'font-bold', 'bg-primary-soft']),
    )
    expect(options()[0].classes()).toContain('border-l-transparent')
  })

  it('AC5 meta는 고정폭 글꼴 흐린 글자다', () => {
    mountTabs()
    const meta = options()[0].find('[data-meta]')
    expect(meta.text()).toBe('파일 4')
    expect(meta.classes()).toEqual(expect.arrayContaining(['font-mono', 'text-text-muted']))
    expect(options()[2].find('[data-meta]').exists()).toBe(false)
  })

  it('AC5 ↑↓·Home·End는 포커스만 옮기고 Enter·Space로 고른다', async () => {
    mountTabs('signup')
    options()[0].element.focus()
    await press(options()[0], 'ArrowDown')
    expect(document.activeElement).toBe(options()[1].element)
    expect(wrapper.emitted('update:modelValue')).toBeUndefined()
    await press(options()[1], 'End')
    expect(document.activeElement).toBe(options()[2].element)
    await press(options()[2], 'ArrowDown') // 끝에서 멈춤
    expect(document.activeElement).toBe(options()[2].element)
    await press(options()[2], 'Home')
    expect(document.activeElement).toBe(options()[0].element)
    await press(options()[0], 'ArrowUp')
    expect(document.activeElement).toBe(options()[0].element)
    await press(options()[0], 'ArrowDown')
    await press(options()[1], 'Enter')
    expect(wrapper.emitted('update:modelValue')).toEqual([['login']])
    await press(options()[2], ' ')
    expect(wrapper.emitted('update:modelValue')).toEqual([['login'], ['post']])
  })

  it('AC5 클릭으로 고르고, 지금 것만 Tab으로 들어간다', async () => {
    mountTabs('signup')
    expect(options().map((o) => o.attributes('tabindex'))).toEqual(['0', '-1', '-1'])
    await options()[2].trigger('click')
    expect(wrapper.emitted('update:modelValue')).toEqual([['post']])
    expect(options().map((o) => o.attributes('tabindex'))).toEqual(['-1', '-1', '0'])
  })
})
