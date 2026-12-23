<script setup>
// FR-1g AC84 "첫 여정 5칸" (WP-7 AC26 처음 시작 단계를 바꿈): 분석 시작 → 지도 보기 → 첫 흐름 읽기 → 첫 설명 통과 → 오늘의 길 복습 하나.
// 끝낸 칸 ■, 남은 칸 □를 글자와 함께 보이고, 남은 첫 칸만 "지금 할 일"로 링크를 굵게 둔다. 다 채우면 그리지 않는다 (firstJourneyDone).
// 오늘의 길(TodayPath) 안의 상태라 구역(section)이 아니다.
import StateIcon from '@/components/common/StateIcon.vue'
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import WayRoad from '@/components/way/WayRoad.vue'
import { firstJourneySteps } from '@/utils/firstJourney'
import { roomLink } from '@/utils/codeLink'
import { useAuthStore } from '@/stores/auth'

const props = defineProps({
  /** { analyzed, flowRead, flowExplained, reviewDone, ... } */
  onboarding: { type: Object, required: true },
  /** 지도·흐름으로 갈 분석 (대시보드의 최근 분석). 없으면 분석 목록으로 간다 */
  analysisId: { type: Number, default: null },
  /** 새 회원의 첫 화면: 다섯 칸을 큰 길로 보인다 (UX-18) */
  large: { type: Boolean, default: false },
})

const auth = useAuthStore()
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
const currentAt = computed(() => steps.value.findIndex((s) => s.key === currentKey.value))
const stops = computed(() =>
  steps.value.map((s) => ({
    key: s.key,
    label: s.label,
    to: s.done ? undefined : s.to,
    known: s.done,
    state: s.done ? '했어요' : s.key === currentKey.value ? '지금 할 일' : '아직',
  })),
)
</script>

<template>
  <div
    class="min-w-0"
    :class="large ? '' : 'rounded-sm bg-code-bg px-4 py-3'"
    data-part="onboarding"
  >
    <h3 class="m-0 text-sm font-bold" :class="large ? 'sm:text-center' : ''">
      첫 여정 5칸
      <span class="font-num font-normal text-text-muted" data-field="journey-count"
        >{{ doneCount }}/5</span
      >
    </h3>
    <WayRoad v-if="large" :stops="stops" :at="currentAt" mood="curious" label="첫 여정" />
    <ol v-else class="m-0 flex list-none flex-wrap gap-x-5 p-0">
      <li
        v-for="(step, i) in steps"
        :key="step.key"
        class="relative flex min-h-11 min-w-0 items-center gap-1.5 text-sm"
        :data-step="step.key"
        :data-done="step.done ? '' : undefined"
      >
        <StateIcon :state="step.done ? 'done' : 'todo'" />
        <span class="min-w-0"
          ><span class="me-1 font-num text-text-muted">{{ i + 1 }}.</span>
          <span v-if="step.done" class="text-text-muted">{{ step.label }} (했어요)</span>
          <RouterLink
            v-else
            :to="step.to"
            class="inline-flex min-h-11 items-center"
            :class="step.key === currentKey ? 'font-semibold' : 'text-text-muted'"
            :aria-current="step.key === currentKey ? 'step' : undefined"
            >{{ step.label }}</RouterLink
          ></span
        >
      </li>
    </ol>
  </div>
</template>
