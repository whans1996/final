import { describe, expect, it } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import GlossaryTerm from '@/components/common/GlossaryTerm.vue'

describe('GlossaryTerm (UX-7 AC78)', () => {
  it('AC78 점선 밑줄 버튼을 누르면 한 줄 뜻과 관련 개념 카드 링크를 보인다', async () => {
    const wrapper = mount(GlossaryTerm, {
      props: { term: 'JWT' },
      attachTo: document.body,
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    const button = wrapper.get('[data-glossary="JWT"]')
    expect(button.classes()).toContain('border-dotted')
    expect(button.text()).toBe('JWT')
    await button.trigger('click')
    await flushPromises()
    expect(document.body.querySelector('[data-role="glossary-short"]').textContent).toContain(
      '서명',
    )
    wrapper.unmount()
  })

  it('AC78 사전에 없는 말은 밑줄 없이 글만 보인다', () => {
    const wrapper = mount(GlossaryTerm, { props: { term: '없는말' } })
    expect(wrapper.find('[data-glossary]').exists()).toBe(false)
    expect(wrapper.text()).toBe('없는말')
  })
})
