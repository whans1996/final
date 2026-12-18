<script setup>
// 팀 멤버 목록 (F-20a AC14). 닉네임(SC-18 링크), 수준 배지, 팀장 칩, 가입일.
// 팀장 화면이면 팀원 행에 "팀장 넘기기"(WP-3 AC16)와 "내보내기". 확인은 부모가 한다.
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { formatDate, levelLabel } from './teamLabels'

defineProps({
  members: { type: Array, required: true },
  canManage: { type: Boolean, default: false },
  busy: { type: Boolean, default: false },
})

const emit = defineEmits(['remove', 'transfer'])
</script>

<template>
  <ul class="m-0 list-none ps-0">
    <li
      v-for="member in members"
      :key="member.userId"
      class="flex flex-wrap items-center justify-between gap-2 border-b border-border py-3"
      :data-team-member="member.userId"
    >
      <div class="flex min-w-0 flex-wrap items-center gap-2">
        <RouterLink :to="`/users/${member.userId}`" class="font-semibold text-text wrap-anywhere">
          {{ member.nickname }}
        </RouterLink>
        <BaseBadge v-if="member.role === 'OWNER'" tone="primary" data-role="owner">팀장</BaseBadge>
        <BaseBadge v-if="levelLabel(member.level)" data-role="level">
          {{ levelLabel(member.level) }}
        </BaseBadge>
      </div>
      <div class="flex min-w-0 flex-wrap items-center gap-2">
        <span class="text-sm text-text-muted" data-role="joined">{{
          formatDate(member.joinedAt)
        }}</span>
        <BaseButton
          v-if="canManage && member.role !== 'OWNER'"
          variant="secondary"
          size="sm"
          data-action="transfer-owner"
          :disabled="busy"
          @click="emit('transfer', member)"
        >
          팀장 넘기기
        </BaseButton>
        <BaseButton
          v-if="canManage && member.role !== 'OWNER'"
          variant="danger-outline"
          size="sm"
          data-action="remove-member"
          :disabled="busy"
          @click="emit('remove', member)"
        >
          내보내기
        </BaseButton>
      </div>
    </li>
  </ul>
</template>
