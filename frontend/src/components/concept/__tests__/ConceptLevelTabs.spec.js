import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ConceptLevelTabs from '@/components/concept/ConceptLevelTabs.vue'

const lv = (level, summary = null, body = null) => ({ level, summary, body })

function mountTabs(props) {
  return mount(ConceptLevelTabs, { props: { body: '공통 본문', viewerLevel: null, ...props } })
}

const tabs = (wrapper) => wrapper.findAll('[role="tab"]')
const activeTab = (wrapper) => wrapper.find('[role="tab"][data-state="active"]')
const activePanel = (wrapper) => wrapper.find('[role="tabpanel"][data-state="active"]')

describe('ConceptLevelTabs (CD-1a)', () => {
  it('AC2 글이 있는 수준만 입문·주니어·시니어 순서로 탭을 만든다', () => {
    const wrapper = mountTabs({
      levels: [lv('SENIOR', '시니어 요약'), lv('BEGINNER', '입문 요약'), lv('JUNIOR')],
    })

    expect(wrapper.find('[role="tablist"]').attributes('aria-label')).toBe('설명 수준')
    expect(tabs(wrapper).map((t) => t.text())).toEqual(['입문', '숙련'])
  })

  it('AC3 수준 본문이 있으면 수준 요약 강조 한 줄 + 수준 본문, 공통 본문은 없다', () => {
    const wrapper = mountTabs({ levels: [lv('BEGINNER', '입문 요약', '입문 본문')] })

    const panel = activePanel(wrapper)
    expect(panel.find('[data-role="level-summary"]').text()).toBe('입문 요약')
    expect(panel.text()).toContain('입문 본문')
    expect(panel.text()).not.toContain('공통 본문')
  })

  it('이슈461 어느 수준 탭이든 공통 본문 "## 주의" 중 빠진 항목을 "놓치기 쉬운 점"으로 보인다', async () => {
    const wrapper = mountTabs({
      body: '## 주의\n- 같은 클래스 안 호출은 프록시를 거치지 않는다.',
      viewerLevel: 'BEGINNER',
      levels: [lv('BEGINNER', null, '입문 본문'), lv('SENIOR', null, '시니어 본문')],
    })
    expect(activePanel(wrapper).text()).toContain('놓치기 쉬운 점')
    expect(activePanel(wrapper).text()).toContain('같은 클래스 안 호출은 프록시를 거치지 않는다.')

    await tabs(wrapper)[1].trigger('mousedown', { button: 0 })
    await tabs(wrapper)[1].trigger('click')
    await flushPromises()
    expect(activePanel(wrapper).text()).toContain('시니어 본문')
    expect(activePanel(wrapper).text()).toContain('같은 클래스 안 호출은 프록시를 거치지 않는다.')
  })

  it('ST-1 수준 요약의 백틱은 코드로 보인다', () => {
    const wrapper = mountTabs({ levels: [lv('BEGINNER', '`@Bean`은 빈을 등록해요', '입문 본문')] })

    const summary = activePanel(wrapper).find('[data-role="level-summary"]')
    expect(summary.find('code').text()).toBe('@Bean')
    expect(summary.text()).not.toContain('`')
  })

  it('AC4 수준 본문이 없으면 요약 아래 공통 본문, 공통 본문도 없으면 요약만', async () => {
    const wrapper = mountTabs({ levels: [lv('BEGINNER', '입문 요약')] })
    expect(activePanel(wrapper).find('[data-role="level-summary"]').text()).toBe('입문 요약')
    expect(activePanel(wrapper).text()).toContain('공통 본문')

    await wrapper.setProps({ body: null })
    expect(activePanel(wrapper).text()).toBe('입문 요약')
  })

  it('AC5 내 수준 탭을 먼저 열고 "내 수준" 배지를 붙이며, 다른 탭을 누르면 내용이 바뀐다', async () => {
    const wrapper = mountTabs({
      viewerLevel: 'JUNIOR',
      levels: [lv('BEGINNER', '입문 요약'), lv('JUNIOR', '주니어 요약')],
    })

    expect(activeTab(wrapper).text()).toContain('주니어')
    expect(activeTab(wrapper).find('[data-role="my-level"]').text()).toBe('내 수준')
    expect(wrapper.findAll('[data-role="my-level"]')).toHaveLength(1)
    expect(wrapper.find('[data-role="level-fallback"]').exists()).toBe(false)
    expect(activePanel(wrapper).find('[data-role="level-summary"]').text()).toBe('주니어 요약')

    // Reka Tabs는 mousedown으로 탭을 고른다
    await tabs(wrapper)[0].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(activeTab(wrapper).text()).toBe('입문')
    expect(activePanel(wrapper).find('[data-role="level-summary"]').text()).toBe('입문 요약')
  })

  it('AC6 내 수준 글이 없으면 가까운 수준을 열고 안내를 보이며 배지는 없다', () => {
    const wrapper = mountTabs({
      viewerLevel: 'JUNIOR',
      levels: [lv('BEGINNER', '입문 요약'), lv('SENIOR', '시니어 요약')],
    })

    expect(activeTab(wrapper).text()).toBe('입문')
    expect(wrapper.find('[data-role="level-fallback"]').text()).toBe(
      '내 수준(주니어) 글이 아직 없어 입문 글을 보여 드려요.',
    )
    expect(wrapper.find('[data-role="my-level"]').exists()).toBe(false)
  })

  it('AC7 비로그인은 입문 순서로 열고 배지·안내가 없다', () => {
    const wrapper = mountTabs({
      viewerLevel: null,
      levels: [lv('JUNIOR', '주니어 요약'), lv('SENIOR', '시니어 요약')],
    })

    expect(activeTab(wrapper).text()).toBe('주니어')
    expect(wrapper.find('[data-role="my-level"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="level-fallback"]').exists()).toBe(false)
  })

  it('AC8 levels가 바뀌면(다른 카드) 처음 탭을 다시 고른다', async () => {
    const wrapper = mountTabs({
      viewerLevel: 'BEGINNER',
      levels: [lv('BEGINNER', '입문 요약'), lv('SENIOR', '시니어 요약')],
    })
    await tabs(wrapper)[1].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(activeTab(wrapper).text()).toBe('숙련')

    await wrapper.setProps({ levels: [lv('BEGINNER', '새 입문'), lv('SENIOR', '새 시니어')] })
    await flushPromises()
    expect(activeTab(wrapper).text()).toContain('입문')
    expect(activePanel(wrapper).find('[data-role="level-summary"]').text()).toBe('새 입문')
  })
})
