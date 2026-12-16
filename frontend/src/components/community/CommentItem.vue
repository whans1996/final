<script setup>
// 댓글 한 개 (F-18 AC11·AC13). 내 댓글이면 머리 줄에 "수정"·"삭제" 글자 버튼(모바일도 같은 배치).
// 수정 중 여부는 부모가 정한다(한 번에 한 댓글). 저장·삭제에 성공하거나 이미 지워진 댓글(POST_003)이면 changed를 올려 부모가 목록을 다시 받는다.
// 내용은 텍스트 보간 + pre-wrap으로 글자 그대로 보여 준다 (v-html 금지, spec 5절).
// WP-13b AC12: 답글은 한 단계 들여쓰고 "@닉네임"을 앞에 붙인다. 자리표시(deleted)는 "삭제된 댓글입니다"만, 버튼 없이.
// 회원(replyable)에게 "답글" 버튼 → reply. 알림 링크 #comment-{id}가 찾을 수 있게 li에 id를 단다 (강조는 부모가 highlighted로).
// NU-1h AC-H1 (시안 Q-Social 글 상세): 머리 글자 동그라미 + 본문. 연출(이 화면 하나): 알림에서 연 댓글(highlighted)은
// 왼쪽 길 색 막대를 두고 본문에 형광펜을 한 번 칠한다(TextHighlighter). 강조가 풀려도 칠한 형광펜은 남는다. 동작 줄이기면 칠해진 채로 보인다.
import { computed, ref, watch } from 'vue'
import TextHighlighter from '@/components/motion/TextHighlighter.vue'
import { RouterLink } from 'vue-router'
import { deleteComment, updateComment } from '@/api/posts'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import CommentForm from '@/components/community/CommentForm.vue'
import ReportDialog from '@/components/community/ReportDialog.vue'
import { authorName, formatDateTime } from '@/components/community/boardTypes'
import { askConfirm } from '@/composables/useConfirmDialog'

const props = defineProps({
  comment: { type: Object, required: true },
  postId: { type: Number, required: true },
  mine: { type: Boolean, default: false },
  editing: { type: Boolean, default: false },
  replyable: { type: Boolean, default: false },
  highlighted: { type: Boolean, default: false },
  /** WP-13b AC22: ADMIN이면 남의 댓글에 "삭제(관리자)" */
  admin: { type: Boolean, default: false },
  /** WP-13b AC23: 로그인한 회원의 남의 댓글이면 "신고" */
  reportable: { type: Boolean, default: false },
})
const emit = defineEmits(['edit', 'cancel', 'changed', 'reply'])

// 한 번 강조된 댓글은 형광펜이 남는다 (부모의 highlighted는 2초 뒤 풀린다)
const marked = ref(false)
watch(
  () => props.highlighted,
  (on) => on && (marked.value = true),
  { immediate: true },
)
const initial = computed(() => (authorName(props.comment) || '?').slice(0, 1).toUpperCase())

const draft = ref('')
const saving = ref(false)
const deleting = ref(false)
const fieldError = ref('')
const error = ref('')

// 수정을 열 때마다 원래 내용으로 채운다 ("취소" 뒤 다시 열어도 고치다 만 값이 남지 않는다)
watch(
  () => props.editing,
  (editing) => {
    fieldError.value = ''
    error.value = ''
    if (editing) draft.value = props.comment.content
  },
  { immediate: true },
)

async function onSave() {
  saving.value = true
  fieldError.value = ''
  error.value = ''
  try {
    await updateComment(props.postId, props.comment.id, { content: draft.value })
    emit('changed')
  } catch (e) {
    if (errorCode(e) === 'COMMON_400') fieldError.value = errorDetails(e).content ?? errorMessage(e)
    else error.value = errorMessage(e)
  } finally {
    saving.value = false
  }
}

const adminDeleteOpen = ref(false)
const reportOpen = ref(false)
const reported = ref(false)

async function onAdminDelete() {
  deleting.value = true
  error.value = ''
  try {
    await deleteComment(props.postId, props.comment.id)
    adminDeleteOpen.value = false
    emit('changed')
  } catch (e) {
    adminDeleteOpen.value = false
    error.value = errorMessage(e)
    if (errorCode(e) === 'POST_003') emit('changed')
  } finally {
    deleting.value = false
  }
}

