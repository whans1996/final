// 안내 글을 한 글자씩 쳤다가 지우기를 되풀이한다 (검색창 placeholder). 동작 줄이기면 전체 글을 그대로 둔다.
import { computed, onScopeDispose, ref, watch } from 'vue'
import { useReducedMotion } from './useReducedMotion'

export const TYPE_MS = 140
export const ERASE_MS = 70
export const FULL_MS = 1600
export const EMPTY_MS = 500

export function useTypewriter(text) {
  const reduced = useReducedMotion()
  const chars = [...text]
  const length = ref(0)
  let erasing = false
  let timer = null

  const stop = () => clearTimeout(timer)
  function step() {
    length.value += erasing ? -1 : 1
    let wait = erasing ? ERASE_MS : TYPE_MS
    if (!erasing && length.value >= chars.length) {
      erasing = true
      wait = FULL_MS
    } else if (erasing && length.value <= 0) {
      erasing = false
      wait = EMPTY_MS
    }
    timer = setTimeout(step, wait)
  }

  watch(
    reduced,
    (off) => {
      stop()
      length.value = 0
      erasing = false
      if (!off) timer = setTimeout(step, EMPTY_MS)
    },
    { immediate: true },
  )
  onScopeDispose(stop)

  return computed(() => (reduced.value ? text : chars.slice(0, length.value).join('')))
}
