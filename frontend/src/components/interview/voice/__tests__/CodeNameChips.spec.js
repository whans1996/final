import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { defineComponent, h, ref } from 'vue'
import CodeNameChips from '@/components/interview/voice/CodeNameChips.vue'

/** 글 칸과 이름 단추를 함께 띄운다 */
function mountWith(initial, names) {
  const text = ref(initial)
  const input = ref(null)
  const Host = defineComponent(
    () => () =>
      h('div', [
        h('textarea', {
          ref: input,
          value: text.value,
          onInput: (e) => (text.value = e.target.value),
        }),
        h(CodeNameChips, {
          names,
          input: input.value,
          modelValue: text.value,
          'onUpdate:modelValue': (v) => (text.value = v),
        }),
      ]),
  )
  const wrapper = mount(Host, { attachTo: document.body })
  return { wrapper, text }
}

describe('CodeNameChips (UX-17 AC31)', () => {
  it('UX-17 AC31 글에서 고른 말을 누른 이름으로 바꾸고, 글에 들어간 이름은 단추에서 빠진다', async () => {
    const { wrapper, text } = mountWith('어스 서비스가 검사해요', ['AuthService', 'JwtProvider'])
    await wrapper.vm.$forceUpdate()
    await wrapper.vm.$nextTick()
    wrapper.get('textarea').element.setSelectionRange(0, 6)

    await wrapper.get('[data-code-name="AuthService"]').trigger('click')

    expect(text.value).toBe('AuthService가 검사해요')
    expect(wrapper.find('[data-code-name="AuthService"]').exists()).toBe(false)
    expect(wrapper.find('[data-code-name="JwtProvider"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('UX-17 AC31 고른 말이 없으면 커서 자리에 넣고, 모든 이름이 글에 있으면 아무것도 그리지 않는다', async () => {
    const { wrapper, text } = mountWith('여기 에서', ['AuthService'])
    await wrapper.vm.$forceUpdate()
    await wrapper.vm.$nextTick()
    wrapper.get('textarea').element.setSelectionRange(3, 3)

    await wrapper.get('[data-code-name="AuthService"]').trigger('click')

    expect(text.value).toBe('여기 AuthService에서')
    expect(wrapper.find('[data-section="code-names"]').exists()).toBe(false)
    wrapper.unmount()
  })
})