async function onDelete() {
  if (!(await askConfirm('이 댓글을 삭제할까요?'))) return
  deleting.value = true
  error.value = ''
  try {
    await deleteComment(props.postId, props.comment.id)
    emit('changed')
  } catch (e) {
    error.value = errorMessage(e)
    // 이미 지워진 댓글(다른 탭·기기에서 삭제)이면 목록을 다시 받아 화면에서도 뺀다
    if (errorCode(e) === 'POST_003') emit('changed')
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <li
    :id="`comment-${comment.id}`"
    class="flex scroll-mt-20 gap-3.5 border-b border-border py-4"
    :class="[
      comment.parentId ? 'ps-6 sm:ps-12' : '',
      highlighted ? 'border-s-[3px] border-s-primary ps-3.5' : '',
    ]"
    :data-comment-id="comment.id"
    :data-reply="comment.parentId ? 'true' : undefined"
    :data-highlighted="highlighted ? 'true' : undefined"
  >
    <p v-if="comment.deleted" class="m-0 text-text-muted" data-role="comment-deleted">
      삭제된 댓글이에요
    </p>
    <template v-else>
      <span
        class="grid size-9 flex-none place-items-center rounded-full border border-border bg-surface-2 font-num text-sm font-bold"
        aria-hidden="true"
        >{{ initial }}</span
      >
      <div class="min-w-0 flex-1">
        <div class="mb-2 flex flex-wrap items-baseline gap-2 text-sm">
          <RouterLink
            v-if="comment.authorId !== null"
            :to="`/users/${comment.authorId}`"
            class="font-semibold text-text"
            data-role="comment-author"
          >
            {{ comment.authorNickname }}
          </RouterLink>
          <span v-else class="font-semibold text-text" data-role="comment-author">{{
            authorName(comment)
          }}</span>
          <time :datetime="comment.createdAt" class="text-text-muted" data-role="comment-date">
            {{ formatDateTime(comment.createdAt) }}
          </time>
          <span v-if="comment.edited" class="text-text-muted" data-role="edited">(수정됨)</span>
          <!-- 머리 줄 안의 글자 버튼이라 BaseButton(높이·배경 있음) 대신 토큰 클래스로 둔다 (CD-1b AC8).
             640px 미만은 BaseButton sm처럼 44px 누를 자리 (UC-9 U8, ST-1) -->
          <span
            v-if="(mine || replyable || reportable || admin) && !editing"
            class="ms-auto flex gap-2"
          >
            <button
              v-if="replyable"
              type="button"
              class="min-h-11 min-w-11 cursor-pointer border-0 bg-transparent p-0 sm:min-h-0 sm:min-w-0 text-text-muted hover:underline"
              data-action="reply-comment"
              @click="emit('reply')"
            >
              답글
            </button>
            <template v-if="mine">
              <button
                type="button"
                class="min-h-11 min-w-11 cursor-pointer border-0 bg-transparent p-0 sm:min-h-0 sm:min-w-0 text-text-muted hover:underline"
                data-action="edit-comment"
                @click="emit('edit')"
              >
                수정
              </button>
              <button
                type="button"
                class="min-h-11 min-w-11 cursor-pointer border-0 bg-transparent p-0 sm:min-h-0 sm:min-w-0 text-danger hover:underline disabled:cursor-not-allowed disabled:opacity-50"
                data-action="delete-comment"
                :disabled="deleting"
                @click="onDelete"
              >
                삭제
              </button>
            </template>
            <template v-else>
              <button
                v-if="reportable"
                type="button"
                class="min-h-11 min-w-11 cursor-pointer border-0 bg-transparent p-0 sm:min-h-0 sm:min-w-0 text-text-muted hover:underline"
                data-action="report-comment"
                @click="reportOpen = true"
              >
                신고
              </button>
              <button
                v-if="admin"
                type="button"
                class="min-h-11 min-w-11 cursor-pointer border-0 bg-transparent p-0 sm:min-h-0 sm:min-w-0 text-danger hover:underline disabled:cursor-not-allowed disabled:opacity-50"
                data-action="admin-delete-comment"
                :disabled="deleting"
                @click="adminDeleteOpen = true"
              >
                삭제(관리자)
              </button>
            </template>
          </span>
        </div>

        <CommentForm
          v-if="editing"
          v-model="draft"
          submit-label="저장"
          cancellable
          :saving="saving"
          :field-error="fieldError"
          @submit="onSave"
          @cancel="emit('cancel')"
        />
        <p
          v-else
          class="m-0 max-w-[70ch] leading-[1.8] whitespace-pre-wrap"
          data-role="comment-content"
        >
          <span
            v-if="comment.replyToNickname"
            class="me-1 font-semibold text-primary"
            data-role="reply-to"
            >@{{ comment.replyToNickname }}</span
          ><TextHighlighter v-if="marked" as="span" :delay="350" data-role="comment-mark">{{
            comment.content
          }}</TextHighlighter
          ><template v-else>{{ comment.content }}</template>
        </p>

        <p v-if="error" class="mt-2 mb-0 text-danger" role="alert" data-role="comment-error">
          {{ error }}
        </p>
        <p
          v-if="reported"
          class="mt-2 mb-0 text-sm text-text-muted"
          data-message="reported"
          role="status"
        >
          신고했어요
        </p>
        <ReportDialog
          v-if="reportable"
          v-model:open="reportOpen"
          :post-id="postId"
          :comment-id="comment.id"
          @reported="reported = true"
        />
        <ConfirmDialog
          v-if="admin"
          v-model:open="adminDeleteOpen"
          title="이 댓글을 삭제할까요?"
          message="관리자 권한으로 남의 댓글을 지워요. 답글이 있으면 '삭제된 댓글이에요'로 남아요."
          confirm-label="삭제"
          danger
          :loading="deleting"
          @confirm="onAdminDelete"
        />
      </div>
    </template>
  </li>
</template>
