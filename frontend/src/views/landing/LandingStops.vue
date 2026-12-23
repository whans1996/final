<script setup>
// UX-18 첫 화면의 네 역 (시안 land): 지도 → 왜? → 확인 → 면접. 역마다 눌러 볼 수 있는 작은 실물이 있고, 해 보면 길가의 ? 표지판이 !로 바뀐다.
// 넓으면 길 조각이 왼쪽·오른쪽을 오가고, 좁으면 표지판만 제목 옆에 선다. 예시 글은 고정이고 서버를 부르지 않는다.
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { Check, Mic, X } from 'lucide-vue-next'
import WaySign from '@/components/way/WaySign.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({ still: { type: Boolean, default: false } })
const reduced = useReducedMotion()
const frozen = computed(() => reduced.value || props.still)

const STOPS = [
  { key: 'map', title: '지도', sub: '요청이 지나는 길을 봐요' },
  { key: 'why', title: '왜?', sub: '모르는 줄을 눌러 까닭을 들어요' },
  { key: 'check', title: '확인', sub: '직접 골라 보며 익혀요' },
  { key: 'talk', title: '면접', sub: '내 코드를 근거로 답해요' },
]
const known = reactive({ map: false, why: false, check: false, talk: false })

// ---- 지도: 로그인 요청이 지나는 네 구역 ----
const ZONES = [
  { name: '화면', does: '로그인 버튼을 누르면 요청이 떠나요', tone: 'bg-(--zone-1)' },
  { name: '입구', does: '요청을 받아 서비스로 넘겨요', tone: 'bg-(--zone-2)' },
  { name: '처리', does: '비밀번호가 맞는지 비교해요', tone: 'bg-(--zone-3)' },
  { name: '저장', does: 'DB에서 회원을 찾아 와요', tone: 'bg-(--zone-4)' },
]
const zone = ref(-1)
function openZone(i) {
  zone.value = i
  known.map = true
}

// ---- 왜?: 누를 때마다 한 번 더 묻는다 ----
const WHYS = [
  { q: '왜 equals가 아니에요?', a: 'DB에는 해시만 있어요. 글자를 그대로 비교하면 늘 달라요.' },
  { q: '왜 해시로 둬요?', a: 'DB가 새도 비밀번호는 안 보여요.' },
]
const asked = ref(0)
function askWhy() {
  asked.value = asked.value < WHYS.length ? asked.value + 1 : 0
  if (asked.value) known.why = true
}

// ---- 확인 ----
const GUESSES = [
  { key: 'throw', text: '401 오류를 던진다', right: true },
  { key: 'empty', text: '빈 값을 반환한다' },
]
const guess = ref(null)
const guessNote = computed(() =>
  guess.value === null
    ? '하나 골라 봐요'
    : guess.value === 'throw'
      ? '맞아요. 44번째 줄이 LOGIN_FAILED를 던져요'
      : '한 번 더 볼까요? 44번째 줄에 throw가 있어요',
)
function pick(g) {
  guess.value = g.key
  if (g.right) known.check = true
}

// ---- 면접: 답을 말하는 모습 ----
const WAVE = [18, 32, 44, 26, 48, 34, 22, 38]
const talk = ref('said')
let talkTimer = 0
function say() {
  clearTimeout(talkTimer)
  known.talk = true
  if (frozen.value) {
    talk.value = 'said'
    return
  }
  talk.value = 'speaking'
  talkTimer = setTimeout(() => (talk.value = 'said'), 1700)
}
onBeforeUnmount(() => clearTimeout(talkTimer))

const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary'
</script>

