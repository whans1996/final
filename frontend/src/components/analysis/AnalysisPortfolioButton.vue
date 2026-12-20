<script setup>
// UX-7 AC90 포트폴리오 내보내기 (주인·완료 분석만, AI 없음): 프로젝트 요약·스택·한 장 그림(Mermaid)·증명된 역량·
// 내가 답한 면접 질문을 담은 Markdown을 서버가 준 파일 이름으로 내려받는다.
// 면접 준비 화면의 PortfolioExportButton(I-2, 소개 자료가 있어야 함)과 달리 소개 자료 없이 분석만으로 만든다.
import { ref } from 'vue'
import { downloadAnalysisPortfolio } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { saveBlob } from '@/utils/pitchFormat'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 분석이 끝났는지 (DONE). 아니면 버튼을 끄고 안내한다 */
  ready: { type: Boolean, default: true },
})

const downloading = ref(false)
const error = ref('')

async function download() {
  downloading.value = true
  error.value = ''
  try {
    const { blob, filename } = await downloadAnalysisPortfolio(props.analysisId)
    saveBlob(blob, filename)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    downloading.value = false
  }
}
</script>

<template>
  <div class="flex flex-col items-start gap-1" data-section="analysis-portfolio">
    <BaseButton
      variant="secondary"
      size="sm"
      :loading="downloading"
      loading-label="만드는 중…"
      :disabled="!ready || downloading"
      data-action="export-portfolio"
      @click="download"
    >
      포트폴리오 내보내기
    </BaseButton>
    <p v-if="!ready" class="text-sm text-text-muted" data-message="portfolio-not-ready">
      분석이 끝나면 내보낼 수 있어요.
    </p>
    <p v-else-if="error" class="text-sm text-danger" role="alert" data-error="analysis-portfolio">
      {{ error }}
    </p>
  </div>
</template>
