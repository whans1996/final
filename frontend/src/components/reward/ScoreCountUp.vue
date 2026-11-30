<script setup>
// 퀴즈 점수를 0에서 score까지 COUNT_UP_MS 동안 세어 올린다 (U-1c AC4·AC11).
// 점수 요소(data-message="score")는 처음부터 최종 값을 글자로 갖고(낭독·기존 테스트), 세는 동안만 투명하게 두고
// aria-hidden 겹침에 세는 숫자를 보인다. 0점이거나 동작 줄이기면 세지 않는다.
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { COUNT_UP_MS } from '@/utils/reward'

const props = defineProps({
  score: { type: Number, required: true },
  total: { type: Number, required: true },
})

const reduced = useReducedMotion()
const counting = ref(false)
const shown = ref(0)
let frame = null
let start = null

function stop() {
  if (frame !== null) cancelAnimationFrame(frame)
  frame = null
  counting.value = false
}

function tick(now) {
  if (start === null) start = now
  const t = Math.min(1, (now - start) / COUNT_UP_MS)
  // 끝에서 느려지게 (ease-out cubic)
  shown.value = Math.round(props.score * (1 - (1 - t) ** 3))
  if (t < 1) frame = requestAnimationFrame(tick)
  else stop()
}

function play() {
  stop()
  if (reduced.value || props.score <= 0) return
  start = null
  shown.value = 0
  counting.value = true
  frame = requestAnimationFrame(tick)
}

onMounted(play)
watch(() => [props.score, props.total], play)
onBeforeUnmount(stop)
</script>

<template>
  <span class="relative inline-block">
    <strong data-message="score" :class="{ 'opacity-0': counting }">{{ score }}/{{ total }}</strong>
    <strong v-if="counting" class="absolute inset-0" aria-hidden="true" data-count-up
      >{{ shown }}/{{ total }}</strong
    >
  </span>
</template>
