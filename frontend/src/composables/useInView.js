// 요소가 화면(뷰포트)에 들어와 있는지 (NU-1b AC-B2). 연출 부품이 "들어올 때 한 번" 그리고, 화면 밖이면 빛 점을 멈추는 데 쓴다.
// target은 요소 ref(또는 getter)다. 요소가 바뀌면 새 요소를 관찰하고, effect scope가 사라지면(언마운트) 관찰을 끊는다.
// IntersectionObserver가 없는 환경(jsdom, 오래된 브라우저)은 늘 보이는 것(true)으로 본다 — 연출이 끝 상태로 보이게.
import { getCurrentScope, onScopeDispose, readonly, ref, toValue, watch } from 'vue'

export function useInView(target, { threshold = 0.2, rootMargin = '0px' } = {}) {
  const supported =
    typeof window !== 'undefined' && typeof window.IntersectionObserver === 'function'
  const inView = ref(!supported)
  if (!supported) return { inView: readonly(inView) }

  const observer = new window.IntersectionObserver(
    (entries) => {
      const entry = entries[entries.length - 1]
      // IO는 처음 관찰할 때 비율과 상관없이 한 번 부르고, 1px만 겹쳐도 isIntersecting은 true다.
      // threshold만큼 보여야 들어온 것으로 본다 (브라우저가 경계에서 0.1999처럼 주는 오차는 봐준다, Codex 리뷰)
      if (entry) inView.value = entry.isIntersecting && entry.intersectionRatio >= threshold - 0.01
    },
    { threshold, rootMargin },
  )

  const stopWatch = watch(
    () => toValue(target),
    (el, previous) => {
      if (previous) observer.unobserve(previous)
      if (el) observer.observe(el)
    },
    { immediate: true, flush: 'post' },
  )

  if (getCurrentScope()) {
    onScopeDispose(() => {
      stopWatch()
      observer.disconnect()
    })
  }
  return { inView: readonly(inView) }
}
