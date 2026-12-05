import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import LandingHero from '../LandingHero.vue'

// 투어 패널 자체는 LandingHeroTour.spec.js가 본다. 여기서는 자리·순서와 넘기는 값만 본다
const TourStub = {
  name: 'LandingHeroTour',
  props: ['still'],
  template: '<div data-role="tour-stub" :data-still="String(still)" />',
}
const stubs = {
  RouterLink: { props: ['to'], template: '<a :href="to"><slot /></a>' },
  LandingHeroTour: TourStub,
}
const mountHero = (props) => mount(LandingHero, { props, global: { stubs } })

describe('LandingHero 두 칸 배치 (WP-12b AC1)', () => {
  it('AC1 1024px 이상은 글·투어 두 칸, 그 아래는 글 → 투어 순서 한 칸이다', () => {
    const w = mountHero()

    const grid = w.get('[data-role="hero-grid"]')
    expect(grid.classes()).toEqual(expect.arrayContaining(['grid', 'lg:grid-cols-2']))
    expect(grid.classes().some((c) => /^(?:sm|md):grid-cols-/.test(c))).toBe(false)
    const children = grid.element.children
    expect(children).toHaveLength(2)
    expect(children[0].matches('[data-role="hero-copy"]')).toBe(true)
    expect(children[1].querySelector('[data-role="tour-stub"]')).not.toBeNull()
  })

  it('AC1 왼쪽 글에 h1·보조 문구·"무료로 시작하기"·"샘플 분석 보기"가 그대로 있다', () => {
    const w = mountHero()

    const copy = w.get('[data-role="hero-copy"]')
    expect(copy.get('h1').text()).toBe('AI가 쓴 코드, 이제 내가 설명할 수 있게')
    expect(copy.text()).toContain('수준별 설명 → 개념 카드 → 퀴즈·복습')
    expect(copy.get('[data-action="hero-signup"]').text()).toBe('무료로 시작하기')
    expect(copy.get('[data-action="show-sample"]').text()).toBe('샘플 분석 보기')
  })

  it('AC1 "샘플 분석 보기"를 누르면 show-sample을 낸다', async () => {
    const w = mountHero()

    await w.get('[data-action="show-sample"]').trigger('click')

    expect(w.emitted('show-sample')).toHaveLength(1)
  })

  it('AC1 알약 배지와 아이콘 줄이 없고 같은 내용이 흐린 글자 한 줄로 있다', () => {
    const w = mountHero()

    const copy = w.get('[data-role="hero-copy"]')
    expect(copy.find('.rounded-full').exists()).toBe(false)
    expect(copy.find('ul').exists()).toBe(false)
    // 아이콘은 "샘플 분석 보기" 버튼의 화살표 하나뿐이다
    expect(copy.findAll('svg')).toHaveLength(1)
    const line = copy.get('[data-role="hero-points"]')
    expect(line.element.tagName).toBe('P')
    expect(line.classes()).toContain('text-text-muted')
    for (const words of [
      'AI로 만든 프로젝트를 내 지식으로',
      '수준별 설명',
      '형광펜',
      '퀴즈와 복습',
    ]) {
      expect(line.text()).toContain(words)
    }
  })

  it('AC1 h1 형광펜 구절은 처음부터 칠해진 상태다 (형광펜 위 글자색)', () => {
    const mark = mountHero().get('h1 [data-highlight]')

    expect(mark.text()).toBe('내가 설명할 수 있게')
    expect(mark.classes()).toEqual(
      expect.arrayContaining([
        'from-highlight',
        'to-highlight',
        'bg-no-repeat',
        'box-decoration-clone',
        'bg-size-[100%_100%]',
        'text-on-highlight',
      ]),
    )
    expect(mark.classes()).not.toContain('bg-size-[0%_100%]')
  })

  it('AC5 still(?motion=off)을 투어 패널에 넘긴다', () => {
    expect(mountHero().get('[data-role="tour-stub"]').attributes('data-still')).toBe('false')
    expect(mountHero({ still: true }).get('[data-role="tour-stub"]').attributes('data-still')).toBe(
      'true',
    )
  })
})
