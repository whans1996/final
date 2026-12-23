<script setup>
// SC-07 "개념" 탭 (F-08 AC8·AC9). 분석 코드에 쓰인 공개 카드를 1회 불러와 카드와 위치·맥락을 보여 준다.
// 카드를 누르면 상세(/concepts/{id}, F-10)로, 위치를 누르면 파일 탭으로 간다.
// 회원은 카드를 골라 한 번에 복습에 담는다 (WP-7 AC29, U11).
// 맨 위에 학습 경로(UC-8 L2, LearningPathSection)를 두고, 경로를 못 읽으면 그 구획만 없다.
// 주인은 연결을 숨기고(숨긴 연결 n개에서 되살림) 공개 카드를 검색해 직접 연결한다 (WP-7 AC28, I4). 직접 연결은 "직접 연결" 표시.
// AU-1 AC36: 이 코드에 줄 근거(grade CODE)가 있는 개념을 먼저, 근거가 없는 개념은 뒤 "코드 위치를 확인하지 못한 개념" 묶음으로 보인다.
// AU-1 AC37: 하나 이상 고르면 목록 위에 "N장 복습에 담기"가 나온다. "숨기기"는 작은 글자 버튼이다 (UX-7 AC17: 글은 "복습에 담기"·"이 개념 빼기").
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchAnalysisConcepts, hideConceptLink, linkConcept } from '@/api/analyses'
import { fetchConcepts } from '@/api/concepts'
import { bulkAddReviewPlans } from '@/api/reviewPlans'
import { errorMessage } from '@/api/http'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import LearningStatusBadge from '@/components/concept/LearningStatusBadge.vue'
import WaySign from '@/components/way/WaySign.vue'
import { categoryLabel } from '@/utils/conceptCategories'
import { LEVELS } from '@/utils/authValidation'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import JobBadge from '@/components/job/JobBadge.vue'
import LearningPathSection from '@/components/analysis/LearningPathSection.vue'
import { linesQuery } from '@/utils/flowEvidence'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 내 직무와 이어지는 개념 id (WP-8 AC24 job-focus). 해당 행에 "내 직무" 배지 */
  jobConceptIds: { type: Array, default: () => [] },
  /** 분석 주인이면 숨기기·되살리기·직접 연결 (WP-7 AC28) */
  owner: { type: Boolean, default: false },
  /** 로그인 회원이면 카드를 골라 복습에 담는다 (WP-7 AC29) */
  canAddReview: { type: Boolean, default: false },
})

// links-changed: 숨기기·되살리기·직접 연결 뒤. 직무 강조(H3)가 개념 탭과 같은 연결을 쓰므로 부모가 다시 부른다
const emit = defineEmits(['select-file', 'links-changed'])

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

/** AU-1 AC36: 근거 있는 개념 / 코드 위치를 확인하지 못한 개념 */
const codeItems = computed(() => (result.value?.items ?? []).filter((i) => i.grade === 'CODE'))
const otherItems = computed(() => (result.value?.items ?? []).filter((i) => i.grade !== 'CODE'))
const sections = computed(() =>
  [
    { key: 'code', title: '이 코드에 쓰인 개념', items: codeItems.value },
    { key: 'prereq', title: '코드 위치를 확인하지 못한 개념', items: otherItems.value },
  ].filter((s) => s.items.length > 0),
)

// UX-18 시안 aconcepts: 카드 격자 대신 줄. 표지판 ! = 배운 개념, ? = 아직 (학습 경로의 단계 상태를 쓴다)
const learned = ref(new Set())
function onPath(steps) {
  learned.value = new Set(steps.filter((s) => s.status === 'LEARNED').map((s) => s.concept.id))
}
const isKnown = (concept) => learned.value.has(concept.id) || concept.learningStatus === 'LEARNED'
const kindOf = (concept) =>
  [
    concept.category && categoryLabel(concept.category),
    LEVELS.find((l) => l.value === concept.difficulty)?.label,
  ]
    .filter(Boolean)
    .join(' · ')

