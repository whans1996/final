<script setup>
// UX-9 랜딩: "'왜?'에서 면접 답까지, 하나의 길". 노선(WAYPOINT 01~04) + 큰 카드 캐러셀이 6초마다 넘어간다.
// 정거장을 누르면 그 카드로 간다. 동작 줄이기·still이면 자동으로 넘기지 않는다.
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Pause, Play } from 'lucide-vue-next'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({ still: { type: Boolean, default: false } })

const STATIONS = [
  {
    label: '분석',
    title: '저장소를 넣으면',
    desc: '요청이 지나가는 핵심 흐름 3~5개를 골라 순서를 정해요.',
    tone: 'bg-lav',
  },
  {
    label: '따라 읽기',
    title: '한 흐름을 따라 읽고',
    desc: '화면에서 DB까지, 단계마다 파일과 줄을 짚어요.',
    tone: 'bg-peach',
  },
  {
    label: '내 말로 설명',
    title: '내 말로 설명하고',
    desc: '빠진 부분을 빨간 펜으로 짚어 줘요.',
    tone: 'bg-pink',
  },
  {
    label: '면접',
    title: '면접에서 답해요',
    desc: '그 흐름에서 나올 질문에 근거로 답하고 피드백을 받아요.',
    tone: 'bg-mint',
  },
]

const reduced = useReducedMotion()
const frozen = computed(() => reduced.value || props.still)
const index = ref(0)
const paused = ref(false)
let timer = 0
function schedule() {
  clearTimeout(timer)
  if (frozen.value || paused.value) return
  timer = setTimeout(() => {
    index.value = (index.value + 1) % STATIONS.length
    schedule()
  }, 6000)
}
function go(i) {
  index.value = i
  schedule()
}
onMounted(schedule)
onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <section
    :class="{ still }"
    class="py-24 sm:py-32"
    aria-labelledby="landing-way-title"
    data-role="way-stations"
  >
    <div class="mx-auto max-w-[1280px] px-4 text-center sm:px-8">
      <span
        class="inline-block rounded-full border-2 border-ink bg-yel px-3 py-0.5 font-cute text-xs text-on-yel"
        >THE WAY</span
      >
      <h2
        id="landing-way-title"
        class="m-0 mt-4 text-2xl font-normal tracking-[-0.035em] break-keep"
      >
        "왜?"에서 면접 답까지, 하나의 길
      </h2>
      <p class="m-0 mt-3 text-lg text-text-muted">
        길은 하나, 정거장은 넷. 한 흐름씩 끝까지 따라가요.
      </p>
    </div>

    <ol class="route mx-auto mt-11 max-w-[880px] list-none ps-0" aria-label="네 정거장">
      <li class="fill" aria-hidden="true" :style="{ width: `${index * 25}%` }" />
      <li v-for="(s, i) in STATIONS" :key="s.label">
        <button
          type="button"
          :class="{ on: i === index, past: i < index }"
          :aria-current="i === index ? 'step' : undefined"
          :data-station="i + 1"
          @click="go(i)"
        >
          <em>WAYPOINT 0{{ i + 1 }}</em
          >{{ s.label }}
        </button>
      </li>
    </ol>

    <div class="slider mt-11">
      <div
        class="track"
        :style="{ transform: `translateX(calc(${-index} * (min(900px, 82vw) + 28px)))` }"
      >
        <article
          v-for="(s, i) in STATIONS"
          :key="s.title"
          class="slide"
          :class="s.tone"
          :aria-hidden="i === index ? undefined : 'true'"
        >
          <h3 class="m-0 text-xl font-normal tracking-[-0.03em]">{{ s.title }}</h3>
          <p class="m-0 mt-2 max-w-[38ch] text-text-muted">{{ s.desc }}</p>
          <div class="stage" aria-hidden="true">
            <template v-if="i === 0">
              <div class="float a" style="left: 40px; top: 40px; width: 300px">
                <small>분석 중</small><b>파일 42개 읽는 중…</b>
                <div class="bar"><i /></div>
              </div>
              <div class="float b" style="right: 60px; top: 120px; width: 320px">
                <small>찾은 흐름</small>01 로그인 · 02 스터디 만들기 · 03 참여 신청
              </div>
            </template>
            <template v-else-if="i === 1">
              <pre
                class="codewin float a"
                style="left: 40px; top: 20px; width: 430px"
              >@PostMapping("/api/studies")
<mark>public ResponseEntity create(@Valid …)</mark>
  studyService.create(req, user.id());</pre>
              <div class="float b" style="right: 60px; top: 170px">
                <code>StudyController.java:31</code>
              </div>
            </template>
            <template v-else-if="i === 2">
              <p class="float a pen" style="left: 40px; top: 40px; width: 480px">
                "서비스에서 방장을 넣고 <u>한 트랜잭션으로</u> 저장해요"
              </p>
              <div class="float b" style="right: 60px; top: 180px">
                <b class="text-success">✓ 통과</b> · 면접 질문이 열렸어요
              </div>
            </template>
            <div v-else class="float a" style="left: 40px; top: 40px; width: 460px">
              <small>예상 질문</small><b>왜 트랜잭션을 서비스에 걸었나요?</b>
              <small>근거 StudyService.java:57</small>
            </div>
          </div>
        </article>
      </div>
    </div>
    <div class="mt-6 flex justify-center">
      <button
        type="button"
        class="grid size-9 place-items-center rounded-full border-[1.5px] border-ink bg-surface"
        :aria-label="paused ? '다시 재생' : '일시 정지'"
        @click="((paused = !paused), schedule())"
      >
        <Play v-if="paused" class="size-3.5" aria-hidden="true" />
        <Pause v-else class="size-3.5" aria-hidden="true" />
      </button>
    </div>
  </section>
