<script setup>
// SC-09 개념 카드 목록·검색 (F-09 AC9~AC11). 공개 화면. 조건의 정본은 라우트 쿼리이고 쿼리가 바뀔 때마다 다시 조회한다.
// K-2a AC13·AC14: "능력단위로 찾기"(?ncsUnit=)와 로그인 기본 정렬 "내 수준 먼저"(LEVEL_FIRST).
// WP-13a AC4·AC10: 회원은 학습 상태 칩(?status=)과 "전체 / 내 카드" 탭(?scope=MINE)으로 거른다. 비회원에게는 둘 다 없다.
// UX-17 시안 Cards: 제목·범위 탭·찾기 한 줄 → 거르기 알약·능력단위·개수 → (내 카드) 학습 상태 → 트랙 → 카드 4열 → 쪽 이동.
// NU-3 AC24: 검색·카테고리·난이도·정렬이 한 줄(UX-1 AU-1 AC52로 능력단위 칸은 뺌)이고, "능력단위로 찾기" 칩 묶음은
// 접힌 details(능력단위로 거른 주소면 펼친 채)다. 학습 상태 칩·?status=는 "내 카드" 탭에서만 쓴다 (전체 탭에서는 보내지 않는다).
// UX-7 AC75: 제목 아래 트랙 줄(이름·장 수·내 진행, 누르면 /concepts/tracks/:key)을 둔다.
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchConcepts } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import RowList from '@/components/common/RowList.vue'
import ConceptCard from '@/components/concept/ConceptCard.vue'
import ConceptFilterBar from '@/components/concept/ConceptFilterBar.vue'
import NcsUnitPicker from '@/components/concept/NcsUnitPicker.vue'
import ConceptStatusChips from '@/components/concept/ConceptStatusChips.vue'
import ConceptScopeTabs from '@/components/concept/ConceptScopeTabs.vue'
import ConceptTrackRow from '@/components/concept/ConceptTrackRow.vue'
import { STATUS_FILTERS } from '@/utils/learningStatus'
import BaseButton from '@/components/common/BaseButton.vue'
import PageNav from '@/components/common/PageNav.vue'
import { overflowLastPage } from '@/utils/pagination'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAuthStore } from '@/stores/auth'

const PAGE_SIZE = 20
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

// 정렬이 없을 때: 로그인하면 내 수준 먼저, 비로그인은 인기순 (BE 기본값과 같다, K-2a AC8·AC14)
const defaultSort = computed(() => (auth.isLoggedIn ? 'LEVEL_FIRST' : 'POPULAR'))

const items = ref([])
const total = ref(0)
const loading = ref(true)
const loadError = ref('')

const text = (value) => (typeof value === 'string' ? value : '')
const STATUS_VALUES = new Set(STATUS_FILTERS.map((f) => f.value).filter(Boolean))

/** 검색어 길이 한도 (BE와 같다). 주소가 더 길면 400 대신 앞부분으로 찾는다 (UX-17 AC37) */
const KEYWORD_MAX = 50

/** 라우트 쿼리 → 검색 조건. 없는 값은 기본값(빈 값, 기본 정렬, 1페이지). */
const conditions = computed(() => {
  const q = route.query
  const page = Number.parseInt(text(q.page), 10)
  // 비로그인의 LEVEL_FIRST는 BE도 인기순으로 정렬하므로 같게 보고 정렬 상자에 없는 값을 두지 않는다
  const sort = text(q.sort)
  const guestLevelFirst = sort === 'LEVEL_FIRST' && !auth.isLoggedIn
  const mine = auth.isLoggedIn && text(q.scope) === 'MINE'
  return {
    keyword: text(q.keyword).trim().slice(0, KEYWORD_MAX).trim(),
    category: text(q.category),
    difficulty: text(q.difficulty),
    sort: (!guestLevelFirst && sort) || defaultSort.value,
    ncsUnit: text(q.ncsUnit),
    // 회원만 쓰는 조건. 비회원이면 BE도 무시하므로 쿼리에 있어도 보내지 않는다 (WP-13a AC2·AC8)
    // NU-3 AC24: 상태 칩은 "내 카드" 탭에만 있으므로 전체 탭에서는 status를 쓰지 않는다
    status: mine && STATUS_VALUES.has(text(q.status)) ? text(q.status) : '',
    scope: mine ? 'MINE' : '',
    page: page >= 1 ? page : 1,
  }
})

