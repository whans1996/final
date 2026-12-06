<script setup>
// SC-17 활동 피드 (F-04 AC11). 로그인 필요. 팔로우한 사람의 활동을 20개씩 "더 보기"로 붙인다 (이미 보인 활동 id는 거름).
// 빈 피드면 내 팔로잉 수(AC4)로 "팔로우한 사람이 없음"과 "새 활동 없음"을 나눈다.
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { FEED_PAGE_SIZE, fetchFeed } from '@/api/feed'
import { fetchFollowStatus } from '@/api/follows'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { useMoreList } from '@/composables/useMoreList'
import { isKnownFeedType } from '@/components/feed/feedTypes'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import RowList from '@/components/common/RowList.vue'
import FeedItem from '@/components/feed/FeedItem.vue'

const auth = useAuthStore()
const list = useMoreList(fetchFeed, FEED_PAGE_SIZE)
// 빈 피드일 때만 센다. 실패하면 null로 두고 "새 활동이 없습니다"를 보인다
const followingCount = ref(null)
// 빈 피드의 팔로잉 수를 세는 동안에도 "불러오는 중…"을 유지해 틀린 빈 안내가 잠깐 보이지 않게 한다
const checking = ref(false)
const now = ref(new Date())
const loading = computed(() => list.loading.value || checking.value)

const visibleItems = computed(() => list.items.value.filter((item) => isKnownFeedType(item.type)))

async function load() {
  now.value = new Date()
  checking.value = true
  try {
    await list.reset()
    if (list.total.value === 0 && auth.user?.id != null) {
      try {
        followingCount.value = (await fetchFollowStatus(auth.user.id)).followingCount
      } catch {
        followingCount.value = null
      }
    }
  } finally {
    checking.value = false
  }
}

onMounted(load)

// 실패한 곳에서 다시 시도한다 (WP-12b AC22): 이미 보인 활동이 있으면 "더 보기"(같은 다음 쪽), 없으면 처음부터
function retry() {
  if (list.items.value.length > 0) list.more()
  else load()
}
</script>

<template>
  <section class="mx-auto max-w-[720px] py-8">
    <h1 class="mt-0 mb-4">피드</h1>

    <ul v-if="visibleItems.length" class="m-0 list-none p-0">
      <FeedItem v-for="item in visibleItems" :key="item.id" :item="item" :now="now" />
    </ul>

    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <RowList
      v-else-if="list.error.value"
      :error="errorMessage(list.error.value)"
      class="mt-2"
      @retry="retry"
    />
    <template v-else-if="list.total.value === 0">
      <EmptyState v-if="followingCount === 0" message="아직 팔로우한 사람이 없어요">
        <template #action>
          <RouterLink to="/community" data-action="browse-community">커뮤니티 둘러보기</RouterLink>
        </template>
      </EmptyState>
      <EmptyState v-else message="새 활동이 없습니다" />
    </template>

    <div
      v-if="list.hasMore.value && !loading && !list.error.value"
      class="mt-4 flex justify-center"
    >
      <BaseButton variant="secondary" data-action="more" @click="list.more()">더 보기</BaseButton>
    </div>
  </section>
</template>
