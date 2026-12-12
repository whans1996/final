<script setup>
// 답 하나의 AI 피드백 (I-1b AC13): 등급 배지 · 핵심 포인트마다 짚음 ✓ / 빠짐 ✗ · 개념 오류(내 답 인용 → 바로잡기 + 카드)
// · 보완 방향 · 복습 줄(L-1c 퀴즈 결과와 같은 문구).
// WP-9 AC41(K4·P10): `summaryFirst`면 먼저 등급·힌트와 "다시 답해 보기"·"피드백 전체 보기"만 보이고, 전체 보기를 누르면 나머지를 펼친다.
// 꼬리 질문(`followUp`)이 있고 `canFollowUp`이면 "꼬리 질문에 답하기". 맨 아래 "AI 피드백은 틀릴 수 있어요"(P5).
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import { gradeLabel } from '@/utils/interviewFormat'
import { reviewLabel } from '@/utils/quizFormat'

const props = defineProps({
  /** InterviewFeedback (DONE 답의 feedback) */
  feedback: { type: Object, required: true },
  /** 질문의 핵심 포인트 (번호는 1부터) */
  keyPoints: { type: Array, required: true },
  /** 처음에는 등급·힌트만 보이고 전체 보기를 눌러야 펼친다 (최신 답) */
  summaryFirst: { type: Boolean, default: false },
  /** 꼬리 질문에 답할 수 있는 답인가 (꼬리 답의 꼬리는 받지 않는다) */
  canFollowUp: { type: Boolean, default: false },
})

const emit = defineEmits(['answer-again', 'follow-up'])

const expanded = ref(!props.summaryFirst)

const GRADE_CLASSES = {
  GOOD: 'bg-success-soft text-success',
  PARTIAL: 'bg-warning-soft text-warning',
  WEAK: 'bg-danger-soft text-danger',
}

const points = computed(() => {
  const covered = new Set(props.feedback.coveredPoints)
  return props.keyPoints.map((text, index) => ({ text, covered: covered.has(index + 1) }))
})
</script>

<template>
  <div class="flex flex-col gap-3" data-feedback>
    <span
      class="self-start rounded-full px-2.5 py-0.5 text-sm font-semibold"
      :class="GRADE_CLASSES[feedback.grade]"
      :data-grade="feedback.grade"
    >
      {{ gradeLabel(feedback.grade) }}
    </span>

    <p v-if="summaryFirst && feedback.hint" class="wrap-anywhere text-sm" data-section="hint">
      <span class="font-semibold">힌트</span> {{ feedback.hint }}
    </p>

    <div
      v-if="summaryFirst"
      class="flex flex-wrap items-center gap-2"
      data-section="feedback-actions"
    >
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="answer-again"
        @click="emit('answer-again')"
      >
        다시 답해 보기
      </BaseButton>
      <BaseButton
        v-if="canFollowUp && feedback.followUp"
        variant="secondary"
        size="sm"
        data-action="follow-up"
        @click="emit('follow-up', feedback.followUp)"
      >
        꼬리 질문에 답하기
      </BaseButton>
      <BaseButton
        variant="ghost"
        size="sm"
        :aria-expanded="expanded ? 'true' : 'false'"
        data-action="toggle-feedback"
        @click="expanded = !expanded"
      >
        {{ expanded ? '피드백 접기' : '피드백 전체 보기' }}
      </BaseButton>
    </div>

    <template v-if="expanded">
      <!-- 이슈 460: 포인트가 없는 꼬리 질문의 답은 개념 오류로만 등급을 매긴다 -->
      <p v-if="!points.length" class="text-sm text-text-muted" data-message="no-points">
        이 꼬리 질문에는 핵심 포인트가 없어 바로잡을 부분으로만 평가했어요.
      </p>
      <ul v-else class="flex flex-col gap-1" data-section="points">
        <li
          v-for="(point, index) in points"
          :key="index"
          class="flex gap-2"
          :data-point="index + 1"
          :data-covered="point.covered ? 'true' : 'false'"
        >
          <span
            class="shrink-0 font-semibold"
            :class="point.covered ? 'text-success' : 'text-danger'"
            :aria-label="point.covered ? '짚음' : '빠짐'"
            >{{ point.covered ? '✓' : '✗' }}</span
          >
          <span class="min-w-0 wrap-anywhere" :class="point.covered ? '' : 'text-text-muted'">{{
            point.text
          }}</span>
        </li>
      </ul>

      <div v-if="feedback.conceptErrors.length" class="flex flex-col gap-2" data-section="errors">
        <h5 class="text-sm font-semibold">바로잡을 부분</h5>
        <div
          v-for="(error, index) in feedback.conceptErrors"
          :key="index"
          class="flex flex-col gap-1 rounded-sm border border-danger/30 bg-danger-soft px-3 py-2"
          data-concept-error
        >
          <!-- 이슈 460: 인용은 내 답 원문에 있을 때만 온다 (없으면 바로잡기만) -->
          <p v-if="error.quote" class="wrap-anywhere text-sm" data-quote>
            <span class="text-text-muted">내 답:</span> ‘{{ error.quote }}’
          </p>
          <p class="wrap-anywhere text-sm">→ {{ error.correction }}</p>
          <RouterLink
            v-if="error.concept"
            :to="{ name: 'concept-detail', params: { id: error.concept.id } }"
            class="self-start rounded-full bg-primary-soft px-2 py-0.5 text-xs font-semibold text-primary no-underline"
            :data-concept="error.concept.id"
          >
            {{ error.concept.name }}
          </RouterLink>
        </div>
      </div>

      <div class="flex flex-col gap-1" data-section="advice">
        <h5 class="text-sm font-semibold">보완 방향</h5>
        <p class="wrap-anywhere text-sm">{{ feedback.advice }}</p>
      </div>

      <ul v-if="feedback.review.length" class="flex flex-col gap-1 text-sm" data-section="review">
        <li v-for="item in feedback.review" :key="item.conceptId" :data-review="item.action">
          <span class="font-semibold">{{ item.conceptName ?? '카드' }}</span>
          <span class="text-text-muted"> · {{ reviewLabel(item) }}</span>
        </li>
      </ul>
    </template>

    <p class="text-xs text-text-muted" data-message="ai-may-be-wrong">
      AI 피드백은 틀릴 수 있어요. 근거 코드로 확인하세요.
    </p>
  </div>
</template>
