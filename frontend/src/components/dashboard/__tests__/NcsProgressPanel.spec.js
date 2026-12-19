import { describe, expect, it } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import NcsProgressPanel from '@/components/dashboard/NcsProgressPanel.vue'

function unit(i) {
  return {
    code: `U${i}`,
    name: `능력단위 ${i}`,
    level: 3,
    subClass: '응용SW엔지니어링',
    conceptCount: 10,
    learnedCount: i,
    readCount: 0,
    wrongNoteCount: 0,
    progress: i * 10,
  }
}

function mountPanel(items) {
  return mount(NcsProgressPanel, {
    props: { items },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

describe('NcsProgressPanel (K-2b AC10)', () => {
  it('AC10 6개 이상이면 5개만 보이고 전체 보기로 펼치고 접는다', async () => {
    const wrapper = mountPanel([1, 2, 3, 4, 5, 6, 7].map(unit))

    expect(wrapper.findAll('[data-ncs-progress]')).toHaveLength(5)
    const toggle = wrapper.get('[data-action="toggle-all"]')
    expect(toggle.text()).toBe('전체 보기 (7개)')
    expect(toggle.attributes('aria-expanded')).toBe('false')

    await toggle.trigger('click')
    expect(wrapper.findAll('[data-ncs-progress]')).toHaveLength(7)
    expect(wrapper.get('[data-action="toggle-all"]').text()).toBe('접기')
  })

  it('AU-1 AC59 제목의 "능력단위"는 처음 보는 사람을 위해 뜻을 툴팁으로 단다', () => {
    const wrapper = mountPanel([1].map(unit))
    const term = wrapper.get('h2 [data-role="ncs-term"]')
    expect(term.element.tagName).toBe('ABBR')
    expect(term.attributes('title')).toContain('NCS')
  })

  it('AC10 5개 이하면 전체 보기가 없다', () => {
    const wrapper = mountPanel([1, 2, 3, 4, 5].map(unit))

    expect(wrapper.findAll('[data-ncs-progress]')).toHaveLength(5)
    expect(wrapper.find('[data-action="toggle-all"]').exists()).toBe(false)
  })
})
