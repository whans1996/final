<script setup>
// UX-7 AC1 대시보드 첫 카드 "이어서 하기". 학습 현황 한 응답으로 그린다.
// 아직 풀지 않은 내 분석 퀴즈가 있으면 그 퀴즈, 없으면 학습 경로의 다음 개념 카드 하나를 가리킨다.
// 둘 다 없으면(새 회원·모두 끝냄) 그리지 않는다. "기록 더 보기" 안의 이어서 학습 목록은 그대로 둔다.
// UX-7 AC62: 최근 분석의 학습 길(journey)을 받으면 그 `next`(다음 할 일)를 주 버튼으로 쓴다.
// 학습 길을 못 불러왔으면 위의 퀴즈·개념 카드로 돌아간다.
import { computed } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { journeyAction, journeyStep } from '@/utils/journeyNext'

const props = defineProps({
  /** LearningSummaryResponse. 불러오기 전이면 null */
  summary: { type: Object, default: null },
  /** 최근 분석의 학습 길 (GET /analyses/{id}/journey). 없거나 실패면 null */
  journey: { type: Object, default: null },
  /** journey의 분석 ID */
  analysisId: { type: Number, default: null },
  /** 그 분석의 프로젝트 ID (면접 질문으로 갈 때) */
  projectId: { type: Number, default: null },
  /** 카드에 보일 분석·프로젝트 이름 */
  title: { type: String, default: '' },
})

const item = computed(() => {
  const action = props.journey
    ? journeyAction(props.analysisId, props.journey.next, props.projectId)
    : null
  if (action) {
    const step = journeyStep(props.journey)
    const next = props.journey.next
    // UX-8 AC48: 다음 할 일이 흐름 단원이면 분석 전체 단계(읽기·정리하기…) 대신 지금 흐름 이름을 보인다
    const flowWhat =
      next?.kind === 'FLOW_UNIT'
        ? next.title
          ? `지금 흐름: ${next.title}`
          : '다음 흐름을 따라가 볼까요?'
        : null
    return {
      kind: 'journey',
      title: props.title || '최근 분석',
      what:
        flowWhat ?? (step?.key === 'done' ? '네 단계를 다 했어요' : `지금 단계: ${step?.label}`),
      to: action.to,
      action: action.label,
    }
  }
  const s = props.summary
  if (!s) return null
  const quiz = s.continueQuizzes?.[0]
  if (quiz) {
    return {
      kind: 'quiz',
      title: quiz.analysisTitle,
      what: quiz.questionCount ? `퀴즈 ${quiz.questionCount}개가 기다려요` : '퀴즈가 기다려요',
      to: `/analyses/${quiz.analysisId}/quiz`,
      action: '퀴즈 풀기',
    }
  }
  const next = s.nextConcept
  if (next?.concept) {
    return {
      kind: 'concept',
      title: next.analysisTitle,
      what: `다음 개념: ${next.concept.name}`,
      to: `/concepts/${next.concept.id}`,
      action: '카드 보기',
    }
  }
  return null
})
</script>

<template>
  <div
    v-if="item"
    class="flex flex-wrap items-center justify-between gap-3"
    data-role="continue-card"
    :data-kind="item.kind"
  >
    <div class="min-w-0">
      <h2 class="m-0 text-lg">이어서 하기</h2>
      <p class="m-0 mt-1 min-w-0 truncate">
        <strong>{{ item.title }}</strong>
        <span class="text-text-muted" data-role="continue-what"> · {{ item.what }}</span>
      </p>
    </div>
    <BaseButton :to="item.to" data-action="continue">{{ item.action }}</BaseButton>
  </div>
</template>
