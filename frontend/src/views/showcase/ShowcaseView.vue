<script setup>
// SC-36 공개 분석 쇼케이스 (WP-13a P14 AC19). 누구나 본다. 조건의 정본은 쿼리(keyword·page·userId)이고 바뀔 때마다 다시 부른다.
// 범위 밖 page로 들어오면 마지막 쪽으로 바꾼다 (WP-13b AC21).
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { fetchPublicAnalyses } from '@/api/showcase'
import { fetchUser } from '@/api/users'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import PageNav from '@/components/common/PageNav.vue'
import RowList from '@/components/common/RowList.vue'
import PublicAnalysisRow from '@/components/showcase/PublicAnalysisRow.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'

const PAGE_SIZE = 20
const route = useRoute()
const router = useRouter()

const items = ref([])
const total = ref(0)
const loading = ref(true)
const loadError = ref('')
const ownerNickname = ref('')
const keywordInput = ref('')

const text = (value) => (typeof value === 'string' ? value : '')

const conditions = computed(() => {
  const q = route.query
  const page = Number.parseInt(text(q.page), 10)
  const userId = Number.parseInt(text(q.userId), 10)
  return {
    keyword: text(q.keyword).trim().slice(0, 50),
    userId: userId > 0 ? userId : null,
    page: page >= 1 ? page : 1,
  }
})

function toQuery({ keyword, userId, page }) {
  const query = {}
  if (keyword) query.keyword = keyword
  if (userId) query.userId = String(userId)
  if (page > 1) query.page = String(page)
  return query
}

const title = computed(() =>
  conditions.value.userId && ownerNickname.value
    ? `${ownerNickname.value}님의 공개 분석`
    : '공개 분석',
)

const latest = useLatestRequest()
const ownerRequest = useLatestRequest()

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  let movingPage = false
  try {
    const result = await fetchPublicAnalyses(
      { ...conditions.value, size: PAGE_SIZE },
      { signal: request.signal },
    )
    if (!request.isCurrent()) return
    // WP-13b AC21 (#402): 범위 밖 쪽이면 마지막 쪽으로 바꾼다 (쿼리가 바뀌면 watch가 다시 부른다). 빈 문구는 total이 0일 때만
    const lastPage = Math.max(1, Math.ceil(result.total / PAGE_SIZE))
    if (result.items.length === 0 && result.total > 0 && conditions.value.page > lastPage) {
      movingPage = true
      router.replace({ query: toQuery({ ...conditions.value, page: lastPage }) })
      return
    }
    items.value = result.items
    total.value = result.total
  } catch (error) {
    if (!request.isCurrent()) return
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent() && !movingPage) loading.value = false
  }
}

/** userId가 있으면 제목에 쓸 닉네임을 프로필에서 읽는다. 탈퇴·없는 회원이면 제목은 "공개 분석" 그대로 */
async function loadOwner(userId) {
  const request = ownerRequest.begin()
  ownerNickname.value = ''
  if (!userId) return
  try {
    const user = await fetchUser(userId)
    if (request.isCurrent()) ownerNickname.value = user.nickname
  } catch {
    // 제목만 기본값으로 둔다
  }
}

watch(
  conditions,
  (next, prev) => {
    if (route.name !== 'showcase') return
    keywordInput.value = next.keyword
    if (next.userId !== prev?.userId) loadOwner(next.userId)
    load()
  },
  { immediate: true },
)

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

const emptyMessage = computed(() =>
  conditions.value.keyword ? '검색어에 맞는 공개 분석이 없어요' : '아직 공개된 분석이 없어요',
)
</script>

<template>
  <section class="py-8">
    <div class="flex flex-wrap items-baseline gap-x-3 gap-y-1">
      <h1 class="m-0 [overflow-wrap:anywhere]" data-field="showcase-title">{{ title }}</h1>
      <span v-if="!loading && !loadError" class="text-text-muted" data-testid="showcase-total">
        {{ total }}개
      </span>
    </div>
    <p class="mt-2 mb-0 text-text-muted">
      다른 사람이 공개한 분석으로 코드 읽는 법을 구경해 보세요.
    </p>
    <RouterLink
      v-if="conditions.userId"
      to="/showcase"
      class="mt-2 inline-block text-sm"
      data-action="all-showcase"
    >
      전체 공개 분석 보기
    </RouterLink>

    <form class="mt-4 flex gap-2" role="search" @submit.prevent="onSearch">
      <input
        v-model="keywordInput"
        name="keyword"
        type="search"
        maxlength="50"
        placeholder="제목·프로젝트 이름 검색"
        aria-label="공개 분석 검색어"
        class="min-w-0 flex-1 rounded-sm border border-border bg-surface px-3 py-2 text-text"
      />
      <BaseButton type="submit" variant="secondary">검색</BaseButton>
    </form>

    <div class="mt-4 border-t border-border">
      <RowList
        :loading="loading"
        :error="loadError"
        :empty="items.length === 0"
        :empty-message="emptyMessage"
        @retry="load"
      >
        <PublicAnalysisRow v-for="item in items" :key="item.id" :item="item" />
      </RowList>
    </div>
    <PageNav
      v-if="!loading && !loadError && items.length"
      :page="conditions.page"
      :size="PAGE_SIZE"
      :total="total"
      @change="onPageChange"
    />
  </section>
</template>
