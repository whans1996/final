<script setup>
// SC-21 관리자 챌린지 목록의 상태 탭 (F-24 AC11). 상태는 저장하지 않고 서버가 오늘 기준으로 계산한다.
import { CHALLENGE_STATUSES } from '@/components/challenge/labels'

defineProps({
  /** 'ALL' | 'UPCOMING' | 'ONGOING' | 'ENDED' */
  modelValue: { type: String, required: true },
})

const emit = defineEmits(['update:modelValue'])

const TABS = [{ value: 'ALL', label: '전체' }, ...CHALLENGE_STATUSES]
</script>

<template>
  <!-- 패널 없이 목록 쿼리만 바꾸는 탭이라 BaseTabs(Reka) 대신 토큰 클래스로 둔다 (관리자 카드 탭과 같은 모양) -->
  <div
    class="mt-4 flex gap-1 overflow-x-auto border-b border-border"
    role="tablist"
    aria-label="챌린지 상태"
  >
    <button
      v-for="tab in TABS"
      :key="tab.value"
      type="button"
      role="tab"
      :data-status-tab="tab.value"
      :aria-selected="modelValue === tab.value ? 'true' : 'false'"
      class="-mb-px shrink-0 cursor-pointer border-b-2 border-transparent bg-transparent px-3 py-2 whitespace-nowrap text-text-muted hover:text-text focus-visible:outline-2 focus-visible:outline-primary aria-selected:border-primary aria-selected:font-bold aria-selected:text-primary"
      @click="emit('update:modelValue', tab.value)"
    >
      {{ tab.label }}
    </button>
  </div>
</template>
