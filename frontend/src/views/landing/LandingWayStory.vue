<script setup>
// UX-9 랜딩: 숫자 띠(밤) + 이름 이야기 "왜?(Why) → Way → Code". 이름이 왜·길·코드 세 겹이라는 걸 보인다.
// 왜 ↔ Why 글자는 2.2초마다 바뀐다 (동작 줄이기·still이면 "왜"에서 멈춤).
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import WayFeatureMap from '@/components/brand/WayFeatureMap.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({ still: { type: Boolean, default: false } })
const reduced = useReducedMotion()
const why = ref(true)
let timer = 0
const frozen = computed(() => reduced.value || props.still)
onMounted(() => {
  if (!frozen.value) timer = setInterval(() => (why.value = !why.value), 2200)
})
onBeforeUnmount(() => clearInterval(timer))

const STATS = [
  { n: '4 정거장', l: '분석 → 읽기 → 설명 → 면접' },
  { n: '파일 : 줄', l: '모든 설명에 붙는 코드 근거' },
  { n: '350장', l: '내 코드로 이어지는 개념 카드' },
]
</script>

<template>
  <div>
    <section
      class="border-b border-border bg-primary-soft px-4 pt-[180px] pb-24 text-center text-text"
      aria-label="숫자로 보기"
    >
      <!-- UX-10: 첫 입장에 기능이 한눈에 보이게 히어로 바로 아래에 기능 지도 (비회원은 모든 칸이 샘플 체험으로) -->
      <div class="mx-auto mb-20 max-w-[1280px] text-left">
        <WayFeatureMap guest />
      </div>
      <p class="m-0 text-sm text-text-muted">AI로 만든 프로젝트를 들고 면접장에 가기 전에</p>
      <dl class="mx-auto mt-9 grid max-w-[1100px] gap-8 sm:grid-cols-3">
        <div v-for="s in STATS" :key="s.n">
          <dt class="text-[2.75rem] leading-tight font-light tracking-[-0.03em] text-text">
            {{ s.n }}
          </dt>
          <dd class="m-0 text-sm text-text-muted">{{ s.l }}</dd>
        </div>
      </dl>
    </section>

    <section
      :class="{ still }"
      class="px-4 py-28 sm:py-36"
      aria-labelledby="landing-name-title"
      data-role="way-name"
    >
      <div class="mx-auto max-w-[1280px] text-center">
        <span
          class="inline-block rounded-full border-2 border-ink bg-yel px-3 py-0.5 font-cute text-xs text-on-yel"
          >OUR NAME</span
        >
        <h2
          id="landing-name-title"
          class="m-0 mt-4 text-2xl leading-snug font-normal tracking-[-0.035em] break-keep"
        >
          "왜?"라는 질문과 코드 사이에는<br /><b class="font-semibold">길(Way)</b>이 하나 있어요
        </h2>
      </div>
      <div class="name-row mx-auto mt-16 max-w-[1280px]">
        <div class="word side">
          <div class="big" aria-hidden="true">
            <span class="morph" :class="{ go: !why }"><span>왜</span><span>Why</span></span>
          </div>
          <p class="k">왜 · Why</p>
          <p class="d">"왜 이렇게 짰어요?"<br />면접관의 첫 질문</p>
        </div>
        <svg class="conn" viewBox="0 0 160 40" aria-hidden="true" focusable="false">
          <path d="M4 20 C 50 0 110 40 150 20" />
          <circle cx="154" cy="20" r="4" />
        </svg>
        <div class="word way">
          <div class="big" aria-hidden="true">
            Way<svg viewBox="0 0 100 20" preserveAspectRatio="none" focusable="false">
              <path d="M0 10 C 20 0 40 20 60 10 S 90 2 100 10" />
            </svg>
          </div>
          <p class="k">길 · 방법 · 우리가 하는 일</p>
          <p class="d strong">요청이 지나가는 길을 찾아 주고,<br />그 길을 한 걸음씩 걷게 해요</p>
        </div>
        <svg class="conn" viewBox="0 0 160 40" aria-hidden="true" focusable="false">
          <path d="M4 20 C 50 40 110 0 150 20" />
          <circle cx="154" cy="20" r="4" />
        </svg>
        <div class="word side">
          <div class="big" aria-hidden="true">Code</div>
          <p class="k">코드</p>
          <p class="d">그 길 위에 놓인<br />내 프로젝트의 파일:줄</p>
        </div>
      </div>
      <p class="sr-only">왜(Why), 길(Way), 코드(Code)를 합친 이름이 왜이코드예요.</p>
    </section>
  </div>
</template>

<style scoped>
/* 큰 글자 사이를 지나는 점선 길·글자 바뀜은 scoped (애니메이션 예외) */
.name-row {
  display: grid;
  grid-template-columns: 1fr auto 2.2fr auto 1fr;
  align-items: center;
}
.word {
  text-align: center;
}
.word .big {
  position: relative;
  line-height: 1;
}
.word.side .big {
  font-size: clamp(44px, 5vw, 84px);
  font-weight: 400;
  letter-spacing: -0.04em;
  color: var(--vn-text-muted);
}
.word.way .big {
  font-family: 'Pretendard Variable', Pretendard, sans-serif;
  font-size: clamp(120px, 17vw, 280px);
  letter-spacing: -0.04em;
}
.word.way .big svg {
  position: absolute;
  left: -6%;
  top: 50%;
  width: 112%;
  height: 0.5em;
  transform: translateY(-30%);
  overflow: visible;
}
.word.way .big svg path {
  fill: none;
  stroke: var(--vn-way);
  stroke-width: 4;
  stroke-linecap: round;
  stroke-dasharray: 2 12;
  animation: vn-way-run 1.2s linear infinite;
}
.k {
  margin: 16px 0 0;
  font-size: 12px;
  letter-spacing: 0.14em;
  color: var(--vn-text-muted);
}
.d {
  margin: 8px 0 0;
  font-size: 15px;
  color: var(--vn-text-muted);
}
.d.strong {
  font-size: 17px;
  color: var(--vn-text);
}
.morph {
  position: relative;
  display: inline-block;
  height: 1em;
  width: 2.4em;
}
.morph span {
  position: absolute;
  left: 0;
  right: 0;
  transition:
    opacity 0.8s,
    transform 0.8s var(--vn-ease);
}
.morph span:last-child {
  opacity: 0;
  transform: translateY(30%);
}
.morph.go span:first-child {
  opacity: 0;
  transform: translateY(-30%);
}
.morph.go span:last-child {
  opacity: 1;
  transform: none;
}
.conn {
  width: clamp(60px, 9vw, 160px);
  height: 40px;
}
.conn path {
  fill: none;
  stroke: var(--vn-text);
  stroke-width: 3;
  stroke-linecap: round;
  stroke-dasharray: 1 10;
  animation: vn-way-run 1.4s linear infinite;
}
.conn circle {
  fill: var(--vn-text);
}
@keyframes vn-way-run {
  to {
    stroke-dashoffset: -28;
  }
}
@media (width < 64rem) {
  .name-row {
    grid-template-columns: 1fr;
    gap: 24px;
  }
  .conn {
    margin: 0 auto;
    transform: rotate(90deg);
  }
}
/* ?motion=off(스크린샷)면 동작 줄이기와 같이 멈춘다 (#573) */
.still *,
.still *::before,
.still *::after {
  animation: none !important;
}
@media (prefers-reduced-motion: reduce) {
  .conn path,
  .word.way .big svg path {
    animation: none;
  }
}
</style>
