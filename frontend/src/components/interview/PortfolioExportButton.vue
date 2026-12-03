<script setup>
// 포트폴리오 Markdown 내보내기 (I-2 AC16). 소개 자료가 DONE일 때만 누를 수 있고, 서버가 준 파일 이름으로 내려받는다.
import { ref } from 'vue'
import { downloadPortfolio } from '@/api/pitches'
import { errorMessage } from '@/api/http'
import { saveBlob } from '@/utils/pitchFormat'
import BaseButton from '@/components/common/BaseButton.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  ready: { type: Boolean, required: true },
})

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
    <p v-if="!ready" class="text-sm text-text-muted" data-message="export-not-ready">
      소개 자료를 먼저 만들어 주세요.
    </p>
    <p v-else-if="error" class="text-sm text-danger" role="alert" data-error="export">
      {{ error }}
    </p>
  </div>
</template>
