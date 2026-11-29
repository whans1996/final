<script setup>
// SC-20 관리자 카드 목록의 상태 탭 (F-13 AC13). 검수 대기·공개·숨김에는 상태별 개수(AC2)를 붙이고, 전체(ALL)는 개수 없이 둔다.
import BaseBadge from '@/components/common/BaseBadge.vue'
import { CONCEPT_STATUSES } from './labels'

defineProps({
  /** 'DRAFT' | 'PUBLISHED' | 'HIDDEN' | 'ALL' */
  modelValue: { type: String, required: true },
  /** { DRAFT, PUBLISHED, HIDDEN } — 아직 못 받았으면 null */
  counts: { type: Object, default: null },
})

const emit = defineEmits(['update:modelValue'])

const TABS = [...CONCEPT_STATUSES, { value: 'ALL', label: '전체' }]
</script>

<template>
  <!-- BaseTabs(Reka)는 탭마다 패널을 두고 mousedown으로 바뀌어, 패널 없이 목록 쿼리만 바꾸는 이 탭에는 토큰 클래스로 둔다 (CD-1b AC8) -->
  <div
    class="mt-4 flex gap-1 overflow-x-auto border-b border-border"
    role="tablist"
    aria-label="카드 상태"
  >
    <button
      v-for="tab in TABS"
      :key="tab.value"
      type="button"
      role="tab"
      :data-status-tab="tab.value"
      :aria-selected="modelValue === tab.value ? 'true' : 'false'"
      class="-mb-px inline-flex shrink-0 cursor-pointer items-center gap-1 border-b-2 border-transparent bg-transparent px-3 py-2 whitespace-nowrap text-text-muted hover:text-text focus-visible:outline-2 focus-visible:outline-primary aria-selected:border-primary aria-selected:font-bold aria-selected:text-primary"
      @click="emit('update:modelValue', tab.value)"
    >
      {{ tab.label }}
      <BaseBadge v-if="counts && tab.value !== 'ALL'" data-count>{{
        counts[tab.value] ?? 0
      }}</BaseBadge>
    </button>
  </div>
</template>
