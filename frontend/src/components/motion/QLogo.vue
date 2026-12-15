<script setup>
// 물음길 로고 (NU-1b AC-B4, 시안 Q-Rules 01). "?"의 곡선이 아래로 풀려 오른쪽으로 뻗는 길이 되고, 끝점은 물음표의 점이 옮겨 간 "도착"이다.
// 한 획(currentColor) + 떼어 둔 끝점. 색은 기본 text-evidence이고 class로 바꾼다. 그라데이션·그림자·윤곽선 없음.
// 획 굵기는 높이(viewBox 120)의 1/10, 작게 볼 때 뭉개지지 않게 32px 이하 1/7.5, 16px 이하 1/6.7로 굵힌다.
// 워드마크 옆 등 장식이면 decorative(aria-hidden), 혼자 쓰면 role="img" + aria-label="왜이코드".
import { computed } from 'vue'

const props = defineProps({
  // 높이(px). 폭은 viewBox 비율(4:3)을 따른다
  size: { type: Number, default: 24 },
  decorative: { type: Boolean, default: false },
})

const VIEW_W = 160
const VIEW_H = 120
const PATH =
  'M24 38C24 18 40 6 60 6C80 6 94 20 94 37C94 54 80 58 70 64C62 69 60 74 60 82V98Q60 110 72 110L130 110'

const stroke = computed(() => {
  if (props.size <= 16) return VIEW_H / 6.7
  if (props.size <= 32) return VIEW_H / 7.5
  return VIEW_H / 10
})
// 끝점은 획보다 조금 크게, 획 끝(130)에서 떨어진 자리에 둔다
const dotR = computed(() => stroke.value * 0.62)
const width = computed(() => (props.size * VIEW_W) / VIEW_H)
const a11y = computed(() =>
  props.decorative ? { 'aria-hidden': 'true' } : { role: 'img', 'aria-label': '왜이코드' },
)
</script>

<template>
  <svg
    :viewBox="`0 0 ${VIEW_W} ${VIEW_H}`"
    :width="width"
    :height="size"
    class="shrink-0 text-evidence"
    focusable="false"
    v-bind="a11y"
  >
    <path
      :d="PATH"
      fill="none"
      stroke="currentColor"
      :stroke-width="stroke"
      stroke-linecap="round"
      stroke-linejoin="round"
    />
    <circle cx="147" cy="110" :r="dotR" fill="currentColor" />
  </svg>
</template>
