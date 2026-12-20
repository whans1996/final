<script setup>
// UX-8 AC23~AC26 분석 결과 첫 화면 (ui=FLOW_UNITS): 한눈에(3분) 카드 + 흐름 목록 + 보조 도구 줄.
// 흐름을 고르는 중(PENDING·RUNNING)이면 목록 자리에 "핵심 흐름을 고르는 중이에요"와 진행을 보이고, 그동안 한눈에·보조 도구는 그대로 쓴다.
// 진행 한 문장("흐름 n개 중 m개를 설명할 수 있어요")은 화면 맨 위 FlowSummaryLine이 맡는다 (AC24·AC32).
import { computed } from 'vue'
import FlowGlance from './FlowGlance.vue'
import FlowUnitRow from './FlowUnitRow.vue'
import FlowToolsBar from './FlowToolsBar.vue'

const props = defineProps({
  analysis: { type: Object, required: true },
  /** fetchFlowUnits 응답 */
  list: { type: Object, required: true },
  mine: { type: Boolean, default: false },
  /** fetchFullRun 응답(고르는 중일 때만). FLOWS 단계 done/total로 진행을 보인다 */
  fullRun: { type: Object, default: null },
})
const emit = defineEmits(['open', 'tool'])

const picking = computed(() => ['PENDING', 'RUNNING'].includes(props.list.status))
const units = computed(() => props.list.units ?? [])
const flowsPhase = computed(
  () => (props.fullRun?.phases ?? []).find((p) => p.phase === 'FLOWS') ?? null,
)
const readOnly = computed(() => !props.mine)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-5" data-section="flow-home">
    <FlowGlance :analysis="analysis" :mine="mine" />

    <section class="flex min-w-0 flex-col gap-2" aria-labelledby="flow-list-title">
      <h2 id="flow-list-title" class="m-0 text-lg">핵심 흐름</h2>
      <p class="m-0 text-sm text-text-muted">
        요청이 들어와서 응답이 나갈 때까지, 면접에서 설명할 흐름을 하나씩 따라가요.
      </p>
      <div v-if="picking" class="flex flex-col gap-2" data-state="flow-picking">
        <p class="m-0 font-semibold" role="status">핵심 흐름을 고르는 중이에요</p>
        <template v-if="flowsPhase && flowsPhase.total > 0">
          <p class="m-0 font-num text-sm text-text-muted">
            흐름 {{ flowsPhase.total }}개 중 {{ flowsPhase.done }}개 준비
          </p>
          <progress
            class="h-1.5 w-full max-w-sm accent-primary"
            :max="flowsPhase.total"
            :value="flowsPhase.done"
            aria-label="핵심 흐름 준비"
          />
        </template>
        <p class="m-0 text-sm text-text-muted">그동안 한눈에 카드와 보조 도구를 볼 수 있어요.</p>
      </div>
      <ol v-else class="m-0 list-none p-0" data-role="flow-unit-list">
        <FlowUnitRow
          v-for="unit in units"
          :key="unit.id"
          :unit="unit"
          :read-only="readOnly"
          @open="emit('open', $event)"
        />
      </ol>
      <p
        v-if="list.status === 'PARTIAL' && !picking"
        class="m-0 text-xs text-text-muted"
        data-message="flow-partial"
      >
        일부 흐름은 이름·설명 없이 경로만 보여요.
      </p>
    </section>

    <FlowToolsBar :mine="mine" @tool="emit('tool', $event)" />
  </div>
</template>
