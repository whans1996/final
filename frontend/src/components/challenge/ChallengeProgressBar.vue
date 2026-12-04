<script setup>
// 챌린지 달성도 바 "3 / 10회" (F-25 AC12~AC15). progress는 서버가 goalValue를 넘지 않게 저장한다.
import { computed } from 'vue'

const props = defineProps({
  progress: { type: Number, required: true },
  goalValue: { type: Number, required: true },
})

const percent = computed(() =>
  props.goalValue > 0 ? Math.min(100, Math.round((props.progress / props.goalValue) * 100)) : 0,
)
const text = computed(
  () => `${props.progress.toLocaleString('ko-KR')} / ${props.goalValue.toLocaleString('ko-KR')}회`,
)
// 다 채우면 성공 색으로 바꾼다
const fillClass = computed(() => (percent.value === 100 ? 'bg-success' : 'bg-primary'))
</script>

<template>
  <!-- 진행 바는 공통 컴포넌트가 없어 토큰 클래스로 그린다 -->
  <div class="flex min-w-0 items-center gap-2">
    <div
      class="h-2 flex-1 overflow-hidden rounded-full bg-border"
      role="progressbar"
      aria-label="달성도"
      aria-valuemin="0"
      :aria-valuemax="goalValue"
      :aria-valuenow="progress"
      :aria-valuetext="text"
    >
      <div
        class="h-full rounded-full"
        :class="fillClass"
        data-fill
        :style="{ width: `${percent}%` }"
      />
    </div>
    <span class="shrink-0 text-sm whitespace-nowrap text-text-muted">{{ text }}</span>
  </div>
</template>
