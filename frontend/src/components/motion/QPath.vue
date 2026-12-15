<script setup>
// 그려지는 길 (NU-1b AC-B5, 시안 Q-Rules 05 연출 1). 화면에 들어오면 선이 drawMs 동안 한 번 그려지고(stroke-dashoffset),
// glow면 그 뒤 빛 점 하나가 offset-path로 길을 따라 반복한다(vn-glow-dot, 화면마다 허용된 반복 하나). 화면 밖이면 빛 점이 멈춘다.
// 동작 줄이기면 선이 다 그려진 채로 보이고 빛 점이 없다. 장식이라 aria-hidden이며, 읽을 글은 쓰는 쪽이 따로 둔다.
// 선은 pathLength="1"이라 길이를 재지 않는다. 빛 점은 SVG 좌표(viewBox)로 움직이므로 SVG를 늘려도 길 위에 있다.
import { computed, ref, watch } from 'vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  d: { type: String, required: true },
  viewBox: { type: String, required: true },
  drawMs: { type: Number, default: 1200 },
  glow: { type: Boolean, default: false },
  strokeWidth: { type: Number, default: 3 },
  // 빛 점이 길 한 바퀴를 도는 시간
  glowMs: { type: Number, default: 3400 },
  colorClass: { type: String, default: 'text-evidence' },
  // 얼마나 보여야 그리기 시작하는지. 화면보다 훨씬 긴 길(랜딩 스크롤 투어)은 0으로 준다
  threshold: { type: Number, default: 0.2 },
})

const root = ref(null)
const { inView } = useInView(root, { threshold: props.threshold })
const reduced = useReducedMotion()

// 한 번 들어오면 그린 상태로 남는다 (나갔다 들어와도 다시 그리지 않는다. 다시 보기는 쓰는 쪽이 key를 바꾼다)
const started = ref(false)
watch(inView, (value) => value && (started.value = true), { immediate: true })

const lineStyle = computed(() => {
  if (reduced.value) return { strokeDasharray: 1, strokeDashoffset: 0 }
  if (!started.value) return { strokeDasharray: 1, strokeDashoffset: 1 }
  return {
    strokeDasharray: 1,
    strokeDashoffset: 0,
    animation: `vn-draw ${props.drawMs}ms var(--vn-ease) both`,
  }
})

const showGlow = computed(() => props.glow && !reduced.value && started.value)
const glowStyle = computed(() => ({
  offsetPath: `path("${props.d}")`,
  offsetRotate: '0deg',
  opacity: 0,
  animation: `vn-glow-dot ${props.glowMs}ms linear ${props.drawMs}ms infinite`,
  animationPlayState: inView.value ? 'running' : 'paused',
}))
</script>

<template>
  <svg
    ref="root"
    :viewBox="viewBox"
    class="overflow-visible"
    :class="colorClass"
    aria-hidden="true"
    focusable="false"
  >
    <path
      data-role="path-line"
      :d="d"
      pathLength="1"
      fill="none"
      stroke="currentColor"
      :stroke-width="strokeWidth"
      stroke-linecap="round"
      stroke-linejoin="round"
      :style="lineStyle"
    />
    <g v-if="showGlow" data-role="glow-dot" :style="glowStyle">
      <circle :r="strokeWidth * 2.6" class="fill-path-glow" opacity="0.3" />
      <circle :r="strokeWidth * 1.4" class="fill-path-glow" />
    </g>
  </svg>
</template>
