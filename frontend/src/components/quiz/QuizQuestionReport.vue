<script setup>
// 퀴즈 문항 "문항이 틀렸어요" 신고 (UC-2 R1 AC14). 퀴즈 결과·오답 노트 문항 아래에 붙는다.
// 버튼을 누르면 사유 4개·설명(선택, 300자) 폼이 열리고, 보내면 "신고했어요"로 바뀐다. 관리자가 이미 처리한 신고(409 QUIZ_003)면 그 사실을 알린다.
import { ref } from 'vue'
import { QUIZ_REPORT_REASONS, reportQuizQuestion } from '@/api/quizzes'
import { errorCode, errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  questionId: { type: Number, required: true },
})

const COMMENT_MAX = 300

const open = ref(false)
const reason = ref('WRONG_ANSWER')
const comment = ref('')
const sending = ref(false)
const sent = ref(false)
const error = ref('')

async function send() {
  if (sending.value) return
  sending.value = true
  error.value = ''
  try {
    await reportQuizQuestion(props.questionId, {
      reason: reason.value,
      comment: comment.value.trim(),
    })
    sent.value = true
    open.value = false
  } catch (e) {
    error.value = errorCode(e) === 'QUIZ_003' ? '이미 처리된 신고예요.' : errorMessage(e)
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <div class="flex flex-col gap-2 text-sm" :data-quiz-report="questionId">
    <p v-if="sent" class="m-0 text-text-muted" data-part="report-sent" role="status">
      신고했어요. 관리자가 확인하면 문항이 고쳐지거나 빠져요.
    </p>
    <BaseButton
      v-else-if="!open"
      class="-ms-3 self-start"
      variant="ghost"
      size="sm"
      data-action="open-report"
      @click="open = true"
      >문항 신고</BaseButton
    >
    <form
      v-else
      class="motion-drop flex flex-col gap-3 rounded-sm bg-surface-2 p-5"
      data-part="report-form"
      @submit.prevent="send"
    >
      <fieldset class="m-0 flex flex-col gap-1 border-0 p-0">
        <legend class="mb-1 font-semibold">무엇이 문제인가요?</legend>
        <label
          v-for="r in QUIZ_REPORT_REASONS"
          :key="r.value"
          class="flex min-h-11 cursor-pointer items-center gap-2.5"
        >
          <input
            v-model="reason"
            type="radio"
            class="accent-primary"
            :name="`report-${questionId}`"
            :value="r.value"
            :data-reason="r.value"
          />
          {{ r.label }}
        </label>
      </fieldset>
      <label class="flex flex-col gap-1">
        <span class="text-text-muted">설명 (선택)</span>
        <textarea
          v-model="comment"
          class="min-h-20 rounded-sm border-2 border-border-input bg-bg px-4 py-3"
          :maxlength="COMMENT_MAX"
          placeholder="예: 코드에서는 ResponseEntity.ok()를 반환해요"
          data-part="report-comment"
        ></textarea>
      </label>
      <p v-if="error" class="m-0 text-danger" role="alert">{{ error }}</p>
      <div class="flex gap-2">
        <BaseButton type="submit" size="sm" :disabled="sending" data-action="send-report"
          >보내기</BaseButton
        >
        <BaseButton variant="ghost" size="sm" data-action="cancel-report" @click="open = false"
          >취소</BaseButton
        >
      </div>
    </form>
  </div>
</template>
