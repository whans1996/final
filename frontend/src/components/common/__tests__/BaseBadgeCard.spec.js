import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseCard from '@/components/common/BaseCard.vue'

// F-29a AC10: 배지 tone, 카드 슬롯·interactive. 다크는 토큰(.dark의 --vn-*)이 바꾸므로 클래스는 같다.
// WP-12a AC20: v2 글자 배지. 알약·색 점·색 바탕 없이 반경 2px 1px 선. danger만 빨간 글자, highlight만 형광펜 바탕
describe('BaseBadge (F-29a AC10, WP-12a AC20)', () => {
  it.each([
    ['neutral', 'text-text', 'border-text'],
    ['primary', 'text-primary', 'border-primary'],
    ['success', 'text-text', 'border-text'],
    ['warning', 'text-text', 'border-text'],
    ['info', 'text-text', 'border-text'],
    ['danger', 'text-danger', 'border-danger'],
    ['highlight', 'text-on-highlight', 'border-highlight'],
  ])('AC20 tone %s이면 글자 %s·선 %s의 반경 2px 1px 선 배지다', (tone, text, line) => {
    const badge = mount(BaseBadge, { props: { tone }, slots: { default: '새 카드' } })
    expect(badge.attributes('data-tone')).toBe(tone)
    expect(badge.classes()).toEqual(expect.arrayContaining([text, line, 'border', 'rounded-sm']))
    expect(badge.classes()).not.toContain('rounded-full')
    expect(badge.text()).toBe('새 카드')
    // 색 점(자식 요소) 없음
    expect(badge.element.children).toHaveLength(0)
  })

  it('AC20 형광펜 말고는 색 바탕이 없다 (success·warning·info도 잉크 선 + 글자로만)', () => {
    const colored = ['neutral', 'primary', 'success', 'warning', 'info', 'danger'].flatMap((tone) =>
      mount(BaseBadge, { props: { tone } })
        .classes()
        .filter((c) => c.startsWith('bg-') && c !== 'bg-transparent')
        .map((c) => `${tone}: ${c}`),
    )
    expect(colored).toEqual([])
    expect(mount(BaseBadge, { props: { tone: 'highlight' } }).classes()).toContain('bg-highlight')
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
    expect(plain.classes()).not.toContain('hover:border-primary')
    expect(card.classes()).toEqual(
      expect.arrayContaining([
        'hover:border-primary',
        'focus-within:ring-2',
        'focus-within:ring-primary',
      ]),
    )
  })
})
