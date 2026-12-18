<script setup>
// AU-1 AC23: 지도 노드를 더블클릭하거나 "메서드 보기"를 누르면 지도를 바꾸지 않고 옆 패널에 메서드 목록과 코드 미리 보기를 띄운다.
// 메서드를 누르면 패널 안에서 그 줄 범위를 보이고, 파일 탭으로 가는 링크는 따로 둔다 (지도 맥락 유지).
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { X } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import { fetchAnalysisFile, fetchFileSymbols } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { symbolLines } from '@/utils/structureZoom'

const props = defineProps({
  analysisId: { type: Number, required: true },
  // { fileId, name, path }
  file: { type: Object, required: true },
})
const emit = defineEmits(['close'])

const KIND_LABELS = { METHOD: '메서드', CONSTRUCTOR: '생성자', FUNCTION: '함수' }
const PREVIEW_LINES = 30

const symbols = ref(null)
const content = ref('')
const loading = ref(false)
const error = ref('')
const picked = ref(null)
const latest = useLatestRequest()

async function load() {
  const req = latest.begin()
  symbols.value = null
  content.value = ''
  picked.value = null
  loading.value = true
  error.value = ''
  try {
    const [s, f] = await Promise.all([
      fetchFileSymbols(props.analysisId, props.file.fileId),
      fetchAnalysisFile(props.analysisId, props.file.fileId),
    ])
    if (!req.isCurrent()) return
    symbols.value = s.symbols
    content.value = f.content ?? ''
  } catch (e) {
    if (req.isCurrent()) error.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}
watch(() => props.file.fileId, load, { immediate: true })

const allLines = computed(() => content.value.split('\n'))
// 고른 메서드 줄 범위, 고르지 않았으면 파일 앞 30줄
const preview = computed(() => {
  const s = picked.value
  const start = s ? s.startLine : 1
  const end = s ? s.endLine : Math.min(allLines.value.length, PREVIEW_LINES)
  return allLines.value.slice(start - 1, end).map((text, i) => ({ no: start + i, text }))
})

function fileTabLink(symbol) {
  const query = { tab: 'files', file: String(props.file.fileId) }
  if (symbol) query.lines = symbolLines(symbol)
  return { query }
}
</script>

<template>
  <aside
    class="flex min-w-0 flex-col gap-2 rounded-md border border-border bg-surface p-3 shadow-1 lg:w-96 lg:shrink-0"
    :aria-label="`${file.name} 메서드와 코드`"
    data-section="methods"
  >
    <div class="flex items-start gap-2">
      <div class="min-w-0 flex-1">
        <h3 class="m-0 text-base wrap-anywhere">{{ file.name }}</h3>
        <p class="m-0 truncate font-mono text-xs text-text-muted" :title="file.path">
          {{ file.path }}
        </p>
      </div>
      <button
        type="button"
        class="inline-flex size-8 items-center justify-center rounded-md hover:bg-surface-raised focus-visible:outline-2 focus-visible:outline-primary"
        aria-label="패널 닫기"
        data-action="close-methods"
        @click="emit('close')"
      >
        <X class="size-4" aria-hidden="true" />
      </button>
    </div>
    <p v-if="loading" class="m-0 text-sm text-text-muted" role="status">불러오는 중</p>
    <div v-else-if="error" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ error }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-symbols" @click="load">
        다시 시도
      </BaseButton>
    </div>
    <template v-else-if="symbols">
      <p v-if="symbols.length === 0" class="m-0 text-sm text-text-muted" data-message="no-symbols">
        이 파일에서 메서드를 찾지 못했어요.
      </p>
      <ul v-else class="m-0 flex max-h-48 list-none flex-col overflow-y-auto ps-0">
        <li v-for="symbol in symbols" :key="`${symbol.name}-${symbol.startLine}`">
          <button
            type="button"
            class="w-full rounded-sm px-1 py-1 text-left hover:bg-surface-raised focus-visible:outline-2 focus-visible:outline-primary"
            :aria-pressed="picked === symbol ? 'true' : 'false'"
            :class="picked === symbol ? 'bg-primary-soft' : ''"
            data-action="open-symbol"
            @click="picked = symbol"
          >
            <span class="font-mono text-sm">{{ symbol.name }}</span>
            <span class="text-xs text-text-muted">
              · {{ KIND_LABELS[symbol.kind] ?? symbol.kind }} · L{{ symbolLines(symbol) }}</span
            >
          </button>
        </li>
      </ul>
      <pre
        class="m-0 max-h-72 overflow-auto rounded-sm bg-bg p-2 text-xs leading-5"
        data-role="code-preview"
      ><code><span v-for="line in preview" :key="line.no" class="block"><span class="me-2 inline-block w-8 text-right text-text-muted select-none">{{ line.no }}</span>{{ line.text }}</span></code></pre>
      <RouterLink :to="fileTabLink(picked)" class="self-start text-sm" data-action="open-file-tab">
        파일 탭에서 열기
      </RouterLink>
    </template>
  </aside>
</template>
