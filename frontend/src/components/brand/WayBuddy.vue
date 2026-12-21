<script>
// 16×14 도트 그림 (UX-11, 12-21 사용자 "마스코트 도트마스코트로 통합"). 글자 하나 = 한 칸.
// O 잉크 테두리 · Y 노랑 몸 · E 눈 · P 볼 · M 입 · L 새싹 잎(민트) · S 새싹 줄기 · F 발 · . 빈칸
export const BUDDY_ROWS = [
  '........LL......',
  '.......SLL......',
  '.......S........',
  '....OOOOOOOO....',
  '...OYYYYYYYYO...',
  '..OYYYYYYYYYYO..',
  '.OYYYYYYYYYYYYO.',
  '.OYYEYYYYYYEYYO.',
  '.OYYEYYYYYYEYYO.',
  '.OPPYYYMMYYYPPO.',
  '.OYYYYYYYYYYYYO.',
  '..OYYYYYYYYYYO..',
  '...OOOOOOOOOO...',
  '....FF....FF....',
]

const PART = { O: 'ink', S: 'ink', M: 'ink', Y: 'body', P: 'cheek', L: 'leaf', E: 'eye', F: 'foot' }

/** 같은 줄에서 이어진 같은 칸을 한 rect로 묶는다. 발은 왼발(f1)·오른발(f2)로 나눈다 */
export function buddyRects(rows = BUDDY_ROWS) {
  const rects = []
  rows.forEach((row, y) => {
    let x = 0
    while (x < row.length) {
      const ch = row[x]
      let w = 1
      while (x + w < row.length && row[x + w] === ch) w++
      const part = PART[ch]
      if (part) rects.push({ x, y, w, part: part === 'foot' ? (x < 8 ? 'f1' : 'f2') : part })
      x += w
    }
  })
  return rects
}
</script>

<script setup>
// UX-9 왜이코드 길잡이 → UX-11 도트(픽셀) 캐릭터. 노란 몸 + 민트 새싹 + 눈·볼. 길(Way)을 함께 걷는 안내자다.
// walking이면 발을 번갈아 들고 통통 튄다(한 칸씩 끊어서, steps). 눈은 가끔 깜빡인다. 동작 줄이기면 멈춘 모습만 보인다.
// 장식이면(decorative, 기본) aria-hidden. label을 주면 role=img로 읽힌다. props는 UX-9와 같아 쓰는 곳을 고치지 않는다.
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
const rects = buddyRects()
const body = rects.filter((r) => !['eye', 'f1', 'f2'].includes(r.part))
const eyes = rects.filter((r) => r.part === 'eye')
const feet = (side) => rects.filter((r) => r.part === side)
</script>

<template>
  <svg
    viewBox="0 -1 16 16"
    :width="size"
    :height="size"
    class="way-buddy shrink-0 overflow-visible"
    :class="{ walking }"
    shape-rendering="crispEdges"
    focusable="false"
    data-buddy
    data-style="pixel"
    v-bind="a11y"
  >
    <g :transform="facing < 0 ? 'translate(16 0) scale(-1 1)' : undefined">
      <g class="ft f1">
        <rect
          v-for="r in feet('f1')"
          :key="`f1-${r.x}`"
          :x="r.x"
          :y="r.y"
          :width="r.w"
          height="1"
        />
      </g>
      <g class="ft f2">
        <rect
          v-for="r in feet('f2')"
          :key="`f2-${r.x}`"
          :x="r.x"
          :y="r.y"
          :width="r.w"
          height="1"
        />
      </g>
      <g class="bob">
        <rect
          v-for="r in body"
          :key="`${r.y}-${r.x}`"
          :x="r.x"
          :y="r.y"
          :width="r.w"
          height="1"
          :class="r.part"
        />
        <g class="eyes">
          <rect
            v-for="r in eyes"
            :key="`e-${r.y}-${r.x}`"
            :x="r.x"
            :y="r.y"
            :width="r.w"
            height="1"
          />
        </g>
      </g>
    </g>
  </svg>
</template>

<style scoped>
/* 토큰으로 안 되는 캐릭터 그림·애니메이션이라 scoped (frontend/CLAUDE.md 예외). 노랑 몸은 모드와 상관없이 같은 색 */
.ink,
.eyes rect,
.ft rect {
  fill: var(--vn-on-yel);
}
.body {
  fill: var(--vn-yel);
}
.cheek {
  fill: var(--vn-pink);
}
.leaf {
  fill: var(--vn-mint);
}
/* 도트답게 움직임도 한 칸씩 끊는다 (step-end) */
.eyes {
  transform-box: fill-box;
  transform-origin: center;
  animation: vn-buddy-blink 4s step-end infinite;
}
.walking .bob {
  animation: vn-buddy-bob 0.5s step-end infinite;
}
.walking .f1 {
  animation: vn-buddy-step 0.5s step-end infinite;
}
.walking .f2 {
  animation: vn-buddy-step 0.5s step-end -0.25s infinite;
}
@keyframes vn-buddy-bob {
  50% {
    transform: translateY(-1px);
  }
}
@keyframes vn-buddy-step {
  50% {
    transform: translateY(-1px);
  }
}
@keyframes vn-buddy-blink {
  0%,
  94%,
  100% {
    transform: scaleY(1);
  }
  95% {
    transform: scaleY(0.5);
  }
}
@media (prefers-reduced-motion: reduce) {
  .eyes,
  .walking .bob,
  .walking .f1,
  .walking .f2 {
    animation: none;
  }
}
</style>
