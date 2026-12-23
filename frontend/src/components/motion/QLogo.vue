<script setup>
// 왜이코드 로고 (UX-18, 12-23 사용자 "A로 가자"): 눈이 있는 주황 물음표와 파란 점. 화면의 캐릭터(WayBuddy)와 같은 얼굴이다.
// 이름의 뜻("왜, 이 코드?")을 물음표가 말한다. 색은 way.css의 --buddy-*.
// colorClass를 주면 한 색으로 그린다(눈 없이). 장식이면 decorative(aria-hidden), 혼자 쓰면 role="img" + aria-label.
import { computed } from 'vue'

const props = defineProps({
  // 높이(px). 폭은 viewBox 비율을 따른다
  size: { type: Number, default: 24 },
  decorative: { type: Boolean, default: false },
  colorClass: { type: String, default: '' },
})

const width = computed(() => Math.round((props.size * 78) / 106))
const a11y = computed(() =>
  props.decorative ? { 'aria-hidden': 'true' } : { role: 'img', 'aria-label': '왜이코드' },
)
</script>

<template>
  <svg
    viewBox="11 0 78 106"
    :width="width"
    :height="size"
    class="shrink-0"
    :class="colorClass"
    fill="none"
    stroke-linecap="round"
    stroke-linejoin="round"
    focusable="false"
    v-bind="a11y"
  >
    <path
      data-part="why"
      d="M26 40C26 20 38 13 51 13C67 13 76 23 76 35C76 50 62 54 55 60C50 64 50 68 50 73"
      stroke-width="25"
      :class="colorClass ? 'stroke-current' : 'stroke-(--buddy-main)'"
    />
    <circle
      data-part="dot"
      cx="50"
      cy="94"
      r="10.5"
      :class="colorClass ? 'fill-current' : 'fill-(--buddy-dot)'"
    />
    <g v-if="!colorClass" data-part="face">
      <g v-for="x in [43, 62]" :key="x">
        <circle :cx="x" cy="15" r="6.8" class="fill-(--buddy-white)" />
        <circle :cx="x + 0.8" cy="15" r="4.1" class="fill-(--buddy-ink)" />
        <circle :cx="x + 2.4" cy="13.3" r="1.4" class="fill-(--buddy-white)" />
      </g>
      <path d="M49 25.500q3.500 3.500 7 0" stroke-width="2.6" class="stroke-(--buddy-ink)" />
    </g>
  </svg>
</template>
