// 물음표의 말림 정도(1 물음표, 0 곧은 길)를 부드럽게 바꾼다.
// 값이 바뀌면 지금 자리에서 이어서 움직이고, 처음 보거나 다른 길로 바뀌면 움직이지 않는다
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const DURATION = 720

export function useCurls(targets, { delay = () => 0, key = () => '' } = {}) {
  const reduced = useReducedMotion()
  const shown = ref(targets().map((v) => (v ? 1 : 0)))
  let frame = 0
  let moves = []

  const stop = () => {
    cancelAnimationFrame(frame)
    frame = 0
  }
  const at = (m, t) => {
    const p = Math.max(0, Math.min(1, (t - m.start) / DURATION))
    return m.from + (m.to - m.from) * (1 - Math.pow(1 - p, 3.2))
  }
  function step() {
    const t = performance.now()
    shown.value = moves.map((m) => at(m, t))
    frame = moves.some((m) => t < m.start + DURATION) ? requestAnimationFrame(step) : 0
  }

  watch(
    () => [
      key(),
      targets()
        .map((v) => (v ? 1 : 0))
        .join(''),
    ],
    ([name], [before]) => {
      const t = performance.now()
      const same = name === before
      moves = targets().map((v, i) => {
        const to = v ? 1 : 0
        const from = same ? (shown.value[i] ?? to) : to
        return { from, to, start: from === to ? t - DURATION : t + delay() * i }
      })
      stop()
      if (reduced.value) shown.value = moves.map((m) => m.to)
      else step()
    },
  )
  onBeforeUnmount(stop)

  return {
    values: computed(() => shown.value),
    // 손으로 당기는 동안의 값
    put(i, v) {
      stop()
      const next = [...shown.value]
      next[i] = v
      shown.value = next
    },
  }
}