/** 고른 카드 id (WP-7 AC29) */
const selected = ref([])
const bulkSaving = ref(false)
const bulkMessage = ref('')
const bulkError = ref('')
const selectedInList = computed(() =>
  (result.value?.items ?? [])
    .map((item) => item.concept.id)
    .filter((id) => selected.value.includes(id)),
)

/** "2개 담았어요 · 1개는 이미 복습에 있어요" (0인 부분은 뺀다) */
function bulkText(results) {
  const count = (action) => results.filter((r) => r.action === action).length
  const parts = []
  if (count('ADDED')) parts.push(`${count('ADDED')}개 담았어요`)
  if (count('ALREADY_PLANNED')) parts.push(`${count('ALREADY_PLANNED')}개는 이미 복습에 있어요`)
  if (count('NOT_PUBLISHED'))
    parts.push(`${count('NOT_PUBLISHED')}개는 공개 카드가 아니라 담지 못했어요`)
  return parts.join(' · ')
}

async function addSelected() {
  bulkSaving.value = true
  bulkMessage.value = ''
  bulkError.value = ''
  try {
    const { results } = await bulkAddReviewPlans(selectedInList.value)
    bulkMessage.value = bulkText(results)
    selected.value = []
  } catch (error) {
    bulkError.value = errorMessage(error)
  } finally {
    bulkSaving.value = false
  }
}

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
    emit('links-changed')
  } catch (error) {
    actionError.value = errorMessage(error)
  } finally {
    busyId.value = null
  }
}

