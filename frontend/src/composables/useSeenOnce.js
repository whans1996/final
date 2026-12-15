// 요소가 한 번이라도 화면에 들어왔는지 (NU-1g). "들어올 때 한 번" 그리는 화면 연출(버전 길·이해도 막대 빛·팀 목표 길)이 쓴다.
// useInView가 true가 되면 seen이 true로 바뀌고 다시 false가 되지 않는다(나갔다 들어와도 다시 그리지 않는다, NU-1 AC-G5).
// 동작 줄이기면 처음부터 true라 끝 상태로 바로 보인다(AC-G3). IntersectionObserver가 없는 환경(jsdom)도 useInView가 true다.
// replay()는 끝 상태를 잠깐 풀었다가 다음 그림 틀에 다시 켜서 같은 전환을 한 번 더 돈다("다시 보기" 버튼).
// 그러려면 쓰는 쪽은 transition 클래스를 seen일 때만 붙인다(꺼질 때도 전환이 돌면 거의 끝 값에서 되돌아온다, NU-1g reviewer).
import { readonly, ref, watch } from 'vue'
import { useInView } from './useInView'
import { useReducedMotion } from './useReducedMotion'

export function useSeenOnce(target, options) {
  const { inView } = useInView(target, options)
  const reduced = useReducedMotion()
  const seen = ref(reduced.value)

  watch(
    inView,
    (value) => {
      if (value) seen.value = true
    },
    { immediate: true },
  )

  function replay() {
    if (reduced.value) return
    seen.value = false
    // 끝 상태를 지운 모양이 한 번 그려진 뒤에 다시 켜야 전환이 처음부터 돈다
    const raf = typeof window !== 'undefined' && window.requestAnimationFrame
    if (!raf) {
      seen.value = true
      return
    }
    raf(() => raf(() => (seen.value = true)))
  }

  return { seen: readonly(seen), reduced, replay }
}
