<script setup>
// FR-1g AC84 "첫 여정 5칸" (WP-7 AC26 처음 시작 단계를 바꿈): 분석 시작 → 지도 보기 → 첫 흐름 읽기 → 첫 설명 통과 → 오늘의 길 복습 하나.
// 끝낸 칸 ■, 남은 칸 □를 글자와 함께 보이고, 남은 첫 칸만 "지금 할 일"로 링크를 굵게 둔다. 다 채우면 그리지 않는다 (firstJourneyDone).
// 오늘의 길(TodayPath) 안의 상태라 구역(section)이 아니다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { firstJourneySteps } from '@/utils/firstJourney'
import { roomLink } from '@/utils/codeLink'
import { useAuthStore } from '@/stores/auth'

const props = defineProps({
  /** { analyzed, flowRead, flowExplained, reviewDone, ... } */
  onboarding: { type: Object, required: true },
  /** 지도·흐름으로 갈 분석 (대시보드의 최근 분석). 없으면 분석 목록으로 간다 */
  analysisId: { type: Number, default: null },
})

const auth = useAuthStore()
// FR-1b AC21 핵심 말풍선 자리 (분석 시작 → 지도 → 첫 흐름). 끝낸 칸은 링크가 없어 자리도 없다
const COACH_OF = { analyze: 'analyze-start', map: 'map', 'flow-read': 'first-flow' }
const steps = computed(() => {
  const done = firstJourneySteps(props.onboarding, auth.user?.id ?? null)
  const id = props.analysisId
  // 지도는 지도 방, 흐름 읽기·설명은 배우기 방 (FR-1a 새 주소, spec 0.1절)
  const mapTo = id ? roomLink(id, 'MAP') : '/analyses'
  const learnTo = id ? roomLink(id, 'LEARN') : '/analyses'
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
  <!-- 오늘의 길 상자 안이라 테두리를 두르지 않고 선 하나로 나눈다 (상자 속 상자를 만들지 않는다) -->
  <div class="border-b border-border pb-4" data-part="onboarding">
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
          :data-coach="COACH_OF[step.key]"
          >{{ step.label }}</RouterLink
        >
      </li>
    </ol>
  </div>
</template>
