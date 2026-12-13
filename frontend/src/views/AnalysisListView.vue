<script setup>
// SC-06 내 분석 목록 (F-05a AC16). 공개 배지와 메모 첫 줄을 보여 준다 (F-19 AC15). 수정·삭제·공개 설정은 SC-07에서만 한다.
// 머리에 프로젝트별 보기(SC-25) 링크가 있다 (P-1a 5절).
// 검색어·상태·쪽은 주소(?keyword=&status=&page=)에 둔다: 상세에 갔다가 뒤로 오면 같은 조건·같은 쪽이 보인다 (WP-11 U6 AC4).
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { formatDate } from '@/utils/dateFormat'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { FolderGit2 } from 'lucide-vue-next'
import { fetchAnalyses } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import RowList from '@/components/common/RowList.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { LEVELS } from '@/utils/authValidation'
import AnalysisStatusBadge from '@/components/analysis/AnalysisStatusBadge.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import PageNav from '@/components/common/PageNav.vue'

const PAGE_SIZE = 20
/** 서버 검색어 최대 길이 (AnalysisSearchRequest) */
const KEYWORD_MAX = 50
const STATUS_OPTIONS = [
  { value: '', label: '전체 상태' },
  { value: 'DONE', label: '완료' },
  { value: 'RUNNING', label: '진행 중' },
  { value: 'FAILED', label: '실패·취소' },
]

const route = useRoute()
const router = useRouter()
/** 주소의 조건. 잘못된 값은 없는 것으로 본다 */
const filters = computed(() => {
  const status = String(route.query.status ?? '')
  return {
    keyword: String(route.query.keyword ?? '')
      .trim()
      .slice(0, KEYWORD_MAX),
    status: STATUS_OPTIONS.some((o) => o.value === status) ? status : '',
    page: Math.max(1, Number.parseInt(route.query.page, 10) || 1),
  }
})
const filtered = computed(() => filters.value.keyword !== '' || filters.value.status !== '')
const keywordInput = ref('')
const statusInput = ref('')

const items = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(true)
const loadError = ref('')
// 마지막으로 부른 쪽. 실패한 쪽을 "다시 시도"로 다시 부른다 (page는 성공해야 바뀐다, WP-12b AC22)
const requestedPage = ref(1)

function levelLabel(level) {
  return LEVELS.find((l) => l.value === level)?.label ?? level
}

/** 메모의 첫 줄 (빈 줄은 건너뛴다). 없으면 null. */
function memoFirstLine(memo) {
  return memo?.split('\n').find((line) => line.trim() !== '') ?? null
}

