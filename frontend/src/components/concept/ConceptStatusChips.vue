<script setup>
// 카드 목록 학습 상태 칩 (WP-13a G4 AC4). 고른 값의 정본은 부모의 쿼리 status다. 빈 문자열 = 전체.
// NU-1f AC-F1 (시안 Q-Learn .q-chips): 44px 알약, 고른 칩은 파란 선·글자·옅은 바탕 + 굵게 (색만으로 구분하지 않게 aria-pressed·굵기)
import { STATUS_FILTERS } from '@/utils/learningStatus'

defineProps({
  modelValue: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue'])
</script>

<template>
  <div class="flex flex-wrap gap-2" role="group" aria-label="학습 상태로 거르기">
    <button
      v-for="item in STATUS_FILTERS"
      :key="item.value || 'ALL'"
      type="button"
      class="inline-flex min-h-11 cursor-pointer items-center rounded-full border-[1.5px] px-4 text-sm transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary motion-reduce:transition-none"
      :class="
        item.value === modelValue
          ? 'border-primary bg-primary-soft font-bold text-primary'
          : 'border-border bg-surface font-semibold text-text-muted hover:border-primary hover:text-text'
      "
      :aria-pressed="item.value === modelValue"
      :data-status-chip="item.value || 'ALL'"
      @click="emit('update:modelValue', item.value)"
    >
      {{ item.label }}
    </button>
  </div>
</template>
