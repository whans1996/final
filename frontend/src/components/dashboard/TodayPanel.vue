<script setup>
// 대시보드 "오늘 할 일" (WP-7 AC27·AC24·AC25). 학습 현황(learning-summary)의 오늘 복습 수·목표량 진행·연속을 한 줄씩,
// 기념일이면 "7일 연속 학습했어요" 글자 배지 하나(폭죽·카운터 없음), 면접일이 있으면 "면접까지 D-8 · 그날까지 복습 n개",
// 그 아래에 이번 달 달력(LearningCalendar, 스스로 불러옴)을 둔다.
// UC-8 AC7: 학습 현황의 nextConcept가 있으면 "다음에 배울 개념" 한 줄(카드 링크 + "○○ 분석의 n단계")을 달력 위에 둔다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FactLine from '@/components/common/FactLine.vue'
import LearningCalendar from '@/components/dashboard/LearningCalendar.vue'
import { dDayLabel, todayInSeoul } from '@/utils/seoulDate'

const props = defineProps({
  summary: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const emit = defineEmits(['retry'])

const met = computed(() => !!props.summary && props.summary.todayCount >= props.summary.dailyGoal)
const facts = computed(() => {
  const s = props.summary
  return [
    { label: '오늘', value: `${met.value ? '■' : '□'} ${s.todayCount} / ${s.dailyGoal}` },
    { label: '연속', value: `${s.streak}일` },
  ]
})
const target = computed(() => {
  const s = props.summary
  if (!s?.targetDate) return null
  return `면접까지 ${dDayLabel(todayInSeoul(), s.targetDate)} · 그날까지 복습 ${s.plansBeforeTarget ?? 0}개`
})
</script>

<template>
  <div class="flex flex-col gap-3">
    <h2 class="m-0">오늘 할 일</h2>
    <p v-if="loading" role="status" class="m-0 text-text-muted">불러오는 중…</p>
    <div v-else-if="error">
      <p class="mb-2 text-danger" role="alert">{{ error }}</p>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="retry-today-panel"
        @click="emit('retry')"
      >
        다시 시도
      </BaseButton>
    </div>
    <template v-else-if="summary">
      <div class="flex flex-wrap items-center gap-3" data-today-review>
        <span>오늘 복습 {{ summary.todayReviewCount }}개</span>
        <BaseButton
          v-if="summary.todayReviewCount > 0"
          size="sm"
          to="/review"
          data-action="start-today"
        >
          시작
        </BaseButton>
      </div>
      <FactLine :items="facts" data-goal />
      <p v-if="summary.milestone" class="m-0" role="status" data-milestone>
        <BaseBadge tone="primary">{{ summary.milestone }}일 연속 학습했어요</BaseBadge>
      </p>
      <p v-if="target" class="m-0 text-sm" data-target>{{ target }}</p>
      <p v-if="summary.nextConcept" class="m-0 text-sm" data-next-concept>
        <span class="text-text-muted">다음에 배울 개념</span>
        <RouterLink
          :to="`/concepts/${summary.nextConcept.concept.id}`"
          class="mx-1 font-semibold"
          data-action="next-concept"
        >
          {{ summary.nextConcept.concept.name }}
        </RouterLink>
        <span class="text-text-muted">
          · {{ summary.nextConcept.analysisTitle }} 분석의 {{ summary.nextConcept.stage }}단계
        </span>
      </p>
      <LearningCalendar />
    </template>
  </div>
</template>
