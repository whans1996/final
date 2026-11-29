<script setup>
// SC-14 글 목록 한 행 (F-17 AC13). BE PostSummaryResponse 그대로 받는다. 모바일에서는 제목 줄과 정보 줄 두 줄이 된다.
import { computed } from 'vue'
import { ATTACHMENT_ICONS, authorName, boardChip, formatShortDate } from './boardTypes'

const props = defineProps({
  post: { type: Object, required: true },
})

const ATTACHMENT_LABELS = { ANALYSIS: '분석', CONCEPT: '카드' }

const attachment = computed(() => {
  const type = props.post.attachmentType
  return type ? `${ATTACHMENT_ICONS[type]} ${ATTACHMENT_LABELS[type]}` : ''
})
</script>

<template>
  <RouterLink
    :to="`/community/${post.id}`"
    class="group flex flex-col items-start gap-1 border-b border-border px-2 py-3 text-text no-underline sm:flex-row sm:items-center sm:justify-between sm:gap-4"
    :data-post-id="post.id"
  >
    <span class="flex w-full min-w-0 items-center gap-2 sm:w-auto">
      <span class="flex-none rounded-sm bg-bg px-2 text-xs text-text-muted" data-role="board">{{
        boardChip(post.boardType)
      }}</span>
      <span class="min-w-0 truncate group-hover:underline" data-role="title">{{ post.title }}</span>
      <span v-if="attachment" class="flex-none text-xs text-text-muted" data-role="attachment">{{
        attachment
      }}</span>
      <span class="flex-none text-xs text-primary" data-role="comments"
        >[{{ post.commentCount }}]</span
      >
    </span>
    <span class="flex flex-none gap-3 text-xs text-text-muted">
      <span data-role="author">{{ authorName(post) }}</span>
      <span data-role="date">{{ formatShortDate(post.createdAt) }}</span>
      <span data-role="views" :aria-label="`조회 ${post.viewCount}`"
        >조회 {{ post.viewCount }}</span
      >
    </span>
  </RouterLink>
</template>
