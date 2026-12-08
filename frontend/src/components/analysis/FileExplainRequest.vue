<script setup>
// 설명이 없는 파일의 "AI 설명 받기" (F-28b AC12·AC13). 분석 주인에게만 부모가 보인다.
// 누르면 202 + PENDING → 3초마다 파일을 다시 불러 DONE·FAILED가 되면 멈추고 explained로 새 파일을 알린다.
// 처음부터 PENDING인 파일이면 바로 폴링한다. 202·429·DONE·FAILED 뒤 오늘 사용량을 한 번 다시 불러온다.
// 부모는 파일이 바뀔 때 :key로 이 컴포넌트를 새로 만든다 (폴링·에러 상태를 넘기지 않는다).
// 남은 횟수는 마운트마다 다시 부른다(fresh): 화면을 떠난 사이 FAILED가 되어 돌아온 횟수를 "다 썼음"으로 막지 않게 (Codex P2).
import { computed, onMounted, ref } from 'vue'
import { fetchAnalysisFile, requestFileExplanation } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import { useAiUsageStore } from '@/stores/aiUsage'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 설명이 없는 파일 (summary null) */
  file: { type: Object, required: true },
})

const emit = defineEmits(['explained'])

const POLL_MS = 3000

const aiUsage = useAiUsageStore()
const status = ref(props.file.explainStatus)
const sending = ref(false)
const error = ref('')
const remainingId = `ai-remaining-file-${props.file.id}`
const exhausted = computed(() => aiUsage.isBlocked('FILE_EXPLANATION'))
const pending = computed(() => status.value === 'PENDING')
// 분석·파일이 그사이 지워져 확인할 수 없음 (404). 폴링을 멈추고 버튼도 숨긴다 (reviewer 권장)
const GONE = 'GONE'
const GONE_CODES = ['ANALYSIS_404', 'ANALYSIS_001']
// 상태 문구는 늘 있는 라이브 영역 하나에서 글만 바꾼다: PENDING → FAILED가 되어도 스크린 리더가 알린다 (reviewer 권장)
const STATUS_TEXT = {
  PENDING: 'AI가 이 파일을 설명하는 중이에요…',
  FAILED: '설명을 만들지 못했어요.',
  [GONE]: '파일을 찾을 수 없어 확인을 멈췄어요. 화면을 새로 고쳐 주세요.',
}
const statusText = computed(() => STATUS_TEXT[status.value] ?? '')

const polling = usePolling(
  async (isCurrent) => {
    try {
      const result = await fetchAnalysisFile(props.analysisId, props.file.id)
      if (!isCurrent()) return false
      if (result.explainStatus === 'PENDING') return true
      status.value = result.explainStatus
      aiUsage.refresh()
      emit('explained', result)
      return false
    } catch (e) {
      if (!isCurrent()) return false
      if (GONE_CODES.includes(errorCode(e))) {
        status.value = GONE
        return false
      }
      // 그 밖의 일시적인 조회 실패는 다음 주기에 다시 본다
      return true
    }
  },
  { interval: POLL_MS },
)

async function request() {
  if (sending.value || pending.value || exhausted.value) return
  sending.value = true
  error.value = ''
  try {
    const result = await requestFileExplanation(props.analysisId, props.file.id)
    status.value = result.explainStatus
    aiUsage.refresh()
    if (result.explainStatus === 'PENDING') polling.start({ delay: POLL_MS })
  } catch (e) {
    error.value = errorMessage(e)
    if (e?.response?.status === 429 || e?.response?.data?.code === 'LLM_001') aiUsage.refresh()
  } finally {
    sending.value = false
  }
}

onMounted(() => {
  if (pending.value) polling.start()
})
</script>

<template>
  <div class="flex flex-col items-start gap-2" data-section="file-explain-request">
    <p
      class="m-0"
      :class="status === 'PENDING' ? 'text-text-muted' : 'text-danger'"
      role="status"
      :data-state="status ? status.toLowerCase() : undefined"
    >
      {{ statusText }}
    </p>
    <BaseButton
      v-if="!pending && status !== GONE"
      size="sm"
      :loading="sending"
      :disabled="exhausted"
      :aria-describedby="remainingId"
      data-action="request-explanation"
      @click="request"
    >
      <!-- WP-5 AC36: 분석에 든 파일인데 설명이 없으면 분석 때 설명을 만들지 못한 파일이다 -->
      {{
        status === 'FAILED'
          ? '다시 시도'
          : file.selected === true
            ? '다시 설명 받기'
            : 'AI 설명 받기'
      }}
    </BaseButton>
    <!-- 컴포넌트가 사는 동안 한 번만 마운트해 마운트 때만 새로 부른다 (PENDING 뒤 다시 마운트되며 두 번 부르지 않게) -->
    <AiRemainingNote
      v-show="!pending && status !== GONE"
      :id="remainingId"
      kind="FILE_EXPLANATION"
      fresh
    />
    <p v-if="error" class="m-0 text-danger" role="alert" data-state="error">{{ error }}</p>
  </div>
</template>
