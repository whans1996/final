<script setup>
// 슬롯을 감싸 한 번 튀긴다 (scale 1 → 1.2 → 1, POP_MS) (U-1c AC5·AC7·AC11).
// play 키를 갖고 나타나거나 play가 다른 키로 바뀔 때만 delay 뒤 튄다. null이면 튀지 않는다.
// 동작 줄이기면 튀지 않고 슬롯만 그린다.
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { POP_MS } from '@/utils/reward'

const props = defineProps({
  /** 바뀔 때 튀는 키. null이면 튀지 않는다 */
  play: { type: [Number, String], default: null },
  /** 튀기 전 기다리는 시간 (ms). 정답 배지를 차례로 튀길 때 쓴다 */
  delay: { type: Number, default: 0 },
  as: { type: String, default: 'span' },
})

const reduced = useReducedMotion()
const popping = ref(false)
let timers = []

function clear() {
  for (const t of timers) clearTimeout(t)
  timers = []
  popping.value = false
}

function pop() {
  clear()
  if (props.play === null || reduced.value) return
  timers.push(
    setTimeout(() => {
      popping.value = true
      timers.push(setTimeout(() => (popping.value = false), POP_MS))
    }, props.delay),
  )
}

onMounted(pop)
watch(() => props.play, pop)
onBeforeUnmount(clear)
</script>

<template>
  <component
    :is="as"
    class="inline-block"
    :class="{ 'reward-pop': popping }"
    :style="{ '--pop-ms': `${POP_MS}ms` }"
    :data-pop="popping ? 'on' : undefined"
  >
    <slot />
  </component>
</template>

<style scoped>
/* 토큰으로 안 되는 애니메이션만 둔다 (frontend/CLAUDE.md 예외) */
.reward-pop {
  animation: reward-pop var(--pop-ms) ease-out;
}

@keyframes reward-pop {
  0%,
  100% {
    transform: scale(1);
  }
  40% {
    transform: scale(1.2);
  }
}
</style>
