// 화면 조건(matchMedia)을 따라가는 ref. "무엇을 그리고 부를지"가 폭에 따라 달라질 때만 쓴다
// (모양만 바꾸는 일은 Tailwind 브레이크포인트로 한다). matchMedia가 없는 환경(jsdom 등)은 false로 본다.
import { getCurrentScope, onScopeDispose, ref } from 'vue'

export function useMediaQuery(query) {
  const media = typeof window !== 'undefined' ? window.matchMedia?.(query) : null
  const matches = ref(Boolean(media?.matches))
  const onChange = (event) => {
    matches.value = event.matches
  }
  media?.addEventListener?.('change', onChange)
  if (getCurrentScope()) onScopeDispose(() => media?.removeEventListener?.('change', onChange))
  return matches
}
