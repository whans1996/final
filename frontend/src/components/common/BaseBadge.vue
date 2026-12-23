<script setup>
// 상태·분류 이름표 (F-29a AC10, UX-17 알약). highlight만 형광펜 바탕이다.
import { computed } from 'vue'

const props = defineProps({
  tone: {
    type: String,
    default: 'neutral',
    validator: (v) =>
      ['neutral', 'primary', 'success', 'warning', 'info', 'danger', 'highlight'].includes(v),
  },
})

// UX-17 시안 `.t`: 테두리 없는 알약. 색만으로 말하지 않게 상태는 늘 글자가 말한다
const TONES = {
  neutral: 'text-text bg-field',
  primary: 'text-text bg-way-soft',
  success: 'text-success bg-success-soft',
  warning: 'text-warning bg-warning-soft',
  info: 'text-info bg-info-soft',
  danger: 'text-danger bg-danger-soft',
  highlight: 'text-on-highlight bg-highlight',
}

const toneClass = computed(() => TONES[props.tone])
</script>

<template>
  <span
    :data-tone="tone"
    class="inline-flex items-center min-h-7 gap-1 rounded-full px-3 py-0.5 text-xs font-semibold whitespace-nowrap"
    :class="toneClass"
  >
    <slot />
  </span>
</template>
