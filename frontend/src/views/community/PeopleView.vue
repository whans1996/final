<script setup>
// SC-38 함께하는 사람 (WP-13b J4 AC19). 쿼리 q가 정본이다: 입력 300ms 뒤 q를 바꾸고, q가 있으면 닉네임 검색(20명씩 "더 보기"),
// 없으면 추천 목록(팔로잉의 팔로잉 → 팔로워 많은 순)을 보인다.
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import RowList from '@/components/common/RowList.vue'
import PersonRow from '@/components/people/PersonRow.vue'
import { PEOPLE_PAGE_SIZE, fetchRecommendations, searchUsers } from '@/api/users'
import { errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useMoreList } from '@/composables/useMoreList'

const DEBOUNCE_MS = 300

const route = useRoute()
const router = useRouter()

const query = computed(() => (typeof route.query.q === 'string' ? route.query.q.trim() : ''))
const input = ref(query.value)
let timer = null

function onInput(event) {
  input.value = event.target.value
  clearTimeout(timer)
  timer = setTimeout(() => {
    const q = input.value.trim()
    const next = { ...route.query }
    if (q) next.q = q
    else delete next.q
    router.replace({ query: next })
  }, DEBOUNCE_MS)
}

onBeforeUnmount(() => clearTimeout(timer))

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

watch(
  query,
  (q) => {
    if (input.value.trim() !== q) input.value = q
    if (q) search.reset()
    else if (recommendations.value.length === 0) loadRecommendations()
  },
  { immediate: true },
)
</script>

<template>
  <section class="mx-auto max-w-[720px] py-8">
    <h1>함께하는 사람</h1>
    <label for="people-search" class="sr-only">닉네임으로 찾기</label>
    <input
      id="people-search"
      type="search"
      :value="input"
      maxlength="30"
      placeholder="닉네임으로 찾기"
      autocomplete="off"
      class="mt-4 box-border w-full rounded-sm border border-border bg-surface px-3 py-2 text-text"
      @input="onInput"
    />

    <template v-if="query">
      <h2 class="mt-6 mb-2 text-lg">'{{ query }}' 검색 결과</h2>
      <RowList
        :loading="search.loading.value && search.items.value.length === 0"
        :error="search.items.value.length === 0 ? searchError : ''"
        :empty="search.items.value.length === 0"
        :empty-message="`'${query}'와 맞는 회원이 없어요`"
        @retry="search.reset()"
      >
        <PersonRow v-for="person in search.items.value" :key="person.id" :person="person" />
      </RowList>
      <p
        v-if="searchError && search.items.value.length > 0"
        role="alert"
        class="text-sm text-danger"
      >
        {{ searchError }}
      </p>
      <BaseButton
        v-if="search.hasMore.value"
        variant="secondary"
        class="mt-4 w-full"
        data-action="more-people"
        :loading="search.loading.value"
        loading-label="불러오는 중…"
        @click="search.more()"
      >
        더 보기
      </BaseButton>
    </template>

    <template v-else>
      <h2 class="mt-6 mb-2 text-lg">추천</h2>
      <RowList
        :loading="recLoading"
        :error="recError"
        :empty="recommendations.length === 0"
        empty-message="추천할 회원이 아직 없어요"
        @retry="loadRecommendations"
      >
        <PersonRow v-for="person in recommendations" :key="person.id" :person="person" />
      </RowList>
    </template>
  </section>
</template>
