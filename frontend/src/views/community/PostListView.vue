<script setup>
// SC-14 커뮤니티 글 목록 (F-17 AC13·AC14). 공개 화면. 조건의 정본은 라우트 쿼리이고 쿼리가 바뀔 때마다 다시 조회한다.
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { PenLine } from 'lucide-vue-next'
import { fetchPosts } from '@/api/posts'
import { errorMessage } from '@/api/http'
import RowList from '@/components/common/RowList.vue'
import { useAuthStore } from '@/stores/auth'
import BoardTabs from '@/components/community/BoardTabs.vue'
import PostRow from '@/components/community/PostRow.vue'
import { isBoardType } from '@/components/community/boardTypes'
import BaseButton from '@/components/common/BaseButton.vue'
import SearchPill from '@/components/explore/SearchPill.vue'
import PageNav from '@/components/common/PageNav.vue'
import { overflowLastPage } from '@/utils/pagination'
import { KEYWORD_MAX } from '@/utils/searchTargets'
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
    keyword: text(q.keyword).trim().slice(0, KEYWORD_MAX).trim(),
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
  // 앞뒤 공백만 다르면 그대로 둔다: "spring "에서 멈췄을 때 공백을 지우면 다음 글자가 붙어 버린다 (AC37)
  if (keywordInput.value.trim() !== conditions.value.keyword) {
    keywordInput.value = conditions.value.keyword
  }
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
  <!-- UX-17 시안 Explore: 게시판 알약·찾기·글쓰기가 한 줄, 아래 흰 판에 글 행 -->
  <section class="flex min-w-0 flex-col gap-4 pt-6 pb-8 sm:pt-7">
    <h1 class="sr-only">커뮤니티</h1>

    <!-- 검색 줄과 글 목록이 지금 게시판 탭의 패널이다 (WP-12b AC23) -->
    <BoardTabs :model-value="conditions.boardType" @change="onBoardChange">
      <template #controls>
        <form class="contents" role="search" @submit.prevent="onSearch">
          <SearchPill
            v-model="keywordInput"
            name="keyword"
            :maxlength="KEYWORD_MAX"
            placeholder="제목·본문 검색"
            label="게시글 검색어"
          />
        </form>
        <BaseButton class="max-sm:w-full" data-action="write" @click="goWrite"
          ><PenLine class="size-5" aria-hidden="true" />글쓰기</BaseButton
        >
      </template>

      <p v-if="loading" class="m-0 text-text-muted">불러오는 중…</p>
      <!-- 실패하면 같은 조건(쿼리)으로 다시 부른다 (WP-12b AC22 U13, RowList 오류 모양) -->
      <RowList v-else-if="loadError" :error="loadError" @retry="load" />

      <div
        v-else-if="items.length === 0"
        class="flex flex-col items-start gap-3 rounded-md bg-surface p-5 sm:p-7"
        data-section="empty"
      >
        <p class="m-0 text-lg font-bold wrap-anywhere">
          {{
            conditions.keyword ? `'${conditions.keyword}'에 맞는 글이 없어요` : '게시글이 없어요'
          }}
        </p>
        <p v-if="!conditions.keyword" class="m-0">
          막힌 코드나 배운 점을 직접 남겨 보세요. 분석이나 개념 카드를 붙일 수 있어요.
        </p>
        <BaseButton
          v-if="conditions.keyword"
          variant="secondary"
          data-action="reset-search"
          @click="resetSearch"
        >
          검색 초기화
        </BaseButton>
      </div>

      <div v-else>
        <ul
          class="m-0 list-none rounded-md bg-surface px-3 py-2 sm:px-4 [&>li:first-child]:border-t-0"
        >
          <li v-for="post in items" :key="post.id" class="border-t-2 border-border py-1">
            <PostRow :post="post" />
          </li>
        </ul>
        <PageNav :page="conditions.page" :size="PAGE_SIZE" :total="total" @change="onPageChange" />
      </div>
    </BoardTabs>
  </section>
</template>
