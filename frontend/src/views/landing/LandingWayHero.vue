<script setup>
// UX-17 첫 화면 (시안 Landing): 이름 "왜 이 코드?"의 물음표에서 주황 길이 시작해 네 역(지도 → 왜? → 확인 → 면접)을 지난다.
// 역마다 실제로 눌러 볼 수 있는 작은 실물이 하나씩 있다. 넓으면 한 화면에 다 들어오고, 좁거나 낮으면(1100 미만·520 미만) 길이 세로로 내려간다.
// 큰 물음표는 당기면 펴지고 당긴 만큼 길이 진해진다(놓으면 돌아온다). 처음 온 사람에게 3.6초 뒤 한 번만 살짝 풀렸다 돌아온다.
// 자리는 1rem = 16칸으로 계산해 큰 모니터에서 글자와 함께 커진다. still(?motion=off)·동작 줄이기면 처음부터 다 그려진 모습이다.
import { computed, onBeforeUnmount, onMounted, ref, useTemplateRef } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowRight, Mic } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import { STAND_LENGTH, curlUp } from '@/components/motion/curl'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { TAGLINE } from '@/utils/tagline'
import { fetchSignupOptions } from '@/api/auth'
import LandingSlabs from './LandingSlabs.vue'
import { INVITE_NOTE, SIGNUP_TO } from './links'

const props = defineProps({ still: { type: Boolean, default: false } })
const emit = defineEmits(['show-sample'])

// AU-1 AC64 (#573): 서버가 초대 코드를 요구할 때만 가입 버튼 아래에 초대제 안내를 보인다 (불러오지 못하면 숨김)
const inviteRequired = ref(false)
Promise.resolve()
  .then(() => fetchSignupOptions())
  .then((options) => (inviteRequired.value = options?.inviteRequired !== false))
  .catch(() => (inviteRequired.value = false))

const reduced = useReducedMotion()
const frozen = computed(() => reduced.value || props.still)

// ---- 자리 계산 (칸 = 1/16rem) ----
const BAR = 72 // 윗막대 높이
const root = useTemplateRef('root')
const word = useTemplateRef('word')
const size = ref({ w: 1440, h: 900, word: 0 })
const unit = ref(1)
function measure() {
  if (!root.value) return
  unit.value = parseFloat(getComputedStyle(document.documentElement).fontSize) / 16 || 1
  size.value = {
    w: (root.value.clientWidth || 1440) / unit.value,
    h: (window.innerHeight || 900) / unit.value,
    word: (word.value?.offsetWidth || 0) / unit.value,
  }
}
const rem = (n) => `${(n / 16).toFixed(4)}rem`

