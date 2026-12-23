// 연출 부품·composable 테스트용 브라우저 API 모의 (NU-1b). jsdom에는 matchMedia·IntersectionObserver·ResizeObserver가 없다.
import { vi } from 'vitest'

// queries: { '(prefers-reduced-motion: reduce)': true, '(pointer: fine)': true } 처럼 질의별 결과를 준다. 없는 질의는 false
export function mockMatchMedia(queries = {}) {
  window.matchMedia = vi.fn((query) => ({
    matches: Boolean(queries[query]),
    media: query,
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
  }))
}

export const REDUCED = { '(prefers-reduced-motion: reduce)': true }

// IntersectionObserver 모의: 만든 관찰자를 instances에 모으고, emit(isIntersecting, ratio)으로 콜백을 부른다 (ratio 기본: 들어옴 1, 나감 0)
export function mockIntersectionObserver() {
  const instances = []
  class FakeIO {
    constructor(callback, options) {
      this.callback = callback
      this.options = options
      this.targets = new Set()
      this.disconnected = false
      instances.push(this)
    }
    observe(el) {
      this.targets.add(el)
    }
    unobserve(el) {
      this.targets.delete(el)
    }
    disconnect() {
      this.disconnected = true
      this.targets.clear()
    }
    emit(isIntersecting, intersectionRatio = isIntersecting ? 1 : 0) {
      this.callback(
        [...this.targets].map((target) => ({ target, isIntersecting, intersectionRatio })),
        this,
      )
    }
  }
  window.IntersectionObserver = FakeIO
  return instances
}

export function restoreBrowserMocks() {
  delete window.matchMedia
  delete window.IntersectionObserver
  delete window.ResizeObserver
}
