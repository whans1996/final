import { afterEach, describe, expect, it, vi } from 'vitest'
import { effectScope } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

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
