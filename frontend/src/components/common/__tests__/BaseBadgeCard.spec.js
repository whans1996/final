import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseCard from '@/components/common/BaseCard.vue'

// F-29a AC10: 배지 tone, 카드 슬롯·interactive. 다크는 토큰(.dark의 --vn-*)이 바꾸므로 클래스는 같다.
// UX-9 왜이코드 길: 둥근 파스텔 이름표(Jua). 상태는 파스텔 바탕 + 잉크 선 + 글자, danger만 빨간 글자
describe('BaseBadge (F-29a AC10, UX-9 둥근 이름표)', () => {
  it.each([
    ['neutral', 'text-text', 'bg-primary-soft'],
    ['primary', 'text-on-yel', 'bg-yel'],
    ['success', 'text-on-yel', 'bg-mint'],
    ['warning', 'text-on-yel', 'bg-peach'],
    ['info', 'text-on-yel', 'bg-sky'],
    ['danger', 'text-danger', 'bg-danger-soft'],
    ['highlight', 'text-on-highlight', 'bg-highlight'],
  ])('UX-9 tone %s이면 글자 %s·바탕 %s의 둥근 이름표다', (tone, text, bg) => {
    const badge = mount(BaseBadge, { props: { tone }, slots: { default: '새 카드' } })
    expect(badge.attributes('data-tone')).toBe(tone)
    expect(badge.classes()).toEqual(expect.arrayContaining([text, bg, 'rounded-full', 'font-cute']))
    expect(badge.text()).toBe('새 카드')
    // 색 점(자식 요소) 없음: 상태는 글자가 말한다
    expect(badge.element.children).toHaveLength(0)
  })

  it('AC10 tone 기본값은 neutral이다', () => {
    expect(mount(BaseBadge).attributes('data-tone')).toBe('neutral')
  })
})

describe('BaseCard (F-29a AC10)', () => {
  it('AC10 #header·기본·#footer 슬롯을 순서대로 그린다', () => {
    const card = mount(BaseCard, {
      slots: { header: '<h3>제목</h3>', default: '<p>본문</p>', footer: '<small>꼬리</small>' },
    })
    expect(card.element.tagName).toBe('DIV')
    expect(card.text()).toBe('제목본문꼬리')
    expect(card.classes()).toEqual(expect.arrayContaining(['bg-surface', 'border-border']))
  })

  it('AC10 as로 태그를 바꾼다', () => {
    expect(mount(BaseCard, { props: { as: 'article' } }).element.tagName).toBe('ARTICLE')
  })

  it('AC10 interactive면 hover·focus 링 클래스가 붙는다', () => {
    const plain = mount(BaseCard)
    const card = mount(BaseCard, { props: { interactive: true } })
    expect(plain.classes()).not.toContain('hover:border-ink')
    expect(card.classes()).toEqual(
      expect.arrayContaining([
        'hover:border-ink',
        'focus-within:ring-2',
        'focus-within:ring-primary',
      ]),
    )
  })
})
