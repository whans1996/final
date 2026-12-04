<script setup>
// 내 팀 목록 카드 (F-20a AC12). 이름, 역할 칩, 인원, 소개(없으면 생략). 누르면 SC-23.
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { roleLabel } from './teamLabels'

defineProps({
  team: { type: Object, required: true },
})
</script>

<template>
  <!-- 카드 전체가 링크라 BaseCard(as는 태그 이름만 받는다) 대신 같은 카드 토큰 클래스를 링크에 단다 -->
  <RouterLink
    :to="`/teams/${team.id}`"
    class="flex flex-col gap-2 rounded-md border border-border bg-surface p-4 text-text no-underline shadow-1 transition-colors hover:border-primary dark:bg-surface-raised"
    :data-team-card="team.id"
  >
    <div class="flex items-center justify-between gap-2">
      <strong class="min-w-0 wrap-anywhere" data-role="name">{{ team.name }}</strong>
      <BaseBadge
        class="flex-none"
        :tone="team.myRole === 'OWNER' ? 'primary' : 'neutral'"
        data-role="role"
      >
        {{ roleLabel(team.myRole) }}
      </BaseBadge>
    </div>
    <p class="text-sm text-text-muted" data-role="count">{{ team.memberCount }}명</p>
    <p v-if="team.description" class="wrap-anywhere" data-role="description">
      {{ team.description }}
    </p>
  </RouterLink>
</template>
