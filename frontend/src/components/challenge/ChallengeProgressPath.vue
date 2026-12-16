<script setup>
// 챌린지 상세 "내 진행" 길 (NU-1h AC-H1, 시안 Q-Social 챌린지 상세). 달성도 바(ChallengeProgressBar)와 같은 progressbar 속성·"3 / 10회" 글을 두고,
// 그림은 "?" 고리 → 지나온 선 → 5번마다 정거장(지난 곳 ●, 남은 곳 ○) → 지금 자리 표시다.
// 연출(이 화면 하나): 화면에 들어오면 고리를 그리고 이어서 지나온 선을 한 번 그린다 (vn-draw). 동작 줄이기면 다 그린 채로 보인다.
// 그림은 장식(aria-hidden)이고 읽을 글은 progressbar 속성과 아래 글줄이다. "n번 남았어요"는 목표 − 진행이 0보다 클 때만 보인다.
import { computed, ref, watch } from 'vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  progress: { type: Number, required: true },
  goalValue: { type: Number, required: true },
  // 남은 횟수 줄을 보일지 (종료·달성이면 쓰는 쪽이 끈다)
  showRemaining: { type: Boolean, default: true },
})

// viewBox 940×160 위 좌표 (시안 그대로)
const START = 64
const END = 904
const Y = 104
const HOOK = 'M22 40a17 17 0 1 1 26 14c-5 3-7 7-7 12v14c0 14 9 24 23 24'

const goal = computed(() => Math.max(1, props.goalValue))
const done = computed(() => Math.min(Math.max(0, props.progress), goal.value))
const xOf = (count) => START + ((END - START) * count) / goal.value
const nowX = computed(() => xOf(done.value))

// 5번마다 정거장. 정거장이 10개를 넘으면 5의 배수 간격으로 넓힌다. 끝(목표)은 늘 정거장이다
const stops = computed(() => {
  const step = Math.max(5, Math.ceil(goal.value / 10 / 5) * 5)
  const list = []
  for (let n = step; n < goal.value; n += step) list.push(n)
  list.push(goal.value)
  return list.map((n) => ({ n, x: xOf(n), on: n <= done.value }))
})

const text = computed(
  () => `${props.progress.toLocaleString('ko-KR')} / ${props.goalValue.toLocaleString('ko-KR')}회`,
)
const remaining = computed(() => props.goalValue - props.progress)

const root = ref(null)
const { inView } = useInView(root)
const reduced = useReducedMotion()
const started = ref(false)
watch(inView, (value) => value && (started.value = true), { immediate: true })

function drawStyle(ms, delay = 0) {
  if (reduced.value) return { strokeDasharray: 1, strokeDashoffset: 0 }
  if (!started.value) return { strokeDasharray: 1, strokeDashoffset: 1 }
  return {
    strokeDasharray: 1,
    strokeDashoffset: 0,
    animation: `vn-draw ${ms}ms var(--vn-ease) ${delay}ms both`,
  }
}
const hookStyle = computed(() => drawStyle(600))
const doneStyle = computed(() => drawStyle(1300, 550))
</script>

<template>
  <div class="flex flex-col gap-1">
    <div
      ref="root"
      role="progressbar"
      aria-label="달성도"
      aria-valuemin="0"
      :aria-valuemax="goalValue"
      :aria-valuenow="progress"
      :aria-valuetext="text"
      data-role="progress-path"
    >
      <svg
        viewBox="0 0 940 160"
        class="block h-auto w-full overflow-visible"
        fill="none"
        aria-hidden="true"
        focusable="false"
      >
        <path
          data-role="path-hook"
          :d="HOOK"
          pathLength="1"
          class="stroke-primary"
          stroke-width="4"
          stroke-linecap="round"
          :style="hookStyle"
        />
        <line
          :x1="START"
          :y1="Y"
          :x2="END"
          :y2="Y"
          class="stroke-border"
          stroke-width="4"
          stroke-linecap="round"
        />
        <line
          v-if="done > 0"
          data-role="path-done"
          :x1="START"
          :y1="Y"
          :x2="nowX"
          :y2="Y"
          pathLength="1"
          class="stroke-primary"
          stroke-width="4"
          stroke-linecap="round"
          :style="doneStyle"
        />
        <g v-for="stop in stops" :key="stop.n" data-role="path-stop" :data-on="stop.on">
          <circle
            :cx="stop.x"
            :cy="Y"
            r="9"
            :class="stop.on ? 'fill-primary' : 'fill-surface stroke-border'"
            stroke-width="3"
          />
          <text
            :x="stop.x"
            :y="Y + 34"
            text-anchor="middle"
            class="hidden fill-text-muted font-num text-sm sm:inline"
          >
            {{ stop.n }}
          </text>
        </g>
        <g data-role="path-now">
          <circle
            :cx="nowX"
            :cy="Y"
            r="20"
            class="stroke-path-glow"
            stroke-width="3"
            opacity="0.5"
          />
          <circle :cx="nowX" :cy="Y" r="12" class="fill-primary" />
        </g>
      </svg>
    </div>
    <p class="m-0 flex flex-wrap items-baseline gap-x-3">
      <b v-if="showRemaining && remaining > 0" data-role="remaining">{{ remaining }}번 남았어요.</b>
      <span class="font-num text-sm text-text-muted">{{ text }}</span>
    </p>
  </div>
</template>
