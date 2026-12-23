<script setup>
// UX-18 첫 화면 (시안 land): "왜?" 문제 하나를 바로 푼다. 답은 갈림길이고, 맞는 답은 옆의 큰 길로 이어진다.
// 맞히면 길이 이어지고 캐릭터가 표지판까지 걸어가 물음표 → 느낌표로 펴진다(? 표지판도 !로). 틀리면 고개를 숙이고 힌트를 말한다.
// 걸은 길은 아스팔트, 남은 길은 옅은 회색(way.css). 어두운 화면이면 가로등과 별이 켜진다.
// 동작 줄이기·still(?motion=off)이면 걷지 않고 끝 모습으로 바로 바뀐다. 기록은 남기지 않고 서버도 부르지 않는다.
// 시연이 기다리는 값: 루트 data-state = ask(고르기 전) · miss(틀림) · walk(걷는 중) · hit(느낌표가 됨)
import { computed, onBeforeUnmount, onMounted, ref, useTemplateRef } from 'vue'
import { Check, X } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import WaySign from '@/components/way/WaySign.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { TAGLINE } from '@/utils/tagline'
import { fetchSignupOptions } from '@/api/auth'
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

const ANSWERS = [
  { key: 'slow', text: 'equals가 더 느려서' },
  { key: 'hash', text: 'DB에는 해시만 있어서', right: true },
]
const picked = ref(null)
const state = ref('ask')
const man = useTemplateRef('man')

// ---- 자리 (px): 길 위 캐릭터의 시작·끝과 표지판 ----
const stage = useTemplateRef('stage')
const width = ref(525)
const wide = ref(true)
const step = ref(0) // 0 = 출발, 1 = 표지판 앞
let observer = null
let alive = true
function measure() {
  width.value = stage.value?.clientWidth || 525
  wide.value = (window.innerWidth || 1440) >= 1024
}
onMounted(() => {
  measure()
  window.addEventListener('resize', measure)
  if (typeof ResizeObserver === 'function') {
    observer = new ResizeObserver(measure)
    observer.observe(stage.value)
  }
})
onBeforeUnmount(() => {
  alive = false
  observer?.disconnect()
  window.removeEventListener('resize', measure)
})
const at = computed(() => {
  const w = width.value
  const size = Math.round(wide.value ? Math.min(430, w * 0.74) : Math.min(260, w * 0.6))
  const half = size / 3
  const start = wide.value ? half + 10 : Math.max(half, w * 0.27)
  const sign = wide.value ? w + 6 : w - 26
  const end = sign - size * 0.36
  return { size, half, start, sign, end, x: start + (end - start) * step.value }
})
const bubbleStyle = computed(() => {
  const { x, size, half } = at.value
  const bottom = `${size * (state.value === 'hit' ? 0.66 : 0.7)}px`
  // 걷고 나면 지나온 왼쪽이 비므로 말풍선이 그쪽으로 옮겨 간다
  return state.value === 'hit'
    ? { bottom, right: `calc(100% - ${x - size * 0.17}px)`, maxWidth: `${x - size * 0.17}px` }
    : {
        bottom,
        left: `${x + half * 0.92}px`,
        maxWidth: `${Math.max(150, width.value - x - half * 0.92 + (wide.value ? 40 : 0))}px`,
      }
})

async function answer(item) {
  if (state.value === 'walk' || state.value === 'hit') return
  picked.value = item.key
  if (!item.right) {
    state.value = 'miss'
    man.value?.wrong()
    return
  }
  if (!frozen.value) {
    state.value = 'walk'
    const px = at.value.end - at.value.start
    await man.value?.walk(
      (k) => {
        if (alive) step.value = k
      },
      Math.min(2200, 600 + px * 4.5),
      (px * 270) / at.value.size,
    )
    if (!alive) return
  }
  step.value = 1
  state.value = 'hit'
  man.value?.done({ stay: true })
}
const DASH = 'absolute inset-x-0 top-1/2 h-1.5 -translate-y-1/2 bg-size-[34px_6px]'
</script>