const STOPS = [
  { key: 'map', title: '지도', sub: '코드가 지나는 길을 봐요', tall: 330 },
  { key: 'why', title: '왜?', sub: '모르는 줄을 눌러요', tall: 290 },
  { key: 'check', title: '확인', sub: '다음 파일을 맞혀요', tall: 230 },
  { key: 'talk', title: '면접', sub: '내 말로 답해요', tall: 230 },
]
const at = computed(() => {
  const { w: W, h: H } = size.value
  const narrow = W < 1100 || H < 560
  const low = !narrow && H < 740
  const w = Math.min(W, 2000)
  const hx = narrow ? 20 : 64
  const fs = narrow
    ? Math.min(W < 760 ? 92 : 76, w * 0.172)
    : Math.min(w * 0.088, H * (low ? 0.12 : 0.145))
  const hy = narrow ? 14 : H * (low ? 0.008 : 0.028)
  const wordW = size.value.word || fs * 3.9
  // 물음표는 로고와 같은 획. 밑동 아래에서 주황 길이 시작한다
  const k = (fs * 0.78) / 92
  const qx = hx + wordW + fs * 0.02
  const qy = hy + fs * 0.2
  const sx = qx + 46 * k
  const sy = qy + 104 * k
  const y1 = hy + fs * 1.42
  const r = narrow ? 18 : 30
  const left = narrow ? 26 : 72
  const x0 = 128
  const col = (w - x0 - 40) / 4.4
  const colX = (i) => x0 + (i ? col * (i + 0.4) : 0)
  const bottom = H - BAR
  const y2 = bottom - (low ? 92 : 124)
  const top = y1 + 34
  // 좁은 화면: 제목 아래 문구·버튼 자리(270) 다음부터 역이 세로로
  const lead = inviteRequired.value ? 316 : 270
  // 층 지도는 폭에 맞춰 키가 정해진다(480×430 그림)
  const talls = STOPS.map((s, i) => (i ? s.tall : (Math.min(w - 78, 400) * 430) / 480))
  const rowY = STOPS.map(
    (_, i) => y1 + lead + talls.slice(0, i).reduce((sum, h) => sum + h + 88, 0),
  )
  const tall = narrow ? rowY[3] + 84 + talls[3] + 24 : bottom
  const way =
    `M${sx} ${sy}V${y1 - r}Q${sx} ${y1} ${sx - r} ${y1}H${left + r}Q${left} ${y1} ${left} ${y1 + r}` +
    (narrow ? `V${tall}` : `V${y2 - r}Q${left} ${y2} ${left + r} ${y2}H${W + 40}`)
  const before = y1 - sy + sx - left
  const total = narrow ? before + tall - y1 : before + y2 - y1 + W + 40 - left
  const copyX = narrow ? 58 : Math.max(sx + fs * 0.62, w * (low ? 0.42 : 0.54))
  return {
    narrow,
    low,
    W,
    tall,
    title: { left: rem(hx), top: rem(hy), fontSize: rem(fs) },
    k,
    base: { x: qx + 46 * k, y: qy + 78 * k },
    way,
    wayWidth: narrow ? 10 : 16,
    tug: { left: rem(qx - 6), top: rem(qy - 8), width: rem(98 * k), height: rem(92 * k) },
    copy: {
      left: rem(copyX),
      top: rem(narrow ? y1 + 26 : hy + fs * 0.1),
      width: rem(narrow ? w - 78 : w - copyX - 48),
    },
    stops: STOPS.map((s, i) => ({
      ...s,
      cx: narrow ? left : colX(i) + 14,
      cy: narrow ? rowY[i] + 20 : y2,
      ratio: narrow
        ? (before + rowY[i] + 20 - y1) / total
        : (before + y2 - y1 + colX(i) + 14 - left) / total,
      cap: { left: rem(narrow ? 58 : colX(i)), top: rem(narrow ? rowY[i] : y2 + (low ? 14 : 24)) },
      box: narrow
        ? {
            left: rem(58),
            top: rem(rowY[i] + 74),
            width: rem(Math.min(w - 78, i ? 620 : 400)),
            height: rem(talls[i]),
          }
        : {
            left: rem(colX(i)),
            top: rem(top),
            width: rem((i ? col : col * 1.4) - 32),
            height: rem(y2 - (low ? 26 : 40) - top),
          },
    })),
  }
})

// ---- 큰 물음표 당기기 ----
const pull = ref(0) // 0 = 물음표, 1 = 다 펴짐
const theta = ref(Math.PI / 2)
let raf = 0
let backTimer = 0
let nudgeTimer = 0
const mark = computed(() => {
  const { base, k } = at.value
  return curlUp(1 - pull.value, base.x, base.y, k, theta.value)
})
function roll(to, ms, then) {
  cancelAnimationFrame(raf)
  if (frozen.value) {
    pull.value = to
    then?.()
    return
  }
  const from = pull.value
  const t0 = performance.now()
  const tick = (now) => {
    const p = Math.min(1, Math.max(0, (now - t0) / ms))
    pull.value = from + (to - from) * (1 - Math.pow(1 - p, 3))
    if (p < 1) raf = requestAnimationFrame(tick)
    else then?.()
  }
  raf = requestAnimationFrame(tick)
}
function nudge() {
  if (frozen.value || pull.value) return
  const t0 = performance.now()
  theta.value = Math.PI * 0.62
  const tick = (now) => {
    const p = Math.min(1, Math.max(0, (now - t0) / 1100))
    pull.value = p < 1 ? 0.3 * Math.sin(Math.PI * p) ** 2 : 0
    if (p < 1) raf = requestAnimationFrame(tick)
  }
  raf = requestAnimationFrame(tick)
}
function onTug(event) {
  if (event.button) return
  const el = event.currentTarget
  const box = root.value.getBoundingClientRect()
  const { base, k } = at.value
  const bx = box.left + base.x * unit.value
  const by = box.top + base.y * unit.value
  const reach = STAND_LENGTH * k * unit.value
  const d0 = Math.hypot(event.clientX - bx, event.clientY - by)
  cancelAnimationFrame(raf)
  clearTimeout(backTimer)
  clearTimeout(nudgeTimer)
  el.setPointerCapture?.(event.pointerId)
  const move = (e) => {
    if (Math.hypot(e.clientX - event.clientX, e.clientY - event.clientY) < 4) return
    const px = e.clientX - bx
    const py = e.clientY - by
    pull.value = Math.max(
      0,
      Math.min(1, (Math.hypot(px, py) - d0) / Math.max(40 * unit.value, reach - d0)),
    )
    const t = Math.atan2(-py, -px)
    theta.value = t < -Math.PI / 2 ? t + 2 * Math.PI : t
  }
  const back = () => roll(0, 760)
  const finish = (cancelled) => {
    el.removeEventListener('pointermove', move)
    el.removeEventListener('pointerup', up)
    el.removeEventListener('pointercancel', cancel)
    const g = pull.value
    if (cancelled || (g > 0 && g < 0.25)) roll(0, 300)
    else roll(1, 200 + 700 * (1 - g), () => (backTimer = setTimeout(back, 700)))
  }
  const up = () => finish(false)
  const cancel = () => finish(true)
  el.addEventListener('pointermove', move)
  el.addEventListener('pointerup', up)
  el.addEventListener('pointercancel', cancel)
}

