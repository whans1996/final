<script setup>
// 퀴즈 탭 "문항 관리" (WP-7 AC19, I5). 분석 주인만 본다. 보이는 문항마다 "숨기기", 숨긴 문항마다 "다시 보이기".
// 숨긴 문항은 모든 사람의 퀴즈·채점·오답 노트에서 빠지고 지난 풀이 기록에는 남는다. 보이는 문항이 하나면 숨기기를 끈다.
// 신고가 인정되어 무효가 된 문항(invalidated)은 배지를 붙이고 다시 보이기를 두지 않는다 (UC-2 AC12).
import { computed, ref } from 'vue'
import { setQuestionHidden } from '@/api/quizzes'
import { errorDetails, errorMessage } from '@/api/http'
import InlineCode from '@/components/common/InlineCode.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** fetchAnalysisQuiz 응답 (owner·hiddenQuestions 포함) */
  quiz: { type: Object, required: true },
})

const emit = defineEmits(['updated'])

const busyId = ref(null)
const error = ref('')
const lastVisible = computed(() => props.quiz.questions.length <= 1)

async function toggle(questionId, hidden) {
  if (busyId.value) return
  busyId.value = questionId
  error.value = ''
  try {
    emit('updated', await setQuestionHidden(props.analysisId, questionId, hidden))
  } catch (e) {
    error.value = errorDetails(e).hidden ?? errorMessage(e)
  } finally {
    busyId.value = null
  }
}
</script>

<template>
  <div class="flex flex-col gap-3" data-section="question-manager">
    <p class="m-0 text-sm text-text-muted">
      숨긴 문항은 나와 팀원의 퀴즈·오답 노트에서 빠져요. 지난 풀이 기록에는 남아요.
    </p>
    <p v-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
    <ol class="m-0 flex list-none flex-col p-0">
      <li
        v-for="q in quiz.questions"
        :key="q.id"
        class="flex items-start gap-2 border-b-2 border-border py-2"
        :data-manage-question="q.id"
      >
        <span class="w-6 shrink-0 text-sm text-text-muted">{{ q.no }}.</span>
        <span class="min-w-0 flex-1 text-sm break-words">
          <span
            v-if="q.origin === 'EXPANDED'"
            class="me-1 text-xs text-text-muted"
            data-badge="expanded"
            >[전체 파일에서 더 찾은 문항]</span
          ><InlineCode :text="q.question" />
        </span>
        <BaseButton
          variant="ghost"
          size="sm"
          :disabled="lastVisible || busyId !== null"
          data-action="hide-question"
          @click="toggle(q.id, true)"
          >숨기기</BaseButton
        >
      </li>
    </ol>
    <template v-if="quiz.hiddenQuestions?.length">
      <p class="m-0 text-sm font-semibold">숨긴 문항 {{ quiz.hiddenQuestions.length }}개</p>
      <ul class="m-0 flex list-none flex-col p-0">
        <li
          v-for="q in quiz.hiddenQuestions"
          :key="q.id"
          class="flex items-start gap-2 border-b-2 border-border py-2"
          :data-hidden-question="q.id"
        >
          <span class="min-w-0 flex-1 text-sm break-words text-text-muted"
            ><InlineCode :text="q.question"
          /></span>
          <span
            v-if="q.invalidated"
            class="shrink-0 rounded-[0.6rem] bg-surface-2 px-2 text-xs text-text-muted"
            data-part="invalidated"
            >신고 인정으로 무효</span
          >
          <BaseButton
            v-else
            variant="ghost"
            size="sm"
            :disabled="busyId !== null"
            data-action="show-question"
            @click="toggle(q.id, false)"
            >다시 보이기</BaseButton
          >
        </li>
      </ul>
    </template>
  </div>
</template>
