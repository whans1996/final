<script setup>
// FR-1g 연속 기록 (AC82·AC83): 연속 n일 · 이번 달 남은 쉼(프리즈) n개. 축하는 7일 연속 때만 (BE milestone이 7일만 준다).
// XP·리그·리더보드는 없다 (결정 21). 연속이 0이면 "0일" 대신 시작 안내 한 줄.
import { computed } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import FactLine from '@/components/common/FactLine.vue'

const props = defineProps({
  /** LearningSummaryResponse */
  summary: { type: Object, required: true },
})

const streak = computed(() => props.summary.streak ?? 0)
const facts = computed(() => [
  {
    label: '이번 달 남은 쉼',
    value: `${props.summary.freezesLeft ?? 0}개`,
    attrs: { 'data-stat': 'freezes-left' },
  },
])
</script>

<template>
  <div class="flex flex-col gap-0.5" data-role="streak">
    <h2 class="sr-only">연속 기록</h2>
    <p v-if="streak > 0" class="m-0">
      <span class="font-num text-lg font-bold" data-field="streak">연속 {{ streak }}일</span>
    </p>
    <p v-else class="m-0 max-w-[15em] text-sm font-semibold" data-field="streak-start">
      오늘 목표를 채우면 연속 기록이 시작돼요
    </p>
    <FactLine
      :items="facts"
      class="font-sans! text-xs"
      title="하루 쉬어도 쉼이 남아 있으면 연속이 이어져요."
    />
    <p class="sr-only">하루 쉬어도 쉼이 남아 있으면 연속이 이어져요.</p>
    <p v-if="summary.milestone === 7" class="m-0" role="status" data-milestone>
      <BaseBadge tone="primary">7일 연속 학습했어요</BaseBadge>
    </p>
  </div>
</template>
