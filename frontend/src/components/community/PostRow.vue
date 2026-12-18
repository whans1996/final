<script setup>
// SC-14 글 목록 한 행 (F-17 AC13). BE PostSummaryResponse 그대로 받는다. 모바일에서는 제목 줄과 정보 줄 두 줄이 된다.
// NU-1h AC-H1 (시안 Q-Social 커뮤니티): 게시판 칩 | 제목·첨부(클립 아이콘, 글은 화면 읽기용)·댓글 수 | 작성자·날짜·조회. 연출 없음
import { computed } from 'vue'
import { Eye, MessageCircle, Paperclip } from 'lucide-vue-next'
import { ATTACHMENT_ICONS, authorName, boardChip, formatShortDate } from './boardTypes'

const props = defineProps({
  post: { type: Object, required: true },
})

const ATTACHMENT_LABELS = { ANALYSIS: '분석', CONCEPT: '카드' }
// 시안 칩 테두리: Q&A 길 색, 후기 초록, 자유 잉크 선 (글자가 게시판을 말한다)
const BOARD_TONES = { QNA: 'border-primary text-primary', REVIEW: 'border-success text-success' }

const attachment = computed(() => {
  const type = props.post.attachmentType
  return type ? `${ATTACHMENT_ICONS[type]} ${ATTACHMENT_LABELS[type]}` : ''
})
</script>

<template>
  <RouterLink
    :to="`/community/${post.id}`"
    class="group grid grid-cols-1 items-center gap-1 rounded-sm px-2 py-2.5 text-text no-underline hover:bg-surface sm:min-h-16 sm:grid-cols-[84px_1fr_auto] sm:gap-4"
    :data-post-id="post.id"
  >
    <span
      class="inline-flex h-7 items-center justify-self-start rounded-full border px-2.5 text-xs leading-none font-bold whitespace-nowrap"
      :class="BOARD_TONES[post.boardType] ?? 'border-border'"
      data-role="board"
      >{{ boardChip(post.boardType) }}</span
    >
    <span class="flex min-w-0 items-center gap-2">
      <b class="min-w-0 truncate font-semibold group-hover:underline" data-role="title">{{
        post.title
      }}</b>
      <span v-if="attachment" class="inline-flex flex-none text-text-muted" data-role="attachment"
        ><Paperclip class="size-4" aria-hidden="true" /><span class="sr-only">{{
          attachment
        }}</span></span
      >
      <!-- UX-1 (AU-1 AC54): 댓글 수는 [2] 대신 말풍선 아이콘 + 숫자, 0이면 숨긴다 -->
      <span
        v-if="post.commentCount > 0"
        class="inline-flex flex-none items-center gap-1 font-num text-sm font-bold text-primary"
        data-role="comments"
        ><MessageCircle class="size-4" aria-hidden="true" /><span class="sr-only">댓글</span
        >{{ post.commentCount }}</span
      >
    </span>
    <span class="flex flex-none flex-wrap items-center gap-x-3.5 gap-y-1 text-sm text-text-muted">
      <span data-role="author">{{ authorName(post) }}</span>
      <span data-role="date">{{ formatShortDate(post.createdAt) }}</span>
      <span class="inline-flex items-center gap-1" data-role="views"
        ><Eye class="size-4" aria-hidden="true" /><span class="sr-only">조회</span
        ><span class="font-num">{{ post.viewCount }}</span></span
      >
    </span>
  </RouterLink>
</template>
