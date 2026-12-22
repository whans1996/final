import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { effectScope } from 'vue'
import { setMotionPreference } from '../useReducedMotion'
import { EMPTY_MS, ERASE_MS, FULL_MS, TYPE_MS, useTypewriter } from '../useTypewriter'

describe('useTypewriter', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => {
    setMotionPreference(null)
    vi.useRealTimers()
  })

  it('한 글자씩 쳤다가 지우고 다시 친다', () => {
    const scope = effectScope()
    const typed = scope.run(() => useTypewriter('찾기'))

    expect(typed.value).toBe('')
    vi.advanceTimersByTime(EMPTY_MS)
    expect(typed.value).toBe('찾')
    vi.advanceTimersByTime(TYPE_MS)
    expect(typed.value).toBe('찾기')
    vi.advanceTimersByTime(FULL_MS)
    expect(typed.value).toBe('찾')
    vi.advanceTimersByTime(ERASE_MS)
    expect(typed.value).toBe('')
    vi.advanceTimersByTime(EMPTY_MS)
    expect(typed.value).toBe('찾')

    scope.stop()
    expect(vi.getTimerCount()).toBe(0)
  })

  it('동작 줄이기면 전체 글을 그대로 보인다', () => {
    setMotionPreference('off')
    const scope = effectScope()
    const typed = scope.run(() => useTypewriter('찾기'))

    expect(typed.value).toBe('찾기')
    expect(vi.getTimerCount()).toBe(0)
    scope.stop()
  })
})
