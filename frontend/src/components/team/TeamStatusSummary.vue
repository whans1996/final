<script setup>
// SC-41 팀 요약 (WP-10 AC10). 기간 안 합계이고 공개 수준 "숨김" 멤버는 빠진다 (서버 계산).
// 숫자 타일 대신 사실 한 줄 (FactLine, 확장 계획 2부 "피할 것")
import { computed } from 'vue'
import FactLine from '@/components/common/FactLine.vue'
import { TOTALS_HIDDEN_NOTE } from '@/components/team/teamLabels'

const props = defineProps({
  /** @type {import('@/api/teams').TeamStatusSummary} */
  summary: { type: Object, required: true },
})

const items = computed(() => {
  const s = props.summary
  const challenge = {
    label: '진행 중 목표 달성',
    value: `${s.achievedChallengeCount}/${s.ongoingChallengeCount}`,
  }
  // 역산할 수 있어 서버가 합계를 비웠으면 목표만 보인다 (#454)
  if (s.totalsHidden) return [challenge]
  const rate = s.reviewDoneRate == null ? '' : ` (${s.reviewDoneRate}%)`
  return [
    { label: '분석', value: `${s.analysisCount}개` },
    { label: '퀴즈 풀이', value: `${s.quizCount}개` },
    { label: '복습 완료', value: `${s.reviewDone}/${s.reviewDue}${rate}` },
    challenge,
  ]
})
</script>

<template>
  <section class="flex flex-col gap-1" data-role="team-summary">
    <FactLine :items="items" />
    <p v-if="summary.totalsHidden" class="m-0 text-sm text-text-muted" data-role="totals-hidden">
      {{ TOTALS_HIDDEN_NOTE }}
    </p>
    <p class="m-0 text-xs text-text-muted">
      멤버 {{ summary.countedMemberCount }}/{{ summary.memberCount }}명 합계 · 숨김 멤버 제외
    </p>
  </section>
</template>
