<script setup>
// UX-8 AC24 흐름 목록 행의 4단계 점 (읽기·확인·내 말로·면접). 모양(StateIcon)과 글자로 끝남을 말한다 (색만으로 알리지 않는다).
import { computed } from 'vue'
import StateIcon from '@/components/common/StateIcon.vue'
import { FLOW_STAGES, stagesDone } from './flowStages'

const props = defineProps({
  progress: { type: Object, default: null },
  /** 비주인은 읽기만 (AC33) */
  readOnly: { type: Boolean, default: false },
})

const items = computed(() => {
  const done = stagesDone(props.progress)
  const stages = props.readOnly ? FLOW_STAGES.slice(0, 1) : FLOW_STAGES
  return stages.map((s) => ({ ...s, done: done[s.key] }))
})
const summary = computed(
  () => items.value.map((s) => `${s.label} ${s.done ? '끝남' : '남음'}`).join(', ') || '',
)
</script>

<template>
  <span class="inline-flex items-center gap-1.5" data-role="stage-dots" :aria-label="summary">
    <span
      v-for="s in items"
      :key="s.key"
      class="inline-flex items-center gap-0.5 text-xs text-text-muted"
      aria-hidden="true"
      :data-stage-dot="s.key"
      :data-done="s.done ? 'true' : 'false'"
    >
      <StateIcon :state="s.done ? 'done' : 'todo'" class="size-3.5" />{{ s.label }}
    </span>
  </span>
</template>
