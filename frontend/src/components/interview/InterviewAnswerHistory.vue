<script setup>
// 질문 하나의 이전 답 (I-1b AC13). "이전 답 n개"를 누르면 최신순으로 펼치고, 답을 누르면 그 피드백을 보인다.
import { ref } from 'vue'
import { attemptTime } from '@/utils/quizFormat'
import { gradeLabel } from '@/utils/interviewFormat'
import BaseButton from '@/components/common/BaseButton.vue'
import InterviewFeedback from '@/components/interview/InterviewFeedback.vue'

defineProps({
  /** 최신 답을 뺀 이전 답 (최신순) */
  answers: { type: Array, required: true },
  keyPoints: { type: Array, required: true },
})

const open = ref(false)
const selected = ref(null)

function toggle(id) {
  selected.value = selected.value === id ? null : id
}

function statusLabel(answer) {
  if (answer.status === 'DONE' && answer.feedback) return gradeLabel(answer.feedback.grade)
  if (answer.status === 'FAILED') return '피드백 실패'
  return '만드는 중'
}
</script>

<template>
  <div class="flex flex-col items-start gap-2" data-section="history">
    <BaseButton
      variant="ghost"
      size="sm"
      :aria-expanded="open ? 'true' : 'false'"
      data-action="toggle-history"
      @click="open = !open"
    >
      {{ open ? '이전 답 접기' : `이전 답 ${answers.length}개` }}
    </BaseButton>
    <ul v-if="open" class="flex w-full list-none flex-col gap-2 ps-0" data-history>
      <li
        v-for="answer in answers"
        :key="answer.id"
        class="flex flex-col gap-2 rounded-sm border border-border px-3 py-2"
        :data-history-answer="answer.id"
      >
        <button
          type="button"
          class="flex w-full flex-col items-start gap-1 text-start"
          :aria-expanded="selected === answer.id ? 'true' : 'false'"
          data-action="select-history"
          @click="toggle(answer.id)"
        >
          <span class="flex flex-wrap gap-2 text-xs text-text-muted">
            <span>{{ attemptTime(answer.createdAt) }}</span>
            <span class="font-semibold">{{ statusLabel(answer) }}</span>
          </span>
          <span class="line-clamp-2 wrap-anywhere text-sm">{{ answer.answer }}</span>
        </button>
        <template v-if="selected === answer.id">
          <InterviewFeedback
            v-if="answer.status === 'DONE' && answer.feedback"
            :feedback="answer.feedback"
            :key-points="keyPoints"
          />
          <p v-else-if="answer.status === 'FAILED'" class="text-sm text-danger">
            {{ answer.errorMessage }}
          </p>
        </template>
      </li>
    </ul>
  </div>
</template>
