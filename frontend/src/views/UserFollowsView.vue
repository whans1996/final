<script setup>
// SC-18 팔로우 목록 (F-04 AC10). 누구나 볼 수 있다. 탭은 ?tab=followers|followings와 맞추고 잘못된 값이면 followers.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ChevronLeft } from 'lucide-vue-next'
import { fetchUser } from '@/api/users'
import { FOLLOW_PAGE_SIZE, fetchFollowStatus, fetchFollowers, fetchFollowings } from '@/api/follows'
import { errorCode, errorMessage } from '@/api/http'
import { useMoreList } from '@/composables/useMoreList'
import BaseButton from '@/components/common/BaseButton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FollowUserItem from '@/components/follow/FollowUserItem.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'

const TABS = [
  {
    value: 'followers',
    label: '팔로워',
    countKey: 'followerCount',
    empty: '아직 팔로워가 없어요.',
  },
  {
    value: 'followings',
    label: '팔로잉',
    countKey: 'followingCount',
    empty: '아직 팔로우한 사람이 없어요.',
  },
]

const route = useRoute()
const router = useRouter()

const userId = computed(() => Number(route.params.id))
const tab = computed(() => TABS.find((t) => t.value === route.query.tab) ?? TABS[0])

const nickname = ref('')
const status = ref(null)
const headError = ref(null)

const list = useMoreList(
  (page) =>
    tab.value.value === 'followings'
      ? fetchFollowings(userId.value, page)
      : fetchFollowers(userId.value, page),
  FOLLOW_PAGE_SIZE,
)

// 머리(닉네임·수) 요청이나 목록 요청 중 하나라도 USER_404면 탈퇴·없는 사용자로 본다
const notFound = computed(
  () => errorCode(headError.value) === 'USER_404' || errorCode(list.error.value) === 'USER_404',
)
const errorText = computed(() => {
  const error = list.error.value ?? headError.value
  return error ? errorMessage(error) : ''
})

// 머리(닉네임·팔로우 수)는 목록과 따로 최신 요청만 반영한다. 화면을 떠나도 버린다 (V-4)
const head = useLatestRequest()

async function loadHead(id) {
  const request = head.begin()
  nickname.value = ''
  status.value = null
  headError.value = null
  try {
    const [user, followStatus] = await Promise.all([fetchUser(id), fetchFollowStatus(id)])
    if (!request.isCurrent()) return
    nickname.value = user.nickname
    status.value = followStatus
  } catch (e) {
    if (request.isCurrent()) headError.value = e
  }
}

function selectTab(value) {
  if (value !== tab.value.value) router.replace({ query: { ...route.query, tab: value } })
}

watch(
  userId,
  (id) => {
    // 프로필이 아닌 주소로 나가는 중이면 params.id가 없어 NaN이 된다
    if (Number.isInteger(id)) loadHead(id)
  },
  { immediate: true },
)
watch(
  () => [userId.value, tab.value.value],
  ([id]) => {
    if (Number.isInteger(id)) list.reset()
  },
  { immediate: true },
)
</script>

<template>
  <!-- NU-1h AC-H1 (시안 Q-Social 팔로우): 뒤로 링크, 제목, 굵은 밑줄 탭(수는 흐린 숫자), 사람 행. 연출 없음 -->
  <section class="mx-auto max-w-[820px] py-8">
    <RouterLink
      :to="`/users/${userId}`"
      class="inline-flex min-h-11 items-center gap-1 text-sm font-semibold text-text-muted no-underline hover:text-text"
      data-link="profile"
      ><ChevronLeft class="size-[18px]" aria-hidden="true" />프로필로</RouterLink
    >

    <p v-if="notFound" class="text-text-muted">탈퇴했거나 없는 사용자예요.</p>
    <template v-else>
      <h1 class="mt-2 mb-6 text-2xl font-black tracking-[-0.02em] wrap-anywhere">
        {{ nickname ? `${nickname}님의 팔로우` : '팔로우' }}
      </h1>

      <!-- BaseTabs(Reka)는 탭마다 패널을 두고 mousedown으로 바뀌어, 쿼리(tab)만 바꾸는 이 탭에는 토큰 클래스로 둔다 (CD-1b AC8) -->
      <div class="flex gap-0.5 border-b border-border" role="tablist" aria-label="팔로우">
        <button
          v-for="t in TABS"
          :key="t.value"
          type="button"
          role="tab"
          :aria-selected="t.value === tab.value ? 'true' : 'false'"
          :data-tab="t.value"
          class="-mb-px min-h-12 cursor-pointer border-0 border-b-3 border-solid border-transparent bg-transparent px-4 whitespace-nowrap text-text-muted hover:text-text focus-visible:outline-2 focus-visible:outline-primary aria-selected:border-primary aria-selected:font-bold aria-selected:text-text"
          @click="selectTab(t.value)"
        >
          {{ t.label
          }}<span v-if="status" class="font-num text-sm text-text-muted">{{
            ` ${status[t.countKey]}`
          }}</span>
        </button>
      </div>

      <ul v-if="list.items.value.length" class="m-0 list-none border-t border-border p-0">
        <FollowUserItem v-for="user in list.items.value" :key="user.id" :user="user" />
      </ul>

      <p v-if="list.loading.value" class="text-text-muted">불러오는 중…</p>
      <p v-else-if="errorText" class="text-danger" role="alert">{{ errorText }}</p>
      <EmptyState v-else-if="list.total.value === 0" :message="tab.empty" />

      <div v-if="list.hasMore.value && !list.loading.value" class="mt-4 flex justify-center">
        <BaseButton variant="secondary" data-action="more" @click="list.more()">더 보기</BaseButton>
      </div>
    </template>
  </section>
</template>
