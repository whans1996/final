<script setup>
// UX-9 랜딩 히어로 (왜이코드 길). 어두운 바탕에 장면 4개(분석·읽기·설명·면접)가 6초마다 바뀌고,
// 아래에서 우리 앱 화면 카드 4장이 장면에 맞춰 기울며 넘어간다 (시안 ux9-pages.html 랜딩).
// 동작 줄이기·?motion=off(still)면 첫 장면에서 멈춘다. 일시 정지 버튼으로 사람이 멈출 수도 있다.
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Pause, Play } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { TAGLINE } from '@/utils/tagline'
import { fetchSignupOptions } from '@/api/auth'
import { INVITE_NOTE, SIGNUP_TO } from './links'

const props = defineProps({ still: { type: Boolean, default: false } })
const emit = defineEmits(['show-sample'])

const SCENES = [
  { key: 'code', step: '분석', desc: '저장소에서 길(핵심 흐름)을 찾아요' },
  { key: 'flow', step: '따라 읽기', desc: '화면에서 DB까지 길을 따라가요' },
  { key: 'say', step: '내 말로 설명', desc: '걸어온 길을 내 말로' },
  { key: 'mic', step: '면접', desc: '길 위의 코드를 근거로 답해요' },
]
const CODE = `@PostMapping("/api/studies")
public ResponseEntity<Long> create(
    @Valid @RequestBody StudyCreateRequest req,
    @AuthenticationPrincipal LoginUser user) {
  Long id = studyService.create(req, user.id());
  return ResponseEntity.created(uri(id)).body(id);
}
@Transactional
public Long create(StudyCreateRequest req, Long owner) {
  Study study = Study.of(req.title(), req.capacity());
  studyMapper.insert(study);
  studyMapper.addMember(study.getId(), owner, OWNER);
  return study.getId();
}
public class JwtAuthFilter extends OncePerRequestFilter {
  protected void doFilterInternal(HttpServletRequest req,
      HttpServletResponse res, FilterChain chain) {
    String token = resolve(req);
    if (token != null && provider.validate(token))
      SecurityContextHolder.getContext().setAuthentication(provider.auth(token));
    chain.doFilter(req, res);
  }
}`
const lines = CODE.split('\n')
const columns = [0, 7, 14].map((n) => {
  const rotated = [...lines.slice(n), ...lines.slice(0, n)].join('\n')
  return `${rotated}\n${rotated}\n`
})
const bars = Array.from({ length: 46 }, (_, i) => ({
  h: 40 + ((i * 53) % 300),
  delay: -((i * 37) % 100) / 100,
  dur: 0.7 + ((i * 29) % 80) / 100,
}))

// AU-1 AC64 (#573): 서버가 초대 코드를 요구할 때만 가입 버튼 아래에 초대제 안내를 보인다 (불러오지 못하면 숨김)
const inviteRequired = ref(false)
Promise.resolve()
  .then(() => fetchSignupOptions())
  .then((options) => (inviteRequired.value = options?.inviteRequired !== false))
  .catch(() => (inviteRequired.value = false))

const reduced = useReducedMotion()
const frozen = computed(() => reduced.value || props.still)
const index = ref(0)
const paused = ref(false)
let timer = 0
function schedule() {
  clearTimeout(timer)
  if (frozen.value || paused.value) return
  timer = setTimeout(() => {
    index.value = (index.value + 1) % SCENES.length
    schedule()
  }, 6000)
}
function go(i) {
  index.value = i
  schedule()
}
function togglePause() {
  paused.value = !paused.value
  schedule()
}
onMounted(schedule)
onBeforeUnmount(() => clearTimeout(timer))

// 카드 자리: 지금 카드 0, 왼쪽 -1, 오른쪽 1, 뒤 2(숨김)
function cardStyle(i) {
  let d = (((i - index.value) % 4) + 4) % 4
  if (d === 3) d = -1
  const x = d * 620
  return {
    transform: `translateX(${x}px) translateZ(${-Math.abs(d) * 180}px) rotateY(${d * -22}deg)`,
    opacity: Math.abs(d) > 1 ? 0 : 1,
    filter: d === 0 ? 'none' : 'brightness(.65)',
    zIndex: 10 - Math.abs(d),
  }
}
</script>

