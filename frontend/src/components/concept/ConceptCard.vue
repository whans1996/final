<script setup>
// 개념 카드 요약 (F-00b AC10). 카드 목록(F-09)·찜(F-12)·추천(F-16) 등이 BE ConceptSummaryResponse를 그대로 넘긴다.
// 상세 화면(/concepts/{id})은 F-10이 만든다.
// 카드 전체가 링크다 (루트 a). 테두리·바탕은 BaseCard, 키보드 포커스 링은 링크에 둔다 (CD-1a).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { LEVELS } from '@/utils/authValidation'
import { categoryLabel } from '@/utils/conceptCategories'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseCard from '@/components/common/BaseCard.vue'

const props = defineProps({
  /** { id, name, category, difficulty, summary, avgRating, wishCount } */
  concept: { type: Object, required: true },
})

const difficultyLabel = computed(
  () => LEVELS.find((l) => l.value === props.concept.difficulty)?.label ?? props.concept.difficulty,
)
const rating = computed(() => Number(props.concept.avgRating ?? 0).toFixed(1))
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
      <strong class="[overflow-wrap:anywhere]" data-field="name">{{ concept.name }}</strong>
      <p class="m-0 line-clamp-2 text-sm text-text-muted" data-field="summary">
        {{ concept.summary }}
      </p>
      <span class="mt-auto flex gap-4 text-sm">
        <span class="text-warning" data-field="rating" :aria-label="`평점 ${rating}`"
          >★ {{ rating }}</span
        >
        <span class="text-danger" data-field="wish" :aria-label="`찜 ${concept.wishCount}`"
          >♥ {{ concept.wishCount }}</span
        >
      </span>
    </BaseCard>
  </RouterLink>
</template>
