<script setup>
// SC-41 팀 요약 (WP-10 AC10, NU-3 AC19). 기간 안 합계이고 공개 수준 "숨김" 멤버는 빠진다 (서버 계산).
// 시안처럼 숫자 4칸 카드(진행 중 목표·분석·퀴즈 풀이·복습 완료). 글꼴은 본문 글꼴(고정폭·넓은 자간 아님, 04 N6).
// 4개가 모두 0이면 카드 대신 "이번 기간 기록이 없어요" 한 줄(C8, 이전 화면의 no-activity 문구를 흡수).
import { computed } from 'vue'
import { TOTALS_HIDDEN_NOTE } from '@/components/team/teamLabels'

const props = defineProps({
  /** @type {import('@/api/teams').TeamStatusSummary} */
  summary: { type: Object, required: true },
})

const cards = computed(() => {
  const s = props.summary
  const goals = {
    key: 'goals',
    label: '진행 중 목표',
    value: s.ongoingChallengeCount,
    unit: '개',
    note: `달성 ${s.achievedChallengeCount}`,
  }
  // 역산할 수 있어 서버가 합계를 비웠으면 목표만 보인다 (#454)
  if (s.totalsHidden) return [goals]
  return [
    goals,
    { key: 'analysis', label: '분석', value: s.analysisCount, unit: '개' },
    { key: 'quiz', label: '퀴즈 풀이', value: s.quizCount, unit: '개' },
    {
      key: 'review',
      label: '복습 완료',
      value: s.reviewDone,
      unit: `/${s.reviewDue}`,
      note: s.reviewDoneRate == null ? '' : `${s.reviewDoneRate}%`,
    },
  ]
})

// 합계를 숨겼으면(#454) 활동이 없는지 알 수 없다
const noActivity = computed(() => {
  const s = props.summary
  if (s.totalsHidden) return false
  return (
    s.ongoingChallengeCount +
      (s.analysisCount ?? 0) +
      (s.quizCount ?? 0) +
      (s.reviewDone ?? 0) +
      (s.reviewCount ?? 0) ===
    0
  )
})
</script>

<template>
  <section
    class="flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
    data-role="team-summary"
    aria-label="팀 요약"
  >
    <p v-if="noActivity" class="m-0 text-text-muted" data-role="no-activity">
      이번 기간 기록이 없어요
    </p>
    <dl v-else class="m-0 grid grid-cols-2 gap-x-3 gap-y-5 sm:grid-cols-4">
      <div
        v-for="card in cards"
        :key="card.key"
        class="flex min-w-0 flex-col-reverse items-center justify-end gap-1 text-center"
        :data-stat="card.key"
      >
        <dt class="text-text">{{ card.label }}</dt>
        <dd class="m-0 flex flex-wrap items-baseline justify-center gap-x-1.5">
          <span
            ><strong class="text-[2.5rem] leading-none font-black sm:text-[3.25rem]">{{
              card.value
            }}</strong
            ><span class="font-bold">{{ card.unit }}</span></span
          >
          <template v-if="card.note">
            {{ ' ' }}<span class="text-sm text-text-muted">{{ card.note }}</span>
          </template>
        </dd>
      </div>
    </dl>
    <p v-if="summary.totalsHidden" class="m-0 text-sm text-text-muted" data-role="totals-hidden">
      {{ TOTALS_HIDDEN_NOTE }}
    </p>
    <p class="m-0 text-center text-sm text-text-muted">
      멤버 {{ summary.countedMemberCount }}/{{ summary.memberCount }}명 합계 · 숨김 멤버 제외
    </p>
  </section>
</template>
