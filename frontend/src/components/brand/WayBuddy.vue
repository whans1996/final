<script setup>
// UX-9 왜이코드 길잡이 캐릭터: 노란 동그란 몸 + 새싹 한 가닥 + 눈·볼. 길(Way)을 함께 걷는 안내자다.
// walking이면 발을 번갈아 들고 통통 튄다. 눈은 가끔 깜빡인다. 동작 줄이기면 멈춘 모습만 보인다 (CSS media).
// 장식이면(decorative, 기본) aria-hidden. label을 주면 role=img로 읽힌다.
import { computed } from 'vue'

const props = defineProps({
  size: { type: Number, default: 48 },
  walking: { type: Boolean, default: false },
  decorative: { type: Boolean, default: true },
  label: { type: String, default: '길잡이' },
  /** -1이면 왼쪽을 본다 (길이 왼쪽으로 꺾일 때) */
  facing: { type: Number, default: 1 },
})

const a11y = computed(() =>
  props.decorative ? { 'aria-hidden': 'true' } : { role: 'img', 'aria-label': props.label },
)
</script>

<template>
  <svg
    viewBox="-20 -24 40 44"
    :width="size"
    :height="size"
    class="way-buddy shrink-0 overflow-visible"
    :class="{ walking }"
    focusable="false"
    data-buddy
    v-bind="a11y"
  >
    <g :transform="`scale(${facing < 0 ? -1 : 1},1)`">
      <g class="bob">
        <ellipse class="ft f1" cx="-6" cy="15" rx="5" ry="3.2" />
        <ellipse class="ft f2" cx="6" cy="15" rx="5" ry="3.2" />
        <path class="bd" d="M-15 2 C -15 -14, 15 -14, 15 2 C 15 13, -15 13, -15 2 Z" />
        <path class="sp" d="M-3 -13 C -2 -19, 3 -19, 4 -14" />
        <circle class="ey" cx="-5" cy="-1" r="2.2" />
        <circle class="ey" cx="5" cy="-1" r="2.2" />
        <ellipse class="ck" cx="-9.5" cy="4" rx="2.8" ry="1.8" />
        <ellipse class="ck" cx="9.5" cy="4" rx="2.8" ry="1.8" />
        <path class="mo" d="M-2 4 Q 0 6 2 4" />
      </g>
    </g>
  </svg>
</template>

<style scoped>
/* 토큰으로 안 되는 캐릭터 그림·애니메이션이라 scoped (frontend/CLAUDE.md 예외). 노랑 몸은 모드와 상관없이 같은 색 */
.bd {
  fill: var(--vn-yel);
  stroke: var(--vn-on-yel);
  stroke-width: 2.5;
}
.sp,
.mo {
  fill: none;
  stroke: var(--vn-on-yel);
  stroke-width: 2.4;
  stroke-linecap: round;
}
.mo {
  stroke-width: 1.8;
}
.ey,
.ft {
  fill: var(--vn-on-yel);
}
.ck {
  fill: var(--vn-pink);
  opacity: 0.9;
}
.ey {
  transform-box: fill-box;
  transform-origin: center;
  animation: vn-buddy-blink 4s infinite;
}
.walking .bob {
  animation: vn-buddy-bob 0.5s ease-in-out infinite;
}
.walking .f1 {
  animation: vn-buddy-step 0.5s ease-in-out infinite;
}
.walking .f2 {
  animation: vn-buddy-step 0.5s ease-in-out -0.25s infinite;
}
@keyframes vn-buddy-bob {
  50% {
    transform: translateY(-3px);
  }
}
@keyframes vn-buddy-step {
  50% {
    transform: translateY(-3px);
  }
}
@keyframes vn-buddy-blink {
  0%,
  92%,
  100% {
    transform: scaleY(1);
  }
  95% {
    transform: scaleY(0.1);
  }
}
@media (prefers-reduced-motion: reduce) {
  .ey,
  .walking .bob,
  .walking .f1,
  .walking .f2 {
    animation: none;
  }
}
</style>
