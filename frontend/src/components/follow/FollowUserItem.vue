<script setup>
// 팔로워·팔로잉 목록의 한 사람 (F-04 AC10). 이니셜·닉네임(SC-18 링크)·수준 배지.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { LEVELS } from '@/utils/authValidation'

const props = defineProps({
  user: { type: Object, required: true },
})

const initial = computed(() => ([...(props.user.nickname ?? '')][0] ?? '?').toUpperCase())
const levelLabel = computed(() => LEVELS.find((l) => l.value === props.user.level)?.label ?? '')
</script>

<template>
  <li
    class="flex items-center justify-between gap-3 border-b border-border py-3"
    :data-follow-user="user.id"
  >
    <RouterLink
      :to="`/users/${user.id}`"
      class="group flex min-w-0 items-center gap-3 text-text no-underline"
    >
      <span
        class="inline-flex size-9 flex-none items-center justify-center rounded-full bg-primary-soft font-bold text-primary"
        aria-hidden="true"
        data-role="avatar"
        >{{ initial }}</span
      >
      <span class="font-semibold group-hover:underline">{{ user.nickname }}</span>
    </RouterLink>
    <BaseBadge v-if="levelLabel" tone="primary" data-role="level">{{ levelLabel }}</BaseBadge>
  </li>
</template>
