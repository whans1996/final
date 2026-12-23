import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import QLogo from '../QLogo.vue'

describe('QLogo (NU-1b AC-B4, UX-18 눈이 있는 물음표)', () => {
  it('UX18 AC4 주황 물음표와 파란 점, 눈 두 개를 그린다', () => {
    const wrapper = mount(QLogo, { props: { size: 106 } })
    const svg = wrapper.get('svg')
    expect(svg.attributes('viewBox')).toBe('11 0 78 106')
    expect(svg.attributes('height')).toBe('106')
    expect(svg.attributes('width')).toBe('78')
    expect(svg.attributes('fill')).toBe('none')
    expect(wrapper.get('[data-part="why"]').classes()).toContain('stroke-(--buddy-main)')
    expect(wrapper.get('[data-part="dot"]').classes()).toContain('fill-(--buddy-dot)')
    // 눈 하나는 흰자·검은자·빛 셋이다
    expect(wrapper.findAll('[data-part="face"] circle')).toHaveLength(6)
  })

  it('UX18 AC4 점은 물음표 몸통(둥근 끝 포함)에서 떨어져 있다', () => {
    const wrapper = mount(QLogo)
    const why = wrapper.get('[data-part="why"]')
    const end = Number(why.attributes('d').match(/ ([\d.]+)$/)[1])
    const dot = wrapper.get('[data-part="dot"]')
    const top = Number(dot.attributes('cy')) - Number(dot.attributes('r'))
    // 몸통 끝은 점 위쪽과 겹치지 않는다 (12.5는 굵기의 절반)
    expect(top + 3).toBeGreaterThan(end + Number(why.attributes('stroke-width')) / 2)
  })

  it('NU1b AC-B4 colorClass를 주면 눈 없이 한 색으로 그린다', () => {
    const wrapper = mount(QLogo, { props: { size: 24, colorClass: 'text-on-solid' } })
    expect(wrapper.get('svg').classes()).toContain('text-on-solid')
    expect(wrapper.get('[data-part="why"]').classes()).toContain('stroke-current')
    expect(wrapper.get('[data-part="dot"]').classes()).toContain('fill-current')
    expect(wrapper.find('[data-part="face"]').exists()).toBe(false)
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
