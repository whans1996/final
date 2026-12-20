<script setup>
// UX-7 AC78 용어 툴팁: 점선 밑줄 글을 누르거나 포커스하면 한 줄 뜻과 관련 개념 카드 링크를 보인다.
// 640 미만은 BasePopover가 아래 시트로 연다. 사전은 utils/glossary.js
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import BasePopover from '@/components/common/BasePopover.vue'
import { findTerm } from '@/utils/glossary'

const props = defineProps({
  // 사전 항목 (없으면 term으로 찾는다)
  entry: { type: Object, default: null },
  term: { type: String, default: '' },
})
const item = computed(() => props.entry ?? findTerm(props.term))
</script>

<template>
  <BasePopover v-if="item" :title="`${item.term} 뜻`">
    <template #trigger>
      <button
        type="button"
        class="inline cursor-help border-b border-dotted border-current p-0 text-left text-inherit [font:inherit]"
        :data-glossary="item.term"
        :aria-label="`${item.term}: 뜻 보기`"
      >
        <slot>{{ term || item.term }}</slot>
      </button>
    </template>
    <p class="m-0" data-role="glossary-short">
      <b>{{ item.term }}</b> — {{ item.short }}
    </p>
    <RouterLink
      :to="{ path: '/concepts', query: { keyword: item.keyword } }"
      class="mt-1 inline-block text-sm"
      data-action="glossary-card"
    >
      관련 개념 카드 보기
    </RouterLink>
  </BasePopover>
  <span v-else
    ><slot>{{ term }}</slot></span
  >
</template>
