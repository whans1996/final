import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import RedPen, { PEN_MS } from '../RedPen.vue'
import { REDUCED, mockMatchMedia, restoreBrowserMocks } from './motionEnv'

const mark = (wrapper) => wrapper.get('[data-role="pen-stroke"]')
const wipe = (wrapper) => wrapper.get('[data-role="pen-wipe"]')
const durationMs = (style, name) => Number(style.match(new RegExp(`${name} (\\d+)ms`))[1])

afterEach(restoreBrowserMocks)

describe('RedPen (NU-1b AC-B8)', () => {
  it('NU1b AC-B8 play가 true가 되면 동그라미·사선은 text-pen 획이 0.3~0.6초에 그려진다 (선 그리기)', async () => {
    for (const variant of ['circle', 'slash']) {
      const wrapper = mount(RedPen, {
        props: { variant, play: false, label: '오답' },
        slots: { default: 'O(n²)' },
      })
      expect(wrapper.text()).toContain('O(n²)')
      expect(wrapper.attributes('data-variant')).toBe(variant)
      expect(mark(wrapper).attributes('style')).toContain('stroke-dashoffset: 1')
      expect(mark(wrapper).attributes('style')).not.toContain('vn-draw')

      await wrapper.setProps({ play: true })
      const style = mark(wrapper).attributes('style')
      expect(durationMs(style, 'vn-draw')).toBe(PEN_MS[variant])
      expect(PEN_MS[variant]).toBeGreaterThanOrEqual(300)
      expect(PEN_MS[variant]).toBeLessThanOrEqual(600)
      expect(wrapper.get('svg').classes()).toContain('text-pen')
    }
  })

  it('NU1f AC-F4 가운데 줄·밑줄은 dasharray 없이 왼→오 clip 와이프로 그려 넓은 글에서도 끊기지 않는다', async () => {
    for (const variant of ['strike', 'underline']) {
      const wrapper = mount(RedPen, {
        props: { variant, play: false, label: '오답' },
        slots: { default: '아주 긴 문장 한 줄' },
      })
      expect(wrapper.attributes('data-variant')).toBe(variant)
      // 화면 좌표 dash(non-scaling-stroke)가 폭 600px 글에서 100px마다 끊기던 문제 (Chrome): 획에는 dash가 없다
      expect(mark(wrapper).attributes('style') ?? '').not.toContain('stroke-dash')
      // 그리기 전: 오른쪽 끝까지 잘라 하나도 보이지 않는다
      expect(wipe(wrapper).attributes('style')).toContain('clip-path: inset(')
      expect(wipe(wrapper).attributes('style')).toContain('calc(100% + ')
      expect(wipe(wrapper).attributes('style')).not.toContain('vn-wipe')

      await wrapper.setProps({ play: true })
      const style = wipe(wrapper).attributes('style')
      expect(style).toContain('vn-wipe')
      expect(style).not.toContain('calc(100% + ')
      expect(durationMs(style, 'vn-wipe')).toBe(PEN_MS[variant])
      expect(mark(wrapper).attributes('style') ?? '').not.toContain('stroke-dash')
      expect(wrapper.get('svg').classes()).toContain('text-pen')
    }
  })

  it('NU1f AC-F4 동그라미·사선은 와이프 상자가 없다 (짧은 글이라 선 그리기 그대로)', () => {
    for (const variant of ['circle', 'slash']) {
      const wrapper = mount(RedPen, { props: { variant, play: true } })
      expect(wrapper.find('[data-role="pen-wipe"]').exists()).toBe(false)
    }
  })

  it('NU1b AC-B8 정답 쓰임(tone ok)이면 text-ok다', () => {
    const wrapper = mount(RedPen, { props: { variant: 'circle', play: true, tone: 'ok' } })
    expect(wrapper.get('svg').classes()).toContain('text-ok')
    expect(wrapper.get('svg').classes()).not.toContain('text-pen')
  })

  it('NU1b AC-B8 표시는 색만으로 구분하지 않는다: 획은 aria-hidden이고 label을 읽을 글로 둔다', () => {
    const wrapper = mount(RedPen, {
      props: { variant: 'slash', play: true, label: '틀림' },
      slots: { default: '<span aria-hidden="true">／</span>' },
    })
    expect(wrapper.get('svg').attributes('aria-hidden')).toBe('true')
    expect(wrapper.get('.sr-only').text()).toBe('틀림')
  })

  it('NU1b AC-B8 채점 전(play 거짓)에는 label을 읽지 않는다 (답이 먼저 들리지 않게)', async () => {
    for (const variant of ['circle', 'strike']) {
      const wrapper = mount(RedPen, { props: { variant, play: false, label: '정답' } })
      expect(wrapper.find('.sr-only').exists()).toBe(false)
      await wrapper.setProps({ play: true })
      expect(wrapper.get('.sr-only').text()).toBe('정답')
    }
  })

  it('NU1b AC-B8 AC-G3 동작 줄이기면 끝 상태다 (선 그리기·와이프 모두)', () => {
    mockMatchMedia(REDUCED)
    const circle = mount(RedPen, { props: { variant: 'circle', play: true } })
    const style = mark(circle).attributes('style')
    expect(style).toContain('stroke-dashoffset: 0')
    expect(style).not.toContain('animation')

    for (const variant of ['strike', 'underline']) {
      const wrapper = mount(RedPen, { props: { variant, play: true } })
      expect(wipe(wrapper).attributes('style') ?? '').not.toContain('clip-path')
      expect(wipe(wrapper).attributes('style') ?? '').not.toContain('animation')
    }
  })

  it('NU1f AC-F3 instant면 움직이지 않고 끝 상태로 바로 보인다 (처음부터 DONE인 항목)', () => {
    const circle = mount(RedPen, { props: { variant: 'circle', play: true, instant: true } })
    expect(mark(circle).attributes('style')).toContain('stroke-dashoffset: 0')
    expect(mark(circle).attributes('style')).not.toContain('animation')

    const strike = mount(RedPen, { props: { variant: 'strike', play: true, instant: true } })
    expect(wipe(strike).attributes('style') ?? '').not.toContain('clip-path')
    expect(wipe(strike).attributes('style') ?? '').not.toContain('animation')

    // play가 거짓이면 instant여도 보이지 않는다
    const hidden = mount(RedPen, { props: { variant: 'circle', play: false, instant: true } })
    expect(mark(hidden).attributes('style')).toContain('stroke-dashoffset: 1')
  })
})
