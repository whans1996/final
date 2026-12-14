<script setup>
// SC-21 관리자 챌린지 목록의 상태 탭 (F-24 AC11). 상태는 저장하지 않고 서버가 오늘 기준으로 계산한다.
import FilterTabs from '@/components/common/FilterTabs.vue'
import { CHALLENGE_STATUSES } from '@/components/challenge/labels'

defineProps({
  /** 'ALL' | 'UPCOMING' | 'ONGOING' | 'ENDED' */
  modelValue: { type: String, required: true },
})

const emit = defineEmits(['update:modelValue'])

const TABS = [{ value: 'ALL', label: '전체' }, ...CHALLENGE_STATUSES].map((t) => ({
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
    label="챌린지 상태"
    @update:model-value="emit('update:modelValue', $event)"
  />
</template>
