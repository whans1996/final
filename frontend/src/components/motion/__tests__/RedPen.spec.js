import { afterEach, describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import RedPen from '../RedPen.vue'
import { REDUCED, mockMatchMedia, restoreBrowserMocks } from './motionEnv'

const mark = (wrapper) => wrapper.get('[data-role="pen-stroke"]')
const durationMs = (style) => Number(style.match(/vn-draw (\d+)ms/)[1])

afterEach(restoreBrowserMocks)

describe('RedPen (NU-1b AC-B8)', () => {
  it('NU1b AC-B8 play가 true가 되면 text-pen 획이 0.3~0.6초에 그려진다 (variant 4종)', async () => {
    for (const variant of ['circle', 'strike', 'underline', 'slash']) {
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
      expect(durationMs(style)).toBeGreaterThanOrEqual(300)
      expect(durationMs(style)).toBeLessThanOrEqual(600)
      expect(wrapper.get('svg').classes()).toContain('text-pen')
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
    const wrapper = mount(RedPen, { props: { variant: 'circle', play: false, label: '정답' } })
    expect(wrapper.find('.sr-only').exists()).toBe(false)
    await wrapper.setProps({ play: true })
    expect(wrapper.get('.sr-only').text()).toBe('정답')
  })

  it('NU1b AC-B8 AC-G3 동작 줄이기면 끝 상태다', () => {
    mockMatchMedia(REDUCED)
    const wrapper = mount(RedPen, { props: { variant: 'circle', play: true } })
    const style = mark(wrapper).attributes('style')
    expect(style).toContain('stroke-dashoffset: 0')
    expect(style).not.toContain('animation')
  })
})
