<script setup>
// 답 하나의 AI 피드백 (I-1b AC13): 등급 배지 · 핵심 포인트마다 짚음 ✓ / 빠짐 ✗ · 개념 오류(내 답 인용 → 바로잡기 + 카드)
// · 보완 방향 · 복습 줄(L-1c 퀴즈 결과와 같은 문구).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { gradeLabel } from '@/utils/interviewFormat'
import { reviewLabel } from '@/utils/quizFormat'

const props = defineProps({
  /** InterviewFeedback (DONE 답의 feedback) */
  feedback: { type: Object, required: true },
  /** 질문의 핵심 포인트 (번호는 1부터) */
  keyPoints: { type: Array, required: true },
})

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

    <ul class="flex flex-col gap-1" data-section="points">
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
        <p class="wrap-anywhere text-sm">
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
  </div>
</template>
