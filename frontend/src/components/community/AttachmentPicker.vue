<script setup>
// SC-16 첨부 고르기 (F-17 AC17). 없음 / 내 분석(공개만, #206) / 개념 카드 중 하나만 고른다.
// v-model 값은 null 또는 { type: 'ANALYSIS'|'CONCEPT', id, label } (label은 미리보기 칩에만 쓴다).
import { computed, ref, watch } from 'vue'
import { fetchAnalyses } from '@/api/analyses'
import { fetchConcepts } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { categoryLabel } from '@/utils/conceptCategories'
import { ATTACHMENT_ICONS, analysisLabel } from './boardTypes'

const props = defineProps({
  modelValue: { type: Object, default: null },
})

const emit = defineEmits(['update:modelValue'])

const MODES = [
  { value: 'none', label: '없음' },
  { value: 'analysis', label: '내 프로젝트' },
  { value: 'concept', label: '개념 카드' },
]
const ANALYSIS_PAGE = { page: 1, size: 100 }
const CONCEPT_RESULT_SIZE = 10

const modeOf = (value) =>
  value?.type === 'ANALYSIS' ? 'analysis' : value?.type === 'CONCEPT' ? 'concept' : 'none'

const mode = ref(modeOf(props.modelValue))

const analyses = ref(null) // 처음 "내 분석"을 열 때 한 번 불러온다
const analysesError = ref('')
const keyword = ref('')
const concepts = ref(null)
const conceptsError = ref('')
const searching = ref(false)
// 비공개 분석은 독자에게 "볼 수 없는 분석"이 되므로 BE가 거절한다(POST_001). 고를 수 없게 보여 주고 안내한다 (#206)
const PRIVATE_HINT = '비공개 분석은 첨부할 수 없어요. 분석 화면에서 공개로 바꾸면 첨부할 수 있어요.'
const hasPrivate = computed(() => analyses.value?.some((a) => !a.isPublic) ?? false)

// 미리 채우기·수정 화면처럼 밖에서 첨부가 들어오면 그 종류로 맞춘다
watch(
  () => props.modelValue,
  (value) => {
    if (value) mode.value = modeOf(value)
  },
)

watch(
  [mode, () => props.modelValue],
  ([current, value]) => {
    if (current === 'analysis' && !value && analyses.value === null) loadAnalyses()
  },
  { immediate: true },
)

function selectMode(next) {
  mode.value = next
  // 종류를 바꾸면 고른 것을 푼다 (하나만 첨부)
  if (props.modelValue && modeOf(props.modelValue) !== next) emit('update:modelValue', null)
}

async function loadAnalyses() {
  analysesError.value = ''
  try {
    const result = await fetchAnalyses(ANALYSIS_PAGE)
    analyses.value = result.items.filter((a) => a.status === 'DONE')
  } catch (error) {
    analyses.value = []
    analysesError.value = errorMessage(error)
  }
}

function onAnalysisChange(event) {
  const id = Number(event.target.value)
  const analysis = analyses.value?.find((a) => a.id === id)
  if (analysis?.isPublic)
    emit('update:modelValue', { type: 'ANALYSIS', id, label: analysisLabel(analysis) })
}

// Enter는 "찾기" 버튼의 disabled를 거치지 않아 검색이 겹칠 수 있다. 이전 검색을 취소하고 마지막 검색의 응답만 반영한다 (#172, V-4)
const latest = useLatestRequest()

async function searchConcepts() {
  const request = latest.begin()
  searching.value = true
  conceptsError.value = ''
  try {
    const result = await fetchConcepts(
      { keyword: keyword.value.trim(), size: CONCEPT_RESULT_SIZE },
      { signal: request.signal },
    )
    if (!request.isCurrent()) return
    concepts.value = result.items
  } catch (error) {
    if (!request.isCurrent()) return
    concepts.value = []
    conceptsError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) searching.value = false
  }
}

// 다른 서버 검색 칸과 같게 입력을 멈추면 0.3초 뒤 찾고, Enter·찾기는 바로 찾는다 (UC-9 U10에서 빠진 칸, ST-1).
// 입력으로 검색어를 다 지우면 결과를 비운다. 빈 칸에서 Enter·찾기는 전처럼 카드 10개를 둘러보게 둔다
const { searchNow } = useDebouncedSearch(keyword, ({ debounced }) => {
  if (debounced && !keyword.value.trim()) {
    latest.invalidate()
    concepts.value = null
    conceptsError.value = ''
    searching.value = false
    return
  }
  searchConcepts()
})

function chooseConcept(concept) {
  emit('update:modelValue', { type: 'CONCEPT', id: concept.id, label: concept.name })
}

