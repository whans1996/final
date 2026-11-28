<script setup>
// 피드 항목 하나 (F-04 AC11, SC-17). 1줄 이니셜·닉네임(SC-18 링크)·상대 시각, 2줄 종류별 문장·대상 링크.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { FEED_TYPES } from '@/components/feed/feedTypes'
import { formatRelativeTime } from '@/utils/relativeTime'

const props = defineProps({
  item: { type: Object, required: true },
  now: { type: Date, default: () => new Date() },
})

const kind = computed(() => FEED_TYPES[props.item.type] ?? null)
const initial = computed(() => ([...(props.item.actor.nickname ?? '')][0] ?? '?').toUpperCase())
const when = computed(() => formatRelativeTime(props.item.createdAt, props.now))
</script>

<template>
  <li v-if="kind" class="flex flex-col gap-2 border-b border-border py-4" :data-activity="item.id">
    <div class="flex min-w-0 items-center gap-2">
      <RouterLink
        :to="`/users/${item.actor.id}`"
        class="inline-flex no-underline"
        data-link="actor-avatar"
        tabindex="-1"
      >
        <span
          class="inline-flex size-8 items-center justify-center rounded-full bg-primary-soft font-bold text-primary"
          aria-hidden="true"
          data-role="avatar"
          >{{ initial }}</span
        >
      </RouterLink>
      <RouterLink
        :to="`/users/${item.actor.id}`"
        class="min-w-0 font-semibold text-text"
        data-link="actor"
        >{{ item.actor.nickname }}</RouterLink
      >
      <time :datetime="item.createdAt" class="ms-auto flex-none text-sm text-text-muted">{{
        when
      }}</time>
    </div>
    <p class="m-0">
      <span class="text-text-muted" data-role="sentence">{{ kind.sentence }}</span>
      <span aria-hidden="true"> · </span>
      <RouterLink :to="kind.to(item.target.id)" data-link="target">
        {{ item.target.title }}
        <span v-if="item.target.rating != null" class="ms-1 text-warning" data-role="rating"
          >★{{ item.target.rating }}</span
        >
      </RouterLink>
    </p>
  </li>
</template>
