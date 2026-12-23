<script setup>
// 물음길 로고 (NU-1b AC-B4, UX-17 두 색). 파란 "?"(왜?)의 끝에서 주황 길(Way)이 이어져 점(도착)으로 간다.
// 이름의 두 뜻을 한 획으로 보인다: 왜 이 코드? = 물음표, Way = 길. 윤곽선·그림자 없음.
// colorClass를 주면 한 색으로 그린다 (어두운 바탕 등). 장식이면 decorative(aria-hidden), 혼자 쓰면 role="img" + aria-label.
import { computed } from 'vue'

const props = defineProps({
  // 높이(px). 폭은 viewBox 비율을 따른다
  size: { type: Number, default: 24 },
  decorative: { type: Boolean, default: false },
  colorClass: { type: String, default: '' },
})

const width = computed(() => Math.round((props.size * 156) / 132))
// 작게 볼 때 뭉개지지 않게 굵기를 조금 올린다
const stroke = computed(() => (props.size <= 16 ? 23 : 20))
const a11y = computed(() =>
  props.decorative ? { 'aria-hidden': 'true' } : { role: 'img', 'aria-label': '왜이코드' },
)
</script>

<template>
  <svg
    viewBox="8 -8 156 132"
    :width="width"
    :height="size"
    class="shrink-0"
    :class="colorClass"
    fill="none"
    :stroke-width="stroke"
    stroke-linecap="round"
    stroke-linejoin="round"
    focusable="false"
    v-bind="a11y"
  >
    <path
      data-part="why"
      d="M24 38C24 18 40 6 60 6C80 6 94 20 94 37C94 54 80 58 70 64C62 69 60 74 60 80"
      :class="colorClass ? 'stroke-current' : 'stroke-evidence'"
    />
    <path
      data-part="way"
      d="M60 98Q60 110 72 110H116"
      :class="colorClass ? 'stroke-current' : 'stroke-way'"
    />
    <circle cx="148" cy="110" r="12" :class="colorClass ? 'fill-current' : 'fill-way'" />
  </svg>
</template>