const filters = computed(() => {
  const { keyword, category, difficulty, sort, ncsUnit } = conditions.value
  return { keyword, category, difficulty, sort, ncsUnit }
})

/** 검색 조건 → 쿼리. 기본값은 넣지 않는다 (AC10). */
function toQuery({ keyword, category, difficulty, sort, ncsUnit, status, scope, page }) {
  const query = {}
  if (keyword) query.keyword = keyword
  if (category) query.category = category
  if (difficulty) query.difficulty = difficulty
  if (sort && sort !== defaultSort.value) query.sort = sort
  if (ncsUnit) query.ncsUnit = ncsUnit
  if (status) query.status = status
  if (scope) query.scope = scope
  if (page > 1) query.page = String(page)
  return query
}

// 조건을 빠르게 바꾸면 이전 요청을 취소하고 늦게 온 응답은 버린다. 화면이 사라지면 남은 요청을 무효로 해
// 늦은 응답이 범위 보정 replace로 다음 화면을 바꾸지 않게 한다 (Codex 리뷰, V-4)
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  let redirecting = false
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchConcepts(
      { ...conditions.value, size: PAGE_SIZE },
      { signal: request.signal },
    )
    if (!request.isCurrent()) return
    // 범위를 넘은 page면 마지막 page로 주소를 바꾼다. 쿼리 watch가 다시 조회하는 동안 로딩을 유지한다 (#46)
    const lastPage = overflowLastPage({
      page: conditions.value.page,
      size: PAGE_SIZE,
      total: result.total,
      itemCount: result.items.length,
    })
    // 응답 전에 다른 화면으로 떠났으면 주소를 바꾸지 않는다 (늦게 온 응답이 탐색을 일으키지 않게)
    if (lastPage && route.name === 'concepts') {
      redirecting = true
      router.replace({ query: toQuery({ ...conditions.value, page: lastPage }) })
      return
    }
    items.value = result.items
    total.value = result.total
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent() && !redirecting) loading.value = false
  }
}

// 다른 화면(/concepts/:id 등)으로 떠나는 순간의 쿼리 변화로는 조회하지 않는다.
// 로그인 상태가 바뀌어 기본 정렬이 달라져도 다시 조회한다
watch(
  conditions,
  () => {
    if (route.name === 'concepts') load()
  },
  { immediate: true },
)

// 필터 바는 능력단위를 모르므로 지금 조건 위에 덮어쓴다 (함께 쓰기, AC13)
function onFilterChange(next) {
  router.push({ query: toQuery({ ...conditions.value, ...next, page: 1 }) })
}

function onNcsUnitChange(ncsUnit) {
  router.push({ query: toQuery({ ...conditions.value, ncsUnit, page: 1 }) })
}

function onStatusChange(status) {
  router.push({ query: toQuery({ ...conditions.value, status, page: 1 }) })
}

// 전체 탭으로 가면 상태 칩이 없으므로 status도 지운다 (AC24)
function onScopeChange(scope) {
  const status = scope === 'MINE' ? conditions.value.status : ''
  router.push({ query: toQuery({ ...conditions.value, scope, status, page: 1 }) })
}

function showAll() {
  router.push({ query: toQuery({ ...conditions.value, scope: '', status: '', page: 1 }) })
}

const hasSearch = computed(() => {
  const { keyword, category, difficulty, ncsUnit } = conditions.value
  return Boolean(keyword || category || difficulty || ncsUnit)
})

const mineEmpty = computed(
  () => conditions.value.scope === 'MINE' && !conditions.value.status && !hasSearch.value,
)

