<script setup>
// SC-27 오답 노트의 문항 하나 (L-1b AC12). 질문, 선택지(내 마지막 답은 오답 표시, 정답 표시), 해설, 틀린 횟수,
// 분석 제목과 "이 문항 다시 풀기"(그 문항만, ?from=wrong-notes&only=, WP-7 AC16)를 보여 준다. 선택지는 저장된 순서다.
// 코드 빈칸(CODE_BLANK, WP-7 AC18) 문항은 질문 아래에 코드 상자(빈칸 ____)를 보인다 (#416). 해설 아래에 "문항 신고" (UC-2 R1 AC14).
// NU-1f AC-F3 (시안 Q-Learn 오답 노트 q-wch): 항목이 화면에 들어오면 한 번, 내 답 글에 빨간 줄(RedPen strike)을 긋고
// 정답 칸 둘레에 초록 ○ 고리를 그린다. 고리는 칸 전체를 감싸 RedPen(글 밖으로 14% 나감)보다 조금만 나가게 직접 그린다.
// 표시는 "정답"·"내 답 (오답)" 글자가 말하고 획은 aria-hidden이다. 동작 줄이기면 끝 상태로 바로 보인다.
// NU-3 AC5: 문항 근거(evidence)에 파일이 있으면 "이 문항 다시 풀기" 옆에 내 코드 근거 링크(EvidenceLink, 퀴즈 결과와 같은 주소)를 둔다.
// 틀린 횟수는 빨간 굵은 글이 아니라 회색 보조 글 "틀린 횟수 n"이다 (오답 표시는 보기의 빨간 펜이 맡는다).
import { computed, ref, watch } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import CodeBlock from '@/components/common/CodeBlock.vue'
import EvidenceLink from '@/components/quiz/EvidenceLink.vue'
import RedPen from '@/components/motion/RedPen.vue'
import QuizQuestionReport from '@/components/quiz/QuizQuestionReport.vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'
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

const reduced = useReducedMotion()
const ringStyle = computed(() => {
  if (!played.value) return { strokeDasharray: 1, strokeDashoffset: 1 }
  if (reduced.value) return { strokeDasharray: 1, strokeDashoffset: 0 }
  return {
    strokeDasharray: 1,
    strokeDashoffset: 0,
    animation: 'vn-draw 600ms var(--vn-ease) both',
  }
})
</script>

<template>
  <li
    ref="root"
    class="flex min-w-0 flex-col gap-3 rounded-md border border-border bg-surface px-5 py-5 shadow-1 sm:px-6"
    :data-wrong-note="item.questionId"
  >
    <p class="text-lg font-bold whitespace-pre-wrap wrap-anywhere" data-part="question">
      {{ item.question }}
    </p>
    <CodeBlock v-if="item.type === 'CODE_BLANK' && item.code" :code="item.code" data-part="code" />
    <ol class="m-0 flex min-w-0 list-none flex-col gap-2 p-0">
      <li
        v-for="(choice, index) in item.choices"
        :key="index"
        class="relative flex min-h-12 min-w-0 items-center gap-3 rounded-sm border-[1.5px] px-4 py-2 break-words"
        :class="
          index === item.answerIndex
            ? 'border-ok'
            : index === item.selectedIndex
              ? 'border-pen'
              : 'border-border'
        "
        :data-choice="index"
        :data-answer="index === item.answerIndex ? '' : undefined"
        :data-selected="index === item.selectedIndex ? '' : undefined"
      >
        <!-- 정답 칸 둘레 ○ 고리 (시안 q-ring) -->
        <svg
          v-if="index === item.answerIndex"
          class="pointer-events-none absolute -top-[7px] -left-1.5 h-[calc(100%+14px)] w-[calc(100%+12px)] overflow-visible text-ok"
          viewBox="0 0 400 30"
          preserveAspectRatio="none"
          aria-hidden="true"
          focusable="false"
          data-role="answer-ring"
        >
          <!-- non-scaling-stroke + pathLength면 넓은 칸에서 대시가 화면 기준으로 잘려 고리가 끊긴다(Chrome). 칸이 납작해도 가로·세로 배율이 비슷해 획 굵기 차이는 작다 -->
          <path
            data-role="pen-stroke"
            d="M200 2C320 1 398 5 398 15S320 29 200 29 2 25 2 15 90 1 230 3"
            pathLength="1"
            fill="none"
            stroke="currentColor"
            stroke-width="0.8"
            stroke-linecap="round"
            :style="ringStyle"
          />
        </svg>
        <RedPen
          v-if="index === item.selectedIndex"
          class="min-w-0 wrap-anywhere"
          variant="strike"
          :play="played"
          >{{ choice }}</RedPen
        >
        <span v-else class="min-w-0 wrap-anywhere" data-part="choice-text">{{ choice }}</span>
        <span v-if="index === item.answerIndex" class="ms-auto shrink-0 text-sm font-bold text-ok"
          >정답</span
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
