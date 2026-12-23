import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { nextTick } from 'vue'
import { mount } from '@vue/test-utils'
import EvidenceLine from '../EvidenceLine.vue'
import { REDUCED, mockMatchMedia, restoreBrowserMocks } from './motionEnv'

function el(rect, parent = document.body) {
  const node = document.createElement('div')
  node.getBoundingClientRect = () => ({
    width: rect.right - rect.left,
    height: rect.bottom - rect.top,
    ...rect,
  })
  parent.appendChild(node)
  return node
}

let container, itemA, itemB, lineTop, lineBottom
beforeEach(() => {
  container = el({ left: 0, top: 0, right: 600, bottom: 400 })
  itemA = el({ left: 0, right: 100, top: 10, bottom: 30 }, container) // 오른쪽 끝 중간 (100, 20)
  itemB = el({ left: 0, right: 120, top: 50, bottom: 70 }, container) // (120, 60)
  lineTop = el({ left: 200, right: 500, top: 100, bottom: 120 }, container)
  lineBottom = el({ left: 200, right: 500, top: 120, bottom: 140 }, container) // 범위 가운데 y 120
})

afterEach(() => {
  vi.useRealTimers()
  restoreBrowserMocks()
  document.body.innerHTML = ''
})

const path = (wrapper) => wrapper.get('[data-role="evidence-path"]')

describe('EvidenceLine (NU-1b AC-B7)', () => {
  it('NU1b AC-B7 from 오른쪽 끝에서 to 범위 가운데까지 모서리가 둥근 꺾인 선을 0.42초에 그리고 빛 점을 한 번 흘린 뒤 done을 낸다', async () => {
    vi.useFakeTimers()
    const wrapper = mount(EvidenceLine, {
      props: { from: itemA, to: [lineTop, lineBottom], container },
    })
    await nextTick()

    const d = path(wrapper).attributes('d')
    expect(d.startsWith('M100 20')).toBe(true)
    expect(d.endsWith('194 120')).toBe(true) // 줄 왼쪽 6px 앞, 범위 가운데
    expect(d).toMatch(/Q/) // 둥근 모서리
    expect(path(wrapper).attributes('style')).toContain('vn-draw 420ms')
    const glow = wrapper.get('[data-role="glow-dot"]')
    expect(glow.attributes('style')).toContain('vn-glow-once')
    expect(glow.attributes('style')).not.toContain('infinite')

    expect(wrapper.emitted('done')).toBeUndefined()
    vi.advanceTimersByTime(420)
    expect(wrapper.emitted('done')).toHaveLength(1)
  })

  it('NU1b AC-B7 코드가 항목보다 왼쪽에 있으면(좁은 화면 세로 배치) 모서리도 왼쪽으로 꺾는다', async () => {
    // 항목 오른쪽 끝 (300, 20), 코드 줄 왼쪽 46 → 끝 x 40, 가운데 y 210
    const wide = el({ left: 0, right: 300, top: 10, bottom: 30 }, container)
    const below = el({ left: 46, right: 300, top: 200, bottom: 220 }, container)
    const wrapper = mount(EvidenceLine, { props: { from: wide, to: below, container } })
    await nextTick()

    const d = path(wrapper).attributes('d')
    expect(d).toBe('M300 20H180Q170 20 170 30V200Q170 210 160 210L40 210')
  })

  it('NU1b AC-B7 from이 바뀌면 새 항목에서 다시 그린다', async () => {
    vi.useFakeTimers()
    const wrapper = mount(EvidenceLine, { props: { from: itemA, to: lineTop, container } })
    await nextTick()
    vi.advanceTimersByTime(420)

    await wrapper.setProps({ from: itemB })
    await nextTick()
    expect(path(wrapper).attributes('d').startsWith('M120 60')).toBe(true)
    expect(path(wrapper).attributes('d').endsWith('194 110')).toBe(true)
    vi.advanceTimersByTime(420)
    expect(wrapper.emitted('done')).toHaveLength(2)
  })

  it('NU1b AC-B7 컨테이너 스크롤·크기가 바뀌면 다시 잰다', async () => {
    const observed = []
    let resizeCallback
    window.ResizeObserver = class {
      constructor(cb) {
        resizeCallback = cb
      }
      observe(target) {
        observed.push(target)
      }
      disconnect() {}
    }
    const wrapper = mount(EvidenceLine, { props: { from: itemA, to: lineTop, container } })
    await nextTick()
    expect(observed).toContain(container)

    // 코드 상자를 스크롤해 줄이 위로 40px 올라갔다
    lineTop.getBoundingClientRect = () => ({ left: 200, right: 500, top: 60, bottom: 80 })
    lineTop.dispatchEvent(new Event('scroll'))
    await nextTick()
    expect(path(wrapper).attributes('d').endsWith('194 70')).toBe(true)

    lineTop.getBoundingClientRect = () => ({ left: 260, right: 500, top: 60, bottom: 80 })
    resizeCallback([])
    await nextTick()
    expect(path(wrapper).attributes('d').endsWith('254 70')).toBe(true)
  })

  it('NU1b AC-B7 AC-G3 동작 줄이기면 선이 바로 보이고 done을 같은 틱에 낸다', async () => {
    mockMatchMedia(REDUCED)
    const wrapper = mount(EvidenceLine, { props: { from: itemA, to: lineTop, container } })
    await nextTick()

    expect(path(wrapper).attributes('style') ?? '').not.toContain('animation')
    expect(wrapper.find('[data-role="glow-dot"]').exists()).toBe(false)
    expect(wrapper.emitted('done')).toHaveLength(1)
  })

  it('NU1b AC-B7 AC-G5 같은 요소를 담은 새 to 배열이 와도(부모 다시 렌더) 다시 그리지 않는다', async () => {
    vi.useFakeTimers()
    const wrapper = mount(EvidenceLine, {
      props: { from: itemA, to: [lineTop, lineBottom], container },
    })
    await nextTick()
    vi.advanceTimersByTime(420)
    await wrapper.setProps({ to: [lineTop, lineBottom] })
    await nextTick()
    vi.advanceTimersByTime(420)
    expect(wrapper.emitted('done')).toHaveLength(1)

    // 범위가 바뀌면 다시 그린다
    await wrapper.setProps({ to: [lineTop] })
    vi.advanceTimersByTime(420)
    expect(wrapper.emitted('done')).toHaveLength(2)
  })

  it('NU1b AC-B7 container가 늦게 와도(템플릿 ref) 오면 그린다', async () => {
    vi.useFakeTimers()
    const wrapper = mount(EvidenceLine, { props: { from: itemA, to: lineTop, container: null } })
    await nextTick()
    expect(wrapper.find('[data-role="evidence-path"]').exists()).toBe(false)

    await wrapper.setProps({ container })
    expect(wrapper.find('[data-role="evidence-path"]').exists()).toBe(true)
    vi.advanceTimersByTime(420)
    expect(wrapper.emitted('done')).toHaveLength(1)
  })

  it('NU1b AC-B7 from이 없으면 선을 그리지 않는다', async () => {
    const wrapper = mount(EvidenceLine, { props: { from: null, to: lineTop, container } })
    await nextTick()
    expect(wrapper.find('[data-role="evidence-path"]').exists()).toBe(false)
    expect(wrapper.get('svg').attributes('aria-hidden')).toBe('true')
  })
})