// ---- 역마다 작은 실물 ----
const WHYS = [
  { q: '왜 equals가 아니에요?', a: 'DB에는 해시만 있어요.' },
  { q: '왜 해시로 둬요?', a: 'DB가 새도 비밀번호는 안 보여요.' },
]
const asked = ref(1)
const shownWhys = computed(() =>
  at.value.low ? WHYS.slice(asked.value - 1, asked.value) : WHYS.slice(0, asked.value),
)
const GUESSES = ['AuthService', 'StudyService']
const guess = ref(-1)
const guessNote = computed(() =>
  guess.value < 0
    ? '다음은 어디로 갈까요?'
    : guess.value === 0
      ? '맞아요. 이어졌어요'
      : '한 번 더 볼까요?',
)
const guessPath = computed(
  () => ['M110 4C110 24 55 16 55 38', 'M110 4C110 24 165 16 165 38'][guess.value] ?? 'M110 4V34',
)
const WAVE = [18, 32, 44, 26, 48, 34, 22, 38]
const talk = ref('said')
let talkTimer = 0
function say() {
  clearTimeout(talkTimer)
  if (frozen.value) {
    talk.value = 'said'
    return
  }
  talk.value = 'speaking'
  talkTimer = setTimeout(() => (talk.value = 'said'), 1700)
}

let observer = null
onMounted(() => {
  measure()
  document.fonts?.ready?.then(measure)
  window.addEventListener('resize', measure)
  if (typeof ResizeObserver === 'function') {
    observer = new ResizeObserver(measure)
    observer.observe(root.value)
    if (word.value) observer.observe(word.value)
  }
  nudgeTimer = setTimeout(nudge, 3600)
})
onBeforeUnmount(() => {
  observer?.disconnect()
  window.removeEventListener('resize', measure)
  cancelAnimationFrame(raf)
  for (const t of [backTimer, nudgeTimer, talkTimer]) clearTimeout(t)
})
</script>

