<script setup>
// FR-1g 대시보드 주 지표 (AC78~AC80, AC83). "설명할 수 있는 흐름 n/목표": 내 말로 설명해 통과한 흐름 단원 수.
// 5개 전 목표는 5, 채우면 "5/5 달성" 이름표와 함께 다음 목표 10 (BE가 goal을 준다). 읽은 양은 주 지표에 쓰지 않는다.
// 아래 보조 한 줄: 최근 14일 퀴즈 정답률·복습 유지율 (기록이 없으면 "-").
// 축하는 흐름 완료 때만 (AC83): 지난번 본 수보다 늘었으면 이름표 한 번. 지난 수는 회원별로 이 브라우저에 남긴다(첫 방문은 남기기만).
import { computed, ref, watch } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import FactLine from '@/components/common/FactLine.vue'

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
const percent = computed(() => Math.min(100, Math.round((explained.value / goal.value) * 100)))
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
  <div class="flex flex-col gap-3" data-role="explainable-flows">
    <div class="flex flex-wrap items-baseline justify-between gap-2">
      <h2 class="m-0" id="explainable-flows-title">설명할 수 있는 흐름</h2>
      <BaseBadge v-if="firstGoalMet" tone="success" data-field="first-goal-met">5/5 달성</BaseBadge>
    </div>
    <p class="m-0 flex items-baseline gap-2">
      <span class="font-num text-2xl font-bold" data-field="explained"
        >{{ explained }}/{{ goal }}</span
      >
      <span class="text-sm text-text-muted">
        {{ firstGoalMet ? `다음 목표 ${goal}개` : '내 말로 설명해 통과한 흐름' }}
      </span>
    </p>
    <div
      role="progressbar"
      aria-labelledby="explainable-flows-title"
      aria-valuemin="0"
      :aria-valuemax="goal"
      :aria-valuenow="Math.min(explained, goal)"
      :aria-valuetext="`설명할 수 있는 흐름 ${explained}개 / 목표 ${goal}개`"
      class="h-2 w-full overflow-hidden rounded-full border border-border-input bg-surface"
    >
      <span class="block h-full bg-evidence" :style="{ width: `${percent}%` }" />
    </div>
    <p v-if="celebrate" class="m-0" role="status" data-celebrate="flow">
      <BaseBadge tone="primary">흐름을 하나 더 설명할 수 있게 됐어요</BaseBadge>
    </p>
    <FactLine :items="facts" />
  </div>
</template>
