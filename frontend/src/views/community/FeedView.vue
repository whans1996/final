<script setup>
// SC-17 활동 피드 (F-04 AC11). 로그인 필요. 팔로우한 사람의 활동을 20개씩 "더 보기"로 붙인다 (이미 보인 활동 id는 거름).
// 빈 피드면 내 팔로잉 수(AC4)로 "팔로우한 사람이 없음"과 "새 활동 없음"을 나눈다.
// NU-1h AC-H1 (시안 Q-Social 피드): 제목 + 리드 한 줄, 머리 글자를 잇는 세로 시간 줄 위에 활동 카드.
// 연출(이 화면 하나): 목록이 화면에 들어오면 시간 줄을 위에서 아래로 한 번 그린다 (vn-draw). 동작 줄이기면 다 그린 채로 보인다.
// NU-3 AC11: 탭 2개 "팔로우 중 소식"(기본)·"사람 찾기"(?tab=people, PeopleView를 embedded로 품고 검색어 ?q=도 그대로).
// 탭 쿼리 동기화는 ProjectInterviewView와 같고 바꾸면 기록에 남긴다(push). 소식은 그 탭을 열 때마다 부른다.
// 소식이 비면 빈 상태에 "사람 찾기" 탭으로 가는 버튼을 둔다. 옛 주소 /people은 라우터가 이 탭으로 보낸다 (AC10).
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { FEED_PAGE_SIZE, fetchFeed } from '@/api/feed'
import { fetchFollowStatus } from '@/api/follows'
import { errorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { useMoreList } from '@/composables/useMoreList'
import { isKnownFeedType } from '@/components/feed/feedTypes'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import RowList from '@/components/common/RowList.vue'
import FeedItem from '@/components/feed/FeedItem.vue'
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
watch(
  tab,
  (value) => {
    if (value !== 'following') return
    load()
  },
  { immediate: true },
)

// 시간 줄: 목록이 화면에 들어오면 한 번 그린다 (화면보다 긴 목록이라 threshold 0)
const timeline = ref(null)
const { inView } = useInView(timeline, { threshold: 0 })
const reduced = useReducedMotion()
const drawn = ref(false)
watch(inView, (value) => value && (drawn.value = true), { immediate: true })
const lineStyle = computed(() => {
  if (reduced.value) return { strokeDasharray: 1, strokeDashoffset: 0 }
  if (!drawn.value) return { strokeDasharray: 1, strokeDashoffset: 1 }
  return {
    strokeDasharray: 1,
    strokeDashoffset: 0,
    animation: 'vn-draw 1400ms var(--vn-ease) both',
  }
})

// 실패한 곳에서 다시 시도한다 (WP-12b AC22): 이미 보인 활동이 있으면 "더 보기"(같은 다음 쪽), 없으면 처음부터
function retry() {
  if (list.items.value.length > 0) list.more()
  else load()
}
</script>

<template>
  <section class="mx-auto max-w-[820px] py-8">
    <div class="mt-2 mb-4">
      <!-- UX-1 (AU-1 AC58): 묶음 탭·메뉴와 같은 이름 "소식" -->
      <h1 class="m-0 text-2xl font-black tracking-[-0.02em]">소식</h1>
      <p class="mt-2 max-w-[68ch] text-text-muted">
        내가 팔로우한 사람들이 무엇을 배우고 있는지 보여요.
      </p>
    </div>

    <BaseTabs v-model="tab" :items="TABS" label="소식 보기">
      <template #following>
        <div v-if="visibleItems.length" ref="timeline" class="relative">
          <!-- 머리 글자 가운데(22px)를 잇는 시간 줄. 장식이라 aria-hidden -->
          <svg
            class="absolute top-[22px] bottom-[22px] left-[21px] h-[calc(100%-44px)] w-0.5 overflow-visible"
            viewBox="0 0 2 100"
            preserveAspectRatio="none"
            aria-hidden="true"
            focusable="false"
          >
            <line
              data-role="timeline"
              x1="1"
              y1="0"
              x2="1"
              y2="100"
              pathLength="1"
              class="stroke-primary"
              stroke-width="2"
              stroke-opacity="0.55"
              vector-effect="non-scaling-stroke"
              :style="lineStyle"
            />
          </svg>
          <ul class="m-0 flex list-none flex-col gap-3.5 p-0">
            <FeedItem v-for="item in visibleItems" :key="item.id" :item="item" :now="now" />
          </ul>
        </div>

        <p v-if="loading" class="text-text-muted">불러오는 중…</p>
        <RowList
          framed
          v-else-if="list.error.value"
          :error="errorMessage(list.error.value)"
          class="mt-2"
          @retry="retry"
        />
        <template v-else-if="list.total.value === 0">
          <EmptyState v-if="followingCount === 0" message="아직 팔로우한 사람이 없어요">
            <template #action>
              <BaseButton :to="peopleTo" variant="secondary" size="sm" data-action="find-people"
                >사람 찾기</BaseButton
              >
              <RouterLink to="/community" data-action="browse-community"
                >커뮤니티 둘러보기</RouterLink
              >
            </template>
          </EmptyState>
          <EmptyState v-else message="새 활동이 없어요">
            <template #action>
              <BaseButton :to="peopleTo" variant="secondary" size="sm" data-action="find-people"
                >사람 찾기</BaseButton
              >
            </template>
          </EmptyState>
        </template>

        <div
          v-if="list.hasMore.value && !loading && !list.error.value"
          class="mt-4 flex justify-center"
        >
          <BaseButton variant="secondary" data-action="more" @click="list.more()"
            >더 보기</BaseButton
          >
        </div>
      </template>
      <template #people>
        <PeopleView embedded />
      </template>
    </BaseTabs>
  </section>
</template>
