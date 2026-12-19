<script setup>
// AX-1 AC40·AC43 분석 결과 머리 한 줄 바: `[상태 배지(분석 완료)] · 주니어 ▾ · 다음: 확인 퀴즈 풀기 →` (UX-2: 배지 옆 같은 글자는 뺌).
// ▾를 누르면 아래에 기본 슬롯(수준 3칸·남은 횟수 안내·"어떻게 골랐나요?" 등)을 펼친다. "다음 할 일"은 화면에서 이 바 한 곳에만 둔다.
// 상태 배지는 AnalysisStatusBadge 그대로라 [data-status=badge]를 유지한다.
import { RouterLink } from 'vue-router'
import AnalysisStatusBadge from '@/components/analysis/AnalysisStatusBadge.vue'

defineProps({
  status: { type: String, required: true },
  progress: { type: Number, default: null },
  /** 지금 수준 이름 (예: 주니어). 없으면 ▾만 */
  levelLabel: { type: String, default: '' },
  /** { to, label, kind } | null */
  nextAction: { type: Object, default: null },
})

const open = defineModel('open', { type: Boolean, default: false })

// AnalysisNextAction의 라벨은 끝에 →가 붙어 온다. 바에서는 "다음: …" 뒤에 한 번만 붙인다
function plain(label) {
  return String(label ?? '').replace(/\s*→\s*$/, '')
}
</script>

<template>
  <div class="flex flex-col gap-3" data-section="result-bar">
    <div
      class="flex flex-wrap items-center gap-x-2 gap-y-2 border-b border-border pb-3 text-sm sm:text-base"
    >
      <!-- UX-2: 배지 글자가 이미 "분석 완료"라 같은 글자를 옆에 한 번 더 쓰지 않는다.
           시연 E2E가 기다리는 [data-message=done]은 배지를 감싸 그대로 둔다 -->
      <div data-message="done" role="status">
        <AnalysisStatusBadge :status="status" :progress="progress" />
      </div>
      <span aria-hidden="true" class="text-text-muted">·</span>
      <button
        type="button"
        class="inline-flex min-h-10 cursor-pointer items-center gap-1 rounded-sm px-1 font-semibold text-text hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
        :aria-expanded="open ? 'true' : 'false'"
        aria-controls="result-details"
        data-action="toggle-result-details"
        @click="open = !open"
      >
        {{ levelLabel || '설명 수준' }}
        <span aria-hidden="true" class="font-mono">{{ open ? '▴' : '▾' }}</span>
        <span class="sr-only">{{ open ? '수준·고른 기준 접기' : '수준·고른 기준 펼치기' }}</span>
      </button>
      <template v-if="nextAction">
        <!-- 640 미만에서는 다음 할 일이 다음 줄로 내려가 줄 끝에 점만 남으므로 숨긴다 (ui 점검) -->
        <span aria-hidden="true" class="hidden text-text-muted sm:inline">·</span>
        <RouterLink
          :to="nextAction.to"
          class="inline-flex min-h-10 items-center font-bold text-primary"
          :data-next="nextAction.kind ?? undefined"
          data-e2e="next-action"
          data-next-link
          >다음: {{ plain(nextAction.label) }} →</RouterLink
        >
      </template>
    </div>
    <div
      v-show="open"
      id="result-details"
      class="flex flex-col gap-3"
      data-section="result-details"
    >
      <slot />
    </div>
  </div>
</template>
