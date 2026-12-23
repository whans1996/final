<script setup>
// FR-1f AC75·AC76 개발 뉴스 한 줄. 제목을 누르면 원문이 새 창으로 열린다 (본문은 싣지 않는다: 제목·출처·발췌 200자만).
// 개념 칩: 내 분석에 나온 개념(mine)은 그 분석 방의 서랍 카드(?drawer=card&card=)로, 아니면 개념 카드 화면으로 간다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { ExternalLink } from 'lucide-vue-next'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { roomLink } from '@/utils/codeLink'
import { formatRelativeTime } from '@/utils/relativeTime'

const props = defineProps({
  /** GET /api/news 항목 */
  item: { type: Object, required: true },
  now: { type: Date, default: () => new Date() },
})

const when = computed(() =>
  props.item.publishedAt ? formatRelativeTime(props.item.publishedAt, props.now) : '',
)

function conceptLink(concept) {
  if (concept.mine && concept.analysisId != null) {
    return roomLink(concept.analysisId, 'OVERVIEW', { drawer: 'card', card: concept.id })
  }
  return `/concepts/${concept.id}`
}
</script>

<template>
  <li
    class="flex flex-col gap-x-6 gap-y-3 border-t-2 border-border py-4 lg:flex-row lg:items-center"
    :data-news="item.id"
    :data-related="item.related"
  >
    <div class="flex min-w-0 flex-1 flex-col gap-1">
      <p class="m-0 flex flex-wrap items-center gap-x-2 gap-y-1 text-sm text-text-muted">
        <BaseBadge v-if="item.related" tone="primary" data-role="related"
          >내 프로젝트 개념</BaseBadge
        >
        <span data-role="source">{{ item.source }}</span>
        <template v-if="when">
          <span aria-hidden="true">·</span>
          <time :datetime="item.publishedAt" data-role="published">{{ when }}</time>
        </template>
      </p>
      <a
        :href="item.url"
        target="_blank"
        rel="noopener noreferrer"
        class="inline-flex items-baseline gap-1 self-start text-lg font-bold text-text no-underline wrap-anywhere hover:underline"
        data-action="open-news"
      >
        {{ item.title }}
        <ExternalLink class="size-4 shrink-0 self-center" aria-hidden="true" />
        <span class="sr-only">(새 창)</span>
      </a>
      <p v-if="item.excerpt" class="m-0 line-clamp-2 wrap-anywhere">
        {{ item.excerpt }}
      </p>
    </div>
    <ul
      v-if="item.concepts?.length"
      class="m-0 flex list-none flex-wrap gap-2 p-0 lg:max-w-80 lg:justify-end"
      aria-label="이 글과 이어지는 개념 카드"
    >
      <li v-for="concept in item.concepts" :key="concept.id">
        <RouterLink
          :to="conceptLink(concept)"
          class="inline-flex items-center gap-1 min-h-11 rounded-full px-4 py-1 text-sm font-semibold text-text no-underline hover:bg-primary-soft"
          :class="concept.mine ? 'bg-way-soft' : 'bg-field'"
          :data-concept-chip="concept.id"
          :data-mine="concept.mine"
          >{{ concept.name
          }}<span v-if="concept.mine" class="font-normal text-text-muted"
            >· 내 코드</span
          ></RouterLink
        >
      </li>
    </ul>
  </li>
</template>
