<script setup>
// SC-38 함께하는 사람 (WP-13b J4 AC19). 쿼리 q가 정본이다: 입력 300ms 뒤 q를 바꾸고, q가 있으면 닉네임 검색(20명씩 "더 보기"),
// 없으면 추천 목록(팔로잉의 팔로잉 → 팔로워 많은 순)을 보인다.
// NU-3 AC11: 피드의 "사람 찾기" 탭(/feed?tab=people)으로 embedded일 때는 제목이 h2이고 바깥 폭·여백을 뺀다. q는 다른 쿼리(tab)를 지키며 바꾼다.
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import RowList from '@/components/common/RowList.vue'
import SearchPill from '@/components/explore/SearchPill.vue'
import PersonRow from '@/components/people/PersonRow.vue'
import { PEOPLE_PAGE_SIZE, fetchRecommendations, searchUsers } from '@/api/users'
import { errorMessage } from '@/api/http'
import { useDebouncedSearch } from '@/composables/useDebouncedSearch'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useMoreList } from '@/composables/useMoreList'
import { useAuthStore } from '@/stores/auth'

const props = defineProps({
  /** 피드 탭 안 (NU-3 AC11): 제목 h2, 바깥 폭·여백 없음 */
  embedded: { type: Boolean, default: false },
})

/** 어느 행에서든 팔로우가 바뀌면 (피드가 소식을 다시 부른다) */
const emit = defineEmits(['follow-change'])

/** 회원 검색 API가 받는 최대 길이 */
const QUERY_MAX = 30

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const query = computed(() =>
  typeof route.query.q === 'string' ? route.query.q.trim().slice(0, QUERY_MAX).trim() : '',
)
const input = ref(query.value)

/** 입력을 멈추면 0.3초 뒤, Enter면 바로 q를 바꾼다. 다른 쿼리(tab)는 지킨다 */
function runSearch() {
  const q = input.value.trim()
  const next = { ...route.query }
  if (q) next.q = q
  else delete next.q
  router.replace({ query: next })
}
const { searchNow } = useDebouncedSearch(input, runSearch, { current: () => query.value })

// ── 검색 ──
const search = useMoreList((page) => searchUsers(query.value, page), PEOPLE_PAGE_SIZE)
const searchError = computed(() => (search.error.value ? errorMessage(search.error.value) : ''))

// ── 추천 ──
const recommendations = ref([])
const recLoading = ref(false)
const recError = ref('')
const recRequest = useLatestRequest()

async function loadRecommendations() {
  const req = recRequest.begin()
  recLoading.value = true
  recError.value = ''
  try {
    const result = await fetchRecommendations()
    if (req.isCurrent()) recommendations.value = result.items
  } catch (e) {
    if (req.isCurrent()) recError.value = errorMessage(e)
  } finally {
    if (req.isCurrent()) recLoading.value = false
  }
}

/** 어느 행에서든 팔로우를 바꾸면 목록에도 남긴다 (검색했다 지우면 추천 행이 옛 상태로 다시 그려졌다, UX-17 AC38) */
function onFollowChange({ id, following, followerCount }) {
  const patch = (p) => (p.id === id ? { ...p, following, followerCount } : p)
  recommendations.value = recommendations.value.map(patch)
  search.items.value = search.items.value.map(patch)
  emit('follow-change')
}

const home = route.name
watch(
  query,
  (q) => {
    // 다른 화면으로 떠나며 q가 사라진 것이면 추천을 부르지 않는다
    if (route.name !== home) return
    if (input.value.trim() !== q) input.value = q
    if (q) search.reset()
    else if (recommendations.value.length === 0) loadRecommendations()
  },
  { immediate: true },
)
</script>

<template>
  <!-- NU-1h AC-H1 (시안 Q-Social 사람): 제목 + 리드 한 줄, 닉네임 찾기, 사람 행. 연출은 팔로우 체크 하나 (PersonRow) -->
  <section
    class="flex min-w-0 flex-col gap-4"
    :class="props.embedded ? '' : 'mx-auto w-full max-w-[47.5rem] pt-6 pb-8 sm:pt-7'"
  >
    <header class="flex flex-wrap items-center justify-between gap-3">
      <div class="min-w-0 flex-[1_1_14rem]">
        <component
          :is="props.embedded ? 'h2' : 'h1'"
          class="m-0"
          :class="props.embedded ? 'text-lg font-bold' : 'text-xl font-extrabold sm:text-[2rem]'"
          >{{ props.embedded ? '사람 찾기' : '함께하는 사람' }}</component
        >
        <p class="m-0 mt-1 text-text-muted">
          팔로우하면 그 사람의 공개 분석·리뷰·챌린지가 소식에 보여요.
        </p>
      </div>
      <BaseButton
        v-if="auth.user?.id != null"
        size="sm"
        variant="secondary"
        class="text-base!"
        :to="{ path: `/users/${auth.user.id}/follows`, query: { tab: 'followings' } }"
        data-link="my-follows"
        >내 팔로우 목록</BaseButton
      >
    </header>
    <form class="flex min-w-0" role="search" @submit.prevent="searchNow">
      <SearchPill
        v-model="input"
        label="닉네임으로 찾기"
        placeholder="닉네임으로 찾기"
        name="q"
        :maxlength="QUERY_MAX"
        autocomplete="off"
      />
    </form>

    <template v-if="query">
      <h2 class="mt-2 mb-1 text-base font-bold">'{{ query }}' 검색 결과</h2>
      <RowList
        class="[&>li:last-child]:border-b-0"
        :loading="search.loading.value && search.items.value.length === 0"
        :error="search.items.value.length === 0 ? searchError : ''"
        :empty="search.items.value.length === 0"
        :empty-message="`'${query}'와 맞는 회원이 없어요`"
        @retry="search.reset()"
      >
        <PersonRow
          v-for="person in search.items.value"
          :key="person.id"
          :person="person"
          @change="onFollowChange"
        />
      </RowList>
      <p v-if="searchError && search.items.value.length > 0" role="alert" class="m-0 text-danger">
        {{ searchError }}
      </p>
      <BaseButton
        v-if="search.hasMore.value"
        variant="secondary"
        class="mt-3 w-full"
        data-action="more-people"
        :loading="search.loading.value"
        loading-label="불러오는 중…"
        @click="search.more()"
      >
        더 보기
      </BaseButton>
    </template>

    <template v-else>
      <h2 class="mt-2 mb-1 text-base font-bold">추천</h2>
      <RowList
        class="[&>li:last-child]:border-b-0"
        :loading="recLoading"
        :error="recError"
        :empty="recommendations.length === 0"
        empty-message="추천할 회원이 아직 없어요"
        @retry="loadRecommendations"
      >
        <PersonRow
          v-for="person in recommendations"
          :key="person.id"
          :person="person"
          @change="onFollowChange"
        />
      </RowList>
    </template>
  </section>
</template>
