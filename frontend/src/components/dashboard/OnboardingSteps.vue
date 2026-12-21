<script setup>
// FR-1g AC84 "첫 여정 5칸" (WP-7 AC26 처음 시작 단계를 바꿈): 분석 시작 → 지도 보기 → 첫 흐름 읽기 → 첫 설명 통과 → 오늘의 길 복습 하나.
// 끝낸 칸 ■, 남은 칸 □를 글자와 함께 보이고, 남은 첫 칸만 "지금 할 일"로 링크를 굵게 둔다. 다 채우면 그리지 않는다 (firstJourneyDone).
// 오늘의 길(TodayPath) 안의 상태라 구역(section)이 아니다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { firstJourneySteps } from '@/utils/firstJourney'
import { useAuthStore } from '@/stores/auth'

const props = defineProps({
  /** { analyzed, flowRead, flowExplained, reviewDone, ... } */
  onboarding: { type: Object, required: true },
  /** 지도·흐름으로 갈 분석 (대시보드의 최근 분석). 없으면 분석 목록으로 간다 */
  analysisId: { type: Number, default: null },
})

const auth = useAuthStore()
const steps = computed(() => {
  const done = firstJourneySteps(props.onboarding, auth.user?.id ?? null)
  const id = props.analysisId
  // 옛 ?tab=structure는 FR-1a 지도 방으로 별칭이 걸린다 (spec 0.1절). 흐름 단원 목록은 분석 첫 화면
  // (FR-1a 뒤 한눈에 방의 대표 흐름). FR-1a 머지 뒤 roomLink(id, 'map'|'learn')로 바꾼다
  const mapTo = id ? `/analyses/${id}?tab=structure` : '/analyses'
  const learnTo = id ? `/analyses/${id}` : '/analyses'
  return [
    { key: 'analyze', label: '분석 시작', to: '/analyses/new', done: done.analyze },
    { key: 'map', label: '지도 보기', to: mapTo, done: done.map },
    { key: 'flow-read', label: '첫 흐름 읽기', to: learnTo, done: done.flowRead },
    { key: 'flow-explained', label: '첫 설명 통과', to: learnTo, done: done.flowExplained },
    { key: 'review', label: '오늘의 길 복습 하나', to: '/review', done: done.review },
  ]
})
const doneCount = computed(() => steps.value.filter((s) => s.done).length)
const currentKey = computed(() => steps.value.find((s) => !s.done)?.key ?? null)
</script>

<template>
  <div class="rounded-md border border-border bg-surface p-4" data-part="onboarding">
    <h3 class="m-0 text-lg">
      첫 여정 5칸
      <span class="font-num text-sm font-normal text-text-muted" data-field="journey-count"
        >{{ doneCount }}/5</span
      >
    </h3>
    <ol class="m-0 mt-2 flex list-none flex-col gap-2 p-0">
      <li
        v-for="(step, i) in steps"
        :key="step.key"
        class="flex items-baseline gap-2"
        :data-step="step.key"
        :data-done="step.done ? '' : undefined"
      >
        <StateIcon :state="step.done ? 'done' : 'todo'" />
        <span class="text-text-muted">{{ i + 1 }}.</span>
        <span v-if="step.done" class="text-text-muted">{{ step.label }} (했어요)</span>
        <RouterLink
          v-else
          :to="step.to"
          :class="step.key === currentKey ? 'font-semibold' : ''"
          :aria-current="step.key === currentKey ? 'step' : undefined"
          >{{ step.label }}</RouterLink
        >
      </li>
    </ol>
  </div>
</template>
