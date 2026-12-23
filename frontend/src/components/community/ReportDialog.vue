<script setup>
// 글·댓글 신고 대화창 (WP-13b AC23). 사유 4개 라디오 중 하나를 골라 보낸다. 성공하면 닫고 reported를 올린다.
// 사유를 안 골랐거나 실패하면 대화창 안에 알린다.
import { ref, watch } from 'vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { reportComment, reportPost } from '@/api/posts'
import { errorMessage } from '@/api/http'
import { REPORT_REASONS } from '@/components/community/reportReasons'

const props = defineProps({
  postId: { type: Number, required: true },
  /** 없으면 글 신고 */
  commentId: { type: Number, default: null },
})
const open = defineModel('open', { type: Boolean, default: false })
const emit = defineEmits(['reported'])

const reason = ref('')
const sending = ref(false)
const error = ref('')

watch(open, (isOpen) => {
  if (isOpen) {
    reason.value = ''
    error.value = ''
  }
})

async function send() {
  if (!reason.value) {
    error.value = '신고 사유를 골라 주세요.'
    return
  }
  sending.value = true
  error.value = ''
  try {
    if (props.commentId == null) await reportPost(props.postId, reason.value)
    else await reportComment(props.postId, props.commentId, reason.value)
    open.value = false
    emit('reported')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <ConfirmDialog
    v-model:open="open"
    :title="commentId == null ? '이 글을 신고할까요?' : '이 댓글을 신고할까요?'"
    message="관리자가 확인한 뒤 처리해요."
    confirm-label="신고하기"
    initial-focus="cancel"
    :loading="sending"
    @confirm="send"
  >
    <fieldset class="m-0 flex flex-col gap-2 border-0 p-0">
      <legend class="mb-1 text-sm font-semibold">신고 사유</legend>
      <label
        v-for="item in REPORT_REASONS"
        :key="item.value"
        class="flex min-h-13 cursor-pointer items-center gap-3 rounded-sm border-2 border-card-line px-4 py-2 font-semibold hover:border-rail has-checked:border-primary has-checked:bg-primary-soft has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
      >
        <input
          v-model="reason"
          type="radio"
          name="report-reason"
          :value="item.value"
          class="m-0 size-5 shrink-0 accent-primary"
        />
        <span>{{ item.label }}</span>
      </label>
    </fieldset>
    <p v-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
  </ConfirmDialog>
</template>
