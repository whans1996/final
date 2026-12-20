<script setup>
// 개념 카드 요약 (F-00b AC10). 카드 목록(F-09)·찜(F-12)·추천(F-16) 등이 BE ConceptSummaryResponse를 그대로 넘긴다.
// 상세 화면(/concepts/{id})은 F-10이 만든다.
// 카드 전체가 링크다 (루트 a). 테두리·바탕·포커스 링을 링크에 둔다 (CD-1a, NU-1f에서 BaseCard 대신 시안 .q-cc 모양).
// NU-1f AC-F1 (시안 Q-Learn .q-cc): 카드 링크가 group이고, 왼쪽 길 막대(data-role=path-bar)가 평소 1/5 높이에서
// 포인터·키보드 포커스 때 끝까지 자란다(height 전환). 들어 올림(hover translate·scale)은 쓰지 않는다(금지 목록).
// WP-13a: 이름 옆에 학습 상태 배지(learningStatus가 null이면 없음), marks면 찜·메모 표시(내 카드 탭 AC10).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { LEVELS } from '@/utils/authValidation'
import { categoryLabel } from '@/utils/conceptCategories'
import BaseBadge from '@/components/common/BaseBadge.vue'
import LearningStatusBadge from '@/components/concept/LearningStatusBadge.vue'
import InlineMarkdown from '@/components/concept/InlineMarkdown'
import { Heart, NotebookPen } from 'lucide-vue-next'
import { getActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import { summaryForLevel } from '@/utils/conceptSummary'

const props = defineProps({
  /** { id, name, category, difficulty, summary, avgRating, wishCount, learningStatus?, wished?, hasNote? } */
  concept: { type: Object, required: true },
  /** 내 찜·내 메모 표시 (WP-13a AC10 내 카드 탭) */
  marks: { type: Boolean, default: false },
  /** UX-7 AC17: 평가가 없으면 "아직 평가 없음" 글을 빼고 칸을 비운다 (분석 개념 탭처럼 공부 중인 목록) */
  hideEmptyRating: { type: Boolean, default: false },
})

const difficultyLabel = computed(
  () => LEVELS.find((l) => l.value === props.concept.difficulty)?.label ?? props.concept.difficulty,
)
// UX-7 AC16: 입문 회원(비회원 기본 포함)에게는 입문 요약(summaryBeginner)이 있으면 그것을 보인다
// pinia 없이 단독으로 그리는 곳(미리보기·일부 테스트)은 기본 요약
const auth = getActivePinia() ? useAuthStore() : null
const summaryText = computed(() => summaryForLevel(props.concept, auth?.level))
const rating = computed(() => Number(props.concept.avgRating ?? 0).toFixed(1))
// UC-9 U18: 평가가 없으면(평균 없음·0) "★ 0.0" 대신 "아직 평가 없음", 찜 0이면 ♥를 숨긴다
const rated = computed(() => Number(props.concept.avgRating ?? 0) > 0)
</script>

<template>
  <RouterLink
    :to="`/concepts/${concept.id}`"
    class="group relative flex h-full flex-col gap-2 overflow-hidden rounded-md border border-border bg-surface py-4 pr-4 pl-5 text-text no-underline transition-colors hover:border-primary focus-visible:border-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary motion-reduce:transition-none dark:bg-surface-raised"
    :data-concept-id="concept.id"
  >
    <span
      aria-hidden="true"
      data-role="path-bar"
      class="absolute top-0 left-0 h-1/5 w-1 bg-primary transition-[height] duration-[450ms] ease-[var(--vn-ease)] group-hover:h-full group-focus-visible:h-full motion-reduce:transition-none"
    />
    <span class="flex flex-wrap items-center gap-1.5" data-role="card-top">
      <BaseBadge data-field="category">{{ categoryLabel(concept.category) }}</BaseBadge>
      <BaseBadge data-field="difficulty">{{ difficultyLabel }}</BaseBadge>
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
    <strong
      class="text-lg leading-snug font-bold tracking-tight break-keep [overflow-wrap:break-word]"
      data-field="name"
      >{{ concept.name }}</strong
    >
    <p class="m-0 line-clamp-2 text-sm text-text-muted" data-field="summary">
      <InlineMarkdown :source="summaryText" />
    </p>
    <span class="mt-auto flex flex-wrap items-center justify-between gap-x-4 gap-y-1 text-sm">
      <span class="flex gap-4">
        <span v-if="rated" class="text-warning" data-field="rating" :aria-label="`평점 ${rating}`"
          >★ {{ rating }}</span
        >
        <span v-else-if="!hideEmptyRating" class="text-text-muted" data-field="rating"
          >아직 평가 없음</span
        >
        <span
          v-if="concept.wishCount > 0"
          class="text-danger"
          data-field="wish"
          :aria-label="`찜 ${concept.wishCount}`"
          >♥ {{ concept.wishCount }}</span
        >
      </span>
      <!-- 화살표가 살짝 밀려 나간다 (간격만 바꾼다. translate는 hover 금지 목록) -->
      <span
        aria-hidden="true"
        data-role="card-go"
        class="inline-flex items-center gap-1 font-bold text-primary transition-[gap] duration-[var(--vn-dur-ui)] ease-[var(--vn-ease)] group-hover:gap-2 group-focus-visible:gap-2 motion-reduce:transition-none"
        >카드 보기 <span>→</span></span
      >
    </span>
  </RouterLink>
</template>
