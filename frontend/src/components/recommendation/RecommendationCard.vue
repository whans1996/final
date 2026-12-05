<script setup>
// 추천 카드 하나 (F-16 AC8). 카드 요약(ConceptCard) 아래에 추천 이유 한 줄과 신호 배지, AI가 만든 이유면 "AI" 표시.
import { computed } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'

const props = defineProps({
  /** BE RecommendationItemResponse: { concept, score, signals, reason, reasonSource } */
  item: { type: Object, required: true },
})

const badges = computed(() => {
  const s = props.item.signals
  const list = []
  if (s.wrongCount > 0) list.push({ key: 'wrong', label: `오답 ${s.wrongCount}회` })
  if (s.inMyCode) list.push({ key: 'code', label: '내 코드' })
  if (s.wishedCategory) list.push({ key: 'wish', label: '찜한 분야' })
  if (s.levelFit === 1) list.push({ key: 'level', label: '수준 맞음' })
  return list
})
</script>

<template>
  <article class="flex min-w-0 flex-col gap-2">
    <ConceptCard :concept="item.concept" />
    <div class="flex flex-col gap-2 px-1">
      <p class="m-0 text-sm wrap-anywhere">
        <!-- 이유 글자 앞에 붙는 작은 꼬리표라 BaseBadge(둥근 알약) 대신 primary 바탕 글자로 그린다 -->
        <span
          v-if="item.reasonSource === 'AI'"
          class="mr-1 inline-block rounded-sm bg-primary px-1 align-[1px] text-xs font-bold text-on-solid"
          data-field="ai"
          title="AI가 만든 추천 이유"
          >AI</span
        >
        <span data-field="reason">{{ item.reason }}</span>
      </p>
      <ul v-if="badges.length > 0" class="m-0 flex list-none flex-wrap gap-1 p-0">
        <li v-for="badge in badges" :key="badge.key" :data-signal="badge.key">
          <BaseBadge>{{ badge.label }}</BaseBadge>
        </li>
      </ul>
    </div>
  </article>
</template>
