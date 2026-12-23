<script setup>
// 채점한 뒤 화면 아래에서 올라오는 풀이 (UX-18 AC14, 시안 check·quiz). 맞음은 초록, 다른 길은 빨강이고 캐릭터가 크게 반응한다.
// 무엇이 맞고 왜 그런지는 늘 글로 말한다 (색·캐릭터는 거들 뿐). 근거 줄(NU-3 AC4)·개념 카드 링크·복습 처리·문항 신고도 여기서 이어진다.
import { computed, onMounted, useTemplateRef } from 'vue'
import { RouterLink } from 'vue-router'
import EvidenceLink from '@/components/quiz/EvidenceLink.vue'
import QuizQuestionReport from '@/components/quiz/QuizQuestionReport.vue'
import InlineCode from '@/components/common/InlineCode.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import { reviewLabel } from '@/utils/quizFormat'

const props = defineProps({
  /** 채점 결과 한 문항 { questionId, correct, explanation, evidence?, concept?, review? } */
  result: { type: Object, required: true },
  analysisId: { type: Number, default: null },
  /** 처음 뜰 때 캐릭터가 반응한다. 지난 채점을 다시 볼 때는 끈다 */
  react: { type: Boolean, default: true },
})

const correct = computed(() => props.result.correct === true)
const evidence = computed(() =>
  props.analysisId != null && props.result.evidence?.fileId != null ? props.result.evidence : null,
)
const reportId = computed(() =>
  Number.isInteger(props.result.questionId) ? props.result.questionId : null,
)
const buddy = useTemplateRef('buddy')
const mini = useTemplateRef('mini')
onMounted(() => {
  if (!props.react) return
  for (const b of [buddy.value, mini.value]) b?.[correct.value ? 'right' : 'wrong']()
})
</script>

<template>
  <section
    class="way-up sticky bottom-[var(--bar-bottom,calc(4rem+env(safe-area-inset-bottom)))] z-20 mt-auto before:absolute before:inset-y-0 before:left-1/2 before:-z-1 before:w-screen before:-translate-x-1/2 sm:bottom-0"
    :class="correct ? 'before:bg-success-soft' : 'before:bg-danger-soft'"
    aria-label="풀이"
    data-section="quiz-feedback"
    :data-correct="correct ? 'true' : 'false'"
  >
    <div
      class="mx-auto flex w-full max-w-[45rem] items-end gap-x-6 gap-y-3 py-4 max-sm:flex-wrap sm:items-center sm:py-5"
    >
      <WayBuddy ref="buddy" :size="116" class="max-sm:hidden" />
      <div class="relative flex min-w-0 flex-1 flex-col gap-1 max-sm:basis-full">
        <WayBuddy ref="mini" :size="76" class="absolute top-0 right-0 sm:hidden" />
        <p
          class="m-0 text-lg font-black max-sm:pe-16"
          :class="correct ? 'text-success' : 'text-danger'"
          role="status"
          data-role="grade-text"
        >
          <span data-result class="sr-only">{{ correct ? '정답' : '오답' }}. </span
          >{{ correct ? '맞았어요!' : '다른 길이에요' }}
        </p>
        <div class="max-h-[30dvh] min-w-0 overflow-y-auto">
          <p
            v-if="result.explanation"
            class="m-0 text-sm wrap-anywhere text-text max-sm:pe-16"
            data-part="explanation"
          >
            <InlineCode :text="result.explanation" />
          </p>
          <EvidenceLink
            v-if="evidence"
            :analysis-id="analysisId"
            :evidence="evidence"
            :label="correct ? undefined : '왜? 내 코드에서 확인'"
            data-part="evidence"
            data-source="evidence"
          />
        </div>
        <div class="flex min-w-0 flex-wrap items-center gap-x-4 text-xs">
          <slot name="links" />
          <RouterLink
            v-if="result.concept"
            :to="`/concepts/${result.concept.id}`"
            class="inline-flex min-h-11 items-center font-bold wrap-anywhere"
            data-action="why-concept"
            >{{ correct ? '' : '왜? ' }}{{ result.concept.name }} 카드 보기</RouterLink
          >
          <span
            v-if="reviewLabel(result.review)"
            class="text-text-muted"
            :data-review="result.review.action"
            >{{ reviewLabel(result.review) }}</span
          >
          <QuizQuestionReport v-if="reportId !== null" :question-id="reportId" />
        </div>
      </div>
      <div class="flex shrink-0 flex-col max-sm:w-full"><slot /></div>
    </div>
  </section>
</template>
