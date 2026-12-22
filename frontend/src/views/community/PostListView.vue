<script setup>
// SC-14 커뮤니티 글 목록 (F-17 AC13·AC14). 공개 화면. 조건의 정본은 라우트 쿼리이고 쿼리가 바뀔 때마다 다시 조회한다.
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { PenLine, Search } from 'lucide-vue-next'
import { fetchPosts } from '@/api/posts'
import { errorMessage } from '@/api/http'
import RowList from '@/components/common/RowList.vue'
import { useAuthStore } from '@/stores/auth'
import BoardTabs from '@/components/community/BoardTabs.vue'
import PostRow from '@/components/community/PostRow.vue'
import { isBoardType } from '@/components/community/boardTypes'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import PageNav from '@/components/common/PageNav.vue'
import { overflowLastPage } from '@/utils/pagination'
import { useLatestRequest } from '@/composables/useLatestRequest'

const PAGE_SIZE = 20
const WRITE_PATH = '/community/write'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const items = ref([])
const total = ref(0)
const loading = ref(true)
const loadError = ref('')
const keywordInput = ref('')

const text = (value) => (typeof value === 'string' ? value : '')

/** 라우트 쿼리 → 검색 조건. 없거나 잘못된 값은 기본값(전체, 빈 검색어, 1페이지). */
const conditions = computed(() => {
  const q = route.query
  const page = Number.parseInt(text(q.page), 10)
  const boardType = text(q.boardType)
  return {
    boardType: isBoardType(boardType) ? boardType : '',
    keyword: text(q.keyword).trim(),
    page: page >= 1 ? page : 1,
  }
})

/** 검색 조건 → 쿼리. 기본값은 넣지 않는다. */
function toQuery({ boardType, keyword, page }) {
  const query = {}
  if (boardType) query.boardType = boardType
  if (keyword) query.keyword = keyword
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
  keywordInput.value = conditions.value.keyword
  try {
    const result = await fetchPosts(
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
    if (lastPage && route.name === 'community') {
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

// 다른 화면(/community/:id 등)으로 떠나는 순간의 쿼리 변화로는 조회하지 않는다
watch(
  () => route.query,
  () => {
    if (route.name === 'community') load()
  },
  { immediate: true },
)

function onBoardChange(boardType) {
  router.push({ query: toQuery({ ...conditions.value, boardType, page: 1 }) })
}

function runSearch({ debounced = false } = {}) {
  // 입력을 멈춰 검색할 때는 기록을 쌓지 않는다 (UC-9 U10)
  router[debounced ? 'replace' : 'push']({
    query: toQuery({ ...conditions.value, keyword: keywordInput.value.trim(), page: 1 }),
  })
}
const { searchNow: onSearch } = useDebouncedSearch(keywordInput, runSearch, {
  current: () => conditions.value.keyword,
})

function onPageChange(page) {
  router.push({ query: toQuery({ ...conditions.value, page }) })
}

function resetSearch() {
  router.push({ query: toQuery({ ...conditions.value, keyword: '', page: 1 }) })
}

function goWrite() {
  if (auth.isLoggedIn) router.push(WRITE_PATH)
  else router.push({ path: '/login', query: { redirect: WRITE_PATH } })
}
</script>

<template>
  <!-- NU-1h AC-H1 (시안 Q-Social 커뮤니티): 제목 + 리드 한 줄 + 글쓰기, 게시판 탭, 검색, 글 행. 연출 없음 -->
  <section class="flex flex-col gap-4 py-8">
    <!-- UX-16 AC25 노선도 시안: 왼쪽 글 목록, 오른쪽 파란 "막힌 왜" 판 (좁으면 위) -->
    <div class="mt-2 mb-2 flex flex-wrap items-end justify-between gap-6">
      <div>
        <h1 class="m-0 text-2xl font-black tracking-[-0.02em]">커뮤니티</h1>
        <p class="mt-2 max-w-[68ch] text-text-muted">이해가 안 되는 코드나 배운 점을 나눠요.</p>
      </div>
    </div>

    <div class="grid items-start gap-5 lg:grid-cols-[minmax(0,1.9fr)_minmax(0,1fr)]">
      <aside
        class="flex flex-col items-start gap-4 rounded-md bg-why p-6 text-on-solid lg:col-start-2 lg:row-start-1"
        aria-labelledby="ask-why-heading"
        data-section="ask-why"
      >
        <h2 id="ask-why-heading" class="m-0 text-xl font-black">지금 막힌 “왜”</h2>
        <p class="m-0">분석한 코드 줄이나 개념 카드를 붙여 물어보면 근거를 같이 볼 수 있어요.</p>
        <BaseButton data-action="write" @click="goWrite"
          ><PenLine class="size-[18px]" aria-hidden="true" />글쓰기</BaseButton
        >
      </aside>

      <div class="min-w-0 lg:col-start-1 lg:row-start-1">
        <!-- 검색 줄과 글 목록이 지금 게시판 탭의 패널이다 (WP-12b AC23) -->
        <BoardTabs :model-value="conditions.boardType" @change="onBoardChange">
          <div class="flex flex-col gap-4">
            <form class="flex max-w-[560px] gap-2" role="search" @submit.prevent="onSearch">
              <input
                v-model="keywordInput"
                name="keyword"
                type="search"
                maxlength="50"
                placeholder="제목·본문 검색"
                aria-label="게시글 검색어"
                class="min-h-12 min-w-0 flex-1 rounded-sm border-[1.5px] border-border-input bg-surface px-3.5 text-text placeholder:text-text-muted focus:border-primary"
              />
              <BaseButton type="submit" variant="secondary" class="min-h-12"
                ><Search class="size-[18px]" aria-hidden="true" />검색</BaseButton
              >
            </form>

            <p v-if="loading" class="text-text-muted">불러오는 중…</p>
            <!-- 실패하면 같은 조건(쿼리)으로 다시 부른다 (WP-12b AC22 U13, RowList 오류 모양) -->
            <RowList v-else-if="loadError" :error="loadError" @retry="load" />

            <EmptyState v-else-if="items.length === 0" message="게시글이 없어요">
              <template v-if="conditions.keyword" #action>
                <BaseButton variant="secondary" data-action="reset-search" @click="resetSearch">
                  검색 초기화
                </BaseButton>
              </template>
            </EmptyState>

            <template v-else>
              <ul
                class="m-0 list-none overflow-hidden rounded-md border border-border bg-surface p-0 shadow-1 dark:bg-surface-raised [&>li:last-child]:border-b-0"
              >
                <li v-for="post in items" :key="post.id" class="border-b border-border">
                  <PostRow :post="post" />
                </li>
              </ul>
              <PageNav
                :page="conditions.page"
                :size="PAGE_SIZE"
                :total="total"
                @change="onPageChange"
              />
            </template>
          </div>
        </BoardTabs>
      </div>
    </div>
  </section>
</template>
