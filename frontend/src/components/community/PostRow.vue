<script setup>
// SC-14 글 목록 한 행 (F-17 AC13). BE PostSummaryResponse 그대로 받는다. 모바일에서는 제목 줄과 정보 줄 두 줄이 된다.
// UX-18 AC18 (시안 community): 줄 앞에 표지판. 물어보는 글(질문답변)은 파란 ?, 나누는 글은 주황 !
// UX-17 시안 Explore: 왼쪽은 게시판·큰 제목·첨부(클립 아이콘, 글은 화면 읽기용)·댓글 수, 오른쪽은 작성자·날짜·조회
import { computed } from 'vue'
import { Eye, MessageCircle, Paperclip } from 'lucide-vue-next'
import WaySign from '@/components/way/WaySign.vue'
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
    class="group flex min-w-0 items-start gap-3.5 rounded-sm py-3.5 text-text no-underline transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary sm:items-center"
    :data-post-id="post.id"
  >
    <WaySign class="shrink-0" :known="post.boardType !== 'QNA'" :size="36" />
    <span class="flex min-w-0 flex-1 flex-col gap-x-5 gap-y-1 sm:flex-row sm:items-center">
      <span class="flex min-w-0 flex-1 flex-col gap-0.5">
        <span class="text-sm text-text-muted" data-role="board">{{
          boardChip(post.boardType)
        }}</span>
        <span class="flex min-w-0 items-center gap-2">
          <b class="min-w-0 font-bold wrap-anywhere group-hover:underline" data-role="title">{{
            post.title
          }}</b>
          <span
            v-if="attachment"
            class="inline-flex flex-none text-text-muted"
            data-role="attachment"
            ><Paperclip class="size-4.5" aria-hidden="true" /><span class="sr-only">{{
              attachment
            }}</span></span
          >
          <!-- UX-1 (AU-1 AC54): 댓글 수는 [2] 대신 말풍선 아이콘 + 숫자, 0이면 숨긴다 -->
          <span
            v-if="post.commentCount > 0"
            class="inline-flex flex-none items-center gap-1 font-num text-sm font-bold text-primary"
            data-role="comments"
            ><MessageCircle class="size-4.5" aria-hidden="true" /><span class="sr-only">댓글</span
            >{{ post.commentCount }}</span
          >
        </span>
      </span>
      <span
        class="flex flex-none flex-wrap items-center gap-x-3 gap-y-0.5 text-sm text-text-muted sm:max-w-60 sm:justify-end"
      >
        <span class="sm:basis-full sm:text-end" data-role="author">{{ authorName(post) }}</span>
        <span data-role="date">{{ formatShortDate(post.createdAt) }}</span>
        <span class="inline-flex items-center gap-1" data-role="views"
          ><Eye class="size-4" aria-hidden="true" /><span class="sr-only">조회</span
          ><span class="font-num">{{ post.viewCount }}</span></span
        >
      </span>
    </span>
  </RouterLink>
</template>
