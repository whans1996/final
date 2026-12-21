import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import WayBuddy, { BUDDY_ROWS, buddyRects } from '../WayBuddy.vue'

describe('WayBuddy 도트 길잡이 (UX-11)', () => {
  it('그림은 16칸 너비 도트 줄이고 모든 줄 길이가 같다', () => {
    expect(BUDDY_ROWS.every((r) => r.length === 16)).toBe(true)
  })

  it('이어진 같은 칸을 한 rect로 묶고 발은 왼발·오른발로 나눈다', () => {
    const rects = buddyRects()
    expect(rects.filter((r) => r.part === 'f1')).toEqual([{ x: 4, y: 13, w: 2, part: 'f1' }])
    expect(rects.filter((r) => r.part === 'f2')).toEqual([{ x: 10, y: 13, w: 2, part: 'f2' }])
    expect(rects.filter((r) => r.part === 'eye')).toHaveLength(4)
  })

  it('도트 그림(crispEdges)으로 그리고 기본은 장식이라 읽히지 않는다', () => {
    const w = mount(WayBuddy)
    const svg = w.get('svg')
    expect(svg.attributes('shape-rendering')).toBe('crispEdges')
    expect(svg.attributes('data-style')).toBe('pixel')
    expect(svg.attributes('aria-hidden')).toBe('true')
    expect(w.findAll('rect').length).toBe(buddyRects().length)
  })

  it('장식이 아니면 이름으로 읽히고, facing -1이면 좌우를 뒤집는다', () => {
    const w = mount(WayBuddy, {
      props: { decorative: false, label: '왜이코드 길잡이', facing: -1 },
    })
    expect(w.get('svg').attributes('role')).toBe('img')
    expect(w.get('svg').attributes('aria-label')).toBe('왜이코드 길잡이')
    expect(w.get('svg > g').attributes('transform')).toBe('translate(16 0) scale(-1 1)')
  })

  it('walking이면 걷는 class가 붙는다 (props는 UX-9와 같다)', () => {
    const w = mount(WayBuddy, { props: { walking: true, size: 64 } })
    expect(w.get('svg').classes()).toContain('walking')
    expect(w.get('svg').attributes('width')).toBe('64')
  })
})
