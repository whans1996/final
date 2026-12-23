import { afterEach, describe, expect, it } from 'vitest'
import { nextTick } from 'vue'
import { mount } from '@vue/test-utils'
import QPath from '../QPath.vue'
import { REDUCED, mockIntersectionObserver, mockMatchMedia, restoreBrowserMocks } from './motionEnv'

const D = 'M10 10C60 10 60 90 110 90'
const props = { d: D, viewBox: '0 0 120 100' }
const line = (wrapper) => wrapper.get('[data-role="path-line"]')
const glow = (wrapper) => wrapper.find('[data-role="glow-dot"]')

afterEach(restoreBrowserMocks)

describe('QPath (NU-1b AC-B5)', () => {
  it('NU1b AC-B5 화면에 들어오면 선이 stroke-dashoffset으로 drawMs(기본 1200ms) 동안 한 번 그려진다', async () => {
    const observers = mockIntersectionObserver()
    const wrapper = mount(QPath, { props })
    await nextTick()

    // 들어오기 전: 선이 숨어 있고 아직 그리지 않는다
    expect(line(wrapper).attributes('d')).toBe(D)
    expect(line(wrapper).attributes('pathLength')).toBe('1')
    expect(line(wrapper).attributes('style')).toContain('stroke-dashoffset: 1')
    expect(line(wrapper).attributes('style')).not.toContain('vn-draw')

    observers[0].emit(true)
    await nextTick()
    const style = line(wrapper).attributes('style')
    expect(style).toContain('vn-draw 1200ms')
    expect(style).not.toContain('infinite')
    expect(style).toContain('stroke-dashoffset: 0')
  })

  it('NU1b AC-B5 drawMs로 그리는 시간을 바꾼다', async () => {
    const wrapper = mount(QPath, { props: { ...props, drawMs: 800 } })
    await nextTick()
    expect(line(wrapper).attributes('style')).toContain('vn-draw 800ms')
  })

  it('NU1b AC-B5 glow면 다 그린 뒤 빛 점 하나가 offset-path로 길을 따라 반복하고, 화면 밖이면 멈춘다', async () => {
    const observers = mockIntersectionObserver()
    const wrapper = mount(QPath, { props: { ...props, glow: true } })
    await nextTick()
    observers[0].emit(true)
    await nextTick()

    expect(wrapper.findAll('[data-role="glow-dot"]')).toHaveLength(1)
    const style = glow(wrapper).attributes('style')
    // 브라우저(jsdom)가 path 문자열 띄어쓰기를 정규화하므로 숫자만 비교한다
    const offsetPath = style.match(/offset-path: path\("([^"]+)"\)/)[1]
    expect(offsetPath.replace(/\s+/g, '')).toBe(D.replace(/\s+/g, ''))
    // animation 축약은 jsdom이 순서를 바꿔 직렬화한다 (`3400ms linear 1200ms infinite vn-glow-dot`)
    const animation = style.match(/animation: ([^;]+)/)[1].split(' ')
    expect(animation).toEqual(expect.arrayContaining(['vn-glow-dot', 'linear', 'infinite']))
    expect(animation.filter((part) => part.endsWith('ms'))[1]).toBe('1200ms') // 다 그린 뒤 시작
    expect(style).not.toContain('paused') // running은 jsdom이 축약 안에 접어 생략한다

    observers[0].emit(false)
    await nextTick()
    // animation-play-state: paused (jsdom은 축약 animation 안에 접어 쓴다)
    expect(glow(wrapper).attributes('style')).toMatch(/animation[^;]*paused/)
  })

  it('NU1b AC-B5 glow가 아니면 빛 점이 없다', async () => {
    const wrapper = mount(QPath, { props })
    await nextTick()
    expect(glow(wrapper).exists()).toBe(false)
  })

  it('NU1b AC-B5 AC-G3 동작 줄이기면 선이 다 그려진 채로 보이고 빛 점이 없다', async () => {
    mockMatchMedia(REDUCED)
    const wrapper = mount(QPath, { props: { ...props, glow: true } })
    await nextTick()

    const style = line(wrapper).attributes('style')
    expect(style).toContain('stroke-dashoffset: 0')
    expect(style).not.toContain('animation')
    expect(glow(wrapper).exists()).toBe(false)
  })

  it('NU1b AC-B5 장식이라 aria-hidden이다', () => {
    expect(mount(QPath, { props }).get('svg').attributes('aria-hidden')).toBe('true')
  })
})
