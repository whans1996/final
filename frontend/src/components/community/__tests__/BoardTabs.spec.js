import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import BoardTabs from '@/components/community/BoardTabs.vue'

let wrapper
function mountChips(modelValue = '') {
  wrapper = mount(BoardTabs, {
    props: {
      modelValue,
      onChange: (v) => wrapper.setProps({ modelValue: v }),
    },
    slots: { default: '<ul data-role="post-list"><li>글</li></ul>' },
  })
  return wrapper
}

afterEach(() => wrapper?.unmount())

const chips = () => wrapper.findAll('[data-board]')
const pressed = () => chips().map((c) => c.attributes('aria-pressed'))

describe('BoardTabs 게시판 칩 필터 (F-17 AC13, UX-1 AU-1 AC54)', () => {
  it('AU1_AC54 게시판은 탭이 아니라 켜짐·꺼짐 칩 묶음이고 전체 + 게시판 3종이다', () => {
    mountChips('REVIEW')

    expect(wrapper.find('[role="tablist"]').exists()).toBe(false)
    expect(wrapper.get('[role="group"]').attributes('aria-label')).toBe('게시판')
    expect(chips().map((c) => c.text())).toEqual(['전체', '코드 이해 Q&A', '학습 후기', '자유'])
    expect(chips().map((c) => c.attributes('data-board'))).toEqual(['ALL', 'QNA', 'REVIEW', 'FREE'])
    expect(pressed()).toEqual(['false', 'false', 'true', 'false'])
    chips().forEach((c) => expect(c.classes()).toContain('rounded-full'))
    // 글 목록은 칩 줄 아래에 그대로 있다
    expect(wrapper.find('[data-role="post-list"]').exists()).toBe(true)
  })

  it('AC13 누르면 change로 게시판 값을 내보낸다 (전체는 빈 값, 지금 칩을 다시 누르면 아무 일 없음)', async () => {
    mountChips('')
    await chips()[3].trigger('click')
    expect(wrapper.emitted('change')).toEqual([['FREE']])
    await chips()[3].trigger('click')
    await chips()[0].trigger('click')
    expect(wrapper.emitted('change')).toEqual([['FREE'], ['']])
    expect(pressed()).toEqual(['true', 'false', 'false', 'false'])
  })
})