<template>
  <section
    ref="root"
    aria-labelledby="landing-title"
    class="way-hero relative overflow-hidden bg-bg text-text"
    :class="{ still: frozen }"
    :style="{ height: rem(at.tall) }"
    data-role="way-hero"
    :data-layout="at.narrow ? 'column' : 'line'"
  >
    <svg
      class="pointer-events-none absolute top-0 left-0"
      :viewBox="`0 0 ${at.W} ${at.tall}`"
      :style="{ width: rem(at.W), height: rem(at.tall) }"
      fill="none"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <path
        :d="mark"
        pathLength="1"
        class="draw"
        :class="pull > 0.6 ? 'stroke-way' : 'stroke-evidence'"
        :stroke-width="20 * at.k"
      />
      <path
        :d="at.way"
        pathLength="1"
        class="draw draw-way stroke-way"
        :stroke-width="at.wayWidth"
      />
      <path
        v-if="pull > 0"
        :d="at.way"
        pathLength="1"
        class="stroke-ink"
        :stroke-width="at.wayWidth"
        :stroke-dasharray="`${pull} 2`"
      />
      <circle
        v-for="s in at.stops"
        :key="s.key"
        :cx="s.cx"
        :cy="s.cy"
        :r="at.narrow ? 11 : 14"
        class="fill-surface"
        :class="pull > 0 && pull >= s.ratio ? 'stroke-ink' : 'stroke-way'"
        stroke-width="6"
      />
    </svg>

    <h1
      id="landing-title"
      class="absolute m-0 leading-[1.2] font-black tracking-[-0.02em] whitespace-nowrap"
      :style="at.title"
    >
      <span ref="word" class="inline-block">왜 이 코드</span><span class="sr-only">?</span>
    </h1>
    <!-- 큰 물음표 손잡이 (장식: 하는 일이 없어 보조 기술에는 알리지 않는다) -->
    <div
      class="absolute z-3 cursor-grab touch-pan-y active:cursor-grabbing"
      :style="at.tug"
      aria-hidden="true"
      data-role="hero-mark"
      @pointerdown="onTug"
    />

    <div
      class="absolute"
      :class="
        at.low ? 'flex flex-wrap items-center gap-x-5 gap-y-2' : 'flex flex-col items-start gap-3.5'
      "
      :style="at.copy"
      data-role="hero-copy"
    >
      <!-- 이름의 두 뜻: 왜 이 코드? + 코드의 길(way) -->
      <p
        v-if="!at.low"
        class="m-0 font-num text-sm text-text-muted max-[360px]:hidden"
        data-role="hero-way"
      >
        <b class="font-black text-text">Way</b>Code, 코드가 지나가는 길
      </p>
      <p
        class="m-0 leading-snug font-bold tracking-[-0.02em] break-keep"
        :class="at.narrow ? 'text-lg' : at.low ? 'w-full text-lg' : 'text-[1.5rem]'"
        data-role="tagline"
      >
        {{ TAGLINE }}
      </p>
      <BaseButton
        :to="SIGNUP_TO"
        class="text-lg"
        :class="at.narrow ? 'min-h-15 w-full max-w-md' : at.low ? 'min-h-14 px-7' : 'min-h-16 px-8'"
        data-action="hero-signup"
      >
        내 코드 길 찾으러 가기 <ArrowRight class="size-6 max-[380px]:hidden" aria-hidden="true" />
      </BaseButton>
      <div class="flex flex-wrap gap-x-6">
        <button
          type="button"
          class="min-h-11 cursor-pointer font-semibold text-text underline underline-offset-[5px] hover:text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          data-action="show-sample"
          @click="emit('show-sample')"
        >
          샘플 흐름 따라가 보기
        </button>
        <RouterLink
          to="/samples"
          class="inline-flex min-h-11 items-center font-semibold text-text underline underline-offset-[5px] hover:text-primary"
          data-action="hero-samples"
          >샘플 분석 둘러보기</RouterLink
        >
      </div>
      <p
        v-if="inviteRequired"
        class="m-0 text-sm break-keep text-text-muted"
        data-role="invite-note"
      >
        {{ INVITE_NOTE }}
      </p>
    </div>

    <div
      v-for="(s, i) in at.stops"
      :key="s.key"
      role="group"
      :aria-labelledby="`landing-stop-${s.key}`"
      :data-stop="s.key"
    >
      <div class="absolute" :style="s.cap">
        <h2 :id="`landing-stop-${s.key}`" class="m-0 text-xl leading-tight font-black">
          {{ s.title }}
        </h2>
        <p class="m-0 text-sm whitespace-nowrap text-text-muted">{{ s.sub }}</p>
      </div>
      <div
        class="rise absolute flex flex-col gap-3.5"
        :class="at.narrow ? 'justify-start' : 'justify-end'"
        :style="{ ...s.box, animationDelay: `${at.narrow ? 0.1 : 0.1 + i * 0.12}s` }"
      >
        <div v-if="s.key === 'map'" class="min-h-0 flex-1">
          <LandingSlabs :still="frozen" />
        </div>

        <template v-else-if="s.key === 'why'">
          <pre
            class="m-0 shrink-0 overflow-hidden rounded-[1.1rem] bg-night font-mono text-xs text-night-text lg:text-sm"
            :class="at.low ? 'py-2.5 leading-[1.7]' : 'py-4 leading-[2.1]'"
          ><span class="block px-4.5 opacity-65">if (!passwordEncoder</span><span class="block bg-way/35 px-4.5">    .<b>matches</b>(…)) {</span><span class="block px-4.5 opacity-65">  throw … 401</span></pre>
          <ul class="m-0 flex list-none flex-col p-0" aria-live="polite">
            <li v-for="w in shownWhys" :key="w.q" class="relative motion-drop pb-3 ps-8.5">
              <span class="absolute top-2 bottom-0 left-2 w-1.5 bg-primary" aria-hidden="true" />
              <span
                class="absolute top-0.5 left-0 size-5.5 rounded-full border-[5px] border-primary bg-surface"
                aria-hidden="true"
              />
              <strong class="block text-base leading-snug text-primary">{{ w.q }}</strong>
              <span class="text-base leading-snug break-keep">{{ w.a }}</span>
            </li>
          </ul>
          <button
            type="button"
            class="min-h-12 shrink-0 cursor-pointer self-start rounded-full bg-primary px-5.5 text-base font-bold whitespace-nowrap text-on-solid hover:bg-primary/90 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            data-action="hero-why"
            @click="asked = asked === 1 ? 2 : 1"
          >
            {{ asked === 1 ? '왜? 한 번 더' : '처음부터' }}
          </button>
        </template>

        <div v-else-if="s.key === 'check'" class="flex flex-col">
          <pre
            class="m-0 overflow-hidden rounded-[1.1rem] bg-night px-4.5 py-3.5 font-mono text-xs leading-[1.7] text-night-text lg:text-sm"
          >
return authService
  .login(request);</pre>
          <svg
            viewBox="0 0 220 40"
            preserveAspectRatio="none"
            class="h-10 w-full"
            fill="none"
            stroke-width="7"
            stroke-linecap="round"
            aria-hidden="true"
            focusable="false"
          >
            <path
              :d="guessPath"
              vector-effect="non-scaling-stroke"
              :stroke-dasharray="guess < 0 ? '1 12' : null"
              :class="guess < 0 ? 'stroke-rail' : guess ? 'stroke-evidence' : 'stroke-way'"
            />
          </svg>
          <div class="grid grid-cols-2 gap-2">
            <button
              v-for="(g, n) in GUESSES"
              :key="g"
              type="button"
              class="min-h-13 min-w-0 cursor-pointer truncate rounded-full border-4 px-0 text-xs font-bold tracking-tight min-[1400px]:text-sm max-[1099px]:text-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
              :class="
                guess !== n
                  ? 'border-transparent bg-surface hover:bg-primary-soft'
                  : n
                    ? 'border-primary bg-surface'
                    : 'border-way bg-way-soft'
              "
              :aria-pressed="guess === n ? 'true' : 'false'"
              :data-guess="g"
              @click="guess = n"
            >
              {{ g }}
            </button>
          </div>
          <p class="m-0 mt-2.5 font-semibold" role="status" data-role="hero-guess">
            {{ guessNote }}
          </p>
        </div>

        <template v-else>
          <p
            class="m-0 text-[1.65rem] leading-tight font-black tracking-[-0.04em] break-keep text-primary"
          >
            왜 equals가 아니라 matches예요?
          </p>
          <p v-if="talk === 'said'" class="m-0 motion-drop text-base break-keep">
            “DB에는 해시만 있어서, 글자를 그대로 비교하면 늘 달라요.”
          </p>
          <div class="flex items-center gap-3.5">
            <button
              type="button"
              class="grid size-16 shrink-0 cursor-pointer place-items-center rounded-full bg-way text-on-way hover:bg-way-pressed focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
              aria-label="예시 답 다시 보기"
              data-action="hero-say"
              @click="say"
            >
              <Mic class="size-7.5" aria-hidden="true" />
            </button>
            <span
              v-if="talk === 'speaking'"
              class="flex h-12 items-center gap-1.5"
              aria-hidden="true"
            >
              <span
                v-for="(h, n) in WAVE"
                :key="n"
                class="voice w-1.75 rounded-full bg-way"
                :style="{ height: rem(h), animationDelay: `${n * -0.13}s` }"
              />
            </span>
            <span
              v-else
              class="motion-drop rounded-full bg-way-soft px-3.5 py-1.5 text-sm font-semibold"
              >근거 있음</span
            >
          </div>
        </template>
      </div>
    </div>
  </section>
</template>

<style scoped>
/* 길 그리기·실물 떠오름 한 번 (토큰 클래스로 못 그리는 키프레임, frontend/CLAUDE.md 예외) */
.draw {
  stroke-dasharray: 1;
  animation: hero-draw 0.7s cubic-bezier(0.5, 0, 0.2, 1) both;
}
.draw-way {
  animation-duration: 2.4s;
  animation-delay: 0.5s;
  animation-timing-function: cubic-bezier(0.4, 0, 0.3, 1);
}
.rise {
  animation: hero-rise 0.55s cubic-bezier(0.16, 1, 0.3, 1) both;
}
.voice {
  animation: hero-voice 0.42s ease-in-out 4 alternate;
}
@keyframes hero-draw {
  from {
    stroke-dashoffset: 1;
  }
  to {
    stroke-dashoffset: 0;
  }
}
@keyframes hero-rise {
  from {
    clip-path: inset(100% 0 0 0);
  }
  to {
    clip-path: inset(-20px);
  }
}
@keyframes hero-voice {
  from {
    transform: scaleY(0.25);
  }
  to {
    transform: scaleY(1);
  }
}
.still .draw,
.still .rise,
.still .voice {
  animation: none;
}
@media (prefers-reduced-motion: reduce) {
  .draw,
  .rise,
  .voice {
    animation: none;
  }
}
</style>
