<script setup>
// UX-8 AC24 흐름 목록 행의 4단계 길 (읽기·확인·내 말로·면접, 시안 Learn). 주황으로 채운 역 = 끝남, 빈 역 = 남음 (UX-18: 주황은 걸은 길). 글자는 aria-label로도 말한다.
import { computed } from 'vue'
import { FLOW_STAGES, stagesDone } from './flowStages'

const props = defineProps({
  progress: { type: Object, default: null },
  /** 비주인은 읽기만 (AC33) */
  readOnly: { type: Boolean, default: false },
  /** 지금 이어 갈 흐름이면 지금 할 역에 주황 테두리 */
  now: { type: Boolean, default: false },
})

const items = computed(() => {
  const done = stagesDone(props.progress)
  const stages = props.readOnly ? FLOW_STAGES.slice(0, 1) : FLOW_STAGES
  // 지금 할 역은 아직 안 끝난 첫 단계 하나뿐이다 (나중 단계를 먼저 끝냈어도)
  const first = stages.find((s) => !done[s.key])?.key
  return stages.map((s) => ({ ...s, done: done[s.key], here: props.now && s.key === first }))
})
const summary = computed(
  () => items.value.map((s) => `${s.label} ${s.done ? '끝남' : '남음'}`).join(', ') || '',
)
</script>

<template>
  <span class="flex w-full min-w-0" data-role="stage-dots" role="img" :aria-label="summary">
    <span
      v-for="(s, i) in items"
      :key="s.key"
      class="relative flex min-w-0 flex-1 flex-col items-center gap-1 text-xs text-text-muted"
      aria-hidden="true"
      :data-stage-dot="s.key"
      :data-done="s.done ? 'true' : 'false'"
    >
      <span
        v-if="i > 0"
        class="absolute top-2 right-1/2 h-2 w-full"
        :class="s.done && items[i - 1].done ? 'bg-way' : 'bg-rail'"
      />
      <span
        class="relative z-1 size-6 rounded-full border-[5px]"
        :class="s.done ? 'border-way bg-way' : s.here ? 'border-way bg-bg' : 'border-rail bg-bg'"
      />
      <span :class="s.here ? 'font-bold text-text' : ''">{{ s.label }}</span>
    </span>
  </span>
</template>
