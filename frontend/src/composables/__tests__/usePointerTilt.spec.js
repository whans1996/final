import { afterEach, describe, expect, it } from 'vitest'
import { defineComponent, h, nextTick, ref } from 'vue'
import { mount } from '@vue/test-utils'
import { usePointerTilt } from '@/composables/usePointerTilt'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

const FINE = { '(pointer: fine)': true }

function mountProbe() {
  let state
  const Probe = defineComponent({
    setup() {
      const el = ref(null)
      state = usePointerTilt(el)
      return () => h('div', { ref: el, style: state.style.value })
    },
  })
  const wrapper = mount(Probe, { attachTo: document.body })
  // 요소는 (0,0)에서 200×100
  wrapper.element.getBoundingClientRect = () => ({
    left: 0,
    top: 0,
    width: 200,
    height: 100,
    right: 200,
    bottom: 100,
  })
  return { wrapper, state }
}

function move(el, clientX, clientY, pointerType = 'mouse') {
  const event = new Event('pointermove')
  Object.assign(event, { clientX, clientY, pointerType })
  el.dispatchEvent(event)
}

afterEach(() => {
  restoreBrowserMocks()
  document.body.innerHTML = ''
})

describe('usePointerTilt (NU-1b AC-B3)', () => {
  it('NU1b AC-B3 마우스(pointer: fine)를 움직이면 요소 중심 기준으로 ±6° 안에서 기운다', async () => {
    mockMatchMedia(FINE)
    const { wrapper, state } = mountProbe()
    await nextTick()

    move(wrapper.element, 100, 50) // 중심
    expect(state.rotateX.value).toBeCloseTo(0)
    expect(state.rotateY.value).toBeCloseTo(0)

    move(wrapper.element, 200, 0) // 오른쪽 위 모서리
    expect(state.rotateY.value).toBeCloseTo(6)
    expect(state.rotateX.value).toBeCloseTo(6)

    move(wrapper.element, -400, 900) // 요소 밖 멀리 → 제한
    expect(state.rotateY.value).toBe(-6)
    expect(state.rotateX.value).toBe(-6)
    await nextTick()
    expect(wrapper.element.style.getPropertyValue('--tilt-x')).toBe('-6deg')
    expect(wrapper.element.style.getPropertyValue('--tilt-y')).toBe('-6deg')

    wrapper.element.dispatchEvent(new Event('pointerleave'))
    expect(state.rotateX.value).toBe(0)
    expect(state.rotateY.value).toBe(0)
  })

  it('NU1b AC-B3 터치(pointer: coarse)면 0°로 고정된다', async () => {
    mockMatchMedia({ '(pointer: coarse)': true })
    const { wrapper, state } = mountProbe()
    await nextTick()

    move(wrapper.element, 200, 0)
    move(wrapper.element, 200, 0, 'touch')
    expect(state.rotateX.value).toBe(0)
    expect(state.rotateY.value).toBe(0)
  })

  it('NU1b AC-B3 마우스여도 동작 줄이기면 0°로 고정된다', async () => {
    mockMatchMedia({ ...FINE, ...REDUCED })
    const { wrapper, state } = mountProbe()
    await nextTick()

    move(wrapper.element, 200, 0)
    expect(state.rotateX.value).toBe(0)
    expect(state.rotateY.value).toBe(0)
  })

  it('NU1b AC-B3 pointer: fine 환경에서도 터치 이벤트는 기울이지 않는다', async () => {
    mockMatchMedia(FINE)
    const { wrapper, state } = mountProbe()
    await nextTick()

    move(wrapper.element, 200, 0, 'touch')
    expect(state.rotateY.value).toBe(0)
  })
})
