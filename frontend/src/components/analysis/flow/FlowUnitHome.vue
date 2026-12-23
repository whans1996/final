<script setup>
// UX-8 AC23~AC26 분석 결과 첫 화면 (ui=FLOW_UNITS): 한눈에(3분) 카드 + 흐름 목록 + 보조 도구 줄.
// 흐름을 고르는 중(PENDING·RUNNING)이면 목록 자리에 "핵심 흐름을 고르는 중이에요"와 진행을 보이고, 그동안 한눈에·보조 도구는 그대로 쓴다.
// 진행 한 문장("흐름 n개 중 m개를 설명할 수 있어요")은 화면 맨 위 FlowSummaryLine이 맡는다 (AC24·AC32).
// FR-1d AC41: 목록은 추천 순서(BE no 순서: 인증 경로 먼저 → 점수순)이고, 내 분석이면 아직 안 끝난 첫 흐름을 "다음 추천"으로
// 큰 길 아래 주황 버튼 하나로 연다 (UX-18 시안 learn: 흐름이 정류장인 길, 캐릭터가 지금 흐름에 선다). 한눈에 카드는 목록 아래로 내렸다(한눈에 방과 겹친다). 잠금은 없어 나머지도 언제든 누를 수 있다 (결정 23①).
import { computed } from 'vue'
import { ArrowRight } from 'lucide-vue-next'
import WayRoad from '@/components/way/WayRoad.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FlowGlance from './FlowGlance.vue'
import FlowUnitRow from './FlowUnitRow.vue'
import FlowToolsBar from './FlowToolsBar.vue'
import { continueLabel, flowTitle } from './flowStages'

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

/** 큰 길에 세울 흐름 (많으면 지금 흐름이 보이게 5개만) */
const ROAD_MAX = 5
const roadUnits = computed(() => {
  const all = units.value
  if (all.length <= ROAD_MAX) return all
  const now = all.findIndex((u) => u.id === nextUp.value?.id)
  const from = Math.max(0, Math.min(all.length - ROAD_MAX, now - 2))
  return all.slice(from, from + ROAD_MAX)
})
const stops = computed(() =>
  roadUnits.value.map((u) => {
    const known = u.progress?.explained === true
    return { key: u.id, label: flowTitle(u), known, state: known ? '설명할 수 있음' : '아직' }
  }),
)
const allDone = computed(() => units.value.every((u) => u.progress?.explained === true))
const at = computed(() => {
  const i = roadUnits.value.findIndex((u) => u.id === nextUp.value?.id)
  return i >= 0 ? i : roadUnits.value.length - 1
})
</script>

<template>
  <div class="flex min-w-0 flex-col gap-6" data-section="flow-home">
    <section
      v-if="mine && !picking && units.length"
      class="flex min-w-0 flex-col items-center gap-5"
      aria-label="배우는 길"
      :data-role="nextUp ? 'next-recommended' : undefined"
    >
      <WayRoad :stops="stops" :at="at" :complete="allDone" :buddy="104" label="흐름의 길" />
      <BaseButton
        v-if="nextUp"
        class="max-w-full min-h-15 px-9 text-lg max-sm:w-full"
        data-action="open-flow-unit"
        @click="emit('open', nextUp)"
      >
        <span class="sr-only">다음 추천: </span>
        <span class="line-clamp-2"
          ><span data-field="flow-title">{{ flowTitle(nextUp) }}</span>
          {{ continueLabel(nextUp) }}</span
        >
        <ArrowRight class="size-5 shrink-0" aria-hidden="true" />
      </BaseButton>
    </section>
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
      <ol v-if="!picking" class="m-0 flex list-none flex-col p-0" data-role="flow-unit-list">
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
      <!-- UX-17 AC28: 대표 흐름 밖의 기능도 지도에서 볼 수 있다는 것을 알린다 -->
      <p
        v-if="units.length && !picking"
        class="m-0 flex flex-wrap items-center gap-x-3 gap-y-2 pt-2 text-sm"
        data-section="more-flows"
      >
        <span class="min-w-0">여기 없는 기능은 지도에서 기능별로 볼 수 있어요.</span>
        <BaseButton
          variant="ghost"
          size="sm"
          data-action="more-flows"
          @click="emit('tool', 'features')"
          >다른 기능 흐름 보기</BaseButton
        >
      </p>
    </section>

    <!-- 같은 내용이 "한눈에" 방에 있어 흐름을 기다리는 동안에만 보인다 (UX-17 AC33) -->
    <FlowGlance v-if="picking || !units.length" :analysis="analysis" :mine="mine" />
    <FlowToolsBar :mine="mine" @tool="emit('tool', $event)" />
  </div>
</template>
