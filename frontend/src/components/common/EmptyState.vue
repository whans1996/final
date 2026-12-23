<script setup>
import QLogo from '@/components/motion/QLogo.vue'
// 목록 화면 공용 빈 상태 (F-00b AC11). 다음 행동 버튼은 action 슬롯으로 넣는다.
defineProps({
  message: { type: String, required: true },
})
</script>

<template>
  <div
    class="empty mt-6 flex flex-col items-center gap-5 rounded-md bg-surface px-5 py-10 text-center"
  >
    <!-- UX-17: 아직 펴지 않은 물음표 (장식) -->
    <QLogo :size="44" decorative />
    <p class="m-0 text-base break-keep text-text">{{ message }}</p>
    <slot name="action" />
  </div>
</template>
