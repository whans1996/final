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
})

const percent = computed(() =>
  props.goalValue > 0 ? Math.min(100, Math.round((props.progress / props.goalValue) * 100)) : 0,
)
const text = computed(
  () => `${props.progress.toLocaleString('ko-KR')} / ${props.goalValue.toLocaleString('ko-KR')}회`,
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
      class="relative h-3 overflow-hidden rounded-full border border-border bg-surface-2"
      role="progressbar"
      aria-label="달성도"
      aria-valuemin="0"
      :aria-valuemax="goalValue"
      :aria-valuenow="progress"
      :aria-valuetext="text"
    >
      <div
        class="relative h-full overflow-hidden rounded-full bg-primary"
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
    </div>
    <span class="shrink-0 font-num text-sm whitespace-nowrap">{{ text }}</span>
  </div>
</template>
