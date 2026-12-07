<script setup>
// SC-07 "개념" 탭 (F-08 AC8·AC9). 분석 코드에 쓰인 공개 카드를 1회 불러와 카드와 위치·맥락을 보여 준다.
// 카드를 누르면 상세(/concepts/{id}, F-10)로, 위치를 누르면 파일 탭으로 간다.
// 주인은 연결을 숨기고(숨긴 연결 n개에서 되살림) 공개 카드를 검색해 직접 연결한다 (WP-7 AC28, I4). 직접 연결은 "직접 연결" 표시.
import { onMounted, ref } from 'vue'
import { fetchAnalysisConcepts, hideConceptLink, linkConcept } from '@/api/analyses'
import { fetchConcepts } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import JobBadge from '@/components/job/JobBadge.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 내 직무와 이어지는 개념 id (WP-8 AC24 job-focus). 해당 행에 "내 직무" 배지 */
  jobConceptIds: { type: Array, default: () => [] },
  /** 분석 주인이면 숨기기·되살리기·직접 연결 (WP-7 AC28) */
  owner: { type: Boolean, default: false },
})

const emit = defineEmits(['select-file'])

const result = ref(null)
const loading = ref(true)
const loadError = ref('')

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    result.value = await fetchAnalysisConcepts(props.analysisId)
  } catch (error) {
    loadError.value = errorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(load)

/** 숨기기·되살리기·연결 요청 중인 카드 id (WP-7 AC28) */
const busyId = ref(null)
const actionError = ref('')
const linkedName = ref('')
const keyword = ref('')
const candidates = ref(null)
const searching = ref(false)
const searchError = ref('')
const search = useLatestRequest()

async function setHidden(conceptId, hidden) {
  busyId.value = conceptId
  actionError.value = ''
  linkedName.value = ''
  try {
    result.value = await hideConceptLink(props.analysisId, conceptId, hidden)
  } catch (error) {
    actionError.value = errorMessage(error)
  } finally {
    busyId.value = null
  }
}

async function searchCandidates() {
  const text = keyword.value.trim()
  if (!text) return
  const req = search.begin()
  searching.value = true
  searchError.value = ''
  try {
    const page = await fetchConcepts({ keyword: text, size: 5 }, { signal: req.signal })
    if (req.isCurrent()) candidates.value = page.items
  } catch (error) {
    if (req.isCurrent()) searchError.value = errorMessage(error)
  } finally {
    if (req.isCurrent()) searching.value = false
  }
}

async function link(concept) {
  busyId.value = concept.id
  actionError.value = ''
  linkedName.value = ''
  try {
    result.value = await linkConcept(props.analysisId, { conceptId: concept.id })
    linkedName.value = concept.name
  } catch (error) {
    actionError.value = errorMessage(error)
  } finally {
    busyId.value = null
  }
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4">
    <p v-if="loading" class="text-text-muted">개념을 불러오는 중…</p>

    <div v-else-if="loadError" class="flex flex-col items-start gap-3">
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="result">
      <p
        v-if="result.pendingCount > 0"
        class="rounded-sm bg-bg px-4 py-3"
        data-message="pending"
        role="status"
      >
        새 개념 {{ result.pendingCount }}개는 관리자 검수 후 카드로 공개됩니다.
      </p>
      <EmptyState
        v-if="result.items.length === 0"
        message="이 분석에서 연결된 개념 카드가 없습니다."
      />
      <ul
        v-else
        class="grid list-none grid-cols-[repeat(auto-fill,minmax(min(100%,320px),1fr))] gap-4 ps-0"
      >
        <li
          v-for="item in result.items"
          :key="item.concept.id"
          class="flex min-w-0 flex-col gap-2"
          data-concept-item
        >
          <ConceptCard :concept="item.concept" />
          <div
            v-if="item.source === 'MANUAL' || owner"
            class="flex flex-wrap items-center gap-x-3 text-sm text-text-muted"
          >
            <span v-if="item.source === 'MANUAL'" data-role="manual-link">직접 연결</span>
            <BaseButton
              v-if="owner"
              variant="ghost"
              size="sm"
              :disabled="busyId !== null"
              data-action="hide-concept"
              @click="setHidden(item.concept.id, true)"
            >
              숨기기
            </BaseButton>
          </div>
          <JobBadge v-if="jobConceptIds.includes(item.concept.id)" class="self-start" />
          <!-- 카드 아래 위치 링크라 BaseButton(버튼 모양) 대신 링크 모양 버튼으로 둔다 -->
          <button
            v-if="item.fileId"
            type="button"
            class="max-w-full cursor-pointer self-start text-left text-sm text-primary wrap-anywhere hover:underline"
            data-action="open-file"
            @click="emit('select-file', item.fileId)"
          >
            <FilePath v-if="item.filePath" :path="item.filePath" /><span v-if="item.lineHint">
              · {{ item.lineHint }}</span
            >
          </button>
          <p v-if="item.contextNote" class="text-sm wrap-anywhere" data-role="note">
            {{ item.contextNote }}
          </p>
        </li>
      </ul>

      <div role="status">
        <p v-if="linkedName" class="m-0 text-sm" data-message="concept-linked">
          {{ linkedName }} 카드를 연결했어요.
        </p>
      </div>
      <p v-if="actionError" class="m-0 text-sm text-danger" role="alert" data-message="link-error">
        {{ actionError }}
      </p>

      <BaseDisclosure
        v-if="owner && result.hiddenConcepts?.length"
        :label="`숨긴 연결 ${result.hiddenConcepts.length}개`"
        data-section="hidden-concepts"
      >
        <ul class="m-0 flex list-none flex-col gap-1 ps-0">
          <li
            v-for="hidden in result.hiddenConcepts"
            :key="hidden.conceptId"
            class="flex flex-wrap items-center gap-x-3 text-sm"
          >
            <span class="wrap-anywhere">{{ hidden.name }}</span>
            <BaseButton
              variant="ghost"
              size="sm"
              :disabled="busyId !== null"
              data-action="restore-concept"
              @click="setHidden(hidden.conceptId, false)"
            >
              되살리기
            </BaseButton>
          </li>
        </ul>
      </BaseDisclosure>

      <BaseDisclosure v-if="owner" label="카드 직접 연결" data-section="link-concept">
        <form
          class="flex flex-wrap items-center gap-2"
          data-role="link-search-form"
          @submit.prevent="searchCandidates"
        >
          <input
            v-model="keyword"
            type="search"
            aria-label="연결할 카드 검색"
            placeholder="카드 이름"
            class="h-9 min-w-0 flex-1 rounded-sm border border-border bg-surface px-2 text-text"
            data-role="link-search"
          />
          <BaseButton type="submit" variant="secondary" size="sm" :loading="searching">
            찾기
          </BaseButton>
        </form>
        <p v-if="searchError" class="m-0 mt-2 text-sm text-danger" role="alert">
          {{ searchError }}
        </p>
        <p
          v-else-if="candidates && candidates.length === 0"
          class="m-0 mt-2 text-sm text-text-muted"
        >
          찾은 카드가 없어요.
        </p>
        <ul v-else-if="candidates" class="m-0 mt-2 flex list-none flex-col gap-1 ps-0">
          <li
            v-for="candidate in candidates"
            :key="candidate.id"
            class="flex flex-wrap items-center gap-x-3 text-sm"
          >
            <span class="wrap-anywhere">{{ candidate.name }}</span>
            <BaseButton
              variant="ghost"
              size="sm"
              :disabled="busyId !== null"
              data-action="link-concept"
              @click="link(candidate)"
            >
              연결
            </BaseButton>
          </li>
        </ul>
      </BaseDisclosure>
    </template>
  </div>
</template>
