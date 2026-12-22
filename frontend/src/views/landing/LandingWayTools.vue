<script setup>
// still(?motion=off 스크린샷)이면 반복 연출을 멈춘다 (Codex #572)
defineProps({ still: { type: Boolean, default: false } })
// UX-9 랜딩: "길에서 막히면 도구가 옆에 있어요". 도구 카드 4장(코드 지도·개념 카드·AI에게 묻기·면접 연습)이 작은 반복 그림으로 하는 일을 보인다.
const BARS = Array.from({ length: 22 }, (_, i) => ({
  h: 20 + ((i * 41) % 90),
  delay: -((i * 31) % 100) / 100,
  dur: 0.7 + ((i * 17) % 80) / 100,
}))
</script>

<template>
  <section
    class="px-4 pb-28 sm:px-8"
    :class="{ still }"
    aria-labelledby="landing-tools-title"
    data-role="way-tools"
  >
    <div class="mx-auto grid max-w-[1280px] items-end gap-6 lg:grid-cols-2">
      <h2 id="landing-tools-title" class="m-0 text-2xl font-normal tracking-[-0.035em]">
        길에서 막히면<br />도구가 옆에 있어요
      </h2>
      <p class="m-0 text-lg text-text-muted">
        막히면 지도에서 위치를 보고, 개념 카드로 메우고, AI에게 줄 단위로 물어요.
      </p>
    </div>
    <ul class="tools mx-auto mt-14 max-w-[1280px] list-none ps-0">
      <li class="tool bg-sky">
        <h3>코드 지도</h3>
        <p>요청이 지나가는 파일만 이어서 보여 줘요.</p>
        <svg class="viz" viewBox="0 0 220 240" aria-hidden="true" focusable="false">
          <g class="boxes">
            <rect x="60" y="10" width="100" height="34" rx="17" />
            <rect x="60" y="80" width="100" height="34" rx="17" />
            <rect x="60" y="150" width="100" height="34" rx="17" />
          </g>
          <path class="trail" d="M110 44V80M110 114V150" />
          <circle class="dot" cx="110" cy="27" r="7" />
        </svg>
      </li>
      <li class="tool bg-peach">
        <h3>개념 카드</h3>
        <p>흐름에 나온 개념을 앞뒤로 익혀요.</p>
        <div class="viz flip" aria-hidden="true">
          <div>
            <div class="f"><small>Spring · 입문</small><b>@Transactional</b></div>
            <div class="b">여러 DB 작업을 하나로 묶어, 하나라도 실패하면 모두 되돌려요.</div>
          </div>
        </div>
      </li>
      <li class="tool bg-lav">
        <h3>AI에게 묻기</h3>
        <p>모르는 줄을 그 자리에서 물어요.</p>
        <div class="viz" aria-hidden="true">
          <div class="typing"><span class="t">이 줄은 왜 여기 있나요?</span></div>
        </div>
      </li>
      <li class="tool bg-mint">
        <h3>면접 연습</h3>
        <p>말로 답하고 근거를 짚어 피드백 받아요.</p>
        <div class="viz bars" aria-hidden="true">
          <i
            v-for="(b, n) in BARS"
            :key="n"
            :style="{
              '--h': `${b.h}px`,
              animationDelay: `${b.delay}s`,
              animationDuration: `${b.dur}s`,
            }"
          />
        </div>
      </li>
    </ul>
  </section>
</template>

