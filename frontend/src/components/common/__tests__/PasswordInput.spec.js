import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { defineComponent, h, ref } from 'vue'
import PasswordInput from '@/components/common/PasswordInput.vue'

function mountInput(props = {}) {
  const value = ref('')
  const Host = defineComponent({
    setup: () => () =>
      h(PasswordInput, {
        id: 'pw',
        name: 'password',
        autocomplete: 'new-password',
        modelValue: value.value,
        'onUpdate:modelValue': (v) => (value.value = v),
        ...props,
      }),
  })
  return { wrapper: mount(Host), value }
}

describe('PasswordInput (WP-13b AC1 U17)', () => {
  it('AC1 처음에는 가려져 있고 보기 버튼을 누르면 글자로, 다시 누르면 가린다', async () => {
    const { wrapper } = mountInput()
    const input = () => wrapper.find('input')
    const toggle = () => wrapper.find('button[data-action="toggle-password"]')

    expect(input().attributes('type')).toBe('password')
    expect(toggle().attributes('type')).toBe('button')
    expect(toggle().attributes('aria-pressed')).toBe('false')
    expect(toggle().attributes('aria-label')).toBe('비밀번호 보기')
    expect(toggle().attributes('aria-controls')).toBe('pw')

    await toggle().trigger('click')
    expect(input().attributes('type')).toBe('text')
    expect(toggle().attributes('aria-pressed')).toBe('true')
    expect(toggle().attributes('aria-label')).toBe('비밀번호 숨기기')

    await toggle().trigger('click')
    expect(input().attributes('type')).toBe('password')
    expect(toggle().attributes('aria-pressed')).toBe('false')
  })

  it('AC1 v-model과 FormField 속성(id·name·autocomplete·aria-describedby·aria-invalid)을 입력에 단다', async () => {
    const { wrapper, value } = mountInput({ describedBy: 'pw-message', invalid: 'true' })
    const input = wrapper.find('input')

    expect(input.attributes('id')).toBe('pw')
    expect(input.attributes('name')).toBe('password')
    expect(input.attributes('autocomplete')).toBe('new-password')
    expect(input.attributes('aria-describedby')).toBe('pw-message')
    expect(input.attributes('aria-invalid')).toBe('true')

    await input.setValue('vibe1234')
    expect(value.value).toBe('vibe1234')
  })
})
