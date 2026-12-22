<script setup>
// 상태·분류 배지 (F-29a AC10, UX-9 둥근 파스텔 이름표). 이전: v2 글자 배지 (WP-12a AC20): 알약·색 점·색 바탕 없이 rounded-sm(NU-1a부터 10px) 1px 선.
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

// UX-16 노선도 테마: 테두리 없는 둥근 이름표. 상태는 옅은 바탕 + 글자 (색만으로 말하지 않게 글자는 그대로)
const TONES = {
  neutral: 'text-text bg-primary-soft border-transparent',
  primary: 'text-on-yel bg-yel border-transparent',
  success: 'text-on-yel bg-mint border-transparent',
  warning: 'text-on-yel bg-peach border-transparent',
  info: 'text-on-yel bg-sky border-transparent',
  danger: 'text-danger bg-danger-soft border-transparent',
  highlight: 'text-on-highlight bg-highlight border-transparent',
}

const toneClass = computed(() => TONES[props.tone])
</script>

<template>
  <span
    :data-tone="tone"
    class="inline-flex items-center gap-1 rounded-full border-[1.5px] px-2.5 py-0.5 font-cute text-xs whitespace-nowrap"
    :class="toneClass"
  >
    <slot />
  </span>
</template>
