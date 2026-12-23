<script setup>
// 피드 항목 하나 (F-04 AC11, SC-17). 1줄 이니셜·닉네임(SC-18 링크)·상대 시각, 2줄 종류별 문장·대상 링크.
// UX-18 AC18 (시안 feed): 캐릭터 얼굴 + 닉네임·문장·대상 + 시각, 아래에 가는 줄. 날짜 묶음 제목은 FeedList가 단다
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { FEED_TYPES } from '@/components/feed/feedTypes'
import { formatRelativeTime } from '@/utils/relativeTime'
import BuddyFace from '@/components/way/BuddyFace.vue'

const props = defineProps({
  item: { type: Object, required: true },
  now: { type: Date, default: () => new Date() },
})

const kind = computed(() => FEED_TYPES[props.item.type] ?? null)
const when = computed(() => formatRelativeTime(props.item.createdAt, props.now))
</script>

<template>
  <li
    v-if="kind"
    class="flex min-w-0 items-center gap-3.5 border-b-2 border-border py-3.5"
    :data-activity="item.id"
  >
    <RouterLink
      :to="`/users/${item.actor.id}`"
      class="inline-flex shrink-0 rounded-full no-underline"
      data-link="actor-avatar"
      tabindex="-1"
      aria-hidden="true"
    >
      <BuddyFace :name="item.actor.nickname" :size="48" data-role="avatar" />
    </RouterLink>
    <div
      class="flex min-w-0 flex-1 flex-col gap-x-4 gap-y-0.5 sm:flex-row sm:items-center"
      data-role="line"
    >
      <p class="m-0 min-w-0 flex-1 wrap-anywhere">
        <span class="block text-sm text-text-muted">
          <RouterLink
            :to="`/users/${item.actor.id}`"
            class="me-1 font-bold text-text no-underline hover:underline"
            data-link="actor"
            >{{ item.actor.nickname }}</RouterLink
          >
          <span data-role="sentence">{{ kind.sentence }}</span>
        </span>
        <!-- UX-1: 한 줄에 밑줄 링크가 셋이라 시끄러웠다 → 밑줄은 올렸을 때만 -->
        <RouterLink
          :to="kind.to(item.target.id)"
          class="font-bold text-text no-underline hover:underline"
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
      <time class="flex-none text-sm text-text-muted" :datetime="item.createdAt">{{ when }}</time>
    </div>
  </li>
</template>