<template>
  <section
    aria-labelledby="landing-title"
    class="way-hero relative -mt-px overflow-hidden bg-bg text-text"
    :class="{ paused: paused || frozen }"
    data-role="way-hero"
  >
    <div
      v-for="(s, i) in SCENES"
      :key="s.key"
      class="scene"
      :class="[`sc-${s.key}`, { on: i === index }]"
      :data-scene="s.key"
      aria-hidden="true"
    >
      <div v-if="s.key === 'code'" class="cols">
        <div v-for="(c, n) in columns" :key="n" class="col">{{ c }}</div>
      </div>
      <div v-if="s.key === 'code'" class="scan" />
      <svg
        v-if="s.key === 'flow'"
        viewBox="0 0 1400 900"
        preserveAspectRatio="xMidYMid slice"
        focusable="false"
      >
        <path
          class="ln"
          d="M200 220 C 420 220 420 420 640 420 S 860 620 1080 620 S 1220 780 1300 780"
        />
        <g
          v-for="n in [
            [110, 190, '화면'],
            [540, 390, '컨트롤러'],
            [980, 590, '서비스'],
            [1200, 750, 'DB'],
          ]"
          :key="n[2]"
        >
          <rect class="nd" :x="n[0]" :y="n[1]" width="210" height="60" rx="30" />
          <text class="tx" :x="n[0] + 40" :y="n[1] + 38">{{ n[2] }}</text>
        </g>
      </svg>
      <div v-if="s.key === 'say'" class="say">
        "서비스에서 방장을 넣고<br /><u>한 트랜잭션으로</u> 저장해요"
      </div>
      <div v-if="s.key === 'mic'" class="mic">
        <i
          v-for="(b, n) in bars"
          :key="n"
          :style="{
            '--h': `${b.h}px`,
            animationDelay: `${b.delay}s`,
            animationDuration: `${b.dur}s`,
          }"
        />
      </div>
    </div>

    <p
      class="relative z-[3] m-0 flex items-center gap-2.5 px-6 pt-8 text-sm text-text-muted sm:px-10"
      aria-live="polite"
      data-role="hero-step"
    >
      <span
        class="rounded-full border-2 border-ink bg-yel px-3 py-0.5 font-cute text-xs text-on-yel"
      >
        WAY 0{{ index + 1 }}
      </span>
      <b class="text-text">{{ SCENES[index].step }}</b>
      <span class="hidden sm:inline">{{ SCENES[index].desc }}</span>
    </p>

    <div
      class="relative z-[2] flex flex-col items-center px-4 pt-[14vh] pb-[340px] text-center sm:pb-[420px]"
      data-role="hero-copy"
    >
      <h1
        id="landing-title"
        class="m-0 text-hero leading-[1.1] font-semibold tracking-[-0.04em] text-text"
      >
        AI가 짠 코드에도<br />
        <span class="relative inline-block"
          >길<svg
            class="way-underline"
            viewBox="0 0 100 20"
            preserveAspectRatio="none"
            aria-hidden="true"
            focusable="false"
          >
            <path d="M2 12 C 25 2, 45 20, 70 9 S 92 6, 98 10" /></svg></span
        >이 있어요
      </h1>
      <p class="m-0 mt-6 max-w-[34em] text-lg break-keep text-text-muted">
        <b class="font-semibold text-text" data-role="tagline">{{ TAGLINE }}</b><br />
        길잡이랑 한 걸음씩 따라가요.
      </p>
      <div class="mt-9 flex flex-col gap-3 sm:flex-row">
        <BaseButton :to="SIGNUP_TO" data-action="hero-signup">내 코드 길 찾으러 가기</BaseButton>
        <button
          type="button"
          class="h-12 rounded-full border-[1.5px] border-ink bg-surface px-6 font-semibold text-text hover:bg-primary-soft"
          data-action="show-sample"
          @click="emit('show-sample')"
        >
          샘플 길 먼저 걸어 보기
        </button>
      </div>
      <p
        v-if="inviteRequired"
        class="m-0 mt-4 text-sm break-keep text-text-muted"
        data-role="invite-note"
      >
        {{ INVITE_NOTE }}
      </p>
    </div>

    <div class="angled" aria-hidden="true">
      <div v-for="i in 4" :key="i" class="acard" :style="cardStyle(i - 1)">
        <div class="abar">
          <i /><i /><i /><span>{{
            ['분석 결과', '흐름 02 · 따라 읽기', '내 말로 설명', '면접 준비'][i - 1]
          }}</span>
        </div>
        <div v-if="i === 1" class="abody">
          <small>흐름 5개를 찾았어요</small>
          <b class="big">studymate</b>
          <div class="arow">01 로그인 (JWT)<span>파일 5</span></div>
          <div class="arow on">02 스터디 만들기<span>파일 4</span></div>
          <div class="arow">03 참여 신청<span>파일 4</span></div>
        </div>
        <div v-else-if="i === 2" class="abody split">
          <div>
            <small>03 서비스</small><b class="mid">방장을 넣고<br />함께 저장</b
            ><code>StudyService.java:57</code>
          </div>
          <pre class="codewin">@Transactional
