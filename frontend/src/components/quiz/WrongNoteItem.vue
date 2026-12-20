<script setup>
// SC-27 오답 노트의 문항 하나 (L-1b AC12). 질문, 선택지(내 마지막 답은 오답 표시, 정답 표시), 해설, 틀린 횟수,
// 분석 제목과 "이 문항 다시 풀기"(그 문항만, ?from=wrong-notes&only=, WP-7 AC16)를 보여 준다. 선택지는 저장된 순서다.
// 코드 빈칸(CODE_BLANK, WP-7 AC18) 문항은 질문 아래에 코드 상자(빈칸 ____)를 보인다 (#416). 해설 아래에 "문항 신고" (UC-2 R1 AC14).
// NU-1f AC-F3 (시안 Q-Learn 오답 노트 q-wch): 항목이 화면에 들어오면 한 번, 내 답 글에 빨간 줄(RedPen strike)을 긋고
// 정답 칸은 손그림 ○ 고리 대신 체크 아이콘·초록 칸으로 보인다 (AU-1 AC34). 표시는 "정답"·"내 답 (오답)" 글자가 말한다.
// AU-1 AC34: OX 문항은 다시 풀어도 두 칸 중 하나라 "이 문항 다시 풀기"를 두지 않는다 (객관식·코드 빈칸만).
// NU-3 AC5: 문항 근거(evidence)에 파일이 있으면 "이 문항 다시 풀기" 옆에 내 코드 근거 링크(EvidenceLink, 퀴즈 결과와 같은 주소)를 둔다.
// 틀린 횟수는 빨간 굵은 글이 아니라 회색 보조 글 "틀린 횟수 n"이다 (오답 표시는 보기의 빨간 펜이 맡는다).
import { ref, watch } from 'vue'
import { Check } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import CodeBlock from '@/components/common/CodeBlock.vue'
import EvidenceLink from '@/components/quiz/EvidenceLink.vue'
import RedPen from '@/components/motion/RedPen.vue'
import QuizQuestionReport from '@/components/quiz/QuizQuestionReport.vue'
import { useInView } from '@/composables/useInView'
import { attemptTime } from '@/utils/quizFormat'

defineProps({
  /** GET /api/users/me/wrong-notes groups[].items[] */
  item: { type: Object, required: true },
})

const root = ref(null)
const { inView } = useInView(root)
/** 들어올 때 한 번: 한 번 보이면 다시 나가도 그대로 둔다 */
const played = ref(false)
watch(
  inView,
  (value) => {
    if (value) played.value = true
  },
  { immediate: true },
)
</script>

<template>
  <li
    ref="root"
    class="flex min-w-0 flex-col gap-3 rounded-md border border-border bg-surface px-5 py-5 shadow-1 sm:px-6"
    :data-wrong-note="item.questionId"
  >
    <!-- UX-8 AC35: 흐름 예측 문항은 머리 한 줄과 같은 코드 칸 -->
    <p
      v-if="item.type === 'PREDICT_NEXT'"
      class="m-0 text-xs font-semibold text-text-muted"
      data-part="predict-head"
    >
      흐름 예측 · 이 코드 다음에 실행되는 곳은?
    </p>
    <p class="text-lg font-bold whitespace-pre-wrap wrap-anywhere" data-part="question">
      {{ item.question }}
    </p>
    <CodeBlock
      v-if="['CODE_BLANK', 'PREDICT_NEXT'].includes(item.type) && item.code"
      :code="item.code"
      data-part="code"
    />
    <ol class="m-0 flex min-w-0 list-none flex-col gap-2 p-0">
      <li
        v-for="(choice, index) in item.choices"
        :key="index"
        class="relative flex min-h-12 min-w-0 items-center gap-3 rounded-sm border-[1.5px] px-4 py-2 break-words"
        :class="
          index === item.answerIndex
            ? 'border-ok bg-success-soft'
            : index === item.selectedIndex
              ? 'border-pen'
              : 'border-border'
        "
        :data-choice="index"
        :data-answer="index === item.answerIndex ? '' : undefined"
        :data-selected="index === item.selectedIndex ? '' : undefined"
      >
        <RedPen
          v-if="index === item.selectedIndex"
          class="min-w-0 wrap-anywhere"
          variant="strike"
          :play="played"
          >{{ choice }}</RedPen
        >
        <span v-else class="min-w-0 wrap-anywhere" data-part="choice-text">{{ choice }}</span>
        <span
          v-if="index === item.answerIndex"
          class="ms-auto inline-flex shrink-0 items-center gap-1 text-sm font-bold text-ok"
          data-role="answer-check"
          ><Check class="size-4" aria-hidden="true" stroke-width="3" />정답</span
        >
        <span
          v-if="index === item.selectedIndex"
          class="ms-auto shrink-0 text-sm font-bold text-pen"
          >내 답 (오답)</span
        >
      </li>
    </ol>
    <p
      class="m-0 rounded-r-sm border-l-[3px] border-pen bg-surface-2 px-4 py-3 wrap-anywhere"
      data-part="explanation"
    >
      {{ item.explanation }}
    </p>
    <QuizQuestionReport :question-id="item.questionId" />
    <div class="flex flex-wrap items-center gap-x-3 gap-y-2 text-sm text-text-muted">
      <span class="text-text-muted" data-part="wrong-count">틀린 횟수 {{ item.wrongCount }}</span>
      <span data-part="answered-at">{{ attemptTime(item.lastAnsweredAt) }}</span>
      <span class="min-w-0 break-words" data-part="analysis">{{ item.analysisTitle }}</span>
      <div
        class="ms-auto flex min-w-0 flex-wrap items-start justify-end gap-x-3 gap-y-2"
        data-role="wrong-actions"
      >
        <EvidenceLink
          v-if="item.evidence?.fileId != null"
          class="text-text"
          :analysis-id="item.analysisId"
          :evidence="item.evidence"
          data-part="evidence"
        />
        <BaseButton
          v-if="item.type !== 'OX'"
          variant="secondary"
          size="sm"
          :to="{
            path: `/analyses/${item.analysisId}/quiz`,
            query: { from: 'wrong-notes', only: String(item.questionId) },
          }"
          data-action="retry-quiz"
          >이 문항 다시 풀기</BaseButton
        >
      </div>
    </div>
  </li>
</template>
