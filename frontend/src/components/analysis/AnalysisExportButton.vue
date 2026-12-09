<script setup>
// 분석 Markdown 내보내기 (WP-11 AC15, 주인·완료 분석만). 서버가 준 파일 이름(<제목>-v<버전>.md)으로 내려받는다.
// level을 주면 화면에서 보던 그 수준 설명으로 내보낸다 (없으면 원래 수준).
// 포트폴리오 내보내기(PortfolioExportButton)와 같은 다운로드 방식이다.
import { ref } from 'vue'
import { downloadAnalysisMarkdown } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { saveBlob } from '@/utils/pitchFormat'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 지금 보는 설명 수준 (BEGINNER·JUNIOR·SENIOR). null이면 원래 수준 */
  level: { type: String, default: null },
})

const downloading = ref(false)
const error = ref('')

async function download() {
  downloading.value = true
  error.value = ''
  try {
    const { blob, filename } = await downloadAnalysisMarkdown(props.analysisId, {
      level: props.level ?? undefined,
    })
    saveBlob(blob, filename)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    downloading.value = false
  }
}
</script>

<template>
  <div class="flex flex-col items-start gap-1" data-section="analysis-export">
    <BaseButton
      variant="secondary"
      size="sm"
      :loading="downloading"
      loading-label="만드는 중…"
      data-action="export-markdown"
      @click="download"
    >
      Markdown으로 내보내기
    </BaseButton>
    <p v-if="error" class="text-sm text-danger" role="alert" data-error="analysis-export">
      {{ error }}
    </p>
  </div>
</template>
