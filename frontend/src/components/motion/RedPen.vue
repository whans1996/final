<script>
/** 변형별 그리는 시간(ms). 다 그린 뒤에 무언가를 하는 쪽(복습 계획의 밀린 항목 빼기)이 같은 값을 쓴다 */
export const PEN_MS = { circle: 600, strike: 400, underline: 400, slash: 300 }
</script>

<script setup>
// 빨간 펜 (NU-1b AC-B8, 시안 Q-Rules 04 "채점 표시"). 감싼 글 위에 동그라미(circle)·가운데 줄(strike)·밑줄(underline)·사선(slash)을
// play가 true가 될 때 0.3~0.6초에 그린다. 색은 text-pen(첨삭·오답), 정답 쓰임은 tone="ok"(text-ok).
// 색만으로 구분하지 않는다: 쓰는 쪽은 ○·／ 글자를 함께 두거나 label(화면 읽기용 글)을 준다. 획 SVG는 aria-hidden이다.
// 동작 줄이기거나 instant(처음부터 다 그려져 있어야 하는 표시, 예: 처음 불러올 때 이미 DONE인 복습 항목)면 play일 때 끝 상태(다 그린 획)로
// 바로 보인다. label은 play일 때만 읽힌다(채점 전에 답이 들리지 않게).
// 그리는 방법은 둘이다 (NU-1f 화면 점검):
// - circle·slash: pathLength="1" + dashoffset 선 그리기(vn-draw). 짧은 글(보기 기호·단어)만 감싸서 괜찮다
// - strike·underline: 선은 늘 다 그려 두고 겉 상자를 왼→오로 잘라 펼친다(vn-wipe). non-scaling-stroke에서는 dash가 화면 좌표로
//   계산돼(단위 1 ≈ 100px) 600px 문장 위 줄이 100px마다 끊겨 보였다 (Chrome)
// 동그라미·사선은 글 밖으로 조금 나가므로 짧은 글에 감싼다. 화면 폭을 다 쓰는 행을 감싸면 가로 스크롤이 생길 수 있다.
import { computed } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  variant: {
    type: String,
    default: 'circle',
    validator: (v) => ['circle', 'strike', 'underline', 'slash'].includes(v),
  },
  play: { type: Boolean, default: false },
  /** 움직이지 않고 끝 상태로 (동작 줄이기와 같은 갈래) */
  instant: { type: Boolean, default: false },
  tone: { type: String, default: 'pen', validator: (v) => ['pen', 'ok'].includes(v) },
  // 화면 읽기용 글 (예: "틀림", "정답"). 보이는 ○·／ 글자가 없으면 꼭 준다
  label: { type: String, default: '' },
})

// 0 0 100 100 상자 위의 손으로 그은 획. preserveAspectRatio="none" + non-scaling-stroke라 글 폭에 맞춰 늘어나도 굵기가 같다
const PATHS = {
  // UX-1 (AU-1 AC51): 손그림 동그라미 대신 반듯한 둥근 테두리 (흔들린 획이 장난스럽고 글을 가렸다)
  circle: 'M50 4H86C92 4 96 8 96 14V86C96 92 92 96 86 96H14C8 96 4 92 4 86V14C4 8 8 4 14 4H50',
  strike: 'M0 56C30 52 66 54 100 49',
  underline: 'M0 95C32 91 66 93 100 96',
  slash: 'M88 6L14 94',
}
// 동그라미·사선은 글 밖으로 조금 나간다
const OVERFLOW = {
  circle: 'inset-x-[-6%] inset-y-[-16%]',
  slash: 'inset-x-[-6%] inset-y-[-10%]',
  strike: 'inset-0',
  underline: 'inset-x-0 top-0 bottom-[-12%]',
}
// 와이프 시작 상태 (main.css vn-wipe의 from과 같다). 위아래·왼쪽은 획 굵기·둥근 끝이 잘리지 않게 넉넉히 연다
const WIPE_HIDDEN = 'inset(-50% calc(100% + 4px) -50% -4px)'

const reduced = useReducedMotion()
const wipes = computed(() => props.variant === 'strike' || props.variant === 'underline')
const still = computed(() => reduced.value || props.instant)
const ms = computed(() => PEN_MS[props.variant])

/** circle·slash 획의 dash 상태 */
const strokeStyle = computed(() => {
  if (wipes.value) return null
  if (!props.play) return { strokeDasharray: 1, strokeDashoffset: 1 }
  if (still.value) return { strokeDasharray: 1, strokeDashoffset: 0 }
  return {
    strokeDasharray: 1,
    strokeDashoffset: 0,
    animation: `vn-draw ${ms.value}ms var(--vn-ease) both`,
  }
})

/** strike·underline 겉 상자의 잘라 펼치기 상태 */
const wipeStyle = computed(() => {
  if (!wipes.value) return null
  if (!props.play) return { clipPath: WIPE_HIDDEN }
  if (still.value) return null
  return { animation: `vn-wipe ${ms.value}ms var(--vn-ease) both` }
})
</script>

<template>
  <span class="relative inline-block" :data-variant="variant">
    <slot />
    <!-- 채점 전에 답이 먼저 들리지 않게 그릴 때(play)만 읽는다 -->
    <span v-if="label && play" class="sr-only">{{ label }}</span>
    <!-- SVG는 대체 요소라 absolute + inset만으로 늘어나지 않는다 → 늘어나는 span 안에 size-full로 둔다 -->
    <span
      class="pointer-events-none absolute"
      :class="OVERFLOW[variant]"
      :style="wipeStyle"
      :data-role="wipes ? 'pen-wipe' : undefined"
      aria-hidden="true"
    >
      <svg
        viewBox="0 0 100 100"
        preserveAspectRatio="none"
        class="block size-full overflow-visible"
        :class="tone === 'ok' ? 'text-ok' : 'text-pen'"
        aria-hidden="true"
        focusable="false"
      >
        <path
          data-role="pen-stroke"
          :d="PATHS[variant]"
          pathLength="1"
          fill="none"
          stroke="currentColor"
          stroke-width="2.5"
          stroke-linecap="round"
          stroke-linejoin="round"
          vector-effect="non-scaling-stroke"
          :style="strokeStyle"
        />
      </svg>
    </span>
  </span>
</template>