// UC-9 U10: 입력을 멈추면 0.3초 뒤 후보를 찾고, Enter·찾기는 바로
const { searchNow: searchCandidatesNow } = useDebouncedSearch(keyword, () => searchCandidates())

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
    emit('links-changed')
    linkedName.value = concept.name
  } catch (error) {
    actionError.value = errorMessage(error)
  } finally {
    busyId.value = null
  }
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-6">
    <p v-if="loading" class="text-text-muted">개념을 불러오는 중…</p>

    <div v-else-if="loadError" class="flex flex-col items-start gap-3">
      <p class="text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="load">
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="result">
      <LearningPathSection
        v-if="result.items.length"
        :key="result.items.map((i) => i.concept.id).join(',')"
        :analysis-id="analysisId"
        @loaded="onPath"
        @select-file="(fileId, lines) => emit('select-file', fileId, lines)"
      />
      <p
        v-if="result.pendingCount > 0"
        class="m-0 text-sm text-text-muted"
        data-message="pending"
        role="status"
      >
        새 개념 {{ result.pendingCount }}개는 관리자 검수 후 카드로 공개돼요.
      </p>
      <EmptyState
        v-if="result.items.length === 0"
        message="이 분석에서 연결된 개념 카드가 없어요."
      />
      <!-- AU-1 AC37: 고르면 목록 위에 담기 버튼 -->
      <div
        v-if="canAddReview && selectedInList.length"
        class="sticky top-16 z-10 flex flex-wrap items-center gap-x-3 gap-y-2 rounded-md bg-surface px-4 py-3"
        data-role="bulk-review-bar"
      >
        <BaseButton :loading="bulkSaving" data-action="bulk-review" @click="addSelected">
          {{ selectedInList.length }}장 복습에 담기
        </BaseButton>
        <span class="text-sm text-text-muted">고른 카드를 복습 계획에 넣어요</span>
      </div>
      <section
        v-for="section in sections"
        v-show="result.items.length"
        :key="section.key"
        class="flex min-w-0 flex-col gap-2"
        :data-concept-section="section.key"
      >
        <h3 class="m-0 text-lg font-bold">
          {{ section.title }}
          <span class="text-sm font-normal text-text-muted">{{ section.items.length }}개</span>
        </h3>
        <ul class="m-0 flex list-none flex-col p-0">
          <li
            v-for="item in section.items"
            :key="item.concept.id"
            class="flex min-w-0 flex-wrap items-center gap-x-4 gap-y-1 border-t-2 border-border py-3 first:border-t-0"
            data-concept-item
          >
            <WaySign :known="isKnown(item.concept)" :size="34" />
            <div class="flex min-w-0 flex-1 basis-56 flex-col items-start">
              <span class="flex flex-wrap items-center gap-x-3 gap-y-1">
                <RouterLink
                  :to="`/concepts/${item.concept.id}`"
                  class="inline-flex min-h-8 items-center text-base font-bold text-text no-underline wrap-anywhere hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                  :data-concept-id="item.concept.id"
                  ><span data-field="name">{{ item.concept.name }}</span></RouterLink
                >
                <span v-if="kindOf(item.concept)" class="text-xs text-text-muted">{{
                  kindOf(item.concept)
                }}</span>
                <JobBadge v-if="jobConceptIds.includes(item.concept.id)" />
              </span>
              <!-- 위치 링크라 BaseButton(버튼 모양) 대신 링크 모양 버튼으로 둔다 -->
              <button
                v-if="item.fileId"
                type="button"
                class="min-h-8 max-w-full cursor-pointer text-left font-mono text-xs text-primary wrap-anywhere hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                data-action="open-file"
                :data-e2e="item.startLine != null ? 'concept-lines' : undefined"
                @click="emit('select-file', item.fileId, linesQuery(item.startLine, item.endLine))"
              >
                <FilePath v-if="item.filePath" :path="item.filePath" /><span v-if="item.lineHint">
                  · {{ item.lineHint }}</span
                >
              </button>
              <p v-if="item.contextNote" class="m-0 text-sm wrap-anywhere" data-role="note">
                <InlineCode :text="item.contextNote" />
              </p>
            </div>
            <div
              v-if="
                item.source === 'MANUAL' || owner || canAddReview || item.concept.learningStatus
              "
              class="flex flex-wrap items-center gap-x-4 text-sm text-text-muted max-sm:w-full max-sm:justify-end"
              data-role="concept-actions"
            >
              <LearningStatusBadge :status="item.concept.learningStatus ?? null" />
              <span v-if="item.source === 'MANUAL'" data-role="manual-link">직접 연결</span>
              <button
                v-if="owner"
                type="button"
                class="min-h-11 cursor-pointer text-sm text-text-muted hover:text-text hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="busyId !== null"
                data-action="hide-concept"
                @click="setHidden(item.concept.id, true)"
              >
                이 개념 빼기
              </button>
              <label
                v-if="canAddReview"
                class="flex min-h-11 cursor-pointer items-center gap-2 text-sm text-text"
              >
                <input
                  v-model="selected"
                  type="checkbox"
                  class="size-5 accent-primary"
                  :value="item.concept.id"
                  :aria-label="`${item.concept.name} 고르기`"
                />
                복습에 담기
              </label>
            </div>
          </li>
        </ul>
      </section>

      <div v-if="canAddReview" class="flex flex-wrap items-center gap-x-3 gap-y-2">
        <p
          v-if="bulkError"
          class="m-0 text-sm text-danger"
          role="alert"
          data-message="bulk-review-error"
        >
          {{ bulkError }}
        </p>
      </div>

      <div role="status">
        <p v-if="bulkMessage" class="m-0 flex flex-wrap gap-x-2 text-sm">
          <span data-message="bulk-review">{{ bulkMessage }}</span>
          <RouterLink to="/review?tab=plans">복습 계획 보기</RouterLink>
        </p>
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
          @submit.prevent="searchCandidatesNow"
        >
          <input
            v-model="keyword"
            type="search"
            aria-label="연결할 카드 검색"
            placeholder="카드 이름"
            class="h-11 min-w-0 flex-1 rounded-sm border-2 border-border-input bg-bg px-3 text-text"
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
