<script setup>
// 개념 카드 트랙 화면 (UX-7 AC75, /concepts/tracks/:key). 공개 화면.
// 트랙 이름·설명 → 내 진행(로그인만)·"다음 카드" 버튼(아직 읽지 않은 첫 카드) → 읽는 순서대로 카드 목록(읽음 체크·입문 요약).
// 비로그인은 진행 없이 "첫 카드부터" 버튼이다. 모두 읽었으면 다 읽었다는 글과 첫 카드 다시 보기.
// 없는 트랙(404 CONCEPT_007)·실패는 RowList 오류 줄(다시 시도), 카드가 없으면 빈 목록 글.
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { fetchConceptTrack } from '@/api/concepts'
import { errorMessage } from '@/api/http'
import BackLink from '@/components/common/BackLink.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import RowItem from '@/components/common/RowItem.vue'
import RowList from '@/components/common/RowList.vue'
import StateIcon from '@/components/common/StateIcon.vue'
import InlineMarkdown from '@/components/concept/InlineMarkdown'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { usePageTitle } from '@/composables/usePageTitle'
import { useAuthStore } from '@/stores/auth'
import { LEVELS } from '@/utils/authValidation'
import { categoryLabel } from '@/utils/conceptCategories'

const route = useRoute()
const auth = useAuthStore()

const track = ref(null)
const loading = ref(true)
const loadError = ref('')
const latest = useLatestRequest()

const trackKey = computed(() => String(route.params.key ?? ''))

async function load() {
  const request = latest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchConceptTrack(trackKey.value)
    if (!request.isCurrent()) return
    track.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    track.value = null
    loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

// 다른 트랙으로 가거나 로그인 상태가 바뀌면(진행이 달라짐) 다시 부른다
watch(
  [trackKey, () => auth.isLoggedIn],
  () => {
    if (route.name === 'concept-track') load()
  },
  { immediate: true },
)

usePageTitle(() => track.value?.name)

const cards = computed(() => track.value?.cards ?? [])
const allRead = computed(
  () => auth.isLoggedIn && cards.value.length > 0 && track.value?.nextConceptId == null,
)
const nextTo = computed(() => {
  const id = track.value?.nextConceptId ?? cards.value[0]?.id
  return id == null ? null : `/concepts/${id}`
})
const nextLabel = computed(() => {
  if (allRead.value) return '첫 카드 다시 보기'
  if (!auth.isLoggedIn || !track.value?.readCount) return '첫 카드부터 읽기'
  return '다음 카드'
})
const nextName = computed(() => {
  const id = track.value?.nextConceptId
  return cards.value.find((c) => c.id === id)?.name ?? ''
})
const difficultyLabel = (value) => LEVELS.find((l) => l.value === value)?.label ?? value
</script>

<template>
  <section class="py-8">
    <BackLink to="/concepts">개념 카드</BackLink>

    <RowList v-if="loading || loadError" :loading="loading" :error="loadError" @retry="load" />

    <template v-else-if="track">
      <h1 class="m-0 mt-2 text-xl font-black tracking-tight sm:text-2xl">{{ track.name }}</h1>
      <p class="m-0 mt-2 text-text-muted" data-field="description">{{ track.description }}</p>

      <div class="mt-5 flex flex-wrap items-center gap-x-4 gap-y-3">
        <p class="m-0 text-sm" data-field="progress">
          <span class="font-num">{{ track.cardCount }}장</span>
          <template v-if="auth.isLoggedIn">
            · 내 진행
            <span class="font-num font-bold">{{ track.readCount }}/{{ track.cardCount }}</span>
          </template>
        </p>
        <BaseButton v-if="nextTo" :to="nextTo" data-action="next-card">{{ nextLabel }}</BaseButton>
        <span
          v-if="nextName && auth.isLoggedIn"
          class="text-sm text-text-muted"
          data-field="next-name"
        >
          {{ nextName }}
        </span>
      </div>
      <p v-if="allRead" class="m-0 mt-3 text-sm" data-field="all-read">
        <StateIcon state="done" /> 이 트랙의 카드를 모두 읽었어요. 복습에 추가해 잊지 않게 해
        보세요.
      </p>

      <h2 class="m-0 mt-8 text-base font-bold">읽는 순서</h2>
      <RowList
        framed
        class="mt-2"
        :empty="cards.length === 0"
        empty-message="이 트랙에 아직 공개된 카드가 없어요"
      >
        <RowItem
          v-for="(card, index) in cards"
          :key="card.id"
          :to="`/concepts/${card.id}`"
          :selected="auth.isLoggedIn && card.id === track.nextConceptId"
          :data-card-id="card.id"
          :data-read="card.read ? 'true' : 'false'"
        >
          <span class="flex flex-wrap items-center gap-2">
            <span class="w-6 font-num text-sm text-text-muted">{{ index + 1 }}</span>
            <template v-if="auth.isLoggedIn">
              <StateIcon :state="card.read ? 'done' : 'todo'" />
              <span class="sr-only">{{ card.read ? '읽음' : '아직 안 읽음' }}</span>
            </template>
            <span class="font-semibold">{{ card.name }}</span>
            <BaseBadge>{{ categoryLabel(card.category) }}</BaseBadge>
            <BaseBadge>{{ difficultyLabel(card.difficulty) }}</BaseBadge>
          </span>
          <span v-if="card.summaryBeginner" class="ps-8 text-sm text-text-muted">
            <InlineMarkdown :source="card.summaryBeginner" />
          </span>
        </RowItem>
      </RowList>
    </template>
  </section>
</template>