public Long create(...) {
<mark>  studyMapper.insert(study);</mark>
<mark>  studyMapper.addMember(...);</mark>
}</pre>
        </div>
        <div v-else-if="i === 3" class="abody">
          <small>흐름 02를 내 말로</small>
          <p class="say2">
            서비스에서 만든 사람을 방장으로 넣고, <mark>두 저장을 한 트랜잭션으로</mark> 묶어요.
          </p>
          <p class="ok">✓ 통과 · 면접 질문 2개가 열렸어요</p>
        </div>
        <div v-else class="abody">
          <small>예상 질문 3 / 12</small>
          <b class="mid">왜 트랜잭션을<br />서비스에 걸었나요?</b>
          <p class="wave">
            <i
              v-for="h in [14, 30, 22, 40, 18, 34, 26]"
              :key="h"
              :style="{ height: `${h}px` }"
            />답하는 중 0:12
          </p>
        </div>
      </div>
    </div>

    <div class="paging" data-role="hero-paging">
      <button
        v-for="(s, i) in SCENES"
        :key="s.key"
        type="button"
        :aria-label="`${i + 1}번째 장면: ${s.step}`"
        :aria-pressed="i === index ? 'true' : 'false'"
        :class="{ on: i === index }"
        @click="go(i)"
      />
      <button
        type="button"
        class="pausebtn"
        :aria-label="paused ? '다시 재생' : '일시 정지'"
        data-action="hero-pause"
        @click="togglePause"
      >
        <Play v-if="paused" class="size-3.5" aria-hidden="true" />
        <Pause v-else class="size-3.5" aria-hidden="true" />
      </button>
    </div>
  </section>
</template>

