<script setup>
// 팔로워·팔로잉 목록의 한 사람 (F-04 AC10). 이니셜·닉네임(SC-18 링크)·수준 배지.
// NU-1h AC-H1 (시안 Q-Social 팔로우): 머리 글자 동그라미·닉네임·수준 칩 한 줄. 연출 없음
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { LEVELS } from '@/utils/authValidation'

const props = defineProps({
  user: { type: Object, required: true },
})

const initial = computed(() => ([...(props.user.nickname ?? '')][0] ?? '?').toUpperCase())
const levelLabel = computed(() => LEVELS.find((l) => l.value === props.user.level)?.label ?? '')
</script>

<template>
  <li
    class="flex items-center gap-3.5 border-b border-border px-1 py-3"
    :data-follow-user="user.id"
  >
    <RouterLink
      :to="`/users/${user.id}`"
      class="group flex min-w-0 flex-1 items-center gap-3.5 text-text no-underline"
    >
      <span
        class="inline-flex size-10 flex-none items-center justify-center rounded-full border border-border bg-surface-2 font-num font-bold"
        aria-hidden="true"
        data-role="avatar"
        >{{ initial }}</span
      >
      <b class="truncate group-hover:underline">{{ user.nickname }}</b>
    </RouterLink>
    <span
      v-if="levelLabel"
      class="inline-flex h-7 flex-none items-center rounded-full border border-border px-2.5 text-xs leading-none font-bold"
      data-role="level"
      >{{ levelLabel }}</span
    >
  </li>
</template>
