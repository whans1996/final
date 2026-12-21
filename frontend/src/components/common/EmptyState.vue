<script setup>
import WayBuddy from '@/components/brand/WayBuddy.vue'
// 목록 화면 공용 빈 상태 (F-00b AC11). 다음 행동 버튼은 action 슬롯으로 넣는다.
defineProps({
  message: { type: String, required: true },
})
</script>

<template>
  <div
    class="empty mt-6 flex flex-col items-center gap-4 rounded-md border border-dashed border-border-input bg-surface px-4 py-8 text-center text-text-muted dark:bg-surface-raised"
  >
    <!-- UX-9: 빈 길에는 길잡이가 기다린다 (장식) -->
    <WayBuddy :size="56" />
    <p>{{ message }}</p>
    <slot name="action" />
  </div>
</template>
