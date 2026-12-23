// 물음표마다 말린 정도(1 = 물음표, 0 = 편 길)를 목표값까지 720ms 동안 옮긴다 (UX-17). 처음 볼 때와 동작 줄이기면 움직이지 않는다.
// 도중에 목표가 바뀌면 지금 자리에서 이어서 움직인다. 화면이 숨은 탭이면 rAF가 멈췄다가 돌아오면 끝 상태가 된다.
import { onBeforeUnmount, ref, watch } from 'vue'
import { easeOut } from '@/components/motion/curl'
import { useReducedMotion } from './useReducedMotion'

export const CURL_MS = 720

/** @param {() => number[]} targets 물음표마다 목표값 @returns {import('vue').Ref<number[]>} 지금 값 */
export function useCurls(targets) {
  const reduced = useReducedMotion()
  const values = ref([...targets()])
  let from = []
  let to = []
  let start = 0
  let frame = 0

  function tick(now) {
    const p = (now - start) / CURL_MS
    values.value = to.map((b, i) => from[i] + (b - from[i]) * easeOut(p))
    frame = p < 1 ? requestAnimationFrame(tick) : 0
  }
  watch(targets, (next) => {
    if (next.length === values.value.length && next.every((v, i) => v === to[i]) && frame) return
    cancelAnimationFrame(frame)
    frame = 0
    if (reduced.value || next.length !== values.value.length) {
      values.value = [...next]
      return
    }
    if (next.every((v, i) => v === values.value[i])) return
    from = [...values.value]
    to = [...next]
    start = performance.now()
    frame = requestAnimationFrame(tick)
  })
  onBeforeUnmount(() => cancelAnimationFrame(frame))
  return values
}
