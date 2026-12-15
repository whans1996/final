import { afterEach, describe, expect, it } from 'vitest'
import { defineComponent, h, nextTick, ref } from 'vue'
import { mount } from '@vue/test-utils'
import { useInView } from '@/composables/useInView'
import {
  mockIntersectionObserver,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

function mountProbe() {
  let state
  const Probe = defineComponent({
    setup() {
      const el = ref(null)
      state = useInView(el)
      return () => h('div', { ref: el }, String(state.inView.value))
    },
  })
  const wrapper = mount(Probe)
  return { wrapper, state }
}

afterEach(restoreBrowserMocks)

describe('useInView (NU-1b AC-B2)', () => {
  it('NU1b AC-B2 요소가 화면에 들어오고 나가면 inView가 true/false로 바뀐다', async () => {
    const observers = mockIntersectionObserver()
    const { wrapper, state } = mountProbe()
    await nextTick()

    expect(observers).toHaveLength(1)
    expect(observers[0].targets.has(wrapper.element)).toBe(true)
    expect(state.inView.value).toBe(false)

    observers[0].emit(true)
    expect(state.inView.value).toBe(true)
    observers[0].emit(false)
    expect(state.inView.value).toBe(false)
  })

  it('NU1b AC-B2 언마운트하면 관찰을 끊는다', async () => {
    const observers = mockIntersectionObserver()
    const { wrapper } = mountProbe()
    await nextTick()

    wrapper.unmount()
    expect(observers[0].disconnected).toBe(true)
  })

  it('NU1b AC-B2 IntersectionObserver가 없는 환경(jsdom)은 true다', async () => {
    const { state } = mountProbe()
    await nextTick()
    expect(state.inView.value).toBe(true)
  })
})
