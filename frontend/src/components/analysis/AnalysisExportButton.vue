<script setup>
// 분석 Markdown 내보내기 (WP-11 AC15, 주인·완료 분석만). 서버가 준 파일 이름(<제목>-v<버전>.md)으로 내려받는다.
// level을 주면 화면에서 보던 그 수준 설명으로 내보낸다 (없으면 원래 수준).
// 포트폴리오 내보내기(PortfolioExportButton)와 같은 다운로드 방식이다.
// NU-3 AC36: 옆에 "Markdown 복사"(같은 /export Markdown을 클립보드로, 노션 붙여 넣기용)를 둔다.
import { computed, ref } from 'vue'
import { downloadAnalysisMarkdown } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { saveBlob } from '@/utils/pitchFormat'
import { blobText } from '@/utils/markdownCopy'
import BaseButton from '@/components/common/BaseButton.vue'
import CopyMarkdownButton from '@/components/common/CopyMarkdownButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 지금 보는 설명 수준 (BEGINNER·JUNIOR·SENIOR). null이면 원래 수준 */
  level: { type: String, default: null },
  /** NU-3 AC36 "Markdown 복사"의 저장소 링크 기본값용. 모르면(부모가 안 주면) 링크 넣기는 꺼짐으로 시작한다 */
  sourceType: { type: String, default: null },
  sourceUrl: { type: String, default: null },
  isPublic: { type: Boolean, default: false },
})

// 공개된 저장소 주소(URL) 분석이면 링크를 넣은 채, ZIP·비공개·모름이면 뺀 채 시작한다 (AC36)
const includeLinks = computed(
  () => props.sourceType === 'URL' && props.isPublic && Boolean(props.sourceUrl),
)

const loadMarkdown = () =>
  downloadAnalysisMarkdown(props.analysisId, { level: props.level ?? undefined }).then(({ blob }) =>
    blobText(blob),
  )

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
    <div class="flex flex-wrap items-start gap-2">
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
      <CopyMarkdownButton
        :load="loadMarkdown"
        :repo-url="sourceUrl"
        :include-links="includeLinks"
        download-label="Markdown으로 내보내기"
      />
    </div>
    <p v-if="error" class="text-sm text-danger" role="alert" data-error="analysis-export">
      {{ error }}
    </p>
  </div>
</template>