</template>

<style scoped>
/* 노선·캐러셀·떠다니는 조각은 scoped (애니메이션 예외) */
.route {
  position: relative;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin-left: auto;
  margin-right: auto;
}
.route::before {
  content: '';
  position: absolute;
  left: 12.5%;
  right: 12.5%;
  top: 12px;
  height: 4px;
  border-radius: 2px;
  background: var(--vn-border);
}
.route .fill {
  position: absolute;
  left: 12.5%;
  top: 12px;
  height: 4px;
  border-radius: 2px;
  background: var(--vn-way);
  transition: width 1s var(--vn-ease);
}
.route button {
  position: relative;
  width: 100%;
  border: 0;
  background: none;
  font: inherit;
  font-size: 14.5px;
  color: var(--vn-text-muted);
  cursor: pointer;
}
.route button::before {
  content: '';
  display: block;
  width: 26px;
  height: 26px;
  margin: 0 auto 10px;
  border-radius: 50%;
  border: 3px solid var(--vn-ink);
  background: var(--vn-surface);
  transition: all 0.5s var(--vn-ease);
}
.route button.past::before {
  background: var(--vn-way);
}
.route button.on {
  color: var(--vn-text);
  font-weight: 700;
}
.route button.on::before {
  background: var(--vn-yel);
  box-shadow: 3px 3px 0 var(--vn-ink);
  animation: vn-way-hop 1.2s ease-in-out infinite;
}
.route em {
  display: block;
  font-style: normal;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: var(--vn-text-muted);
}
.slider {
  overflow: hidden;
}
.track {
  display: flex;
  gap: 28px;
  padding: 0 calc(50% - min(450px, 41vw));
  transition: transform 1s var(--vn-ease);
}
.slide {
  position: relative;
  flex: 0 0 min(900px, 82vw);
  height: 520px;
  border-radius: 24px;
  border: 1.5px solid var(--vn-ink);
  padding: 40px;
  display: flex;
  flex-direction: column;
  color: var(--vn-on-yel);
}
/* 카드 바로 아래 설명만 (떠 있는 조각 속 글은 자기 바탕 색을 따른다, Codex #572) */
.slide > p {
  color: var(--vn-on-yel);
  opacity: 0.75;
}
.stage {
  position: relative;
  margin-top: auto;
  height: 320px;
}
.float {
  position: absolute;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
  background: var(--vn-surface);
  color: var(--vn-text);
  border: 1.5px solid var(--vn-ink);
  border-radius: 18px;
  padding: 14px 16px;
  font-size: 14px;
  box-shadow: 0 12px 30px -12px var(--vn-ink);
}
.float small {
  color: var(--vn-text-muted);
}
.float.a {
  animation: vn-way-bob 6s ease-in-out infinite;
}
.float.b {
  animation: vn-way-bob 7s ease-in-out -2s infinite;
}
.bar {
  height: 4px;
  border-radius: 2px;
  background: var(--vn-border);
  overflow: hidden;
  margin-top: 8px;
}
.bar i {
  display: block;
  height: 100%;
  width: 70%;
  background: var(--vn-text);
}
.codewin {
  background: var(--vn-night);
  color: var(--vn-night-muted);
  font:
    12.5px/1.8 'JetBrains Mono',
    ui-monospace,
    monospace;
  white-space: pre;
}
.codewin mark {
  /* 밤 코드 창 강조: 투명 노랑 + 밝은 글자 (다크 모드에서도 읽히게, #573) */
  background: var(--vn-highlight-night);
  color: var(--vn-night-text);
}
.pen {
  font-size: 16px;
  line-height: 1.7;
}
.pen u {
  text-decoration: none;
  background: linear-gradient(var(--vn-danger), var(--vn-danger)) no-repeat 0 95% / 100% 3px;
}
@keyframes vn-way-bob {
  50% {
    transform: translateY(-12px);
  }
}
@keyframes vn-way-hop {
  40% {
    transform: translateY(-7px);
  }
}
@media (width < 40rem) {
  .slide {
    height: 460px;
    padding: 26px;
  }
  .float {
    position: static;
    margin-top: 10px;
    width: auto !important;
  }
}
/* ?motion=off(스크린샷)면 동작 줄이기와 같이 멈춘다 (#573) */
.still *,
.still *::before,
.still *::after {
  animation: none !important;
}
@media (prefers-reduced-motion: reduce) {
  .float,
  .route button.on::before {
    animation: none;
  }
  .track,
  .route .fill {
    transition: none;
  }
}
</style>
