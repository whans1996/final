import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import QLogo from '../QLogo.vue'

const strokes = (wrapper) =>
  wrapper.findAll('path').map((p) => [p.attributes('data-part'), p.classes()[0]])

describe('QLogo (NU-1b AC-B4, UX-17 두 색)', () => {
  it('UX-17 파란 "?"와 주황 길, 끝점을 그린다', () => {
    const wrapper = mount(QLogo, { props: { size: 66 } })
    const svg = wrapper.get('svg')
    expect(svg.attributes('viewBox')).toBe('8 -8 156 132')
    expect(svg.attributes('height')).toBe('66')
    expect(svg.attributes('width')).toBe('78')
    expect(svg.attributes('fill')).toBe('none')
    expect(strokes(wrapper)).toEqual([
      ['why', 'stroke-evidence'],
      ['way', 'stroke-way'],
    ])
    expect(wrapper.get('circle').classes()).toContain('fill-way')
  })

  it('UX-17 끝점은 길 끝(둥근 끝 포함)에서 떨어져 있다', () => {
    for (const size of [16, 24, 32, 64]) {
      const wrapper = mount(QLogo, { props: { size } })
      const end = Number(
        wrapper
          .get('[data-part="way"]')
          .attributes('d')
          .match(/H([\d.]+)$/)[1],
      )
      const dot = wrapper.get('circle')
      const half = Number(wrapper.get('svg').attributes('stroke-width')) / 2
      expect(
        Number(dot.attributes('cx')) - Number(dot.attributes('r')) - (end + half),
        `size ${size}`,
      ).toBeGreaterThan(0)
    }
  })

  it('NU1b AC-B4 colorClass를 주면 한 색으로 그린다', () => {
    const wrapper = mount(QLogo, { props: { size: 24, colorClass: 'text-on-solid' } })
    expect(wrapper.get('svg').classes()).toContain('text-on-solid')
    expect(strokes(wrapper).map(([, c]) => c)).toEqual(['stroke-current', 'stroke-current'])
    expect(wrapper.get('circle').classes()).toContain('fill-current')
  })

  it('UX-17 굵기는 20이고 16px 이하는 23이다', () => {
    const strokeOf = (size) =>
      mount(QLogo, { props: { size } }).get('svg').attributes('stroke-width')
    expect(strokeOf(64)).toBe('20')
    expect(strokeOf(24)).toBe('20')
    expect(strokeOf(16)).toBe('23')
  })

  it('NU1b AC-B4 그라데이션·그림자·윤곽선이 없다', () => {
    for (const size of [16, 24, 32, 64]) {
      const html = mount(QLogo, { props: { size } }).html()
      expect(html).not.toMatch(/Gradient|<filter|drop-shadow|box-shadow/i)
      expect(mount(QLogo, { props: { size } }).get('circle').attributes('stroke')).toBeUndefined()
    }
  })

  it('NU1b AC-B4 단독이면 role="img" + aria-label="왜이코드", 장식이면 aria-hidden', () => {
    const alone = mount(QLogo, { props: { size: 24 } }).get('svg')
    expect(alone.attributes('role')).toBe('img')
    expect(alone.attributes('aria-label')).toBe('왜이코드')

    const deco = mount(QLogo, { props: { size: 24, decorative: true } }).get('svg')
    expect(deco.attributes('aria-hidden')).toBe('true')
    expect(deco.attributes('role')).toBeUndefined()
    expect(deco.attributes('aria-label')).toBeUndefined()
  })
})
