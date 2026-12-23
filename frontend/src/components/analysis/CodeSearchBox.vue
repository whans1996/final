<script setup>
// 분석 안 코드 검색 (WP-11 AC14). 파일 탭 위에서 경로·줄 내용을 찾고(대소문자 무시, 글자 그대로), 결과 줄을 누르면
// select(fileId, line)로 알린다. 부모가 ?tab=files&file=&lines=로 그 줄을 칠한다 (WP-5 C1과 같은 이동).
// 주인은 인덱스 전체, 남·공유 링크는 선정 파일만 검색된다 (서버가 거른다).
import { ref, watch } from 'vue'
import { searchAnalysisCode } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import BaseButton from '@/components/common/BaseButton.vue'
import FilePath from '@/components/analysis/FilePath.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
})
const emit = defineEmits(['select'])

/** 서버 검색어 길이 (AnalysisSearchController: 2~50자) */
const Q_MIN = 2
const Q_MAX = 50

const query = ref('')
const result = ref(null)
const searching = ref(false)
const error = ref('')
const latest = useLatestRequest()

// 파일 탭에 머문 채 다른 분석으로 가면 이전 분석의 결과·요청을 버린다 (리뷰: 이전 결과의 fileId로 가지 않게)
watch(
  () => props.analysisId,
  () => {
    latest.invalidate()
    result.value = null
    error.value = ''
    searching.value = false
  },
)

async function search(analysisId) {
  const q = query.value.trim()
  if (q.length < Q_MIN) {
    result.value = null
    error.value = `${Q_MIN}글자 이상 입력해 주세요.`
    return
  }
  const request = latest.begin()
  searching.value = true
  error.value = ''
  try {
    const value = await searchAnalysisCode(analysisId, q, { signal: request.signal })
    if (!request.isCurrent()) return
    result.value = value
  } catch (e) {
    if (!request.isCurrent()) return
    result.value = null
    error.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) searching.value = false
  }
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-2" data-section="code-search">
    <form
      class="flex flex-wrap items-end gap-2"
      role="search"
      aria-label="코드 검색"
      @submit.prevent="search(analysisId)"
    >
      <label class="flex min-w-48 flex-1 flex-col text-sm">
        <span class="sr-only">코드 검색</span>
        <input
          v-model="query"
          name="q"
          type="search"
          :maxlength="Q_MAX"
          placeholder="경로나 코드 글자 (예: Transactional)"
          class="min-h-12 rounded-full border border-border-input bg-field px-5 font-normal text-text"
        />
      </label>
      <BaseButton
        type="submit"
        variant="secondary"
        size="sm"
        :loading="searching"
        loading-label="찾는 중…"
        data-action="code-search"
      >
        찾기
      </BaseButton>
    </form>

    <p v-if="error" class="text-sm text-danger" role="alert" data-error="code-search">
      {{ error }}
    </p>
    <template v-else-if="result">
      <p
        v-if="result.hits.length === 0"
        class="text-sm text-text-muted"
        data-message="no-hit"
        role="status"
      >
        찾은 곳이 없어요.
      </p>
      <ul
        v-else
        class="flex max-h-72 list-none flex-col overflow-y-auto border-y border-border ps-0"
      >
        <li
          v-for="(hit, i) in result.hits"
          :key="`${hit.fileId}:${hit.line ?? 'path'}:${i}`"
          class="border-b border-border last:border-b-0"
        >
          <button
            type="button"
            class="flex w-full min-w-0 flex-col items-start gap-0.5 px-2 py-2 text-start hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary"
            data-action="open-hit"
            @click="emit('select', hit.fileId, hit.line)"
          >
            <span class="min-w-0 text-sm wrap-anywhere text-text">
              <FilePath :path="hit.path" /><span v-if="hit.line" class="text-text-muted">
                · {{ hit.line }}줄</span
              >
            </span>
            <code
              v-if="hit.preview"
              class="max-w-full truncate font-mono text-xs whitespace-pre text-text-muted"
              >{{ hit.preview }}</code
            >
          </button>
        </li>
      </ul>
      <p v-if="result.truncated" class="text-sm text-text-muted" data-message="hits-truncated">
        50곳까지만 보여요. 검색어를 더 자세히 적어 보세요.
      </p>
    </template>
  </div>
</template>
