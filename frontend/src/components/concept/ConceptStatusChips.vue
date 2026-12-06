<script setup>
// 카드 목록 학습 상태 칩 (WP-13a G4 AC4). 고른 값의 정본은 부모의 쿼리 status다. 빈 문자열 = 전체.
import { STATUS_FILTERS } from '@/utils/learningStatus'

defineProps({
  modelValue: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue'])
</script>

<template>
  <div class="mt-3 flex flex-wrap gap-2" role="group" aria-label="학습 상태로 거르기">
    <button
      v-for="item in STATUS_FILTERS"
      :key="item.value || 'ALL'"
      type="button"
      class="rounded-sm border px-2.5 py-1 text-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      :class="
        item.value === modelValue
          ? 'border-text bg-primary-soft font-bold text-text'
          : 'border-border text-text-muted hover:text-text'
      "
      :aria-pressed="item.value === modelValue"
      :data-status-chip="item.value || 'ALL'"
      @click="emit('update:modelValue', item.value)"
    >
      {{ item.label }}
    </button>
  </div>
</template>
