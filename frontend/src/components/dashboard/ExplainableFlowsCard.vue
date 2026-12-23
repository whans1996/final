<script setup>
// FR-1g 대시보드 주 지표 (AC78~AC80, AC83). "설명할 수 있는 흐름 n/목표": 내 말로 설명해 통과한 흐름 단원 수.
// 5개 전 목표는 5, 채우면 "5/5 달성" 이름표와 함께 다음 목표 10 (BE가 goal을 준다). 읽은 양은 주 지표에 쓰지 않는다.
// 아래 보조 한 줄: 최근 14일 퀴즈 정답률·복습 유지율 (기록이 없으면 "-").
// UX-17: 큰 숫자 "1/5" 옆에 물음표 길(QWay)을 둔다. 길이 곧 progressbar다.
// 축하는 흐름 완료 때만 (AC83): 지난번 본 수보다 늘었으면 이름표 한 번. 지난 수는 회원별로 이 브라우저에 남긴다(첫 방문은 남기기만).
import { computed, ref, watch } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import FactLine from '@/components/common/FactLine.vue'
import QWay from '@/components/motion/QWay.vue'

const props = defineProps({
  /** LearningSummaryResponse */
  summary: { type: Object, required: true },
  /** 축하용 지난 수를 회원마다 따로 둔다 */
  userId: { type: Number, default: null },
})

const FIRST_GOAL = 5
const flows = computed(() => props.summary.explainableFlows ?? { explained: 0, goal: FIRST_GOAL })
const explained = computed(() => flows.value.explained ?? 0)
const goal = computed(() => Math.max(1, flows.value.goal ?? FIRST_GOAL))
/** UX-17 물음표 길: 설명해 낸 흐름은 펴진 길, 다음 하나가 지금, 나머지는 말린 물음표 */
const stops = computed(() =>
  Array.from({ length: goal.value }, (_, i) => ({
    label: `${i + 1}번째 흐름`,
    state: i < explained.value ? 'done' : i === explained.value ? 'now' : 'todo',
  })),
)
const firstGoalMet = computed(() => explained.value >= FIRST_GOAL)

const pct = (v) => (v == null ? '-' : `${v}%`)
const facts = computed(() => [
  {
    label: '최근 14일 퀴즈 정답률',
    value: pct(props.summary.quizAccuracy14d),
    attrs: { 'data-stat': 'quiz-accuracy-14d' },
  },
  {
    label: '최근 14일 복습 유지율',
    value: pct(props.summary.reviewRetention14d),
    attrs: { 'data-stat': 'review-retention-14d' },
  },
])

// AC83 흐름 완료 축하
const celebrate = ref(false)
const seenKey = computed(() =>
  props.userId == null ? null : `vibenote.dashboard.explainedFlows.${props.userId}`,
)
function storage() {
  try {
    return globalThis.localStorage ?? null
  } catch {
    return null
  }
}
watch(
  [explained, seenKey],
  ([n, key]) => {
    const s = storage()
    if (!s || !key) return
    const raw = s.getItem(key)
    const before = raw == null ? null : Number(raw)
    if (before != null && Number.isFinite(before) && n > before) celebrate.value = true
    s.setItem(key, String(n))
  },
  { immediate: true },
)
</script>

<template>
  <div class="grid gap-x-6 gap-y-1 sm:grid-cols-[auto_minmax(0,1fr)]" data-role="explainable-flows">
    <div class="flex items-center gap-3">
      <span class="font-num text-hero whitespace-nowrap" data-field="explained"
        >{{ explained }}/{{ goal }}</span
      >
      <div class="flex flex-col items-start gap-1">
        <h2 id="explainable-flows-title" class="m-0 max-w-[5.6em] text-lg leading-tight font-bold">
          설명할 수 있는 흐름
        </h2>
        <BaseBadge v-if="firstGoalMet" tone="success" data-field="first-goal-met"
          >5/5 달성</BaseBadge
        >
        <!-- 지도·한눈에의 "흐름 n개 중"은 분석 하나, 여기는 모든 프로젝트 합계라 무엇을 센 값인지 적는다 -->
        <span class="text-xs text-text-muted" data-field="goal-note"
          >모든 프로젝트 · {{ firstGoalMet ? '다음 목표' : '목표' }} {{ goal }}개</span
        >
      </div>
    </div>
    <div class="flex min-w-0 flex-col justify-center gap-1.5">
      <div
        role="progressbar"
        aria-labelledby="explainable-flows-title"
        aria-valuemin="0"
        :aria-valuemax="goal"
        :aria-valuenow="Math.min(explained, goal)"
        :aria-valuetext="`설명할 수 있는 흐름 ${explained}개 / 목표 ${goal}개`"
      >
        <QWay :stops="stops" label="설명할 수 있는 흐름" />
      </div>
      <FactLine :items="facts" class="font-sans! text-xs" />
    </div>
    <p v-if="celebrate" class="m-0 sm:col-span-2" role="status" data-celebrate="flow">
      <BaseBadge tone="primary">흐름을 하나 더 설명할 수 있게 됐어요</BaseBadge>
    </p>
  </div>
</template>