<template>
  <section
    aria-labelledby="landing-title"
    class="mx-auto w-full max-w-[74rem] px-5 pt-7 sm:px-8 lg:pt-10"
    data-role="way-hero"
    :data-state="state"
  >
    <div class="grid gap-x-10 lg:grid-cols-[minmax(0,1.04fr)_minmax(0,1fr)]">
      <div class="flex min-w-0 flex-col">
        <h1
          id="landing-title"
          class="m-0 text-[clamp(2.125rem,9.2vw,3.75rem)] leading-[1.18] font-black tracking-[-0.035em] break-keep lg:text-[clamp(3rem,4.2vw,3.75rem)]"
        >
          AI가 쓴 코드,<br />왜 이 코드일까?
        </h1>
        <p class="m-0 mt-2.5 text-base break-keep text-text-muted" data-role="tagline">
          {{ TAGLINE }}
        </p>
        <div class="mt-5 rounded-md bg-night py-3 font-mono text-sm text-night-text">
          <p class="m-0 flex flex-wrap items-center justify-between gap-2 px-4 pb-2 text-xs">
            <span class="text-night-muted">AuthService.java:43</span>
            <span
              class="inline-flex items-center gap-1 rounded-[8px] bg-success-soft px-2 font-sans font-semibold text-success"
              ><Check class="size-4" stroke-width="3" aria-hidden="true" />코드에서 확인</span
            >
          </p>
          <pre
            class="m-0 flex gap-3 border-s-[5px] border-way bg-highlight-line px-3 py-1.5 font-mono leading-relaxed"
          ><span class="text-night-muted" aria-hidden="true">43</span><code class="min-w-0 whitespace-pre-wrap"><span class="font-bold text-primary">if</span> (!passwordEncoder
      .<b>matches</b>(…)) {</code></pre>
        </div>
        <h2 id="landing-question" class="m-0 mt-5 text-lg leading-snug font-bold break-keep">
          비밀번호를 equals로 비교하면 안 되는 까닭은?
        </h2>
        <div
          class="way-fork relative z-2 mt-4"
          role="group"
          aria-labelledby="landing-question"
          data-role="hero-quiz"
        >
          <button
            v-for="a in ANSWERS"
            :key="a.key"
            type="button"
            class="press flex min-h-15.5 cursor-pointer items-center justify-between gap-3 rounded-md border-0 px-4.5 py-2.5 text-start text-base font-bold text-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            :class="
              picked !== a.key
                ? 'bg-surface [--edge:var(--vn-card-line)] [--line:var(--vn-card-line)] hover:bg-code-bg'
                : a.right
                  ? 'bg-success-soft [--edge:var(--vn-success)] [--line:var(--vn-success)]'
                  : 'bg-danger-soft [--edge:var(--vn-danger)] [--line:var(--vn-danger)]'
            "
            :aria-pressed="picked === a.key ? 'true' : 'false'"
            :data-answer="a.right ? 'right' : 'wrong'"
            @click="answer(a)"
          >
            {{ a.text }}
            <component
              :is="a.right ? Check : X"
              v-if="picked === a.key"
              class="size-6 shrink-0"
              :class="a.right ? 'text-success' : 'text-danger'"
              stroke-width="3"
              aria-hidden="true"
            />
          </button>
        </div>
      </div>

      <!-- 길: 넓으면 맞는 답 옆에서 시작해 화면 오른쪽 끝까지, 좁으면 답 아래를 가로지른다 -->
      <div
        ref="stage"
        class="relative min-h-[21rem] sm:min-h-[24rem] lg:min-h-0"
        data-role="hero-stage"
      >
        <svg
          v-if="wide"
          class="pointer-events-none absolute inset-0 size-full overflow-visible"
          aria-hidden="true"
          focusable="false"
        >
          <g class="way-night">
            <circle
              v-for="[x, y, r] in [
                [6, 9, 2],
                [22, 3, 1.6],
                [41, 12, 2.4],
                [63, 4, 1.8],
                [84, 14, 2.2],
                [104, 6, 1.7],
                [117, 18, 2.2],
              ]"
              :key="x"
              :cx="`${x}%`"
              :cy="`${y}%`"
              :r="r"
              class="fill-(--lamp-light)"
            />
          </g>
        </svg>
        <div
          class="absolute right-[-100vw] bottom-8 h-11 rounded-full bg-(--road-next) shadow-[inset_0_0_0_3px_var(--road-next-edge)] lg:bottom-[0.9rem]"
          :class="wide ? 'left-0' : 'left-[-100vw]'"
          aria-hidden="true"
        >
          <span
            :class="DASH"
            class="bg-[linear-gradient(90deg,var(--road-next-line)_53%,transparent_0)]"
          />
        </div>
        <!-- 지나온 길: 맞히면 답과 이어진다 -->
        <div
          class="absolute bottom-8 h-11 overflow-hidden rounded-e-full bg-(--road) shadow-[0_6px_0_var(--road-dark)] transition-[left] duration-300 motion-reduce:transition-none lg:bottom-[0.9rem]"
          :class="wide ? (state === 'walk' || state === 'hit' ? '' : 'rounded-s-full') : ''"
          :style="{
            left: wide ? (state === 'walk' || state === 'hit' ? '-3.25rem' : '0') : '-100vw',
            right: `calc(100% - ${at.x + at.half * 0.5}px)`,
          }"
          aria-hidden="true"
          data-role="hero-road"
        >
          <span
            :class="DASH"
            class="bg-[linear-gradient(90deg,var(--road-line)_53%,transparent_0)]"
          />
        </div>
        <!-- 표지판: 답을 알면 ! -->
        <div
          class="absolute bottom-19 -translate-x-1/2 lg:bottom-14.5"
          :style="{ left: `${at.sign}px` }"
          aria-hidden="true"
          data-role="hero-sign"
        >
          <span
            class="absolute -bottom-3 left-1/2 h-14 w-2 -translate-x-1/2 rounded-full bg-(--road-post)"
          />
          <WaySign
            :key="state === 'hit' ? 'known' : 'why'"
            class="relative mb-9"
            :class="{ 'way-pop': state === 'hit' }"
            :known="state === 'hit'"
            :size="wide ? 76 : 56"
          />
        </div>
        <div
          class="pointer-events-none absolute bottom-13.5 z-1 -translate-x-1/2 translate-y-[3.7%] lg:bottom-9"
          :style="{ left: `${at.x}px` }"
        >
          <WayBuddy ref="man" :size="at.size" :still="still" />
        </div>
        <div
          class="absolute z-2 mb-13.5 lg:mb-9"
          :style="bubbleStyle"
          role="status"
          data-role="hero-say"
        >
          <p
            v-if="state !== 'walk'"
            :key="state"
            class="way-pop m-0 bg-primary px-4 py-3 text-base leading-snug font-bold break-keep text-on-solid"
            :class="
              state === 'hit'
                ? 'rounded-[18px_18px_5px_18px] [transform-origin:100%_100%]'
                : 'rounded-[18px_18px_18px_5px]'
            "
          >
            <template v-if="state === 'ask'">하나 골라 봐요</template>
            <template v-else-if="state === 'miss'"
              >빠르기는 비슷해요. DB에 무엇이 있을까요?</template
            >
            <template v-else
              >왜?에 처음 답했어요!
              <span class="mt-1 block font-medium"
                >DB에는 해시만 있어서, 글자를 그대로 비교하면 늘 달라요.</span
              ></template
            >
          </p>
        </div>
      </div>
    </div>

    <div class="mt-7 flex flex-col items-center gap-3 lg:mt-9" data-role="hero-copy">
      <div class="flex w-full flex-wrap items-center justify-center gap-3">
        <BaseButton
          :to="SIGNUP_TO"
          class="min-h-15 px-8 text-lg max-sm:w-full"
          data-action="hero-signup"
          >내 코드로 해 보기</BaseButton
        >
        <BaseButton
          to="/samples"
          variant="secondary"
          class="min-h-15 px-8 text-lg max-sm:w-full"
          data-action="hero-samples"
          >샘플 둘러보기</BaseButton
        >
      </div>
      <button
        type="button"
        class="min-h-11 cursor-pointer rounded-sm border-0 bg-transparent px-3 text-sm font-semibold text-primary underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
        data-action="show-sample"
        @click="emit('show-sample')"
      >
        샘플 흐름 따라가 보기
      </button>
      <p
        v-if="inviteRequired"
        class="m-0 text-center text-sm break-keep text-text-muted"
        data-role="invite-note"
      >
        {{ INVITE_NOTE }}
      </p>
    </div>
  </section>
</template>