const emptyMessage = computed(() => {
  if (mineEmpty.value) {
    return '아직 내 카드가 없어요. 카드를 찜하거나 메모를 남기면 여기에 모여요'
  }
  if (conditions.value.status) return '이 상태의 카드가 없어요'
  if (conditions.value.ncsUnit) return '이 능력단위에 연결된 카드가 아직 없어요'
  return '조건에 맞는 개념 카드가 없어요'
})

function onPageChange(page) {
  router.push({ query: toQuery({ ...conditions.value, page }) })
}

// 필터를 지워도 지금 탭(전체·내 카드)은 남긴다
function resetFilters() {
  const scope = conditions.value.scope
  router.push({ path: '/concepts', query: scope ? { scope } : {} })
}
</script>

<template>
  <section class="flex min-w-0 flex-col gap-4 pt-6 pb-8 sm:gap-5 sm:pt-7">
    <!-- 회원은 목록이 지금 탭(전체·내 카드)의 패널이다 (WP-13a AC10). 검색·거르기 줄은 탭 줄과 패널 사이에 한 번만 -->
    <ConceptScopeTabs
      :model-value="conditions.scope"
      :enabled="auth.isLoggedIn"
      @change="onScopeChange"
    >
      <template #title>
        <!-- data-coach: FR-1b AC22 이 화면을 처음 열 때 한 번 뜨는 말풍선 자리 -->
        <h1 class="m-0 text-xl font-black sm:text-2xl" data-coach="concept-cards">개념 카드</h1>
      </template>
      <template #controls>
        <!-- UX-1 (AU-1 AC52): 능력단위 필터는 하나만. 91개짜리 한 줄 선택 칸을 빼고 세분류 탭·칩(개수 표시)으로 고른다 -->
        <ConceptFilterBar
          :filters="filters"
          :level-first="auth.isLoggedIn"
          @change="onFilterChange"
        />
        <NcsUnitPicker
          collapsible
          :model-value="conditions.ncsUnit"
          @update:model-value="onNcsUnitChange"
        />
        <span v-if="!loading && !loadError" class="ms-auto font-bold" data-testid="concept-total">
          {{ total }}개
        </span>
        <ConceptStatusChips
          v-if="conditions.scope === 'MINE'"
          class="basis-full"
          :model-value="conditions.status"
          @update:model-value="onStatusChange"
        />
      </template>

      <ConceptTrackRow v-if="!hasSearch && conditions.page === 1 && !conditions.scope" />

      <p v-if="loading" class="m-0 mt-5 text-text-muted">불러오는 중…</p>
      <!-- 실패하면 같은 조건(쿼리)으로 다시 부른다 (WP-12b AC22 U13, RowList 오류 모양) -->
      <RowList v-else-if="loadError" class="mt-5" :error="loadError" @retry="load" />

      <div
        v-else-if="items.length === 0"
        class="mt-5 flex flex-col items-start gap-4 rounded-md bg-surface p-5 sm:p-7"
        data-section="empty"
      >
        <p class="m-0 text-lg font-bold">{{ emptyMessage }}</p>
        <BaseButton v-if="mineEmpty" variant="secondary" data-action="show-all" @click="showAll">
          전체 카드 보기
        </BaseButton>
        <BaseButton v-else variant="secondary" data-action="reset-filters" @click="resetFilters">
          필터 초기화
        </BaseButton>
      </div>

      <template v-else>
        <ul
          class="m-0 mt-5 grid list-none grid-cols-1 gap-3 p-0 min-[520px]:grid-cols-2 lg:grid-cols-3 min-[1240px]:grid-cols-4! sm:gap-4"
          data-role="cards"
        >
          <li v-for="concept in items" :key="concept.id">
            <ConceptCard
              :concept="concept"
              :marks="conditions.scope === 'MINE'"
              hide-empty-rating
            />
          </li>
        </ul>
        <PageNav :page="conditions.page" :size="PAGE_SIZE" :total="total" @change="onPageChange" />
      </template>
    </ConceptScopeTabs>
  </section>
</template>
