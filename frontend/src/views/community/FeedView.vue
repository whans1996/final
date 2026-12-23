<script setup>
// SC-17 활동 피드 (F-04 AC11). 로그인 필요. 팔로우한 사람의 활동을 20개씩 "더 보기"로 붙인다 (이미 보인 활동 id는 거름).
// 빈 피드면 내 팔로잉 수(AC4)로 "팔로우한 사람이 없음"과 "새 활동 없음"을 나눈다.
// UX-17 시안 Feed: 제목 + 리드 한 줄. 넓은 화면(1024px 이상)은 소식과 사람 찾기를 두 판으로 나란히 보이고, 좁으면 탭으로 나눈다.
// 목록 모양과 시간 줄 연출은 FeedList가 맡는다.
// NU-3 AC11: 탭 2개 "팔로우 중 소식"(기본)·"사람 찾기"(?tab=people, PeopleView를 embedded로 품고 검색어 ?q=도 그대로).
// 탭 쿼리 동기화는 ProjectInterviewView와 같고 바꾸면 기록에 남긴다(push). 소식은 그 탭을 열 때마다 부른다.
// 소식이 비면 빈 상태에 "사람 찾기" 탭으로 가는 버튼을 둔다. 옛 주소 /people은 라우터가 이 탭으로 보낸다 (AC10).
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useMediaQuery } from '@/composables/useMediaQuery'
import { FEED_PAGE_SIZE, fetchFeed } from '@/api/feed'
import { fetchFollowStatus } from '@/api/follows'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { useMoreList } from '@/composables/useMoreList'
import { isKnownFeedType } from '@/components/feed/feedTypes'
import BaseTabs from '@/components/common/BaseTabs.vue'
import FeedList from '@/components/feed/FeedList.vue'
import PeopleView from '@/views/community/PeopleView.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const TABS = [
  { value: 'following', label: '팔로우 중 소식', attrs: { 'data-feed-tab': 'following' } },
  { value: 'people', label: '사람 찾기', attrs: { 'data-feed-tab': 'people' } },
]
/** 탭마다 그 탭 안에서만 쓰는 쿼리 (사람 찾기 검색어) */
const OWN_QUERY = { following: [], people: ['q'] }

const tab = computed({
  get: () => (route.query.tab === 'people' ? 'people' : 'following'),
  set: (value) => {
    if (value === tab.value) return
    const query = { ...route.query }
    for (const key of OWN_QUERY[tab.value] ?? []) delete query[key]
    if (value === 'people') query.tab = 'people'
    else delete query.tab
    router.push({ query })
  },
})
/** 두 판을 나란히 보이는 넓은 화면인지 */
const wide = useMediaQuery('(min-width: 1024px)')
/** 빈 소식의 "사람 찾기" 버튼이 가는 곳 */
const peopleTo = computed(() => ({ query: { ...route.query, tab: 'people' } }))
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

// 소식 탭을 열 때마다 부른다 (사람 찾기로 들어오면 소식은 부르지 않는다). 사람 찾기 탭에서 팔로우를 바꿨을 수 있어
// 그 탭에 다녀오면 소식·팔로잉 수를 다시 부른다 — 합치기 전 /people → /feed가 다시 마운트되던 것과 같게 (Codex P2)
const showsFeed = computed(() => wide.value || tab.value === 'following')
watch(showsFeed, (shown) => shown && load(), { immediate: true })
/** 나란히 보일 때 팔로우를 바꾸면 왼쪽 소식도 다시 부른다 */
function onFollowChange() {
  if (wide.value) load()
}

// 실패한 곳에서 다시 시도한다 (WP-12b AC22): 이미 보인 활동이 있으면 "더 보기"(같은 다음 쪽), 없으면 처음부터
function retry() {
  if (list.items.value.length > 0) list.more()
  else load()
}

const feedProps = computed(() => ({
  items: visibleItems.value,
  now: now.value,
  loading: loading.value,
  error: list.error.value ? errorMessage(list.error.value) : '',
  empty: list.total.value === 0,
  hasMore: list.hasMore.value,
  followingCount: followingCount.value,
  peopleTo: wide.value ? null : peopleTo.value,
}))
</script>

<template>
  <section class="flex min-w-0 flex-col gap-4 pt-6 pb-8 sm:gap-5 sm:pt-7">
    <div>
      <h1 class="m-0 text-xl font-black sm:text-2xl">함께 배우는 사람들</h1>
      <p class="m-0 mt-1 text-text-muted">내가 팔로우한 사람들이 무엇을 배우고 있는지 보여요.</p>
    </div>

    <div
      v-if="wide"
      class="grid min-w-0 grid-cols-[minmax(0,1.3fr)_minmax(0,1fr)] items-start gap-5"
      data-layout="wide"
    >
      <section class="min-w-0 rounded-md bg-surface p-7" aria-labelledby="feed-following">
        <h2 id="feed-following" class="m-0 mb-3 text-lg font-bold">팔로우 중 소식</h2>
        <FeedList v-bind="feedProps" @retry="retry" @more="list.more()" />
      </section>
      <PeopleView embedded @follow-change="onFollowChange" />
    </div>

    <BaseTabs v-else v-model="tab" :items="TABS" label="소식 보기">
      <template #following>
        <div class="rounded-md bg-surface p-5 sm:p-7">
          <FeedList v-bind="feedProps" @retry="retry" @more="list.more()" />
        </div>
      </template>
      <template #people>
        <PeopleView embedded />
      </template>
    </BaseTabs>
  </section>
</template>
