<script setup>
// 상태·분류 배지 (F-29a AC10). v2 글자 배지 (WP-12a AC20): 알약·색 점·색 바탕 없이 rounded-sm(NU-1a부터 10px) 1px 선.
// danger만 빨간 글자, highlight만 형광펜 바탕. success·warning·info는 잉크 선 + 글자로만 구분한다 (글자가 상태를 말한다).
import { computed } from 'vue'

const props = defineProps({
  tone: {
    type: String,
    default: 'neutral',
    validator: (v) =>
      ['neutral', 'primary', 'success', 'warning', 'info', 'danger', 'highlight'].includes(v),
  },
})

const INK = 'text-text bg-transparent border-text'
const TONES = {
  neutral: INK,
  primary: 'text-primary bg-transparent border-primary',
  success: INK,
  warning: INK,
  info: INK,
  danger: 'text-danger bg-transparent border-danger',
  highlight: 'text-on-highlight bg-highlight border-highlight',
}

const toneClass = computed(() => TONES[props.tone])
</script>

<template>
  <span
    :data-tone="tone"
    class="inline-flex items-center gap-1 rounded-sm border px-1.5 py-0.5 text-xs font-semibold whitespace-nowrap"
    :class="toneClass"
  >
    <slot />
  </span>
</template>