<template>
  <div class="flex flex-col gap-12 lg:gap-7" data-role="way-stops">
    <section
      v-for="(s, i) in STOPS"
      :key="s.key"
      class="flex flex-col gap-4 lg:items-center lg:gap-11"
      :class="i % 2 ? 'lg:flex-row-reverse' : 'lg:flex-row'"
      :aria-labelledby="`landing-stop-${s.key}`"
      :data-stop="s.key"
      :data-known="known[s.key] ? 'true' : 'false'"
    >
      <!-- 넓은 화면의 길 조각 -->
      <div
        class="relative hidden min-h-50 w-24 shrink-0 place-items-center self-stretch rounded-[22px] bg-(--road) lg:grid"
        aria-hidden="true"
      >
        <span
          class="absolute inset-y-3 left-1/2 w-1.5 -translate-x-1/2 bg-[linear-gradient(var(--road-line)_53%,transparent_0)] bg-size-[6px_27px]"
        />
        <WaySign
          :key="String(known[s.key])"
          class="relative"
          :class="{ 'way-pop': known[s.key] }"
          :known="known[s.key]"
          :size="64"
        />
      </div>
      <div class="flex min-w-0 flex-col gap-1.5 lg:flex-1">
        <div class="flex items-center gap-3">
          <WaySign class="lg:hidden" :known="known[s.key]" :size="46" />
          <h2
            :id="`landing-stop-${s.key}`"
            class="m-0 text-xl leading-tight font-black tracking-[-0.03em]"
          >
            {{ s.title }}
          </h2>
        </div>
        <p class="m-0 text-base break-keep">{{ s.sub }}</p>
      </div>

      <div class="min-w-0 lg:flex-[1.35]">
        <template v-if="s.key === 'map'">
          <div class="grid grid-cols-4 gap-2" role="group" aria-label="로그인 요청이 지나는 구역">
            <button
              v-for="(z, n) in ZONES"
              :key="z.name"
              type="button"
              class="press flex min-h-18 cursor-pointer items-center justify-center rounded-sm border-0 px-1 text-base font-bold text-text"
              :class="[
                z.tone,
                focusRing,
                zone === n
                  ? '[--edge:var(--vn-way)] [--line:var(--vn-way)]'
                  : '[--edge:var(--vn-edge)]',
              ]"
              :aria-pressed="zone === n ? 'true' : 'false'"
              data-action="stop-zone"
              @click="openZone(n)"
            >
              {{ z.name }}
            </button>
          </div>
          <p class="m-0 mt-3 text-base break-keep" role="status" data-role="stop-zone-note">
            {{ zone < 0 ? '로그인 요청이 이 순서로 지나요. 하나 눌러 봐요' : ZONES[zone].does }}
          </p>
        </template>

        <template v-else-if="s.key === 'why'">
          <div class="rounded-md bg-night py-3 font-mono text-sm text-night-text">
            <p class="m-0 px-4 pb-2 text-xs text-night-muted">AuthService.java:43</p>
            <div
              class="flex items-center gap-3 border-s-[5px] border-way bg-highlight-line px-3 py-1.5"
            >
              <pre
                class="m-0 min-w-0 flex-1 font-mono leading-relaxed whitespace-pre-wrap"
              ><span class="font-bold text-primary">if</span> (!passwordEncoder
      .<b>matches</b>(…)) {</pre>
              <button
                type="button"
                class="min-h-11 shrink-0 cursor-pointer rounded-[15px_15px_15px_4px] border-0 bg-primary px-3.5 font-sans text-sm font-bold whitespace-nowrap text-on-solid hover:bg-primary-pressed"
                :class="focusRing"
                data-action="hero-why"
                @click="askWhy"
              >
                {{ ['왜?', '왜? 한 번 더', '처음부터'][asked] }}
              </button>
            </div>
            <ul
              class="m-0 flex list-none flex-col gap-2 p-0 px-4 font-sans"
              :class="{ 'py-3': asked }"
              aria-live="polite"
            >
              <li
                v-for="w in WHYS.slice(0, asked)"
                :key="w.q"
                class="way-pop rounded-sm bg-primary px-4 py-3 text-sm break-keep text-on-solid"
              >
                <strong class="block font-bold">{{ w.q }}</strong>
                {{ w.a }}
              </li>
            </ul>
            <pre
              class="m-0 px-4.5 pt-1 font-mono leading-loose"
            >  <span class="font-bold text-primary">throw</span> … LOGIN_FAILED;
}</pre>
          </div>
        </template>

        <template v-else-if="s.key === 'check'">
          <p id="landing-guess" class="m-0 mb-3 text-base font-bold break-keep">
            비밀번호가 다르면 이 코드는 무엇을 할까요?
          </p>
          <div class="way-fork" role="group" aria-labelledby="landing-guess">
            <button
              v-for="g in GUESSES"
              :key="g.key"
              type="button"
              class="press flex min-h-15 cursor-pointer items-center justify-between gap-3 rounded-md border-0 px-4.5 py-2 text-start text-base font-bold text-text"
              :class="[
                focusRing,
                guess !== g.key
                  ? 'bg-surface [--edge:var(--vn-card-line)] [--line:var(--vn-card-line)] hover:bg-code-bg'
                  : g.right
                    ? 'bg-success-soft [--edge:var(--vn-success)] [--line:var(--vn-success)]'
                    : 'bg-danger-soft [--edge:var(--vn-danger)] [--line:var(--vn-danger)]',
              ]"
              :aria-pressed="guess === g.key ? 'true' : 'false'"
              :data-guess="g.key"
              @click="pick(g)"
            >
              {{ g.text }}
              <component
                :is="g.right ? Check : X"
                v-if="guess === g.key"
                class="size-6 shrink-0"
                :class="g.right ? 'text-success' : 'text-danger'"
                stroke-width="3"
                aria-hidden="true"
              />
            </button>
          </div>
          <p class="m-0 mt-3 text-base break-keep" role="status" data-role="hero-guess">
            {{ guessNote }}
          </p>
        </template>

        <div v-else class="flex flex-col gap-2.5">
          <p
            class="m-0 max-w-[86%] self-start rounded-[18px_18px_18px_5px] bg-surface-2 px-4 py-2.5 text-base break-keep"
          >
            왜 matches로 비교했나요?
          </p>
          <div class="flex min-h-24 items-center justify-end gap-3">
            <button
              type="button"
              class="press grid size-14 shrink-0 cursor-pointer place-items-center rounded-full border-0 bg-way text-on-way hover:bg-way-pressed [--edge:var(--vn-way-edge)]"
              :class="focusRing"
              aria-label="예시 답 다시 보기"
              data-action="hero-say"
              @click="say"
            >
              <Mic class="size-6.5" aria-hidden="true" />
            </button>
            <span
              v-if="talk === 'speaking'"
              class="flex h-20 flex-1 items-center justify-center gap-1.5 rounded-[18px_18px_5px_18px] bg-way-soft"
              aria-hidden="true"
              data-role="stop-voice"
            >
              <span
                v-for="(h, n) in WAVE"
                :key="n"
                class="way-voice w-1.75 rounded-full bg-way"
                :style="{ height: `${h / 16}rem`, animationDelay: `${n * -0.13}s` }"
              />
            </span>
            <p
              v-else
              class="way-pop m-0 flex-1 rounded-[18px_18px_5px_18px] bg-way-soft px-4 py-2.5 text-base break-keep"
            >
              DB에는 해시만 있어서요. 43번째 줄에서 확인할 수 있어요.
              <b class="block text-sm text-success">근거 있음</b>
            </p>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<style>
/* 말하는 모양 막대 (토큰 클래스로 못 그리는 키프레임, frontend/CLAUDE.md 예외) */
.way-voice {
  animation: way-voice 0.42s ease-in-out 4 alternate;
}
@keyframes way-voice {
  from {
    transform: scaleY(0.25);
  }
}
@media (prefers-reduced-motion: reduce) {
  .way-voice {
    animation: none;
  }
}
</style>
