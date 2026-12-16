import { afterEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, h, nextTick, ref } from 'vue'
import { mount } from '@vue/test-utils'
import { useSeenOnce } from '../useSeenOnce'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

function mountProbe() {
  let api
  const Probe = defineComponent({
    setup() {
      const el = ref(null)
      api = useSeenOnce(el)
      return () => h('div', { ref: el })
    },
  })
  const wrapper = mount(Probe)
  return { wrapper, api: () => api }
}

afterEach(() => {
  restoreBrowserMocks()
  vi.unstubAllGlobals()
})

describe('useSeenOnce (NU-1g 들어올 때 한 번)', () => {
  it('NU1g AC-G5 화면에 들어오면 true가 되고, 나가도 다시 false가 되지 않는다', async () => {
    mockMatchMedia()
    const observers = mockIntersectionObserver()
    const { api } = mountProbe()
    await nextTick()
    expect(api().seen.value).toBe(false)

    observers[0].emit(true)
    await nextTick()
    expect(api().seen.value).toBe(true)
    observers[0].emit(false)
    await nextTick()
    expect(api().seen.value).toBe(true)
  })

  it('NU1g AC-G3 동작 줄이기면 들어오기 전에도 끝 상태(true)다', () => {
    mockMatchMedia(REDUCED)
    mockIntersectionObserver()
    const { api } = mountProbe()
    expect(api().seen.value).toBe(true)
  })

  it('NU1g replay는 끝 상태를 풀었다가 다음 그림 틀에 다시 켠다', async () => {
    mockMatchMedia()
    const observers = mockIntersectionObserver()
    const frames = []
    vi.stubGlobal('requestAnimationFrame', (fn) => frames.push(fn))
    const { api } = mountProbe()
    await nextTick()
    observers[0].emit(true)
    await nextTick()

    api().replay()
    expect(api().seen.value).toBe(false)
    frames.shift()()
    frames.shift()()
    expect(api().seen.value).toBe(true)
  })
})
