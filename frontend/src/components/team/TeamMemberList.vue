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
      class="flex flex-wrap items-center gap-x-3 gap-y-2 border-t-2 border-border py-3 first:border-t-0"
      :data-team-member="member.userId"
    >
      <span
        class="grid size-11 shrink-0 place-items-center rounded-full bg-primary-soft font-bold text-primary"
        aria-hidden="true"
        >{{ member.nickname.slice(0, 1) }}</span
      >
      <div class="min-w-0 flex-[1_1_8rem]">
        <RouterLink
          :to="`/users/${member.userId}`"
          class="font-bold text-text no-underline wrap-anywhere hover:underline"
          >{{ member.nickname }}</RouterLink
        >
        <span class="block text-sm text-text-muted"
          ><span data-role="joined">{{ formatDate(member.joinedAt) }}</span> 가입</span
        >
      </div>
      <div class="flex flex-wrap items-center gap-1.5">
        <BaseBadge v-if="member.role === 'OWNER'" tone="primary" data-role="owner">팀장</BaseBadge>
        <BaseBadge v-if="levelLabel(member.level)" data-role="level">
          {{ levelLabel(member.level) }}
        </BaseBadge>
      </div>
      <div
        v-if="canManage && member.role !== 'OWNER'"
        class="flex w-full flex-wrap items-center gap-2 ps-14 min-[1240px]:w-auto min-[1240px]:ps-0"
      >
        <BaseButton
          variant="secondary"
          size="sm"
          data-action="transfer-owner"
          :disabled="busy"
          @click="emit('transfer', member)"
        >
          팀장 넘기기
        </BaseButton>
        <BaseButton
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
