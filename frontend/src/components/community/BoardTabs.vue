<script setup>
// SC-14 게시판 탭 (F-17 AC13). 전체('') + 게시판 3종. 모바일에서는 가로로 스크롤되는 칩이 된다.
import { BOARD_TYPES } from './boardTypes'

defineProps({
  modelValue: { type: String, default: '' },
})

const emit = defineEmits(['change'])

const tabs = [{ value: '', label: '전체' }, ...BOARD_TYPES]
</script>

<template>
  <!-- BaseTabs(Reka)는 탭마다 패널을 두고 mousedown으로 바뀌어, 패널 없이 목록 쿼리만 바꾸는 이 칩 탭에는 토큰 클래스로 둔다 (CD-1b AC8) -->
  <div class="flex gap-2 overflow-x-auto pb-1" role="tablist" aria-label="게시판">
    <button
      v-for="tab in tabs"
      :key="tab.value || 'all'"
      type="button"
      role="tab"
      :data-board="tab.value || 'ALL'"
      :aria-selected="tab.value === modelValue ? 'true' : 'false'"
      class="flex-none cursor-pointer rounded-full border border-border bg-surface px-4 py-2 whitespace-nowrap text-text focus-visible:outline-2 focus-visible:outline-primary aria-selected:border-primary aria-selected:bg-primary aria-selected:text-on-solid"
      @click="emit('change', tab.value)"
    >
      {{ tab.label }}
    </button>
  </div>
</template>
