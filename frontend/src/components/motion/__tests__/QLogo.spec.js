import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import QLogo from '../QLogo.vue'

const strokeOf = (wrapper) => Number(wrapper.get('path').attributes('stroke-width'))

describe('QLogo (NU-1b AC-B4)', () => {
  it('NU1b AC-B4 한 획(currentColor, 기본 text-evidence)과 떼어 둔 끝점을 그린다', () => {
    const wrapper = mount(QLogo, { props: { size: 64 } })
    const svg = wrapper.get('svg')
    expect(svg.attributes('height')).toBe('64')
    expect(Number(svg.attributes('width'))).toBeCloseTo((64 * 4) / 3)
    expect(svg.classes()).toContain('text-evidence')

    const paths = wrapper.findAll('path')
    expect(paths).toHaveLength(1)
    expect(paths[0].attributes('stroke')).toBe('currentColor')
    expect(paths[0].attributes('fill')).toBe('none')
    const dot = wrapper.get('circle')
    expect(dot.attributes('fill')).toBe('currentColor')
    // 끝점은 길 끝에서 떨어져 있다 (64px 길 끝은 시안과 같은 130 언저리)
    const end = Number(paths[0].attributes('d').match(/L([\d.]+) 110$/)[1])
    expect(Math.abs(end - 130)).toBeLessThan(1)
    expect(Number(dot.attributes('cx')) - Number(dot.attributes('r'))).toBeGreaterThan(
      end + strokeOf(wrapper) / 2,
    )
  })

  it('NU1b AC-B4 16·24·32·64 모두에서 끝점이 획 끝(둥근 끝 포함)과 떨어져 있다', () => {
    for (const size of [16, 24, 32, 64]) {
      const wrapper = mount(QLogo, { props: { size } })
      const end = Number(
        wrapper
          .get('path')
          .attributes('d')
          .match(/L([\d.]+) 110$/)[1],
      )
      const dot = wrapper.get('circle')
      const gap =
        Number(dot.attributes('cx')) - Number(dot.attributes('r')) - (end + strokeOf(wrapper) / 2)
      expect(gap, `size ${size}`).toBeGreaterThan(strokeOf(wrapper) * 0.25)
    }
  })

  it('NU1b AC-B4 색은 colorClass로 바꾼다 (기본 text-evidence를 붙이지 않는다)', () => {
    const svg = mount(QLogo, { props: { size: 24, colorClass: 'text-on-solid' } }).get('svg')
    expect(svg.classes()).toContain('text-on-solid')
    expect(svg.classes()).not.toContain('text-evidence')
  })

  it('NU1b AC-B4 획 굵기는 높이의 1/10, 32px 이하 1/7.5, 16px 1/6.7이다', () => {
    const height = 120 // viewBox 높이
    expect(strokeOf(mount(QLogo, { props: { size: 64 } }))).toBeCloseTo(height / 10)
    expect(strokeOf(mount(QLogo, { props: { size: 32 } }))).toBeCloseTo(height / 7.5)
    expect(strokeOf(mount(QLogo, { props: { size: 24 } }))).toBeCloseTo(height / 7.5)
    expect(strokeOf(mount(QLogo, { props: { size: 16 } }))).toBeCloseTo(height / 6.7)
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
