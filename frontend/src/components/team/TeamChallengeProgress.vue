<script setup>
// SC-24 팀 목표 하나의 멤버별 진행 (F-20c AC12). 달성 판정은 서버 값을 그대로 쓴다.
import BaseBadge from '@/components/common/BaseBadge.vue'
import { attemptRate, challengeStatusLabel, shortDate } from './teamLabels'

defineProps({
  challenge: { type: Object, required: true },
})
</script>

<template>
  <div class="flex min-w-0 flex-col gap-2" :data-challenge="challenge.challengeId">
    <p class="flex flex-wrap items-center gap-2">
      <strong data-role="goal">
        정답률 {{ challenge.targetRate }}% 이상 · {{ shortDate(challenge.startDate) }} ~
        {{ shortDate(challenge.endDate) }}
      </strong>
      <!-- 진행 중만 primary로 강조한다 (예정·종료는 neutral) -->
      <BaseBadge :tone="challenge.status === 'ONGOING' ? 'primary' : 'neutral'" data-role="status">
        {{ challengeStatusLabel(challenge) }}
      </BaseBadge>
    </p>
    <p class="flex flex-wrap items-center gap-2">
      <span data-role="progress"
        >{{ challenge.achievedMemberCount }}/{{ challenge.memberCount }}명 달성</span
      >
      <BaseBadge v-if="challenge.achieved" tone="primary" data-role="achieved">달성</BaseBadge>
      <BaseBadge v-else-if="challenge.status === 'ENDED'" tone="danger" data-role="missed">
        미달성
      </BaseBadge>
    </p>
    <ul class="m-0 flex list-none flex-col gap-1 ps-0">
      <li
        v-for="m in challenge.members"
        :key="m.userId"
        class="flex min-w-0 flex-wrap items-center gap-2"
        :data-challenge-member="m.userId"
      >
        <span class="wrap-anywhere">{{ m.nickname }}</span>
        <span class="text-sm text-text-muted" data-role="result">
          <template v-if="m.attempt">
            {{ m.attempt.score }}/{{ m.attempt.total }} ({{ attemptRate(m.attempt) }}%)
          </template>
          <template v-else>기간 안 풀이 없음</template>
        </span>
        <BaseBadge v-if="m.achieved" tone="primary" data-role="member-achieved">달성</BaseBadge>
      </li>
    </ul>
  </div>
</template>
