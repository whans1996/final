import { describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import PrerequisiteLine from '@/components/concept/PrerequisiteLine.vue'

const mountLine = (prerequisites) =>
  mount(PrerequisiteLine, {
    props: { prerequisites },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })

describe('PrerequisiteLine (WP-7b AC12 G9)', () => {
  it('WP-7b AC12 학습함이 아닌 선수 개념이 있으면 "먼저 보면 좋은 카드"와 그 카드 링크만 보인다', () => {
    const wrapper = mountLine([
      { id: 12, name: 'HTTP 헤더', learned: false },
      { id: 13, name: 'Base64', learned: true },
      { id: 14, name: '서명', learned: false },
    ])

    expect(wrapper.text()).toContain('먼저 보면 좋은 카드')
    const links = wrapper.findAllComponents(RouterLinkStub)
    expect(links.map((l) => l.text())).toEqual(['HTTP 헤더', '서명'])
    expect(links[0].props('to')).toBe('/concepts/12')
  })

  it('WP-7b AC12 모두 학습했거나 없으면 그리지 않는다', () => {
    expect(mountLine([{ id: 13, name: 'Base64', learned: true }]).html()).toBe('<!--v-if-->')
    expect(mountLine([]).html()).toBe('<!--v-if-->')
  })
})
