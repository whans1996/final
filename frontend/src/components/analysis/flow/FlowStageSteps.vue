<script setup>
// UX-8 AC28 흐름 단원 진행 표시: 읽기 → 확인 → 내 말로 → 면접. 지금 단계에 aria-current="step", 끝난 단계는 체크(StateIcon)와 "(끝남)".
// 단계는 눌러서 건너뛸 수 있다 (select). AC33: 비주인은 읽기만 보인다. 모양은 UX-7 학습 길 막대(StateIcon 단계 줄)를 따른다.
import { computed } from 'vue'
import StateIcon from '@/components/common/StateIcon.vue'
import { FLOW_STAGES, stagesDone } from './flowStages'

const props = defineProps({
  current: { type: String, required: true },
  progress: { type: Object, default: null },
  readOnly: { type: Boolean, default: false },
})
const emit = defineEmits(['select'])

const steps = computed(() => {
  const done = stagesDone(props.progress)
  const stages = props.readOnly ? FLOW_STAGES.slice(0, 1) : FLOW_STAGES
  return stages.map((s) => ({
    ...s,
    done: done[s.key],
    current: s.key === props.current,
  }))
})
</script>

<template>
  <nav aria-label="흐름 단계" data-role="flow-stage-steps">
    <ol class="m-0 grid list-none grid-cols-2 gap-2 p-0 sm:grid-cols-4">
      <li v-for="(step, i) in steps" :key="step.key">
        <button
          type="button"
          class="flex min-h-11 w-full min-w-0 cursor-pointer items-center gap-2 rounded-sm border px-3 py-2 text-left focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :class="
            step.current ? 'border-primary bg-primary-soft' : 'border-border hover:bg-surface-2'
          "
          :aria-current="step.current ? 'step' : undefined"
          :data-flow-stage="step.key"
          :data-done="step.done ? 'true' : 'false'"
          @click="emit('select', step.key)"
        >
          <StateIcon :state="step.done ? 'done' : 'todo'" class="size-4 shrink-0" />
          <span class="text-sm font-semibold">
            {{ i + 1 }}. {{ step.label }}
            <span v-if="step.done" class="sr-only">(끝남)</span>
          </span>
          <span v-if="step.current" class="ms-auto text-xs font-medium text-primary">지금</span>
        </button>
      </li>
    </ol>
  </nav>
</template>
