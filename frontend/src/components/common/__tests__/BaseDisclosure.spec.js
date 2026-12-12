import { afterEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'

let wrapper
afterEach(() => wrapper?.unmount())

// WP-12a AC11: 펼침
describe('BaseDisclosure (WP-12a AC11)', () => {
  it('AC11 버튼을 누르면 바로 아래에 내용이 펼쳐지고 aria-expanded·▸/▾로 상태를 알린다', async () => {
    wrapper = mount(BaseDisclosure, {
      attachTo: document.body,
      props: { label: '왜 이렇게 했나' },
      slots: { default: '<p data-body>트랜잭션 경계 때문</p>' },
    })
    const button = wrapper.find('button')
    expect(button.text()).toContain('왜 이렇게 했나')
    expect(button.attributes('aria-expanded')).toBe('false')
    expect(wrapper.find('[data-caret]').text()).toBe('▸')
    expect(wrapper.find('[data-caret]').attributes('aria-hidden')).toBe('true')
    expect(wrapper.find('[data-body]').exists()).toBe(false)

    await button.trigger('click')
    await flushPromises()
    expect(button.attributes('aria-expanded')).toBe('true')
    expect(wrapper.find('[data-caret]').text()).toBe('▾')
    expect(wrapper.find('[data-body]').exists()).toBe(true)
    expect(wrapper.emitted('update:open')).toEqual([[true]])
    // 덮개·페이지 이동 없이 같은 자리에 펼친다
    expect(document.querySelector('[role="dialog"]')).toBeNull()
    expect(wrapper.find('a').exists()).toBe(false)
  })

  it('AC11 v-model:open으로 처음부터 펼칠 수 있다', () => {
    wrapper = mount(BaseDisclosure, {
      props: { label: '자세히', open: true },
      slots: { default: '<p data-body>본문</p>' },
    })
    expect(wrapper.find('button').attributes('aria-expanded')).toBe('true')
    expect(wrapper.find('[data-body]').exists()).toBe(true)
  })
})
