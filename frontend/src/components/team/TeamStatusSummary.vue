<script setup>
// SC-41 팀 요약 (WP-10 AC10). 기간 안 합계이고 공개 수준 "숨김" 멤버는 빠진다 (서버 계산).
// 숫자 타일 대신 사실 한 줄 (FactLine, 확장 계획 2부 "피할 것")
import { computed } from 'vue'
import FactLine from '@/components/common/FactLine.vue'

const props = defineProps({
  /** @type {import('@/api/teams').TeamStatusSummary} */
  summary: { type: Object, required: true },
})

const items = computed(() => {
  const s = props.summary
  const rate = s.reviewDoneRate == null ? '' : ` (${s.reviewDoneRate}%)`
  return [
    { label: '분석', value: `${s.analysisCount}개` },
    { label: '퀴즈 풀이', value: `${s.quizCount}개` },
    { label: '복습 완료', value: `${s.reviewDone}/${s.reviewDue}${rate}` },
    { label: '진행 중 목표 달성', value: `${s.achievedChallengeCount}/${s.ongoingChallengeCount}` },
  ]
})
</script>

<template>
  <section class="flex flex-col gap-1" data-role="team-summary">
    <FactLine :items="items" />
    <p class="m-0 text-xs text-text-muted">
      멤버 {{ summary.countedMemberCount }}/{{ summary.memberCount }}명 합계 · 숨김 멤버 제외
    </p>
  </section>
</template>
