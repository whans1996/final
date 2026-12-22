<script setup>
// still(?motion=off 스크린샷)이면 반복 연출을 멈춘다 (Codex #572)
defineProps({ still: { type: Boolean, default: false } })
// UX-9 랜딩: "왜이코드로 길을 낸 프로젝트". 양쪽 벽(3D)에 프로젝트 타일이 끝없이 흐르고, 가운데에 공개 분석으로 가는 링크.
// 타일은 예시 이름이다 (실제 공개 분석 목록은 /showcase).
import { RouterLink } from 'vue-router'

const NAMES = [
  'studymate',
  'todo-api',
  'spring-boot-starter',
  'shop-mall',
  'chat-server',
  'board-vue',
  'reservation',
  'blog-api',
  'weather-app',
  'quiz-game',
  'market',
  'pet-care',
]
const STACKS = ['Spring', 'Vue', 'React']
const TONES = ['bg-lav', 'bg-peach', 'bg-mint', 'bg-sky', 'bg-pink']
const tiles = [...NAMES, ...NAMES, ...NAMES, ...NAMES].map((name, i) => ({
  key: `${name}-${i}`,
  name,
  stack: STACKS[i % 3],
  flows: 3 + (i % 3),
  tone: TONES[i % 5],
}))
</script>

<template>
  <section
    class="tunnel border-y border-border bg-primary-soft text-text"
    :class="{ still }"
    aria-labelledby="landing-tunnel-title"
  >
    <div v-for="side in ['l', 'r']" :key="side" class="wall" :class="side" aria-hidden="true">
      <div class="wtrack">
        <div v-for="t in tiles" :key="t.key" class="wtile">
          <span>{{ t.stack }} · 흐름 {{ t.flows }}</span>
          <b>{{ t.name }}</b>
          <div class="mini" :class="t.tone" />
        </div>
      </div>
    </div>
    <div class="center">
      <div class="border-2 border-ink bg-bg px-8 py-6">
        <span
          class="inline-block rounded-full border-2 border-ink bg-yel px-3 py-0.5 font-cute text-xs text-on-yel"
          >WAYS WALKED</span
        >
        <h2
          id="landing-tunnel-title"
          class="m-0 mt-3 text-2xl font-normal tracking-[-0.035em] text-text"
        >
          왜이코드로 길을 낸 프로젝트
        </h2>
        <RouterLink to="/showcase" class="mt-3 inline-block text-text-muted">
          공개 분석 둘러보기 →
        </RouterLink>
      </div>
    </div>
  </section>
</template>

<style scoped>
/* 3D 벽과 끝없이 흐르는 타일은 scoped (애니메이션 예외) */
.tunnel {
  position: relative;
  height: 640px;
  overflow: hidden;
  perspective: 900px;
}
.wall {
  position: absolute;
  top: 50%;
  width: 1600px;
  height: 520px;
  margin-top: -260px;
  transform-style: preserve-3d;
}
.wall.l {
  left: 50%;
  transform-origin: left center;
  transform: translateX(-640px) rotateY(68deg);
}
.wall.r {
  right: 50%;
  transform-origin: right center;
  transform: translateX(640px) rotateY(-68deg);
}
.wtrack {
  display: grid;
  grid-template-rows: repeat(3, 1fr);
  grid-auto-flow: column;
  grid-auto-columns: 240px;
  gap: 22px;
  height: 100%;
  animation: vn-way-wall 40s linear infinite;
}
.wall.r .wtrack {
  animation-direction: reverse;
}
.wtile {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px;
  border-radius: 10px;
  border: 1.5px solid var(--vn-ink);
  background: var(--vn-surface);
  color: var(--vn-text-muted);
  font-size: 11px;
}
.wtile b {
  color: var(--vn-text);
  font-size: 15px;
  font-weight: 600;
}
.mini {
  flex: 1;
  border-radius: 6px;
  opacity: 0.85;
}
.center {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: grid;
  place-items: center;
  text-align: center;
}
@keyframes vn-way-wall {
  to {
    transform: translateX(-50%);
  }
}
/* ?motion=off(스크린샷)면 동작 줄이기와 같이 멈춘다 */
.still *,
.still *::before,
.still *::after {
  animation: none !important;
}
@media (prefers-reduced-motion: reduce) {
  .wtrack {
    animation: none;
  }
}
</style>
