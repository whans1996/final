<script setup>
// 포트폴리오 Markdown 내보내기 (I-2 AC16). 소개 자료가 DONE일 때만 누를 수 있고, 서버가 준 파일 이름으로 내려받는다.
// NU-3 AC36: 옆에 "Markdown 복사"(같은 /portfolio Markdown을 클립보드로, 노션 붙여 넣기용)를 둔다.
import { computed, ref } from 'vue'
import { downloadPortfolio } from '@/api/pitches'
import { errorMessage } from '@/api/http'
import { saveBlob } from '@/utils/pitchFormat'
import { blobText } from '@/utils/markdownCopy'
import BaseButton from '@/components/common/BaseButton.vue'
import CopyMarkdownButton from '@/components/common/CopyMarkdownButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  ready: { type: Boolean, required: true },
  /** NU-3 AC36 "Markdown 복사"의 저장소 링크 기본값용. 모르면(부모가 안 주면) 링크 넣기는 꺼짐으로 시작한다 */
  sourceType: { type: String, default: null },
  sourceUrl: { type: String, default: null },
  isPublic: { type: Boolean, default: false },
})

// 공개된 저장소 주소(URL) 분석이면 링크를 넣은 채, ZIP·비공개·모름이면 뺀 채 시작한다 (AC36)
const includeLinks = computed(
  () => props.sourceType === 'URL' && props.isPublic && Boolean(props.sourceUrl),
)

const loadMarkdown = () => downloadPortfolio(props.analysisId).then(({ blob }) => blobText(blob))

const downloading = ref(false)
const error = ref('')

async function download() {
  downloading.value = true
  error.value = ''
  try {
    const { blob, filename } = await downloadPortfolio(props.analysisId)
    saveBlob(blob, filename)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    downloading.value = false
  }
}
</script>

<template>
  <div class="flex flex-col items-start gap-1" data-section="export">
    <div class="flex flex-wrap items-start gap-2">
      <BaseButton
        variant="secondary"
        size="sm"
        :loading="downloading"
        :disabled="!ready || downloading"
        data-action="export"
        @click="download"
      >
        Markdown 내보내기
      </BaseButton>
      <CopyMarkdownButton
        :load="loadMarkdown"
        :repo-url="sourceUrl"
        :include-links="includeLinks"
        :disabled="!ready"
      />
    </div>
    <p v-if="!ready" class="text-sm text-text-muted" data-message="export-not-ready">
      "소개·기술 선택" 탭에서 소개 자료를 먼저 만들어 주세요.
    </p>
    <p v-else-if="error" class="text-sm text-danger" role="alert" data-error="export">
      {{ error }}
    </p>
  </div>
</template>
