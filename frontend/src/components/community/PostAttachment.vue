<script setup>
// SC-15 상세의 첨부 상자 (F-17 AC15). 분석·카드 중 하나만 온다. viewable이 아니면 안내만 보여 준다.
import { computed } from 'vue'
import { LEVELS } from '@/utils/authValidation'
import { categoryLabel } from '@/utils/conceptCategories'
import { ATTACHMENT_ICONS } from './boardTypes'
import InlineMarkdown from '@/components/concept/InlineMarkdown'

const props = defineProps({
  analysis: { type: Object, default: null },
  concept: { type: Object, default: null },
})

const difficultyLabel = computed(
  () =>
    LEVELS.find((l) => l.value === props.concept?.difficulty)?.label ?? props.concept?.difficulty,
)
</script>

<template>
  <section
    v-if="analysis"
    class="flex min-w-0 flex-wrap items-center gap-x-3 gap-y-2 rounded-md bg-surface p-5 transition-shadow has-[a:hover]:ring-2 has-[a:hover]:ring-rail sm:px-7"
    data-attachment="analysis"
  >
    <!-- 볼 수 없으면 id도 오지 않는다 (WP-1 AC22) -->
    <template v-if="analysis.viewable && analysis.id != null">
      <span class="text-text-muted">{{ ATTACHMENT_ICONS.ANALYSIS }} 분석</span>
      <strong class="text-lg wrap-anywhere">{{ analysis.title || analysis.projectName }}</strong>
      <span v-if="analysis.title && analysis.projectName" class="text-text-muted">{{
        analysis.projectName
      }}</span>
      <RouterLink :to="`/analyses/${analysis.id}`" class="ms-auto text-primary"
        >분석 보기</RouterLink
      >
    </template>
    <p v-else class="m-0 text-text-muted">{{ ATTACHMENT_ICONS.ANALYSIS }} 볼 수 없는 분석이에요</p>
  </section>

  <section
    v-else-if="concept"
    class="flex min-w-0 flex-wrap items-center gap-x-3 gap-y-2 rounded-md bg-surface p-5 transition-shadow has-[a:hover]:ring-2 has-[a:hover]:ring-rail sm:px-7"
    data-attachment="concept"
  >
    <RouterLink
      v-if="concept.viewable"
      :to="`/concepts/${concept.id}`"
      class="group flex w-full flex-col gap-1 text-text no-underline"
    >
      <span class="text-text-muted">{{ ATTACHMENT_ICONS.CONCEPT }} 개념 카드</span>
      <strong class="text-lg group-hover:underline">{{ concept.name }}</strong>
      <span class="flex gap-2">
        <span data-chip class="rounded-sm border border-border px-2 text-xs text-text-muted">{{
          categoryLabel(concept.category)
        }}</span>
        <span data-chip class="rounded-sm border border-border px-2 text-xs text-text-muted">{{
          difficultyLabel
        }}</span>
      </span>
      <span class="text-text-muted"><InlineMarkdown :source="concept.summary" /></span>
    </RouterLink>
    <p v-else class="m-0 text-text-muted">
      {{ ATTACHMENT_ICONS.CONCEPT }} 볼 수 없는 개념 카드예요
    </p>
  </section>
</template>
