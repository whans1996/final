<script setup>
// UX-8 AC23~AC26 분석 결과 첫 화면 (ui=FLOW_UNITS): 한눈에(3분) 카드 + 흐름 목록 + 보조 도구 줄.
// 흐름을 고르는 중(PENDING·RUNNING)이면 목록 자리에 "핵심 흐름을 고르는 중이에요"와 진행을 보이고, 그동안 한눈에·보조 도구는 그대로 쓴다.
// 진행 한 문장("흐름 n개 중 m개를 설명할 수 있어요")은 화면 맨 위 FlowSummaryLine이 맡는다 (AC24·AC32).
// FR-1d AC41: 목록은 추천 순서(BE no 순서: 인증 경로 먼저 → 점수순)이고, 내 분석이면 아직 안 끝난 첫 흐름을 "다음 추천"으로
// 그 줄만 주황 버튼이다 (UX-17 시안 Learn). 한눈에 카드는 목록 아래로 내렸다(한눈에 방과 겹친다). 잠금은 없어 나머지도 언제든 누를 수 있다 (결정 23①).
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
const nextUp = computed(() =>
  readOnly.value || picking.value
    ? null
    : (units.value.find((u) => u.nextStage !== 'DONE' && u.status !== 'PENDING') ?? null),
)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-5" data-section="flow-home">
    <section class="flex min-w-0 flex-col gap-2" aria-labelledby="flow-list-title">
      <h2 id="flow-list-title" class="sr-only">핵심 흐름</h2>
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
      <ol v-if="!picking" class="m-0 flex list-none flex-col gap-3 p-0" data-role="flow-unit-list">
        <FlowUnitRow
          v-for="unit in units"
          :key="unit.id"
          :unit="unit"
          :read-only="readOnly"
          :next="unit.id === nextUp?.id"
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

    <FlowGlance :analysis="analysis" :mine="mine" />
    <FlowToolsBar :mine="mine" @tool="emit('tool', $event)" />
  </div>
</template>