// 페이지를 빠르게 넘기면 이전 요청을 취소하고 늦게 도착한 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load(target) {
  const request = latest.begin()
  requestedPage.value = target
  loading.value = true
  loadError.value = ''
  const query = { page: target, size: PAGE_SIZE }
  if (filters.value.keyword) query.keyword = filters.value.keyword
  if (filters.value.status) query.status = filters.value.status
  try {
    const result = await fetchAnalyses(query, { signal: request.signal })
    if (!request.isCurrent()) return
    // 주소의 쪽이 마지막 쪽을 넘으면(지운 뒤·옛 주소) 마지막 쪽으로 옮긴다. "아직 분석이 없습니다"로 보이지 않게 (리뷰)
    if (result.items.length === 0 && result.total > 0 && target > 1) {
      const last = Math.ceil(result.total / PAGE_SIZE)
      router.replace({ query: { ...route.query, page: last > 1 ? String(last) : undefined } })
      return
    }
    items.value = result.items
    total.value = result.total
    page.value = result.page
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

/** 조건을 주소에 쓴다. 조건이 바뀌면 1쪽으로 간다 */
function applyFilters({ keyword, status }) {
  const query = {}
  const text = String(keyword ?? '')
    .trim()
    .slice(0, KEYWORD_MAX)
  if (text) query.keyword = text
  if (status) query.status = status
  router.replace({ query })
}

// UC-9 U10: 검색어는 입력을 멈추면 0.3초 뒤 (상태는 지금 고른 값 그대로)
const { searchNow } = useDebouncedSearch(
  keywordInput,
  () => applyFilters({ keyword: keywordInput.value, status: statusInput.value }),
  { current: () => filters.value.keyword },
)

function clearFilters() {
  router.replace({ query: {} })
}

function changePage(target) {
  router.push({ query: { ...route.query, page: target > 1 ? String(target) : undefined } })
}

// 주소가 바뀌면 (처음·뒤로 가기 포함) 그 조건으로 다시 부른다. 다른 화면으로 가는 중이면 부르지 않는다
watch(
  () => route.fullPath,
  () => {
    if (route.name !== 'analyses') return
    keywordInput.value = filters.value.keyword
    statusInput.value = filters.value.status
    load(filters.value.page)
  },
  { immediate: true },
)
</script>

<template>
  <section class="flex flex-col gap-6 py-8">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <h1>내 분석</h1>
      <div class="flex flex-wrap items-center gap-2">
        <BaseButton variant="secondary" :to="{ name: 'projects' }" data-action="by-project">
          <FolderGit2 class="size-4" aria-hidden="true" />
          프로젝트별로 보기
        </BaseButton>
        <BaseButton :to="{ name: 'analysis-new' }">분석 요청</BaseButton>
      </div>
    </div>

    <form
      class="flex flex-wrap items-end gap-2"
      role="search"
      aria-label="내 분석 검색"
      data-section="analysis-filters"
      @submit.prevent="searchNow"
    >
      <label class="flex min-w-48 flex-1 flex-col gap-1 text-sm font-semibold">
        검색어
        <input
          v-model="keywordInput"
          name="keyword"
          type="search"
          :maxlength="KEYWORD_MAX"
          placeholder="제목·메모·프로젝트 이름"
          class="rounded-sm border border-border bg-surface px-3 py-2 font-normal text-text"
        />
      </label>
      <label class="flex flex-col gap-1 text-sm font-semibold">
        상태
        <select
          v-model="statusInput"
          name="status"
          class="rounded-sm border border-border bg-surface px-3 py-2 font-normal text-text"
          @change="applyFilters({ keyword: keywordInput, status: statusInput })"
        >
          <option v-for="option in STATUS_OPTIONS" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </select>
      </label>
      <BaseButton type="submit" variant="secondary" data-action="search">검색</BaseButton>
    </form>

    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <RowList v-else-if="loadError" :error="loadError" @retry="load(requestedPage)" />

    <EmptyState
      v-else-if="items.length === 0 && filtered"
      message="조건에 맞는 분석이 없어요."
      data-section="no-match"
    >
      <template #action>
        <BaseButton variant="secondary" data-action="clear-filters" @click="clearFilters">
          조건 지우기
        </BaseButton>
      </template>
    </EmptyState>

    <EmptyState
      v-else-if="items.length === 0"
      message="아직 분석이 없습니다. AI로 만든 프로젝트를 올려 코드를 이해해 보세요."
    >
      <template #action>
        <BaseButton :to="{ name: 'analysis-new' }" data-action="first-request">
          첫 분석 요청하기
        </BaseButton>
      </template>
    </EmptyState>

    <template v-else>
      <ul class="grid list-none grid-cols-1 gap-4 ps-0 sm:grid-cols-2 lg:grid-cols-3">
        <li v-for="analysis in items" :key="analysis.id">
          <RouterLink
            :to="{ name: 'analysis-detail', params: { id: analysis.id } }"
            class="flex h-full flex-col gap-2 rounded-md border border-border bg-surface p-4 text-text no-underline shadow-1 transition-colors hover:border-primary focus-visible:outline-2 focus-visible:outline-primary dark:bg-surface-raised"
            :data-analysis-id="analysis.id"
          >
            <span class="flex items-start justify-between gap-2">
              <strong class="title wrap-anywhere">
                {{ analysis.title ?? analysis.projectName ?? '제목 없는 분석' }}
              </strong>
              <BaseBadge v-if="analysis.isPublic" tone="primary" data-badge="public"
                >공개</BaseBadge
              >
            </span>
            <span
              v-if="memoFirstLine(analysis.memo)"
              class="truncate text-sm text-text-muted"
              data-section="memo"
            >
              {{ memoFirstLine(analysis.memo) }}
            </span>
            <span class="text-sm text-text-muted">
              {{ levelLabel(analysis.level) }} · {{ formatDate(analysis.createdAt) }}
            </span>
            <AnalysisStatusBadge :status="analysis.status" :progress="analysis.progress" />
          </RouterLink>
        </li>
      </ul>

      <PageNav :page="page" :size="PAGE_SIZE" :total="total" @change="changePage" />
    </template>
  </section>
</template>
