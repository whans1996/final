import { afterEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import BoardTabs from '@/components/community/BoardTabs.vue'

let wrapper
function mountTabs(modelValue = '') {
  wrapper = mount(BoardTabs, {
    attachTo: document.body,
    props: {
      modelValue,
      onChange: (v) => wrapper.setProps({ modelValue: v }),
    },
    slots: { default: '<ul data-role="post-list"><li>글</li></ul>' },
  })
  return wrapper
}

afterEach(() => wrapper?.unmount())

const tabs = () => wrapper.findAll('[role="tab"]')
const selected = () => tabs().map((t) => t.attributes('aria-selected'))

describe('BoardTabs (WP-12b AC23 U19)', () => {
  it('AC23 BaseTabs 글자 탭으로 전체 + 게시판 3종을 그리고 알약 칩 모양이 없다', () => {
    mountTabs('REVIEW')

    expect(wrapper.find('[role="tablist"]').attributes('aria-label')).toBe('게시판')
    expect(tabs().map((t) => t.text())).toEqual(['전체', '코드 이해 Q&A', '학습 후기', '자유'])
    expect(tabs().map((t) => t.attributes('data-board'))).toEqual(['ALL', 'QNA', 'REVIEW', 'FREE'])
    expect(selected()).toEqual(['false', 'false', 'true', 'false'])
    tabs().forEach((t) => {
      expect(t.classes()).not.toContain('rounded-full')
      expect(t.classes()).toContain('data-[state=active]:border-text') // v2 밑줄 탭 (BaseTabs)
    })
    expect(wrapper.find('[role="tablist"]').classes()).toContain('overflow-x-auto') // 좁은 화면 가로 스크롤
  })

  it('AC23 지금 탭의 aria-controls는 글 목록이 든 실제 패널을 가리키고, 없는 패널을 가리키는 탭은 없다', async () => {
    mountTabs('')
    await flushPromises() // Reka가 마운트 뒤에 패널 id를 등록한다

    const active = tabs()[0]
    const id = active.attributes('aria-controls')
    expect(id).toBeTruthy()
    const panel = wrapper.find(`#${CSS.escape(id)}`)
    expect(panel.attributes('role')).toBe('tabpanel')
    expect(panel.find('[data-role="post-list"]').exists()).toBe(true)
    // 패널은 지금 탭 것만 그린다(목록을 네 번 그리지 않음). 다른 탭은 aria-controls를 비워 둔다
    const dangling = tabs()
      .map((t) => t.attributes('aria-controls'))
      .filter((controls) => controls && !document.getElementById(controls))
    expect(dangling).toEqual([])
  })

  it('AC23 누르면 change로 게시판 값을 내보낸다 (전체는 빈 값)', async () => {
    mountTabs('')
    await tabs()[3].trigger('mousedown', { button: 0 })
    expect(wrapper.emitted('change')).toEqual([['FREE']])
    await tabs()[0].trigger('mousedown', { button: 0 })
    expect(wrapper.emitted('change')).toEqual([['FREE'], ['']])
  })

  it('AC23 ←→·Home·End로 게시판을 옮긴다', async () => {
    mountTabs('')
    await flushPromises()
    tabs()[0].element.focus()

    await tabs()[0].trigger('keydown', { key: 'ArrowRight' })
    await flushPromises()
    expect(selected()).toEqual(['false', 'true', 'false', 'false'])
    await tabs()[1].trigger('keydown', { key: 'End' })
    await flushPromises()
    expect(selected()).toEqual(['false', 'false', 'false', 'true'])
    await tabs()[3].trigger('keydown', { key: 'Home' })
    await flushPromises()
    expect(selected()).toEqual(['true', 'false', 'false', 'false'])
    expect(wrapper.emitted('change')).toEqual([['QNA'], ['FREE'], ['']])
  })
})
