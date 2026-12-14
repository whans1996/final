<script setup>
// SC-20 관리자 카드 목록의 상태 탭 (F-13 AC13). 검수 대기·공개·숨김에는 상태별 개수(AC2)를 붙이고, 전체(ALL)는 개수 없이 둔다.
import FilterTabs from '@/components/common/FilterTabs.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { CONCEPT_STATUSES } from './labels'

defineProps({
  /** 'DRAFT' | 'PUBLISHED' | 'HIDDEN' | 'ALL' */
  modelValue: { type: String, required: true },
  /** { DRAFT, PUBLISHED, HIDDEN } — 아직 못 받았으면 null */
  counts: { type: Object, default: null },
})

const emit = defineEmits(['update:modelValue'])

const TABS = [...CONCEPT_STATUSES, { value: 'ALL', label: '전체' }].map((t) => ({
  ...t,
  attrs: { 'data-status-tab': t.value },
}))
</script>

<template>
  <!-- UC-9 U7: 패널 없이 목록 쿼리만 바꾸는 탭이라 FilterTabs(←→·Home·End) -->
  <FilterTabs
    class="mt-4"
    :items="TABS"
    :model-value="modelValue"
    label="카드 상태"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <template #item="{ item }">
      {{ item.label }}
      <BaseBadge v-if="counts && item.value !== 'ALL'" data-count>{{
        counts[item.value] ?? 0
      }}</BaseBadge>
    </template>
  </FilterTabs>
</template>
