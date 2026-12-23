<script setup>
// 참여한 챌린지 짧은 목록 (F-25 AC14 대시보드 "참여 중 챌린지", AC15 프로필 "참여 챌린지"). 불러오기는 각 절이 한다.
// today를 주면 기간 대신 종료까지 남은 D-n을 보여 준다 (대시보드는 진행 중만 보이므로).
import { RouterLink } from 'vue-router'
import { periodLabel } from '@/components/challenge/labels'
import ChallengeProgressBar from '@/components/challenge/ChallengeProgressBar.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { dDayLabel } from '@/utils/seoulDate'

defineProps({
  items: { type: Array, required: true },
  /** 서울 오늘 'yyyy-MM-dd' */
  today: { type: String, default: '' },
})
</script>

<template>
  <ul class="m-0 list-none p-0 [&>li:last-child]:border-b-0">
    <li v-for="c in items" :key="c.id" class="border-b-2 border-border">
      <!-- 줄 전체가 링크인 평범한 줄 (UX-18) -->
      <RouterLink
        :to="`/challenges/${c.id}`"
        class="flex flex-col gap-1.5 rounded-sm py-3.5 text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
        :data-challenge-id="c.id"
      >
        <span class="flex items-center gap-2">
          <strong class="min-w-0 wrap-anywhere" data-field="title">{{ c.title }}</strong>
          <BaseBadge v-if="c.completedAt" tone="success" class="shrink-0" data-badge="completed"
            >달성</BaseBadge
          >
        </span>
        <span v-if="today" class="text-sm text-text-muted" data-field="dday">{{
          dDayLabel(today, c.endDate)
        }}</span>
        <span v-else class="text-sm text-text-muted" data-field="period">{{
          periodLabel(c.startDate, c.endDate)
        }}</span>
        <ChallengeProgressBar :progress="c.progress" :goal-value="c.goalValue" />
      </RouterLink>
    </li>
  </ul>
</template>
