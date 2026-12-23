<script setup>
// 분석 상세 개요 위·개념 탭 위의 결과 실패 안내 (WP-5 AC35·AC36, C2). 분석 주인에게만 부모가 보인다.
// - 개념: conceptStatus FAILED·EMPTY면 "다시 뽑기 (남은 n회)". 누르면 RUNNING이 되고 3초마다 분석을 다시 불러
//   RUNNING이 끝나면 updated({ conceptStatus, conceptRerunsLeft })를 낸다 (부모가 개념 목록을 다시 부른다).
//   null(이전 분석)·READY면 개념 줄은 없다
// - 파일: 분석에 든 파일 중 설명이 없는 파일 수 > 0이면 "설명을 만들지 못한 파일 n개" → open-files (파일 탭)
import { computed, ref, watch } from 'vue'
import { fetchAnalysis, rerunConcepts } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  conceptStatus: { type: String, default: null },
  rerunsLeft: { type: Number, default: 0 },
  // 분석에 든 파일 중 설명을 만들지 못한 파일 수
  failedFileCount: { type: Number, default: 0 },
})

const emit = defineEmits(['updated', 'open-files'])

const POLL_MS = 3000
const sending = ref(false)
const error = ref('')

const conceptText = computed(
  () =>
    ({
      FAILED: '개념 추출에 실패했어요',
      EMPTY: '개념을 찾지 못했어요',
    })[props.conceptStatus] ?? '',
)
const running = computed(() => props.conceptStatus === 'RUNNING')

const polling = usePolling(
  async (isCurrent) => {
    try {
      const result = await fetchAnalysis(props.analysisId)
      if (!isCurrent()) return false
      if (result.conceptStatus === 'RUNNING') return true
      emit('updated', {
        conceptStatus: result.conceptStatus,
        conceptRerunsLeft: result.conceptRerunsLeft,
      })
      return false
    } catch {
      // 일시적인 조회 실패는 다음 주기에 다시 본다
      return isCurrent()
    }
  },
  { interval: POLL_MS },
)

// 처음부터 RUNNING(다른 화면에서 누름)이어도 끝날 때까지 기다린다
watch(
  running,
  (now) => {
    if (now) polling.start({ delay: POLL_MS })
    else polling.stop()
  },
  { immediate: true },
)

async function rerun() {
  if (sending.value || props.rerunsLeft <= 0) return
  sending.value = true
  error.value = ''
  try {
    const result = await rerunConcepts(props.analysisId)
    emit('updated', {
      conceptStatus: result.conceptStatus ?? 'RUNNING',
      conceptRerunsLeft: result.conceptRerunsLeft ?? props.rerunsLeft - 1,
    })
  } catch (e) {
    error.value = errorMessage(e)
    // 다른 화면에서 이미 다시 뽑았으면(409 ANALYSIS_030·429 ANALYSIS_029) 지금 상태로 맞춘다
    const code = errorCode(e)
    if (code === 'ANALYSIS_030' || code === 'ANALYSIS_029') {
      try {
        const now = await fetchAnalysis(props.analysisId)
        emit('updated', {
          conceptStatus: now.conceptStatus ?? null,
          conceptRerunsLeft: now.conceptRerunsLeft ?? 0,
        })
      } catch {
        // 다시 불러오지 못하면 오류 문구만 둔다
      }
    }
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <div
    v-if="conceptText || running || failedFileCount > 0"
    class="flex flex-col gap-2 rounded-sm border-2 border-border px-4 py-3 text-sm"
    data-section="result-issues"
  >
    <p v-if="running" class="m-0 text-text-muted" role="status" data-message="concept-running">
      개념을 다시 뽑는 중이에요
    </p>
    <div
      v-else-if="conceptText"
      class="flex flex-wrap items-center gap-2"
      :data-concept-status="conceptStatus"
    >
      <p class="m-0" data-message="concept-status">{{ conceptText }}</p>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="rerun-concepts"
        :loading="sending"
        loading-label="요청하는 중…"
        :disabled="rerunsLeft <= 0"
        @click="rerun"
      >
        다시 뽑기 (남은 {{ rerunsLeft }}회)
      </BaseButton>
    </div>
    <p v-if="error" class="m-0 text-danger" role="alert" data-error="rerun-concepts">
      {{ error }}
    </p>
    <BaseButton
      v-if="failedFileCount > 0"
      variant="ghost"
      size="sm"
      class="self-start"
      data-action="open-failed-files"
      @click="emit('open-files')"
    >
      설명을 만들지 못한 파일 {{ failedFileCount }}개
    </BaseButton>
  </div>
</template>
