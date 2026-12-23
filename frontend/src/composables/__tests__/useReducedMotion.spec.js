import { afterEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, effectScope, h } from 'vue'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import {
  motionPreference,
  setMotionPreference,
  useReducedMotion,
} from '@/composables/useReducedMotion'

function mockMatchMedia(matches) {
  const listeners = new Set()
  const media = {
    matches,
    addEventListener: vi.fn((_, fn) => listeners.add(fn)),
    removeEventListener: vi.fn((_, fn) => listeners.delete(fn)),
  }
  window.matchMedia = vi.fn(() => media)
  return { media, emit: (value) => listeners.forEach((fn) => fn({ matches: value })) }
}

afterEach(() => {
  delete window.matchMedia
})

describe('useReducedMotion (U-1a AC11·AC12)', () => {
  it('AC12 reduce면 true, 설정이 바뀌면 따라가고 scope가 끝나면 구독을 끊는다', () => {
    const { media, emit } = mockMatchMedia(true)
    const scope = effectScope()
    const reduced = scope.run(() => useReducedMotion())

    expect(window.matchMedia).toHaveBeenCalledWith('(prefers-reduced-motion: reduce)')
    expect(reduced.value).toBe(true)
    emit(false)
    expect(reduced.value).toBe(false)

    scope.stop()
    expect(media.removeEventListener).toHaveBeenCalled()
  })

  it('AC11 matchMedia가 없으면 줄이지 않음(false)', () => {
    expect(useReducedMotion().value).toBe(false)
  })
})

describe('useReducedMotion 모션 끄기 (FR-1d AC43)', () => {
  afterEach(() => {
    localStorage.clear()
    setMotionPreference(null)
    window.history.replaceState(null, '', '/')
  })

  it('AC43 설정(localStorage vn.motion)이 off면 OS 설정과 상관없이 줄이고, 바꾸면 바로 따라간다', () => {
    mockMatchMedia(false)
    const reduced = useReducedMotion()
    expect(reduced.value).toBe(false)

    setMotionPreference('off')
    expect(localStorage.getItem('vn.motion')).toBe('off')
    expect(reduced.value).toBe(true)
    expect(motionPreference()).toBe('off')

    setMotionPreference(null)
    expect(localStorage.getItem('vn.motion')).toBeNull()
    expect(reduced.value).toBe(false)
  })

  it('AC43 주소에 ?motion=off가 있으면 줄인다 (라우터 없이 쓰는 곳은 지금 주소로)', () => {
    mockMatchMedia(false)
    window.history.replaceState(null, '', '/analyses/42?motion=off')
    expect(useReducedMotion().value).toBe(true)
  })

  it('AC43 라우터가 있는 화면은 지금 route의 ?motion=off를 따라간다', async () => {
    mockMatchMedia(false)
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/:p(.*)*', component: { render: () => null } }],
    })
    await router.push('/a')
    let reduced
    const Probe = defineComponent({
      setup() {
        reduced = useReducedMotion()
        return () => h('div')
      },
    })
    mount(Probe, { global: { plugins: [router] } })
    expect(reduced.value).toBe(false)
    await router.push('/a?motion=off')
    expect(reduced.value).toBe(true)
    // CSS 움직임도 멈추게 <html class="vn-motion-off">, 주소에서 빠지면 뗀다
    expect(document.documentElement.classList.contains('vn-motion-off')).toBe(true)
    await router.push('/a')
    expect(document.documentElement.classList.contains('vn-motion-off')).toBe(false)
  })
})
