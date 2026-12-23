import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { ref } from 'vue'
import FilterTabs from '@/components/common/FilterTabs.vue'

const ITEMS = [
  { value: 'A', label: '가', attrs: { 'data-x': 'A' } },
  { value: 'B', label: '나', attrs: { 'data-x': 'B' } },
  { value: 'C', label: '다', attrs: { 'data-x': 'C' } },
]

function mountTabs(initial = 'A') {
  const model = ref(initial)
  const wrapper = mount(
    {
      components: { FilterTabs },
      setup: () => ({ model, ITEMS }),
      template: '<FilterTabs v-model="model" :items="ITEMS" label="거르기" />',
    },
    { attachTo: document.body },
  )
  return { wrapper, model }
}

const tabs = (w) => w.findAll('[role="tab"]')

describe('FilterTabs (UC-9 U7)', () => {
  it('UC-9 AC7 tablist·tab 역할과 고른 탭만 Tab으로 들어가는 roving tabindex', () => {
    const { wrapper } = mountTabs('B')
    expect(wrapper.find('[role="tablist"]').attributes('aria-label')).toBe('거르기')
    expect(tabs(wrapper).map((t) => t.attributes('tabindex'))).toEqual(['-1', '0', '-1'])
    expect(tabs(wrapper)[1].attributes('aria-selected')).toBe('true')
    expect(tabs(wrapper)[0].attributes('data-x')).toBe('A')
    wrapper.unmount()
  })

  it('UC-9 AC7 ←→로 옆 탭(끝에서 돌아감), Home·End로 처음·끝 탭에 포커스를 옮기며 고른다', async () => {
    const { wrapper, model } = mountTabs('A')
    await tabs(wrapper)[0].trigger('keydown', { key: 'ArrowRight' })
    expect(model.value).toBe('B')
    expect(document.activeElement).toBe(tabs(wrapper)[1].element)
    await tabs(wrapper)[1].trigger('keydown', { key: 'End' })
    expect(model.value).toBe('C')
    await tabs(wrapper)[2].trigger('keydown', { key: 'ArrowRight' })
    expect(model.value).toBe('A')
    await tabs(wrapper)[0].trigger('keydown', { key: 'ArrowLeft' })
    expect(model.value).toBe('C')
    await tabs(wrapper)[2].trigger('keydown', { key: 'Home' })
    expect(model.value).toBe('A')
    expect(document.activeElement).toBe(tabs(wrapper)[0].element)
    wrapper.unmount()
  })

  it('UC-9 AC7 누르면 그 탭을 고른다', async () => {
    const { wrapper, model } = mountTabs('A')
    await tabs(wrapper)[2].trigger('click')
    expect(model.value).toBe('C')
    wrapper.unmount()
  })
})
