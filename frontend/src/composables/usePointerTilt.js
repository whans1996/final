// 포인터를 따라 요소를 살짝 기울인다 (NU-1b AC-B3, spec 5.4 "포인터 기울기 ±6°"). 랜딩 히어로 지도·면접 코드 층에 쓴다.
// 요소 중심 기준으로 가장자리에서 ±max°(기본 6°)이고, 요소 밖으로 나가도 그 안으로 제한한다.
// 마우스(`pointer: fine` + pointerType 'mouse')일 때만 움직이고, 터치·펜이나 동작 줄이기면 0°로 고정한다.
// style은 CSS 변수(--tilt-x·--tilt-y)라 쓰는 쪽이 `transform: rotateX(var(--tilt-x)) rotateY(var(--tilt-y))`로 받는다.
// target(포인터를 재는 요소)은 바깥 래퍼로 두고 회전은 안쪽 요소에 건다. 같은 요소를 기울이면 기울어진 상자로 다시 재어 흔들린다.
import { computed, getCurrentScope, onScopeDispose, readonly, ref, toValue, watch } from 'vue'
import { useReducedMotion } from './useReducedMotion'

const FINE = '(pointer: fine)'

function clamp(value, max) {
  return Math.max(-max, Math.min(max, value))
}

export function usePointerTilt(target, { max = 6 } = {}) {
  const reduced = useReducedMotion()
  const fine = typeof window !== 'undefined' ? Boolean(window.matchMedia?.(FINE)?.matches) : false
  const rotateX = ref(0)
  const rotateY = ref(0)

  const reset = () => {
    rotateX.value = 0
    rotateY.value = 0
  }

  const onMove = (event) => {
    if (!fine || reduced.value || event.pointerType !== 'mouse') return reset()
    const rect =
      event.currentTarget?.getBoundingClientRect?.() ?? toValue(target)?.getBoundingClientRect()
    if (!rect?.width || !rect?.height) return
    const x = (event.clientX - rect.left) / rect.width - 0.5 // -0.5 ~ 0.5
    const y = (event.clientY - rect.top) / rect.height - 0.5
    // 가장자리(±0.5)에서 ±max°. 위쪽이 다가오게 rotateX는 y 반대 방향
    rotateY.value = clamp(x * 2 * max, max) || 0
    rotateX.value = clamp(-y * 2 * max, max) || 0
  }

  watch(reduced, (value) => value && reset())

  const stopWatch = watch(
    () => toValue(target),
    (el, previous) => {
      previous?.removeEventListener('pointermove', onMove)
      previous?.removeEventListener('pointerleave', reset)
      el?.addEventListener('pointermove', onMove)
      el?.addEventListener('pointerleave', reset)
    },
    { immediate: true, flush: 'post' },
  )

  if (getCurrentScope()) {
    onScopeDispose(() => {
      stopWatch()
      const el = toValue(target)
      el?.removeEventListener('pointermove', onMove)
      el?.removeEventListener('pointerleave', reset)
    })
  }

  const style = computed(() => ({
    '--tilt-x': `${rotateX.value}deg`,
    '--tilt-y': `${rotateY.value}deg`,
  }))

  return { rotateX: readonly(rotateX), rotateY: readonly(rotateY), style }
}
