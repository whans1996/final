<script setup>
// 분석 상태 배지 + 진행 중일 때의 진행률 막대. 목록(SC-06)과 상세(SC-07)가 같이 쓴다 (F-05a 6절).
import { computed } from 'vue'
import { STATUS_LABELS, isInProgress, statusTone } from '@/utils/analysisStatus'
import BaseBadge from '@/components/common/BaseBadge.vue'

const props = defineProps({
  status: { type: String, required: true },
  progress: { type: Number, default: 0 },
  /** 진행 막대. 큰 길이 막대를 대신하는 화면은 끈다 */
  bar: { type: Boolean, default: true },
})

const label = computed(() => STATUS_LABELS[props.status] ?? props.status)
const inProgress = computed(() => isInProgress(props.status))
const tone = computed(() => statusTone(props.status))
</script>

<template>
  <div class="flex flex-col gap-2">
    <BaseBadge :tone="tone" class="self-start" data-status="badge">{{ label }}</BaseBadge>
    <!-- 진행률 막대는 맞는 공통 컴포넌트가 없어 토큰 클래스로 그린다 -->
    <div
      v-if="bar && inProgress"
      class="h-2 overflow-hidden rounded-full bg-(--road-next)"
      role="progressbar"
      aria-label="분석 진행률"
      aria-valuemin="0"
      aria-valuemax="100"
      :aria-valuenow="progress"
    >
      <span
        class="block h-full bg-way transition-[width] duration-400 ease-in-out"
        :style="{ width: `${progress}%` }"
      ></span>
    </div>
  </div>
</template>
