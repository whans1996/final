<script setup>
// UX-7 AC64 내 프로젝트 목록 한 행의 최근 분석 상태. 진행 막대(글자 %와 함께), 실패면 사유와 "다시 시도",
// 이전 분석은 <details>로 접어 둔다 (최신 것만 펼침).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import { levelLabel, statusLabel } from '@/components/project/projectLabels'

const props = defineProps({
  /** 최근 분석 (AnalysisSummaryResponse: id·status·progress·versionNumber·level) */
  latest: { type: Object, required: true },
  /** 같은 프로젝트의 이전 분석 (최신순) */
  older: { type: Array, default: () => [] },
  /** 실패 사유 (모르면 빈 글자) */
  failureReason: { type: String, default: '' },
  /** 같은 설정으로 다시 접수할 수 있는지 (저장소 주소 분석만 된다) */
  canRetry: { type: Boolean, default: false },
  retrying: { type: Boolean, default: false },
  retryError: { type: String, default: '' },
})

defineEmits(['retry'])

const failed = computed(() => props.latest.status === 'FAILED')
const percent = computed(() => {
  if (props.latest.status === 'DONE') return 100
  const value = Number(props.latest.progress)
  return Number.isFinite(value) ? Math.min(100, Math.max(0, Math.round(value))) : 0
})

function versionText(analysis) {
  return analysis.versionNumber == null ? '버전 없음' : `v${analysis.versionNumber}`
}
</script>

<template>
  <div class="flex flex-col gap-2 text-sm" data-role="analysis-status">
    <div class="flex items-center gap-3">
      <div
        role="progressbar"
        aria-label="최근 분석 진행"
        aria-valuemin="0"
        aria-valuemax="100"
        :aria-valuenow="percent"
        :aria-valuetext="`${statusLabel(latest.status)} ${percent}%`"
        class="relative h-3 min-w-0 flex-1 overflow-hidden rounded-full bg-(--road-next)"
      >
        <span
          class="absolute inset-y-0 left-0"
          :class="failed ? 'bg-danger' : latest.status === 'DONE' ? 'bg-text-muted' : 'bg-way'"
          data-role="progress-fill"
          :style="{ width: `${percent}%` }"
        />
      </div>
      <span class="shrink-0 font-num" data-role="progress-text"
        >{{ statusLabel(latest.status) }} · {{ percent }}%</span
      >
    </div>

    <div v-if="failed" class="flex flex-col items-start gap-2" data-role="failure">
      <p class="m-0 text-danger" data-role="failure-reason">
        {{ failureReason || '분석이 중간에 멈췄어요.' }}
      </p>
      <BaseButton
        v-if="canRetry"
        variant="secondary"
        size="sm"
        :loading="retrying"
        loading-label="다시 접수하는 중…"
        data-action="retry-analysis"
        @click="$emit('retry')"
      >
        다시 시도
      </BaseButton>
      <RouterLink
        v-else
        :to="{ name: 'analysis-new', query: { source: 'ZIP' } }"
        class="flex min-h-11 items-center font-semibold"
        data-action="request-again"
        >ZIP을 다시 올려 분석하기</RouterLink
      >
      <p v-if="retryError" class="m-0 text-danger" role="alert" data-role="retry-error">
        {{ retryError }}
      </p>
    </div>

    <details v-if="older.length > 0" class="group" data-role="older-analyses">
      <summary
        class="flex min-h-11 cursor-pointer list-none items-center gap-2 text-text-muted [&::-webkit-details-marker]:hidden"
      >
        <span aria-hidden="true" class="font-num">
          <span class="group-open:hidden">▸</span><span class="hidden group-open:inline">▾</span>
        </span>
        이전 분석 {{ older.length }}개
      </summary>
      <ul class="m-0 flex list-none flex-col gap-0 ps-5">
        <li v-for="analysis in older" :key="analysis.id" :data-older-analysis="analysis.id">
          <RouterLink
            :to="{ name: 'analysis-overview', params: { id: String(analysis.id) } }"
            class="flex min-h-11 items-center gap-1 text-text no-underline hover:underline"
          >
            <span class="font-num">{{ versionText(analysis) }}</span> ·
            {{ levelLabel(analysis.level) }} · {{ statusLabel(analysis.status) }}
          </RouterLink>
        </li>
      </ul>
    </details>
  </div>
</template>