<style scoped>
/* 도구 카드 속 작은 반복 그림은 scoped (애니메이션 예외) */
.tools {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}
.tool {
  display: flex;
  flex-direction: column;
  min-height: 460px;
  padding: 26px;
  border-radius: 24px;
  border: 1.5px solid var(--vn-ink);
  color: var(--vn-on-yel);
  box-shadow: 0 18px 40px -26px var(--vn-ink);
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.tool:hover {
  transform: translateY(-4px);
}
.tool h3 {
  margin: 0 0 6px;
  font-size: 21px;
  font-weight: 600;
}
.tool p {
  margin: 0;
  font-size: 14px;
  opacity: 0.75;
}
.viz {
  margin-top: auto;
  height: 250px;
  width: 100%;
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  place-items: center;
}
.boxes rect {
  fill: var(--vn-surface);
  stroke: var(--vn-on-yel);
  stroke-width: 2;
}
.trail {
  fill: none;
  stroke: var(--vn-on-yel);
  stroke-width: 3;
  stroke-linecap: round;
  stroke-dasharray: 1 9;
  animation: vn-way-run 1.2s linear infinite;
}
.dot {
  fill: var(--vn-way);
  stroke: var(--vn-on-yel);
  stroke-width: 2;
  animation: vn-way-walk 2.4s ease-in-out infinite;
}
.flip {
  perspective: 800px;
}
.flip > div {
  position: relative;
  width: 170px;
  max-width: 100%;
  height: 220px;
  transform-style: preserve-3d;
  animation: vn-way-flip 6s var(--vn-ease) infinite;
}
.flip .f,
.flip .b {
  position: absolute;
  inset: 0;
  border-radius: 14px;
  backface-visibility: hidden;
  padding: 18px;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  border: 1.5px solid var(--vn-on-yel);
}
.flip .f {
  background: var(--vn-surface);
  color: var(--vn-text);
}
.flip .f b {
  font-size: 16px;
}
.flip .b {
  background: var(--vn-night);
  color: var(--vn-night-text);
  transform: rotateY(180deg);
  font-size: 13px;
}
.typing {
  /* 글자 너비가 입력칸을 밀지 않게 칸 너비를 먼저 정하고, 글자는 칸에 맞춰 줄인다 */
  container-type: inline-size;
  width: 100%;
  min-width: 0;
  border-radius: 999px;
  border: 1.5px solid var(--vn-on-yel);
  background: var(--vn-surface);
  color: var(--vn-text);
  padding: 14px 16px;
  font-size: 16px;
}
.typing .t {
  display: inline-block;
  max-width: 0;
  font-size: min(16px, 9.6cqi);
  overflow: hidden;
  white-space: nowrap;
  vertical-align: bottom;
  border-right: 2px solid var(--vn-way);
  animation: vn-way-type 5s steps(16) infinite;
}
.bars {
  display: flex;
  gap: min(6px, 2.4%);
  align-items: center;
  justify-content: center;
}
.bars i {
  display: block;
  width: 8px;
  height: 24px;
  border-radius: 4px;
  background: var(--vn-success);
  animation: vn-way-wave 1s ease-in-out infinite;
}
@keyframes vn-way-run {
  to {
    stroke-dashoffset: -20;
  }
}
@keyframes vn-way-walk {
  0%,
  10% {
    transform: translateY(0);
  }
  80%,
  100% {
    transform: translateY(140px);
  }
}
@keyframes vn-way-flip {
  0%,
  35% {
    transform: rotateY(0);
  }
  50%,
  85% {
    transform: rotateY(180deg);
  }
  100% {
    transform: rotateY(360deg);
  }
}
@keyframes vn-way-type {
  0% {
    max-width: 0;
  }
  50%,
  90% {
    max-width: 11em;
  }
  100% {
    max-width: 0;
  }
}
@keyframes vn-way-wave {
  50% {
    height: var(--h);
  }
}
/* 네 칸이 좁아지는 폭: 안쪽 여백을 줄여 그림과 글자 크기를 지킨다 */
@media (width >= 64rem) and (width < 85rem) {
  .tool {
    padding: 24px 16px;
  }
  .typing {
    padding: 12px 10px;
  }
}
@media (width < 64rem) {
  .tools {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (width < 40rem) {
  .tools {
    grid-template-columns: 1fr;
  }
}
/* ?motion=off(스크린샷)면 동작 줄이기와 같이 멈춘다 */
.still *,
.still *::before,
.still *::after {
  animation: none !important;
}
.still .typing .t {
  max-width: none;
}
@media (prefers-reduced-motion: reduce) {
  .trail,
  .dot,
  .flip > div,
  .typing .t,
  .bars i {
    animation: none;
  }
  .typing .t {
    max-width: none;
  }
}
</style>
