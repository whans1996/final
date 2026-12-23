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
import BaseButton from '@/components/common/BaseButton.vue'
import RowItem from '@/components/common/RowItem.vue'
import RowList from '@/components/common/RowList.vue'
import StateIcon from '@/components/common/StateIcon.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import WaySign from '@/components/way/WaySign.vue'
import { splitLead } from '@/components/concept/lead'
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
  <section
    class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-4 pt-4 pb-8 sm:gap-5 sm:pt-5"
  >
    <BackLink to="/concepts" class="-mb-3">개념 카드</BackLink>

    <RowList v-if="loading || loadError" :loading="loading" :error="loadError" @retry="load" />

    <template v-else-if="track">
      <div class="flex flex-wrap items-center gap-x-6 gap-y-4">
        <div class="min-w-0 flex-[1_1_20rem]">
          <h1 class="m-0 text-xl font-black">{{ track.name }}</h1>
          <p class="m-0 mt-1" data-field="description">{{ track.description }}</p>
          <p class="m-0 mt-1" data-field="progress">
            <span class="font-num">{{ track.cardCount }}장</span>
            <template v-if="auth.isLoggedIn">
              · 내 진행
              <span class="font-num font-bold">{{ track.readCount }}/{{ track.cardCount }}</span>
            </template>
          </p>
        </div>
        <div v-if="nextTo" class="flex min-w-0 flex-col gap-1 max-sm:w-full sm:items-end">
          <BaseButton :to="nextTo" class="max-sm:w-full" data-action="next-card">{{
            nextLabel
          }}</BaseButton>
          <span
            v-if="nextName && auth.isLoggedIn"
            class="text-sm text-text-muted"
            data-field="next-name"
          >
            {{ nextName }}
          </span>
        </div>
      </div>
      <p v-if="allRead" class="m-0 rounded-sm bg-success-soft px-5 py-3" data-field="all-read">
        <StateIcon state="done" /> 이 트랙의 카드를 모두 읽었어요. 복습에 담아 잊지 않게 해 보세요.
      </p>

      <div>
        <h2 class="sr-only">읽는 순서</h2>
        <RowList
          class="[&>li]:border-b-0"
          :empty="cards.length === 0"
          empty-message="이 트랙에 아직 공개된 카드가 없어요"
        >
          <RowItem
            v-for="(card, index) in cards"
            :key="card.id"
            :to="`/concepts/${card.id}`"
            :selected="auth.isLoggedIn && card.id === track.nextConceptId"
            class="rounded-sm py-0!"
            :data-card-id="card.id"
            :data-read="card.read ? 'true' : 'false'"
          >
            <!-- UX-18: 왼쪽은 이어지는 길. 읽은 카드까지 깔려 있고 지금 읽을 카드에 캐릭터가 선다 -->
            <span class="flex min-h-24 items-stretch gap-4">
              <span
                class="relative flex w-14 shrink-0 items-center justify-center"
                aria-hidden="true"
              >
                <span
                  class="absolute inset-y-0 left-1/2 w-7 -translate-x-1/2"
                  :class="[
                    auth.isLoggedIn && card.read ? 'bg-(--road)' : 'bg-(--road-next)',
                    index === 0 ? 'rounded-t-full' : '',
                    index === cards.length - 1 ? 'rounded-b-full' : '',
                  ]"
                />
                <WayBuddy
                  v-if="auth.isLoggedIn && card.id === track.nextConceptId"
                  class="relative"
                  :size="72"
                />
                <WaySign v-else class="relative" :known="auth.isLoggedIn && card.read" :size="40" />
              </span>
              <span class="flex min-w-0 flex-1 flex-col justify-center gap-0.5 py-3">
                <span class="flex flex-wrap items-baseline gap-x-2">
                  <span class="font-num text-sm text-text-muted">{{ index + 1 }}</span>
                  <span class="text-lg font-bold">{{ card.name }}</span>
                  <span class="text-sm text-text-muted"
                    >{{ categoryLabel(card.category) }} ·
                    {{ difficultyLabel(card.difficulty) }}</span
                  >
                  <span v-if="auth.isLoggedIn" class="text-sm text-text-muted">{{
                    card.read ? '읽음' : '아직 안 읽음'
                  }}</span>
                </span>
                <span v-if="card.summaryBeginner" class="block text-text-muted">
                  <InlineMarkdown :source="splitLead(card.summaryBeginner).lead" />
                </span>
              </span>
            </span>
          </RowItem>
        </RowList>
      </div>
    </template>
  </section>
</template>
