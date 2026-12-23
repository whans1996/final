import { describe, expect, it } from 'vitest'
import { RouterLinkStub, mount } from '@vue/test-utils'
import ConceptNcsUnits from '@/components/concept/ConceptNcsUnits.vue'

const UNITS = [
  { code: '2001020211_23v6', name: '서버프로그램 구현', level: 5, subClass: '응용SW엔지니어링' },
  { code: '2001020413_19v4', name: 'SQL활용', level: 4, subClass: 'DB엔지니어링' },
]

function mountUnits(units = UNITS) {
  return mount(ConceptNcsUnits, {
    props: { units },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

describe('ConceptNcsUnits (K-2a AC15)', () => {
  it('AC15 능력단위 칩(이름·수준)과 출처 표기를 보인다', () => {
    const wrapper = mountUnits()

    const chips = wrapper.findAll('[data-role="ncs-unit"]')
    expect(chips.map((c) => c.text())).toEqual(['서버프로그램 구현 수준 5', 'SQL활용 수준 4'])
    expect(wrapper.text()).toContain('출처: 한국산업인력공단 NCS, 공공데이터포털')
  })

  it('AC15 칩을 누르면 그 능력단위로 거른 카드 목록으로 간다', () => {
    const wrapper = mountUnits()

    const links = wrapper.findAllComponents(RouterLinkStub)
    expect(links[0].props('to')).toEqual({
      path: '/concepts',
      query: { ncsUnit: '2001020211_23v6' },
    })
    expect(links[1].props('to')).toEqual({
      path: '/concepts',
      query: { ncsUnit: '2001020413_19v4' },
    })
  })
})
