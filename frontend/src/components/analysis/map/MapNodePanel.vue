<script setup>
// 지도 파일 노드 패널 (AX-1 AC20). 간단 해설(역할·요약·태그·근거 줄)을 보이고, 근거 줄은 파일 탭의 그 줄로 연다.
// 선별 밖 파일이면 "간단 해설", grounded=false면 "추정"과 안내. 해설이 아직 없으면(404) 지도에 온 역할만 보인다.
import { ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { fetchFileDigest } from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  analysisId: { type: Number, required: true },
  // GET /map 의 파일 하나
  file: { type: Object, required: true },
})

defineEmits(['close'])

const digest = ref(null)
const loading = ref(false)
const error = ref('')
const latest = useLatestRequest()

async function load() {
  const req = latest.begin()
  digest.value = null
  error.value = ''
  loading.value = true
  try {
    const data = await fetchFileDigest(props.analysisId, props.file.fileId)
    if (!req.isCurrent()) return
    digest.value = data
  } catch (e) {
    if (!req.isCurrent()) return
    if (errorCode(e) !== 'ANALYSIS_001') error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

watch(() => [props.analysisId, props.file.fileId], load, { immediate: true })

function lines(e) {
  return e.startLine === e.endLine ? String(e.startLine) : `${e.startLine}-${e.endLine}`
}

function evidenceLink(e) {
  return { query: { tab: 'files', file: String(props.file.fileId), lines: lines(e) } }
}
</script>

<template>
  <section
    class="flex flex-col gap-3 rounded-md border border-border bg-surface p-4"
    :aria-label="`${file.name} 해설`"
    data-section="map-node-panel"
  >
    <header class="flex flex-wrap items-center gap-2">
      <h3 class="m-0 text-base font-semibold">{{ file.name }}</h3>
      <BaseBadge v-if="!file.selected">간단 해설</BaseBadge>
      <BaseBadge v-if="digest && !digest.grounded">추정</BaseBadge>
      <BaseButton
        class="ms-auto"
        variant="ghost"
        size="sm"
        data-action="close-panel"
        @click="$emit('close')"
      >
        닫기
      </BaseButton>
    </header>
    <code class="text-xs text-text-muted">{{ file.path }}</code>

    <p v-if="loading" class="m-0 text-text-muted">해설을 불러오는 중이에요…</p>
    <div v-else-if="error" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ error }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-digest" @click="load"
        >다시 시도</BaseButton
      >
    </div>
    <template v-else-if="digest">
      <p v-if="!digest.grounded" class="m-0 text-sm" data-message="guess">
        코드에서 이름을 확인하지 못한 부분이 있어요.
      </p>
      <p v-if="digest.role" class="m-0 font-medium" data-field="role">{{ digest.role }}</p>
      <p v-if="digest.summary" class="m-0" data-field="summary">{{ digest.summary }}</p>
      <p v-if="digest.verifies" class="m-0 text-sm" data-field="verifies">
        확인하는 것: {{ digest.verifies }}
      </p>
      <ul
        v-if="digest.tags.length > 0"
        class="m-0 flex list-none flex-wrap gap-1.5 ps-0"
        aria-label="태그"
      >
        <li v-for="tag in digest.tags" :key="tag">
          <BaseBadge>{{ tag }}</BaseBadge>
        </li>
      </ul>
      <div v-if="digest.evidence.length > 0" class="flex flex-col gap-1">
        <p class="m-0 text-sm font-semibold">근거 줄</p>
        <ul class="m-0 flex list-none flex-col gap-1 ps-0 text-sm" data-section="evidence">
          <li v-for="(e, i) in digest.evidence" :key="i">
            <RouterLink :to="evidenceLink(e)">{{ lines(e) }}줄</RouterLink>
            <code v-if="e.symbol" class="ms-2">{{ e.symbol }}</code>
          </li>
        </ul>
      </div>
    </template>
    <p v-else-if="file.role" class="m-0" data-field="role">{{ file.role }}</p>
    <p v-else class="m-0 text-text-muted" data-message="no-digest">아직 해설이 없어요.</p>
  </section>
</template>
