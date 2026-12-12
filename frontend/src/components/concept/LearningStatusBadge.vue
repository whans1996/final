<script setup>
// 카드 학습 상태 배지 (WP-13a G4 AC4). 상태 이름·tone은 utils/learningStatus.js 한 곳. null이면 아무것도 그리지 않는다.
import { computed } from 'vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import { learningStatusOf } from '@/utils/learningStatus'

const props = defineProps({
  /** 'WRONG' | 'PLANNED' | 'LEARNED' | 'READ' | null */
  status: { type: String, default: null },
})

const info = computed(() => learningStatusOf(props.status))
</script>

<template>
  <BaseBadge v-if="info" :tone="info.tone" data-field="learning-status" :data-status="info.value">
    {{ info.label }}
  </BaseBadge>
</template>
