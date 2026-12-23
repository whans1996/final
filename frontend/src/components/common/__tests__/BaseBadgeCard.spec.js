import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseCard from '@/components/common/BaseCard.vue'

// F-29a AC10: 배지 tone, 카드 슬롯·interactive. 다크는 토큰(.dark의 --vn-*)이 바꾸므로 클래스는 같다.
// UX-17 시안: 테두리 없는 알약 이름표. 상태는 연한 바탕 + 같은 색 글자 + 말
describe('BaseBadge (F-29a AC10, UX-17 알약 이름표)', () => {
  it.each([
    ['neutral', 'text-text', 'bg-field'],
    ['primary', 'text-text', 'bg-way-soft'],
    ['success', 'text-success', 'bg-success-soft'],
    ['warning', 'text-warning', 'bg-warning-soft'],
    ['info', 'text-info', 'bg-info-soft'],
    ['danger', 'text-danger', 'bg-danger-soft'],
    ['highlight', 'text-on-highlight', 'bg-highlight'],
  ])('UX-17 tone %s이면 글자 %s·바탕 %s의 알약이다', (tone, text, bg) => {
    const badge = mount(BaseBadge, { props: { tone }, slots: { default: '새 카드' } })
    expect(badge.attributes('data-tone')).toBe(tone)
    expect(badge.classes()).toEqual(expect.arrayContaining([text, bg, 'rounded-full']))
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
    // UX-17: 테두리·그림자 없는 흰 판
    expect(card.classes()).toContain('bg-surface')
    expect(card.classes().filter((c) => /^(border|shadow)/.test(c))).toEqual([])
  })

  it('AC10 as로 태그를 바꾼다', () => {
    expect(mount(BaseCard, { props: { as: 'article' } }).element.tagName).toBe('ARTICLE')
  })

  it('AC10 interactive면 hover·focus 링 클래스가 붙는다', () => {
    const plain = mount(BaseCard)
    const card = mount(BaseCard, { props: { interactive: true } })
    expect(plain.classes()).not.toContain('hover:ring-2')
    expect(card.classes()).toEqual(
      expect.arrayContaining(['hover:ring-2', 'focus-within:ring-2', 'focus-within:ring-primary']),
    )
  })
})
