<script setup>
// 피드 항목 하나 (F-04 AC11, SC-17). 1줄 이니셜·닉네임(SC-18 링크)·상대 시각, 2줄 종류별 문장·대상 링크.
// NU-1h AC-H1 (시안 Q-Social 피드): 시간 줄 위의 머리 글자 동그라미(길 색 테두리) + 카드(닉네임·문장·대상, 시각). 시간 줄은 FeedView가 그린다
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { Clock } from 'lucide-vue-next'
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
  <li
    v-if="kind"
    class="relative z-[1] grid grid-cols-[44px_1fr] items-start gap-4"
    :data-activity="item.id"
  >
    <RouterLink
      :to="`/users/${item.actor.id}`"
      class="inline-flex rounded-full no-underline"
      data-link="actor-avatar"
      tabindex="-1"
    >
      <span
        class="inline-flex size-11 items-center justify-center rounded-full border-2 border-primary bg-surface font-num text-lg font-bold text-text"
        aria-hidden="true"
        data-role="avatar"
        >{{ initial }}</span
      >
    </RouterLink>
    <div class="flex min-w-0 flex-col gap-1 rounded-md border border-border bg-surface px-4.5 py-3">
      <p class="m-0 wrap-anywhere">
        <RouterLink
          :to="`/users/${item.actor.id}`"
          class="me-1 font-bold text-text no-underline hover:underline"
          data-link="actor"
          >{{ item.actor.nickname }}</RouterLink
        >
        <span data-role="sentence">{{ kind.sentence }}</span>
        <span aria-hidden="true"> · </span>
        <!-- UX-1: 한 줄에 밑줄 링크가 셋이라 시끄러웠다 → 밑줄은 올렸을 때만 -->
        <RouterLink
          :to="kind.to(item.target.id)"
          class="font-semibold no-underline hover:underline"
          data-link="target"
        >
          {{ item.target.title }}
          <span
            v-if="item.target.rating != null"
            class="ms-1 font-num text-primary"
            data-role="rating"
            >★{{ item.target.rating }}</span
          >
        </RouterLink>
      </p>
      <p class="m-0 flex items-center gap-1.5 text-sm text-text-muted">
        <Clock class="size-4" aria-hidden="true" />
        <time :datetime="item.createdAt">{{ when }}</time>
      </p>
    </div>
  </li>
</template>
