// 사용자가 OS에서 동작 줄이기(prefers-reduced-motion: reduce)를 켰는지 (U-1a AC11·AC12).
// matchMedia를 구독해 설정이 바뀌면 따라가고, effect scope가 사라지면 구독을 끊는다.
// matchMedia가 없는 환경(jsdom 등)은 줄이지 않음(false)으로 본다.
import { getCurrentScope, onScopeDispose, readonly, ref } from 'vue'

const QUERY = '(prefers-reduced-motion: reduce)'

export function useReducedMotion() {
  const media = typeof window !== 'undefined' ? window.matchMedia?.(QUERY) : null
  const reduced = ref(Boolean(media?.matches))
  const onChange = (event) => {
    reduced.value = event.matches
  }
  media?.addEventListener?.('change', onChange)
  if (getCurrentScope()) {
    onScopeDispose(() => media?.removeEventListener?.('change', onChange))
  }
  return readonly(reduced)
}
