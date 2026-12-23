<script setup>
// 바뀐 파일 하나의 줄 차이 (WP-11 AC17). 앞뒤 3줄 문맥 묶음(hunk)마다 줄 번호와 더한 줄·뺀 줄을 보인다.
// 색만으로 구분하지 않게 줄 앞에 +·− 기호를 함께 둔다. 파일당 2,000줄을 넘으면 서버가 앞부분만 비교하고 truncated를 준다.
import { ref, watch } from 'vue'
import { fetchFileDiff } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import AsyncState from '@/components/common/AsyncState.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  path: { type: String, required: true },
  /** 비교할 이전 분석 id. null이면 서버가 저장한 기준 분석과 비교한다 */
  base: { type: Number, default: null },
})

const diff = ref(null)
const loading = ref(true)
const loadError = ref('')
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const value = await fetchFileDiff(
      props.analysisId,
      { path: props.path, base: props.base },
      { signal: request.signal },
    )
    if (!request.isCurrent()) return
    diff.value = value
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(() => [props.analysisId, props.path, props.base], load, { immediate: true })

const MARKS = { ADDED: '+', REMOVED: '−', CONTEXT: ' ' }
const LINE_CLASS = {
  ADDED: 'bg-success-soft shadow-[inset_4px_0_0_var(--vn-success)]',
  REMOVED: 'bg-danger-soft line-through decoration-danger/60',
  CONTEXT: '',
}
const LINE_LABEL = { ADDED: '더한 줄', REMOVED: '뺀 줄', CONTEXT: null }
</script>

<template>
  <AsyncState :loading="loading" :error="loadError" @retry="load">
    <div v-if="diff" class="flex min-w-0 flex-col gap-2" data-section="file-diff">
      <p v-if="diff.truncated" class="text-sm text-text-muted" data-message="diff-truncated">
        너무 길어 앞 2,000줄까지만 비교했어요.
      </p>
      <p v-if="diff.hunks.length === 0" class="text-sm text-text-muted" data-message="no-diff">
        줄 차이가 없어요.
      </p>
      <div
        v-for="(hunk, i) in diff.hunks"
        :key="i"
        class="min-w-0 overflow-x-auto rounded-md bg-code-bg pb-3"
        data-hunk
      >
        <p class="m-0 px-4 py-2.5 font-mono text-sm text-text-muted">
          이전 {{ hunk.oldStart }}줄 · 지금 {{ hunk.newStart }}줄부터
        </p>
        <pre class="m-0 p-0 font-mono text-sm leading-7 text-code-text"><code><span
          v-for="(line, j) in hunk.lines"
          :key="j"
          class="block min-w-max px-4 whitespace-pre"
          :class="LINE_CLASS[line.type]"
          :data-line-type="line.type"
          ><span class="select-none" aria-hidden="true">{{ MARKS[line.type] }} </span><span v-if="LINE_LABEL[line.type]" class="sr-only">{{ LINE_LABEL[line.type] }}: </span>{{ line.text }}</span></code></pre>
      </div>
    </div>
  </AsyncState>
</template>