<style scoped>
/* 장면 그림·키프레임·3D 카드는 토큰 클래스로 못 그려서 scoped (frontend/CLAUDE.md 예외) */
.way-hero {
  min-height: 100svh;
}
.scene {
  position: absolute;
  inset: 0;
  opacity: 0;
  transition: opacity 1.6s ease;
  overflow: hidden;
}
.scene.on {
  opacity: 1;
}
.scene::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(
    ellipse at 50% 40%,
    var(--vn-bg) 10%,
    transparent 45%,
    var(--vn-bg) 85%
  );
  opacity: 0.85;
}
.sc-code {
  background: var(--vn-scene-code);
}
.cols {
  position: absolute;
  inset: -10% -5%;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 40px;
  transform: rotate(-8deg) scale(1.15);
}
.col {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 17px;
  line-height: 2.1;
  white-space: pre;
  color: var(--vn-scene-code-ink);
  opacity: 0.55;
  animation: vn-scene-up 40s linear infinite;
}
.col:nth-child(2) {
  animation-duration: 48s;
  opacity: 0.4;
}
.scan {
  position: absolute;
  left: 0;
  right: 0;
  height: 140px;
  background: linear-gradient(transparent, var(--vn-scene-code-ink), transparent);
  opacity: 0.2;
  animation: vn-scene-scan 5s ease-in-out infinite;
}
.sc-flow {
  background: var(--vn-scene-flow);
}
.sc-flow svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}
.ln {
  fill: none;
  stroke: var(--vn-scene-flow-ink);
  stroke-width: 4;
  stroke-linecap: round;
  stroke-dasharray: 1400;
  stroke-dashoffset: 1400;
  animation: vn-scene-draw 5s var(--vn-ease) infinite;
}
.nd {
  fill: var(--vn-surface);
  stroke: var(--vn-scene-flow-ink);
  stroke-width: 2;
}
.tx {
  fill: var(--vn-scene-flow-ink);
  font:
    600 22px 'Pretendard Variable',
    sans-serif;
}
.sc-say {
  background: var(--vn-scene-say);
  display: grid;
  place-items: center;
}
.say {
  margin-top: 38vh;
  font-size: clamp(40px, 6vw, 96px);
  line-height: 1.25;
  text-align: center;
  color: var(--vn-scene-say-ink);
  opacity: 0.3;
}
.say u {
  text-decoration: none;
  background: linear-gradient(var(--vn-scene-pen), var(--vn-scene-pen)) no-repeat 0 92% / 0% 6px;
  animation: vn-scene-pen 5s var(--vn-ease) infinite;
}
.sc-mic {
  background: var(--vn-scene-mic);
}
/* 막대는 .mic 안에 있으므로 가로 배치도 .mic에 준다 (Codex #572) */
.mic {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}
.mic i {
  display: block;
  width: 12px;
  height: 30px;
  border-radius: 6px;
  background: var(--vn-scene-mic-ink);
  opacity: 0.5;
  animation: vn-scene-wave 1s ease-in-out infinite;
}
.way-underline {
  position: absolute;
  left: -6%;
  bottom: -0.16em;
  width: 112%;
  height: 0.4em;
  overflow: visible;
}
.way-underline path {
  fill: none;
  stroke: var(--vn-way);
  stroke-width: 7;
  stroke-linecap: round;
  stroke-dasharray: 400;
  stroke-dashoffset: 400;
  animation: vn-way-draw 1.6s var(--vn-ease) 0.4s forwards;
}
.angled {
  position: absolute;
  z-index: 3;
  left: 0;
  right: 0;
  bottom: -110px;
  height: 430px;
  perspective: 1400px;
}
.acard {
  position: absolute;
  left: 50%;
  top: 0;
  width: min(640px, 86vw);
  height: 400px;
  margin-left: calc(min(640px, 86vw) / -2);
  border-radius: 16px;
  overflow: hidden;
  background: var(--vn-surface);
  color: var(--vn-text);
  border: 1.5px solid var(--vn-ink);
  box-shadow: 0 30px 80px -30px var(--vn-ink);
  transition:
    transform 1s var(--vn-ease),
    opacity 1s var(--vn-ease),
    filter 1s;
}
.abar {
  height: 30px;
  display: flex;
  gap: 6px;
  align-items: center;
  padding: 0 12px;
  font-size: 11px;
  color: var(--vn-text-muted);
  background: var(--vn-primary-soft);
  border-bottom: 1px solid var(--vn-border);
}
.abar i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--vn-border);
}
.abody {
  padding: 26px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.abody small {
  color: var(--vn-text-muted);
}
.big {
  font-size: 30px;
  font-weight: 500;
  letter-spacing: -0.03em;
  margin-bottom: 8px;
}
.mid {
  font-size: 24px;
  font-weight: 500;
  letter-spacing: -0.03em;
  line-height: 1.35;
}
.arow {
  display: flex;
  justify-content: space-between;
  padding: 12px 14px;
  border-radius: 12px;
  background: var(--vn-primary-soft);
}
.arow span {
  color: var(--vn-text-muted);
}
.arow.on {
  background: var(--vn-night);
  color: var(--vn-night-text);
}
.split {
  display: grid;
  grid-template-columns: 1fr 1.2fr;
  gap: 18px;
  padding: 0 0 0 26px;
}
.split > div {
  padding-top: 26px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.codewin {
  margin: 0;
  padding: 24px 16px;
  background: var(--vn-night);
  color: var(--vn-night-muted);
  font:
    12.5px/1.8 'JetBrains Mono',
    ui-monospace,
    monospace;
  white-space: pre;
  overflow: hidden;
}
.codewin mark {
  /* 밤 코드 창 강조: 투명 노랑 + 밝은 글자 (다크 모드에서도 읽히게, #573) */
  background: var(--vn-highlight-night);
  color: var(--vn-night-text);
}
.say2 {
  font-size: 20px;
  line-height: 1.6;
  margin: 8px 0;
}
.say2 mark {
  background: linear-gradient(transparent 60%, var(--vn-pink) 60%);
  color: inherit;
}
.ok {
  font-weight: 700;
  color: var(--vn-success);
}
.wave {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--vn-text-muted);
  font-size: 13px;
}
.wave i {
  width: 5px;
  border-radius: 3px;
  background: var(--vn-text);
  margin-right: 1px;
}
.paging {
  position: absolute;
  z-index: 4;
  left: 50%;
  bottom: 26px;
  transform: translateX(-50%);
  display: flex;
  gap: 8px;
  align-items: center;
}
.paging button:not(.pausebtn) {
  position: relative;
  width: 8px;
  height: 8px;
  padding: 0;
  border: 0;
  border-radius: 4px;
  background: var(--vn-border);
  overflow: hidden;
  cursor: pointer;
  transition: width 0.5s var(--vn-ease);
}
.paging button.on {
  width: 42px;
}
.paging button.on::after {
  content: '';
  position: absolute;
  inset: 0;
  background: var(--vn-way);
  transform-origin: left;
  animation: vn-way-progress 6s linear forwards;
}
.paused .paging button.on::after {
  animation: none;
  transform: scaleX(1);
}
.pausebtn {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 1.5px solid var(--vn-ink);
  background: var(--vn-surface);
  color: var(--vn-text);
  display: grid;
  place-items: center;
  cursor: pointer;
}
.paused .scene *,
.paused .scene {
  animation-play-state: paused !important;
}
@keyframes vn-scene-up {
  to {
    transform: translateY(-50%);
  }
}
@keyframes vn-scene-scan {
  from {
    top: -20%;
  }
  to {
    top: 110%;
  }
}
@keyframes vn-scene-draw {
  60%,
  100% {
    stroke-dashoffset: 0;
  }
}
@keyframes vn-scene-pen {
  0%,
  15% {
    background-size: 0% 6px;
  }
  55%,
  100% {
    background-size: 100% 6px;
  }
}
@keyframes vn-scene-wave {
  50% {
    height: var(--h);
  }
}
@keyframes vn-way-draw {
  to {
    stroke-dashoffset: 0;
  }
}
@keyframes vn-way-progress {
  from {
    transform: scaleX(0);
  }
  to {
    transform: scaleX(1);
  }
}
@media (prefers-reduced-motion: reduce) {
  .scene,
  .scene *,
  .acard,
  .way-underline path {
    animation: none !important;
    transition: none !important;
  }
  .way-underline path {
    stroke-dashoffset: 0;
  }
}
@media (width < 40rem) {
  .angled {
    display: none;
  }
  .way-hero > div[data-role='hero-copy'] {
    padding-bottom: 120px;
  }
}
</style>
