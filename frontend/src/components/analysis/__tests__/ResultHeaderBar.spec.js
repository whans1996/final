import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import ResultHeaderBar from '@/components/analysis/ResultHeaderBar.vue'

function mountBar(props = {}, slot = '<p data-test="inside">수준 3칸</p>') {
  return mount(ResultHeaderBar, {
    props: { status: 'DONE', levelLabel: '주니어', ...props },
    slots: { default: slot },
  })
}

describe('ResultHeaderBar (AX-1 AC40·AC43)', () => {
  it('AC40 한 줄 바에 상태 배지·분석 완료·수준 ▾이 보인다 (다음 할 일은 헤더가 맡는다, UX-17)', () => {
    const wrapper = mountBar()

    expect(wrapper.find('[data-status="badge"]').exists()).toBe(true)
    expect(wrapper.find('[data-message="done"]').text()).toBe('분석 완료')
    expect(wrapper.find('[data-action="toggle-result-details"]').text()).toContain('주니어')
  })

  it('UX-2 "분석 완료"는 바에 한 번만 보인다 (배지와 글자가 겹치지 않음)', () => {
    const wrapper = mountBar()
    const row = wrapper.get('[data-section="result-bar"] > div')

    expect(row.text().match(/분석 완료/g)).toHaveLength(1)
    expect(wrapper.get('[data-message="done"] [data-status="badge"]').text()).toBe('분석 완료')
  })

  it('AC40 수준 3칸 등은 ▾를 눌러야 펼쳐진다', async () => {
    const wrapper = mountBar()
    const details = wrapper.find('[data-section="result-details"]')
    const toggle = wrapper.find('[data-action="toggle-result-details"]')

    expect(details.attributes('style')).toContain('display: none')
    expect(toggle.attributes('aria-expanded')).toBe('false')
    await toggle.trigger('click')
    expect(wrapper.find('[data-section="result-details"]').attributes('style') ?? '').not.toContain(
      'display: none',
    )
    expect(toggle.attributes('aria-expanded')).toBe('true')
    expect(wrapper.emitted('update:open')[0]).toEqual([true])
  })

  it('UX-17 bar를 끄면(단원 화면) 상태·수준을 그리지 않고 제목과 도구만 남는다', () => {
    const wrapper = mountBar({ bar: false })
    expect(wrapper.find('[data-status="badge"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="toggle-result-details"]').exists()).toBe(false)
  })
})
