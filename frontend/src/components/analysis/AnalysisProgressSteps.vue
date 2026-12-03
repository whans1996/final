<script setup>
// SC-07 진행 화면의 단계 목록 (F-28a AC9, #113). 받기 → 거르기 → 고르기 → 개요 → 파일 설명 n/m → 개념 → 퀴즈.
// 640px 이상은 가로, 그보다 좁으면 세로로 쌓는다.
import { computed } from 'vue'
import { Check, X } from 'lucide-vue-next'
import { analysisSteps } from '@/utils/analysisSteps'

const props = defineProps({
  /** 상태 응답 (status·progress·overviewReady·selectedFileCount·explainedFileCount) */
  status: { type: Object, required: true },
})

const steps = computed(() => analysisSteps(props.status))

const DOT = {
  done: 'border-success bg-success text-on-solid',
  current: 'border-primary bg-primary-soft text-primary',
  failed: 'border-danger bg-danger text-on-solid',
  pending: 'border-border bg-surface text-text-muted',
}
const TEXT = {
  done: 'text-text',
  current: 'font-semibold text-primary',
  failed: 'font-semibold text-danger',
  pending: 'text-text-muted',
}
const STATE_LABEL = { done: '완료', current: '진행 중', failed: '실패', pending: '대기' }
</script>

<template>
  <ol
    class="m-0 flex list-none flex-col gap-2 p-0 sm:flex-row sm:flex-wrap sm:gap-x-4"
    aria-label="분석 단계"
    data-section="progress-steps"
  >
    <li
      v-for="(step, i) in steps"
      :key="step.key"
      class="flex items-center gap-2 text-sm"
      :data-step="step.key"
      :data-state="step.state"
      :aria-current="step.state === 'current' ? 'step' : undefined"
    >
      <span
        class="flex size-6 shrink-0 items-center justify-center rounded-full border text-xs font-semibold"
        :class="DOT[step.state]"
        aria-hidden="true"
      >
        <Check v-if="step.state === 'done'" :size="14" />
        <X v-else-if="step.state === 'failed'" :size="14" />
        <span v-else>{{ i + 1 }}</span>
      </span>
      <span :class="TEXT[step.state]">{{ step.label }}</span>
      <span class="sr-only">({{ STATE_LABEL[step.state] }})</span>
    </li>
  </ol>
</template>
