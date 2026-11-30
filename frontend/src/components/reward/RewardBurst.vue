<script setup>
// 성공 순간의 색종이 (U-1c AC10·AC11). 부모가 ref로 fire()를 부르면 화면 위쪽 가운데에서 조각이 퍼졌다 떨어지고
// BURST_MS 뒤 DOM에서 사라진다. 터지는 중의 요청은 무시한다(한 번에 하나). 새 의존성 없이 CSS 애니메이션으로 그린다.
// 고정 레이어는 pointer-events-none·aria-hidden이라 클릭·스크롤·낭독을 막지 않는다. 동작 줄이기면 DOM을 만들지 않는다.
import { onBeforeUnmount, ref } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { BURST_MS, BURST_PIECES } from '@/utils/reward'

const props = defineProps({
  /** 0 이상 1 미만을 주는 함수. 테스트에서 조각 위치·각도를 고정한다 */
  random: { type: Function, default: Math.random },
})

// Tailwind가 찾을 수 있게 클래스 이름을 그대로 쓴다 (토큰 색만)
const COLORS = ['bg-primary', 'bg-accent', 'bg-highlight', 'bg-success']

const reduced = useReducedMotion()
const pieces = ref([])
let timer = null

function makePiece(id) {
  const r = props.random
  return {
    id,
    color: COLORS[id % COLORS.length],
    style: {
      '--dx': `${Math.round((r() - 0.5) * 560)}px`,
      '--up': `${-Math.round(40 + r() * 80)}px`,
      '--dy': `${Math.round(220 + r() * 220)}px`,
      '--rot': `${Math.round((r() - 0.5) * 720)}deg`,
      animationDelay: `${Math.round(r() * 120)}ms`,
      '--burst-ms': `${BURST_MS - 120}ms`,
    },
  }
}

function fire() {
  if (reduced.value || timer !== null) return
  pieces.value = Array.from({ length: BURST_PIECES }, (_, i) => makePiece(i))
  timer = setTimeout(() => {
    timer = null
    pieces.value = []
  }, BURST_MS)
}

onBeforeUnmount(() => {
  if (timer !== null) clearTimeout(timer)
  timer = null
})

defineExpose({ fire })
</script>

<template>
  <div
    v-if="pieces.length > 0"
    class="pointer-events-none fixed inset-0 z-50 overflow-hidden"
    aria-hidden="true"
    data-burst
  >
    <span
      v-for="piece in pieces"
      :key="piece.id"
      class="burst-piece absolute top-24 left-1/2 h-2.5 w-1.5 rounded-sm"
      :class="piece.color"
      :style="piece.style"
      data-piece
    />
  </div>
</template>

<style scoped>
/* 토큰으로 안 되는 애니메이션만 둔다 (frontend/CLAUDE.md 예외) */
.burst-piece {
  opacity: 0;
  animation: burst-fall var(--burst-ms) cubic-bezier(0.2, 0.6, 0.4, 1) forwards;
}

@keyframes burst-fall {
  0% {
    opacity: 1;
    transform: translate(-50%, 0) rotate(0deg);
  }
  30% {
    opacity: 1;
    transform: translate(calc(-50% + var(--dx) * 0.6), var(--up)) rotate(calc(var(--rot) * 0.4));
  }
  100% {
    opacity: 0;
    transform: translate(calc(-50% + var(--dx)), var(--dy)) rotate(var(--rot));
  }
}
</style>
