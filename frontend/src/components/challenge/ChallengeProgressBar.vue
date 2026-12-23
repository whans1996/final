<script setup>
// 챌린지 달성도 바 "3 / 10회" (F-25 AC12~AC15). progress는 서버가 goalValue를 넘지 않게 저장한다.
// NU-1h AC-H1 (시안 Q-Social 챌린지 카드): 길 색 막대. shine 숫자가 바뀔 때(카드 포인터·포커스) 빛이 막대를 한 번 지나간다.
// 동작 줄이기면 빛이 지나가지 않는다(막대는 그대로). Web Animations가 없는 환경(jsdom)도 건너뛴다.
import { computed, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  progress: { type: Number, required: true },
  goalValue: { type: Number, required: true },
  // 늘어날 때마다 빛이 한 번 지나간다 (0이면 아무 일 없음)
  shine: { type: Number, default: 0 },
  // 주황 판 위에 놓이면 잉크 막대로 그린다
  onWay: { type: Boolean, default: false },
  // 흰 카드 위에서 목표 횟수만큼 조각내 보일지
  segmented: { type: Boolean, default: false },
})

const percent = computed(() =>
  props.goalValue > 0 ? Math.min(100, Math.round((props.progress / props.goalValue) * 100)) : 0,
)
const text = computed(
  () => `${props.progress.toLocaleString('ko-KR')} / ${props.goalValue.toLocaleString('ko-KR')}회`,
)

// 목표가 12번 이하면 한 번씩 셀 수 있게 막대를 조각낸다 (UX-17 시안 Challenge)
const cuts = computed(() =>
  props.segmented && props.goalValue > 1 && props.goalValue <= 12
    ? Array.from({ length: props.goalValue - 1 }, (_, i) => ((i + 1) / props.goalValue) * 100)
    : [],
)

const reduced = useReducedMotion()
const sweep = ref(null)
watch(
  () => props.shine,
  (value, previous) => {
    if (!value || value === previous || reduced.value || percent.value === 0) return
    const el = sweep.value
    if (typeof el?.animate !== 'function') return
    el.animate([{ transform: 'translateX(-100%)' }, { transform: 'translateX(100%)' }], {
      duration: 800,
      easing: 'cubic-bezier(.4,0,.2,1)',
    })
  },
)
</script>

<template>
  <!-- 진행 바는 공통 컴포넌트가 없어 토큰 클래스로 그린다 -->
  <div class="grid min-w-0 grid-cols-[1fr_auto] items-center gap-3">
    <div
      class="relative h-3.5 overflow-hidden rounded-full"
      :class="onWay ? 'bg-on-way/20' : 'bg-rail/50'"
      role="progressbar"
      aria-label="달성도"
      aria-valuemin="0"
      :aria-valuemax="goalValue"
      :aria-valuenow="progress"
      :aria-valuetext="text"
    >
      <div
        class="relative h-full overflow-hidden rounded-full"
        :class="onWay ? 'bg-on-way' : 'bg-primary'"
        data-fill
        :style="{ width: `${percent}%` }"
      >
        <span
          ref="sweep"
          class="absolute inset-0 -translate-x-full bg-linear-to-r from-transparent via-path-glow to-transparent"
          data-role="shine"
          aria-hidden="true"
        />
      </div>
      <span
        v-for="at in cuts"
        :key="at"
        class="absolute inset-y-0 w-1 -translate-x-1/2"
        :class="onWay ? 'bg-way' : 'bg-surface'"
        :style="{ left: `${at}%` }"
        aria-hidden="true"
      />
    </div>
    <span class="shrink-0 font-num text-base font-bold whitespace-nowrap">{{ text }}</span>
  </div>
</template>
