<script setup>
// 개념 카드 요약 (F-00b AC10). 카드 목록(F-09)·찜(F-12)·추천(F-16) 등이 BE ConceptSummaryResponse를 그대로 넘긴다.
// 상세 화면(/concepts/{id})은 F-10이 만든다.
// 카드 전체가 링크다 (루트 a). 테두리·바탕은 BaseCard, 키보드 포커스 링은 링크에 둔다 (CD-1a).
// WP-13a: 이름 옆에 학습 상태 배지(learningStatus가 null이면 없음), marks면 찜·메모 표시(내 카드 탭 AC10).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { LEVELS } from '@/utils/authValidation'
import { categoryLabel } from '@/utils/conceptCategories'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseCard from '@/components/common/BaseCard.vue'
import LearningStatusBadge from '@/components/concept/LearningStatusBadge.vue'
import InlineMarkdown from '@/components/concept/InlineMarkdown'
import { Heart, NotebookPen } from 'lucide-vue-next'

const props = defineProps({
  /** { id, name, category, difficulty, summary, avgRating, wishCount, learningStatus?, wished?, hasNote? } */
  concept: { type: Object, required: true },
  /** 내 찜·내 메모 표시 (WP-13a AC10 내 카드 탭) */
  marks: { type: Boolean, default: false },
})

const difficultyLabel = computed(
  () => LEVELS.find((l) => l.value === props.concept.difficulty)?.label ?? props.concept.difficulty,
)
const rating = computed(() => Number(props.concept.avgRating ?? 0).toFixed(1))
// UC-9 U18: 평가가 없으면(평균 없음·0) "★ 0.0" 대신 "아직 평가 없음", 찜 0이면 ♥를 숨긴다
const rated = computed(() => Number(props.concept.avgRating ?? 0) > 0)
</script>

<template>
  <RouterLink
    :to="`/concepts/${concept.id}`"
    class="block h-full rounded-md text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
    :data-concept-id="concept.id"
  >
    <BaseCard interactive class="h-full gap-2">
      <span class="flex flex-wrap gap-2">
        <BaseBadge data-field="category">{{ categoryLabel(concept.category) }}</BaseBadge>
        <BaseBadge data-field="difficulty">{{ difficultyLabel }}</BaseBadge>
      </span>
      <span class="flex flex-wrap items-center gap-2">
        <strong class="[overflow-wrap:anywhere]" data-field="name">{{ concept.name }}</strong>
        <LearningStatusBadge :status="concept.learningStatus ?? null" />
        <template v-if="marks">
          <span v-if="concept.wished" class="inline-flex text-text-muted" data-mark="wished">
            <Heart :size="14" aria-hidden="true" /><span class="sr-only">찜한 카드</span>
          </span>
          <span v-if="concept.hasNote" class="inline-flex text-text-muted" data-mark="note">
            <NotebookPen :size="14" aria-hidden="true" /><span class="sr-only">메모 있음</span>
          </span>
        </template>
      </span>
      <p class="m-0 line-clamp-2 text-sm text-text-muted" data-field="summary">
        <InlineMarkdown :source="concept.summary" />
      </p>
      <span class="mt-auto flex gap-4 text-sm">
        <span v-if="rated" class="text-warning" data-field="rating" :aria-label="`평점 ${rating}`"
          >★ {{ rating }}</span
        >
        <span v-else class="text-text-muted" data-field="rating">아직 평가 없음</span>
        <span
          v-if="concept.wishCount > 0"
          class="text-danger"
          data-field="wish"
          :aria-label="`찜 ${concept.wishCount}`"
          >♥ {{ concept.wishCount }}</span
        >
      </span>
    </BaseCard>
  </RouterLink>
</template>
