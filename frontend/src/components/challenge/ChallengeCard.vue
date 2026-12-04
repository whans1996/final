<script setup>
// SC-12 챌린지 카드 (F-25 AC12). 공개 목록 항목(ChallengeSummaryResponse)과 내 챌린지 항목(MyChallengeResponse)을 함께 받는다.
// 내 챌린지 항목은 progress가 있으므로 참여자 수 대신 달성도 바를 보여 준다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { goalIcon, goalLabel, periodLabel } from '@/components/challenge/labels'
import ChallengeProgressBar from '@/components/challenge/ChallengeProgressBar.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'

const props = defineProps({
  challenge: { type: Object, required: true },
})

const isMine = computed(() => typeof props.challenge.progress === 'number')
</script>

<template>
  <!-- 이미지가 카드 끝까지 닿아야 해서 BaseCard(p-4) 대신 토큰 클래스로 그린다 -->
  <RouterLink
    :to="`/challenges/${challenge.id}`"
    class="flex h-full flex-col overflow-hidden rounded-sm border border-border bg-surface text-text no-underline hover:border-primary"
    :data-challenge-id="challenge.id"
  >
    <img
      v-if="challenge.imageUrl"
      class="block aspect-video w-full object-cover"
      :src="challenge.imageUrl"
      alt=""
      loading="lazy"
    />
    <span
      v-else
      class="flex aspect-video w-full items-center justify-center bg-bg text-[2.5rem]"
      :data-thumb="challenge.goalType"
      aria-hidden="true"
      >{{ goalIcon(challenge.goalType) }}</span
    >

    <div class="flex flex-col gap-1 px-4 pt-3 pb-4">
      <div class="flex gap-1 empty:hidden">
        <BaseBadge v-if="challenge.joined" tone="primary" data-badge="joined">참여 중</BaseBadge>
        <BaseBadge v-if="challenge.completedAt" tone="success" data-badge="completed"
          >달성</BaseBadge
        >
      </div>
      <strong class="wrap-anywhere" data-field="title">{{ challenge.title }}</strong>
      <span class="text-sm text-text-muted" data-field="period">{{
        periodLabel(challenge.startDate, challenge.endDate)
      }}</span>
      <span class="text-sm text-text-muted">
        <span data-field="goal">{{ goalLabel(challenge.goalType, challenge.goalValue) }}</span>
        <template v-if="!isMine">
          · <span data-field="participants">참여자 {{ challenge.participantCount }}명</span>
        </template>
      </span>
      <ChallengeProgressBar
        v-if="isMine"
        :progress="challenge.progress"
        :goal-value="challenge.goalValue"
      />
    </div>
  </RouterLink>
</template>
