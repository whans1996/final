<script setup>
// UX-8 AC28 흐름 단원 진행 표시: 읽기 → 확인 → 내 말로 → 면접. 지금 단계에 aria-current="step", 끝난 단계는 체크(StateIcon)와 "(끝남)".
// 단계는 눌러서 건너뛸 수 있다 (select). AC33: 비주인은 읽기만 보인다.
// UX-18: 위쪽 진행 길(WayBar) 바로 아래에 길의 구간 이름으로 붙는다. 칸 폭은 길의 구간 폭과 같다 (STAGE_SPANS).
import { computed } from 'vue'
import { Check } from 'lucide-vue-next'
import { FLOW_STAGES, STAGE_SPANS, stagesDone } from './flowStages'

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
const columns = computed(() => steps.value.map((s) => `${STAGE_SPANS[s.key]}fr`).join(' '))
</script>

<template>
  <nav aria-label="흐름 단계" class="min-w-0" data-role="flow-stage-steps">
    <ol
      class="m-0 grid list-none p-0 max-sm:grid-cols-4! sm:mt-0.5"
      :style="{ gridTemplateColumns: columns }"
    >
      <li v-for="step in steps" :key="step.key" class="flex min-w-0 justify-center">
        <button
          type="button"
          class="flex min-h-11 cursor-pointer items-center gap-1 rounded-sm border-0 bg-transparent px-2 text-xs font-bold whitespace-nowrap text-text-muted hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=step]:text-text aria-[current=step]:underline aria-[current=step]:decoration-way aria-[current=step]:decoration-4 aria-[current=step]:underline-offset-8 sm:px-3"
          :aria-current="step.current ? 'step' : undefined"
          :data-flow-stage="step.key"
          :data-done="step.done ? 'true' : 'false'"
          @click="emit('select', step.key)"
        >
          <Check
            v-if="step.done"
            class="size-4 shrink-0 text-success"
            stroke-width="3"
            aria-hidden="true"
          />
          {{ step.label }}<span v-if="step.done" class="sr-only"> (끝남)</span>
        </button>
      </li>
    </ol>
  </nav>
</template>