function clear() {
  mode.value = 'none'
  emit('update:modelValue', null)
}
</script>

<template>
  <!-- NU-1h AC-H1 (시안 Q-Social 글쓰기): 첨부 고르기는 테두리 칸 라디오. 연출 없음 -->
  <fieldset class="m-0 flex min-w-0 flex-col gap-2 border-0 p-0">
    <legend class="mb-3 p-0 text-lg font-bold">첨부 (선택)</legend>
    <div class="grid gap-2 sm:grid-cols-3">
      <label
        v-for="option in MODES"
        :key="option.value"
        class="flex min-h-13 cursor-pointer items-center gap-3 rounded-sm border-2 border-card-line bg-bg px-4 font-semibold transition-colors hover:border-rail has-checked:border-primary has-checked:bg-primary-soft has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
      >
        <input
          type="radio"
          name="attachmentMode"
          :value="option.value"
          :checked="mode === option.value"
          class="m-0 size-5 accent-primary"
          @change="selectMode(option.value)"
        />
        {{ option.label }}
      </label>
    </div>

    <div
      v-if="modelValue"
      class="mt-1 inline-flex max-w-full items-center gap-2 self-start rounded-sm bg-primary-soft py-0.5 ps-5 pe-1 font-semibold text-primary"
      data-role="attachment-chip"
    >
      <span class="truncate">{{ ATTACHMENT_ICONS[modelValue.type] }} {{ modelValue.label }}</span>
      <button
        type="button"
        class="inline-flex min-h-11 min-w-11 cursor-pointer items-center justify-center border-0 bg-transparent text-text"
        data-action="clear-attachment"
        aria-label="첨부 해제"
        @click="clear"
      >
        ✕
      </button>
    </div>

    <div v-else-if="mode === 'analysis'" class="motion-drop mt-1 flex flex-col gap-2">
      <p v-if="analyses === null" class="text-text-muted">불러오는 중…</p>
      <p v-else-if="analysesError" class="text-danger" data-role="attachment-error">
        {{ analysesError }}
      </p>
      <p v-else-if="analyses.length === 0" class="text-text-muted">
        첨부할 수 있는 분석(완료된 분석)이 없어요
      </p>
      <select
        v-else
        name="analysisId"
        aria-label="첨부할 분석"
        class="rounded-sm border-2 border-border-input bg-bg px-4 py-2 min-h-13 w-full max-w-full text-text"
        @change="onAnalysisChange"
      >
        <option value="">분석을 고르세요</option>
        <option
          v-for="analysis in analyses"
          :key="analysis.id"
          :value="analysis.id"
          :disabled="!analysis.isPublic"
        >
          {{ analysisLabel(analysis) }}{{ analysis.isPublic ? '' : ' (비공개)' }}
        </option>
      </select>
      <p v-if="hasPrivate" class="text-text-muted" data-role="private-hint">{{ PRIVATE_HINT }}</p>
    </div>

    <div v-else-if="mode === 'concept'" class="motion-drop mt-1 flex flex-col gap-2">
      <div class="flex gap-2">
        <input
          v-model="keyword"
          name="conceptKeyword"
          type="search"
          maxlength="50"
          placeholder="카드 이름으로 찾기"
          aria-label="개념 카드 검색어"
          class="rounded-sm border-2 border-border-input bg-bg px-4 py-2 min-h-13 min-w-0 flex-1 text-text placeholder:text-text-muted"
          @keydown.enter.prevent="searchNow"
        />
        <BaseButton
          variant="secondary"
          data-action="search-concepts"
          :disabled="searching"
          @click="searchNow"
        >
          찾기
        </BaseButton>
      </div>
      <p v-if="conceptsError" class="text-danger" data-role="attachment-error">
        {{ conceptsError }}
      </p>
      <p v-else-if="concepts && concepts.length === 0" class="text-text-muted">
        검색 결과가 없어요
      </p>
      <ul v-else-if="concepts" class="m-0 flex list-none flex-wrap gap-2 p-0">
        <li v-for="concept in concepts" :key="concept.id">
          <!-- 이름과 분류를 한 칸에 담는 고르기 칩이라 BaseButton 대신 토큰 클래스로 둔다 (CD-1b AC8) -->
          <button
            type="button"
            class="min-h-11 press rounded-sm border-0 bg-surface px-5 [--edge:var(--vn-edge)] [--line:var(--vn-edge)] py-2 cursor-pointer text-text hover:bg-primary-soft"
            :data-concept-option="concept.id"
            @click="chooseConcept(concept)"
          >
            {{ concept.name }}
            <span class="text-text-muted">{{ categoryLabel(concept.category) }}</span>
          </button>
        </li>
      </ul>
    </div>
  </fieldset>
</template>
