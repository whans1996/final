<script setup>
// 팔로워·팔로잉 목록의 한 사람 (F-04 AC10). 머리 글자·닉네임(프로필 링크)·수준.
// UX-17 AC38: 줄마다 팔로우·취소 버튼을 둔다. 요청은 목록 화면이 하고 여기서는 누름만 알린다. 나 자신에게는 버튼 대신 "나".
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import RowItem from '@/components/common/RowItem.vue'
import FollowButton from '@/components/follow/FollowButton.vue'
import { LEVELS } from '@/utils/authValidation'

const props = defineProps({
  user: { type: Object, required: true },
  isSelf: { type: Boolean, default: false },
  pending: { type: Boolean, default: false },
  /** 이 줄의 팔로우·취소가 실패한 까닭 */
  error: { type: String, default: '' },
})
defineEmits(['toggle'])

const initial = computed(() => ([...(props.user.nickname ?? '')][0] ?? '?').toUpperCase())
const levelLabel = computed(() => LEVELS.find((l) => l.value === props.user.level)?.label ?? '')
</script>

<template>
  <RowItem :data-follow-user="user.id">
    <div class="flex items-center gap-3.5">
      <RouterLink
        :to="`/users/${user.id}`"
        class="group flex min-h-11 min-w-0 flex-1 items-center gap-3.5 rounded-sm text-text no-underline focus-visible:outline-2 focus-visible:outline-primary"
      >
        <span
          class="inline-flex size-11 flex-none items-center justify-center rounded-full bg-primary-soft text-lg font-bold text-primary"
          aria-hidden="true"
          data-role="avatar"
          >{{ initial }}</span
        >
        <span class="flex min-w-0 flex-col">
          <b class="truncate group-hover:underline">{{ user.nickname }}</b>
          <span v-if="levelLabel" class="text-text-muted" data-role="level">{{ levelLabel }}</span>
        </span>
      </RouterLink>
      <BaseBadge v-if="isSelf" data-role="me">나</BaseBadge>
      <FollowButton
        v-else
        :following="Boolean(user.following)"
        :nickname="user.nickname"
        :pending="pending"
        @click="$emit('toggle', user)"
      />
    </div>
    <p v-if="error" class="m-0 mt-1 text-danger" role="alert">{{ error }}</p>
  </RowItem>
</template>
