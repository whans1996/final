<script setup>
// SC-12 챌린지 목록 (F-25 AC12). 누구나 볼 수 있다. 조건의 정본은 라우트 쿼리(?status=&page=)다.
// status가 없으면 진행 중 탭이다. "내 챌린지"(MY)는 로그인했을 때만 있고, 비로그인이 MY로 오면 진행 중 탭으로 본다.
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CHALLENGE_PAGE_SIZE, fetchChallenges, fetchMyChallenges } from '@/api/challenges'
import { errorMessage } from '@/api/http'
import ChallengeCard from '@/components/challenge/ChallengeCard.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FilterTabs from '@/components/common/FilterTabs.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import PageNav from '@/components/common/PageNav.vue'
import { useAuthStore } from '@/stores/auth'
import { overflowLastPage } from '@/utils/pagination'
import { useLatestRequest } from '@/composables/useLatestRequest'

const DEFAULT_TAB = 'ONGOING'

const STATUS_TABS = [
  { value: 'ONGOING', label: '진행 중', empty: '진행 중인 챌린지가 없어요.' },
  { value: 'UPCOMING', label: '예정', empty: '예정된 챌린지가 없어요.' },
  { value: 'ENDED', label: '종료', empty: '종료된 챌린지가 없어요.' },
]
const MY_TAB = { value: 'MY', label: '내 챌린지', empty: '참여한 챌린지가 없어요.' }

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const items = ref([])
const total = ref(0)
const loading = ref(true)
const loadError = ref('')

const tabs = computed(() => (auth.isLoggedIn ? [...STATUS_TABS, MY_TAB] : STATUS_TABS))

const text = (value) => (typeof value === 'string' ? value : '')

/** 라우트 쿼리 → 조건. 모르는 값(비로그인의 MY 포함)은 기본값으로 본다. */
const conditions = computed(() => {
  const status = text(route.query.status)
  const page = Number.parseInt(text(route.query.page), 10)
  return {
    tab: tabs.value.some((t) => t.value === status) ? status : DEFAULT_TAB,
    page: page >= 1 ? page : 1,
  }
})

const current = computed(() => tabs.value.find((t) => t.value === conditions.value.tab))

/** 조건 → 쿼리. 기본값(진행 중, 1페이지)은 넣지 않는다. */
function toQuery({ tab, page }) {
  const query = {}
  if (tab !== DEFAULT_TAB) query.status = tab
  if (page > 1) query.page = String(page)
  return query
}

// 화면이 사라지면 남은 요청이 무효가 된다 (useLatestRequest). 늦은 응답이 범위 보정 replace로 다음 화면을 바꾸지 않게
const latest = useLatestRequest()

async function load() {
  const request = latest.begin()
  const { tab, page } = conditions.value
  let redirecting = false
  loading.value = true
  loadError.value = ''
  try {
    const query = { page, size: CHALLENGE_PAGE_SIZE }
    const result =
      tab === MY_TAB.value
        ? await fetchMyChallenges(query)
        : await fetchChallenges({ status: tab, ...query })
    if (!request.isCurrent()) return
    const lastPage = overflowLastPage({
      page,
      size: CHALLENGE_PAGE_SIZE,
      total: result.total,
      itemCount: result.items.length,
    })
    if (lastPage && route.name === 'challenge-list') {
      redirecting = true
      router.replace({
        name: 'challenge-list',
        query: toQuery({ ...conditions.value, page: lastPage }),
      })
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

// 상세로 떠나는 순간의 쿼리 변화로는 조회하지 않는다. 로그아웃하면 MY 탭이 사라지므로 다시 불러온다
watch(
  [() => route.query, () => auth.isLoggedIn],
  () => {
    if (route.name === 'challenge-list') load()
  },
  { immediate: true },
)

function go(next) {
  router.push({ name: 'challenge-list', query: toQuery({ ...conditions.value, ...next }) })
}

const selectTab = (tab) => go({ tab, page: 1 })
const changePage = (page) => go({ page })
</script>

<template>
  <!-- NU-1h AC-H1 (시안 Q-Social 챌린지): 제목 + 리드 한 줄, 상태 탭, 3열 카드. 연출은 카드(포인터·포커스 → 막대 빛) -->
  <section class="mx-auto max-w-[1080px] py-8">
    <header class="mt-2 mb-6">
      <h1 class="m-0 text-2xl font-black tracking-[-0.02em]">챌린지</h1>
      <p class="mt-2 max-w-[68ch] text-text-muted">
        기간 안에 목표를 채우면 달성 배지가 붙어요. 무엇이 세지는지는 챌린지마다 적혀 있어요.
      </p>
    </header>

    <!-- UC-9 U7: 패널 없이 쿼리만 바꾸는 탭이라 FilterTabs(←→·Home·End) -->
    <FilterTabs
      class="mt-4"
      :items="tabs.map((t) => ({ ...t, attrs: { 'data-status-tab': t.value } }))"
      :model-value="conditions.tab"
      label="챌린지 상태"
      @update:model-value="selectTab"
    />

    <p v-if="loading" class="mt-6 text-text-muted">불러오는 중…</p>
    <div v-else-if="loadError" class="mt-6 flex items-center gap-3 text-danger" role="alert">
      <p>{{ loadError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry" @click="load()"
        >다시 시도</BaseButton
      >
    </div>
    <EmptyState v-else-if="items.length === 0" :message="current.empty">
      <template v-if="conditions.tab === 'MY'" #action>
        <BaseButton
          variant="secondary"
          size="sm"
          data-action="browse"
          @click="selectTab(DEFAULT_TAB)"
        >
          진행 중 챌린지 보기
        </BaseButton>
      </template>
    </EmptyState>
    <template v-else>
      <ul class="mt-6 grid list-none grid-cols-1 gap-5 ps-0 sm:grid-cols-2 lg:grid-cols-3">
        <li v-for="challenge in items" :key="challenge.id">
          <ChallengeCard :challenge="challenge" />
        </li>
      </ul>
      <PageNav
        :page="conditions.page"
        :size="CHALLENGE_PAGE_SIZE"
        :total="total"
        @change="changePage"
      />
    </template>
  </section>
</template>
