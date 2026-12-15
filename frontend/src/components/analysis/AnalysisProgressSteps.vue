<script setup>
// SC-07 진행 화면의 단계 목록 (F-28a AC9, #113). 받기 → 거르기 → 고르기 → 개요 → 파일 설명 n/m → 개념 → 퀴즈.
// 640px 이상은 가로, 그보다 좁으면 세로로 쌓는다.
// NU-1e AC-E6 (Q-Home-Analyze 보드 "분석 진행 7단계 길"): 640 이상에서 7칸 역을 한 줄 길로 잇고, 지나온 길(파란 선)이
// 처음 보일 때 왼→오로 한 번 그려진다(vn-rail-fill). 상태는 모양·글자로: 지나옴 ✓ 채운 원, 지금 굵은 원·"진행 중", 남음 점선 원.
// 동작 줄이기면 선이 다 그려진 채로 보인다. 길은 장식(aria-hidden)이고 읽을 글은 단계 이름과 상태 글자다.
import { computed } from 'vue'
import { Check, X } from 'lucide-vue-next'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { analysisSteps } from '@/utils/analysisSteps'

const props = defineProps({
  /** 상태 응답 (status·progress·overviewReady·selectedFileCount·explainedFileCount) */
  status: { type: Object, required: true },
})

const steps = computed(() => analysisSteps(props.status))

// 지나온 길: 첫 역 가운데부터 지금(또는 실패한) 역 가운데까지. 7칸 격자에서 역 가운데는 (i + 0.5) / 7
const reachedIndex = computed(() => {
  const list = steps.value
  const at = list.findIndex((s) => s.state === 'current' || s.state === 'failed')
  if (at >= 0) return at
  return list.reduce((last, s, i) => (s.state === 'done' ? i : last), 0)
})
const reduced = useReducedMotion()
const trailStyle = computed(() => ({
  width: `calc(100% * ${reachedIndex.value} / ${steps.value.length})`,
  ...(reduced.value ? {} : { animation: 'vn-rail-fill 1400ms var(--vn-ease) 100ms both' }),
}))

const DOT = {
  done: 'border-2 border-evidence bg-evidence text-on-solid',
  current: 'border-[3px] border-evidence bg-surface text-evidence ring-6 ring-primary-soft',
  failed: 'border-2 border-danger bg-surface text-danger',
  pending: 'border-2 border-dashed border-border-input bg-surface text-text-muted',
}
const TEXT = {
  done: 'text-text',
  current: 'font-semibold text-text',
  failed: 'font-semibold text-danger',
  pending: 'text-text-muted',
}
const STATE_TEXT = {
  done: 'text-text-muted',
  current: 'font-bold text-evidence',
  failed: 'font-bold text-danger',
  pending: 'text-text-muted',
}
const STATE_LABEL = { done: '완료', current: '진행 중', failed: '실패', pending: '대기' }
</script>

<template>
  <div class="relative" data-role="progress-path">
    <!-- 7단계 길: 회색 바탕 선(첫 역 ~ 끝 역)과 지나온 파란 선. 640 미만은 세로로 쌓여 선을 숨긴다 -->
    <span
      class="absolute inset-x-[calc(100%/14)] top-[19px] hidden h-0.5 bg-border sm:block"
      aria-hidden="true"
    />
    <span
      class="absolute top-[19px] left-[calc(100%/14)] hidden h-0.5 origin-left bg-evidence transition-[width] duration-400 motion-reduce:transition-none sm:block"
      aria-hidden="true"
      data-role="progress-trail"
      :style="trailStyle"
    />
    <ol
      class="relative z-[1] m-0 flex list-none flex-col gap-3 p-0 sm:grid sm:grid-cols-7 sm:gap-2"
      aria-label="분석 단계"
      data-section="progress-steps"
    >
      <li
        v-for="(step, i) in steps"
        :key="step.key"
        class="flex items-center gap-3 sm:flex-col sm:gap-1.5 sm:text-center"
        :data-step="step.key"
        :data-state="step.state"
        :aria-current="step.state === 'current' ? 'step' : undefined"
      >
        <span
          class="flex size-10 shrink-0 items-center justify-center rounded-full font-num text-sm font-bold"
          :class="DOT[step.state]"
          aria-hidden="true"
        >
          <Check v-if="step.state === 'done'" :size="18" />
          <X v-else-if="step.state === 'failed'" :size="18" />
          <span v-else>{{ i + 1 }}</span>
        </span>
        <span class="flex flex-col sm:items-center">
          <span :class="TEXT[step.state]">{{ step.label }}</span>
          <small class="text-xs" :class="STATE_TEXT[step.state]" data-role="step-state">{{
            STATE_LABEL[step.state]
          }}</small>
        </span>
      </li>
    </ol>
  </div>
</template>
