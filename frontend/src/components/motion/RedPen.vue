<script setup>
// 빨간 펜 (NU-1b AC-B8, 시안 Q-Rules 04 "채점 표시"). 감싼 글 위에 동그라미(circle)·가운데 줄(strike)·밑줄(underline)·사선(slash)을
// play가 true가 될 때 0.3~0.6초에 그린다. 색은 text-pen(첨삭·오답), 정답 쓰임은 tone="ok"(text-ok).
// 색만으로 구분하지 않는다: 쓰는 쪽은 ○·／ 글자를 함께 두거나 label(화면 읽기용 글)을 준다. 획 SVG는 aria-hidden이다.
// 동작 줄이기면 play일 때 끝 상태(다 그린 획)로 바로 보인다. label은 play일 때만 읽힌다(채점 전에 답이 들리지 않게).
// 동그라미·사선은 글 밖으로 조금 나가므로 짧은 글(보기 기호·단어)에 감싼다. 화면 폭을 다 쓰는 행을 감싸면 가로 스크롤이 생길 수 있다.
import { computed } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  variant: {
    type: String,
    default: 'circle',
    validator: (v) => ['circle', 'strike', 'underline', 'slash'].includes(v),
  },
  play: { type: Boolean, default: false },
  tone: { type: String, default: 'pen', validator: (v) => ['pen', 'ok'].includes(v) },
  // 화면 읽기용 글 (예: "틀림", "정답"). 보이는 ○·／ 글자가 없으면 꼭 준다
  label: { type: String, default: '' },
})

// 0 0 100 100 상자 위의 손으로 그은 획. preserveAspectRatio="none" + non-scaling-stroke라 글 폭에 맞춰 늘어나도 굵기가 같다
const STROKES = {
  circle: {
    d: 'M56 7C84 6 99 28 96 52C93 79 66 95 42 93C17 91 2 70 5 45C8 21 31 6 62 10',
    ms: 600,
  },
  strike: { d: 'M0 56C30 52 66 54 100 49', ms: 400 },
  underline: { d: 'M0 95C32 91 66 93 100 96', ms: 400 },
  slash: { d: 'M88 6L14 94', ms: 300 },
}
// 동그라미·사선은 글 밖으로 조금 나간다
const OVERFLOW = {
  circle: 'inset-x-[-14%] inset-y-[-22%]',
  slash: 'inset-x-[-6%] inset-y-[-10%]',
  strike: 'inset-0',
  underline: 'inset-x-0 top-0 bottom-[-12%]',
}

const reduced = useReducedMotion()
const stroke = computed(() => STROKES[props.variant])
const strokeStyle = computed(() => {
  if (!props.play) return { strokeDasharray: 1, strokeDashoffset: 1 }
  if (reduced.value) return { strokeDasharray: 1, strokeDashoffset: 0 }
  return {
    strokeDasharray: 1,
    strokeDashoffset: 0,
    animation: `vn-draw ${stroke.value.ms}ms var(--vn-ease) both`,
  }
})
</script>

<template>
  <span class="relative inline-block" :data-variant="variant">
    <slot />
    <!-- 채점 전에 답이 먼저 들리지 않게 그릴 때(play)만 읽는다 -->
    <span v-if="label && play" class="sr-only">{{ label }}</span>
    <!-- SVG는 대체 요소라 absolute + inset만으로 늘어나지 않는다 → 늘어나는 span 안에 size-full로 둔다 -->
    <span class="pointer-events-none absolute" :class="OVERFLOW[variant]" aria-hidden="true">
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
          :d="stroke.d"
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
