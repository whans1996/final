<script setup>
// UX-8 AC28 흐름 단원 진행 표시: 읽기 → 확인 → 내 말로 → 면접. 지금 단계에 aria-current="step", 끝난 단계는 체크(StateIcon)와 "(끝남)".
// 단계는 눌러서 건너뛸 수 있다 (select). AC33: 비주인은 읽기만 보인다. 모양은 헤더 가운데 알약 탭(ShellTabs)과 같다 (UX-17 시안 S-Why).
import { computed, nextTick, onMounted, useTemplateRef, watch } from 'vue'
import { Check } from 'lucide-vue-next'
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

// 휴대폰에서 ✓가 붙어 줄이 길어져도 지금 단계가 보이게 맞춘다 (ShellTabs와 같다)
const row = useTemplateRef('row')
async function showCurrent() {
  await nextTick()
  const el = row.value
  const now = el?.querySelector('[aria-current=step]')
  if (now) el.scrollLeft = now.offsetLeft - (el.clientWidth - now.offsetWidth) / 2
}
onMounted(showCurrent)
watch(() => props.current, showCurrent)
</script>

<template>
  <!-- UX-17: 회원 셸에서는 헤더 가운데 알약 탭 자리에 온다 (FlowUnitView의 Teleport) -->
  <nav aria-label="흐름 단계" class="mx-auto min-w-0" data-role="flow-stage-steps">
    <ol
      ref="row"
      class="relative m-0 flex list-none gap-0.5 overflow-x-auto rounded-full bg-field p-1 [scrollbar-width:none]"
    >
      <li v-for="step in steps" :key="step.key" class="shrink-0">
        <button
          type="button"
          class="flex min-h-11 cursor-pointer items-center gap-1 rounded-full px-[clamp(6px,2.1vw,12px)] text-sm font-semibold whitespace-nowrap text-text hover:bg-surface focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=step]:bg-ink aria-[current=step]:text-bg sm:gap-1.5 sm:px-[clamp(12px,1.5vw,22px)] sm:text-base"
          :aria-current="step.current ? 'step' : undefined"
          :data-flow-stage="step.key"
          :data-done="step.done ? 'true' : 'false'"
          @click="emit('select', step.key)"
        >
          <Check
            v-if="step.done"
            class="size-3 shrink-0 sm:size-4"
            stroke-width="3"
            aria-hidden="true"
          />
          {{ step.label }}<span v-if="step.done" class="sr-only"> (끝남)</span>
        </button>
      </li>
    </ol>
  </nav>
</template>
