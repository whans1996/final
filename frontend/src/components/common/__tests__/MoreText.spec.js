import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import MoreText from '@/components/common/MoreText.vue'

let wrapper
afterEach(() => wrapper?.unmount())

// UX-8 AC45: 안내 글 줄이기 — 한 줄 요약 + 핵심 최대 3개 + "더 보기" 접기
describe('MoreText (UX-8 AC45)', () => {
  it('AC45 처음에는 한 줄과 핵심 3개만 보이고 나머지(4번째 점·본문)는 접힌 details 안에 있다', () => {
    wrapper = mount(MoreText, {
      props: { lead: '저장소를 넣으면 흐름을 골라 줘요', points: ['하나', '둘', '셋', '넷'] },
      slots: { default: '<p data-rest>자세한 설명</p>' },
    })
    expect(wrapper.find('[data-lead]').text()).toBe('저장소를 넣으면 흐름을 골라 줘요')
    const shown = wrapper.findAll('[data-points] > li').map((li) => li.text())
    expect(shown).toEqual(['하나', '둘', '셋'])

    const details = wrapper.find('details')
    expect(details.exists()).toBe(true)
    expect(details.attributes('open')).toBeUndefined()
    expect(details.find('summary').text()).toBe('더 보기')
    // 접힌 글도 DOM에 있어 화면 낭독기가 펼쳐 읽을 수 있다
    expect(details.text()).toContain('넷')
    expect(details.find('[data-rest]').exists()).toBe(true)
  })

  it('AC45 접을 것이 없으면(점 3개 이하·본문 없음) 더 보기를 그리지 않는다', () => {
    wrapper = mount(MoreText, { props: { lead: '한 줄', points: ['하나', '둘'] } })
    expect(wrapper.find('details').exists()).toBe(false)
    expect(wrapper.findAll('[data-points] > li')).toHaveLength(2)
  })

  it('AC45 점이 없으면 목록을 그리지 않고, 더 보기 이름은 바꿀 수 있다', () => {
    wrapper = mount(MoreText, {
      props: { lead: '한 줄', moreLabel: '자세히' },
      slots: { default: '<p>본문</p>' },
    })
    expect(wrapper.find('[data-points]').exists()).toBe(false)
    expect(wrapper.find('summary').text()).toBe('자세히')
  })
})
