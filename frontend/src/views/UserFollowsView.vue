<script setup>
// SC-18 팔로우 목록 (F-04 AC10). 누구나 볼 수 있다. 탭은 ?tab=followers|followings와 맞추고 잘못된 값이면 followers.
// UX-17 AC38: 줄마다 팔로우·취소 버튼이 있다. 내 팔로잉 목록에서 취소하면 줄이 사라지고 "되돌리기"를 둔다(확인 창 없음).
// 그 밖의 목록(내 팔로워·남의 목록)에서는 줄을 남긴 채 버튼만 바뀐다.
import { computed, nextTick, reactive, ref, useTemplateRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchUser } from '@/api/users'
import {
  FOLLOW_PAGE_SIZE,
  fetchFollowStatus,
  fetchFollowers,
  fetchFollowings,
  follow,
  unfollow,
} from '@/api/follows'
import { errorCode, errorMessage } from '@/api/http'
import { useMoreList } from '@/composables/useMoreList'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAuthStore } from '@/stores/auth'
import BackLink from '@/components/common/BackLink.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import RowList from '@/components/common/RowList.vue'
import FollowUserItem from '@/components/follow/FollowUserItem.vue'

const TABS = [
  {
    value: 'followers',
    label: '팔로워',
    attrs: { 'data-tab': 'followers' },
    countKey: 'followerCount',
    empty: '아직 팔로워가 없어요.',
  },
  {
    value: 'followings',
    label: '팔로잉',
    attrs: { 'data-tab': 'followings' },
    countKey: 'followingCount',
    empty: '아직 팔로우한 사람이 없어요.',
  },
]
const PEOPLE = { path: '/feed', query: { tab: 'people' } }

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const userId = computed(() => Number(route.params.id))
const isMe = computed(() => auth.user?.id === userId.value)
const tab = computed(() => TABS.find((t) => t.value === route.query.tab) ?? TABS[0])
const tabModel = computed({
  get: () => tab.value.value,
  set: (value) => {
    if (value !== tab.value.value) router.replace({ query: { ...route.query, tab: value } })
  },
})
/** 취소하면 줄을 지우는 목록: 내가 팔로우한 사람들 */
const mine = computed(() => isMe.value && tab.value.value === 'followings')

const nickname = ref('')
const status = ref(null)
const headError = ref(null)

// 내 팔로잉에서 줄을 지우면 서버 목록도 그만큼 앞으로 당겨져, 다음 쪽만 부르면 당겨진 사람을 건너뛴다.
// 지운 수만큼 앞쪽 쪽도 함께 부른다 (겹친 사람은 useMoreList가 거른다)
let removedSinceLoad = 0

async function fetchPage(page) {
  const fetchOne = tab.value.value === 'followings' ? fetchFollowings : fetchFollowers
  const id = userId.value
  const removed = removedSinceLoad
  const back = Math.min(page - 1, Math.ceil(removed / FOLLOW_PAGE_SIZE))
  const pages = Array.from({ length: back + 1 }, (_, i) => page - back + i)
  const results = await Promise.all(pages.map((p) => fetchOne(id, p)))
  removedSinceLoad = Math.max(0, removedSinceLoad - removed)
  return { items: results.flatMap((r) => r.items), total: results.at(-1).total }
}

const list = useMoreList(fetchPage, FOLLOW_PAGE_SIZE)
const { items, total, loading, hasMore } = list

// 머리(닉네임·수) 요청이나 목록 요청 중 하나라도 USER_404면 탈퇴·없는 사용자로 본다
const notFound = computed(
  () => errorCode(headError.value) === 'USER_404' || errorCode(list.error.value) === 'USER_404',
)
const errorText = computed(() => {
  const error = list.error.value ?? headError.value
  return error ? errorMessage(error) : ''
})
const title = computed(() => {
  if (isMe.value) return '내 팔로우'
  return nickname.value ? `${nickname.value}님의 팔로우` : '팔로우'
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

function loadList() {
  removedSinceLoad = 0
  return list.reset()
}

/** 실패한 것만 다시 부른다. 이미 보인 사람이 있으면 이어서 */
function retry() {
  if (headError.value) loadHead(userId.value)
  if (!list.error.value) return
  if (items.value.length) list.more()
  else loadList()
}

// ── 팔로우·취소 ──
const pendingIds = reactive(new Set())
/** 실패한 줄 { id, text } */
const rowError = ref(null)
/** 방금 한 일 { user, following, undo } */
const done = ref(null)
const doneEl = useTemplateRef('doneEl')

function clearNotices() {
  rowError.value = null
  done.value = null
}

async function toggle(user, following = !user.following) {
  if (!auth.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  const place = `${userId.value}:${tab.value.value}`
  pendingIds.add(user.id)
  clearNotices()
  try {
    await (following ? follow(user.id) : unfollow(user.id))
    if (!Number.isInteger(userId.value)) return
    // 기다리는 동안 탭이나 회원을 바꿨으면 지금 화면을 다시 부른다 (바뀌기 전 값을 받았을 수 있다)
    if (place !== `${userId.value}:${tab.value.value}`) {
      loadHead(userId.value)
      loadList()
      return
    }
    await applyChange({ ...user, following })
  } catch (e) {
    const what = following ? '팔로우' : '팔로우 취소'
    rowError.value = { id: user.id, text: `${what}하지 못했어요. ${errorMessage(e)}` }
  } finally {
    pendingIds.delete(user.id)
  }
}

async function applyChange(user) {
  // 수가 바뀌는 것은 내 팔로잉뿐이다 (남의 목록의 수는 그 사람 것)
  if (isMe.value && status.value) {
    const followingCount = Math.max(0, status.value.followingCount + (user.following ? 1 : -1))
    status.value = { ...status.value, followingCount }
  }
  const shown = items.value.some((u) => u.id === user.id)
  if (!mine.value || (shown && user.following)) {
    items.value = items.value.map((u) => (u.id === user.id ? user : u))
  } else if (user.following) {
    // 되돌리기: 서버에서도 가장 최근 팔로우라 맨 위다
    items.value = [user, ...items.value]
    total.value += 1
    removedSinceLoad = Math.max(0, removedSinceLoad - 1)
  } else {
    items.value = items.value.filter((u) => u.id !== user.id)
    total.value = Math.max(0, total.value - 1)
    removedSinceLoad += 1
  }
  done.value = { user, following: user.following, undo: mine.value && !user.following }
  if (mine.value && items.value.length === 0 && total.value > 0) list.more()
  // 누른 버튼이 사라졌으므로 포커스를 결과 글로 옮긴다
  if (mine.value) {
    await nextTick()
    doneEl.value?.focus()
  }
}

watch(
  [userId, () => auth.user?.id],
  ([id]) => {
    // 프로필이 아닌 주소로 나가는 중이면 params.id가 없어 NaN이 된다
    if (Number.isInteger(id)) loadHead(id)
  },
  { immediate: true },
)
watch(
  [userId, () => tab.value.value, () => auth.user?.id],
  ([id]) => {
    if (!Number.isInteger(id)) return
    clearNotices()
    loadList()
  },
  { immediate: true },
)
</script>

<template>
  <section class="flex min-w-0 flex-col gap-4 pt-4 pb-8 sm:pt-5">
    <BackLink v-if="!notFound" class="-mb-3" :to="`/users/${userId}`" data-link="profile"
      >프로필로</BackLink
    >

    <div v-if="notFound" class="flex flex-col items-start gap-4 rounded-md bg-surface p-5 sm:p-7">
      <p class="m-0 text-lg font-bold">탈퇴했거나 없는 사용자예요.</p>
      <BaseButton variant="secondary" :to="PEOPLE" data-action="find-people">사람 찾기</BaseButton>
    </div>
    <template v-else>
      <div>
        <h1 class="m-0 text-xl font-black sm:text-2xl wrap-anywhere">{{ title }}</h1>
        <p v-if="mine" class="m-0 mt-1 text-text-muted">
          팔로우를 취소하면 그 사람의 활동이 소식에 더 나오지 않아요.
        </p>
      </div>

      <BaseTabs v-model="tabModel" :items="TABS" label="팔로우">
        <template #trigger="{ item }"
          >{{ item.label
          }}<span v-if="status" class="font-num">{{ ` ${status[item.countKey]}` }}</span></template
        >
        <template v-for="t in TABS" :key="t.value" #[t.value]>
          <div class="flex flex-col gap-4">
            <p
              v-if="done"
              ref="doneEl"
              tabindex="-1"
              role="status"
              class="m-0 flex flex-wrap items-center gap-x-4 gap-y-2 rounded-sm bg-surface px-5 py-3 outline-none"
              data-message="follow"
            >
              {{
                done.following
                  ? `${done.user.nickname}님을 팔로우했어요.`
                  : `${done.user.nickname}님 팔로우를 취소했어요.`
              }}
              <BaseButton
                v-if="done.undo"
                size="sm"
                variant="secondary"
                class="text-base!"
                data-action="undo-unfollow"
                @click="toggle(done.user, true)"
                >되돌리기</BaseButton
              >
            </p>
            <p
              v-if="rowError && !items.some((u) => u.id === rowError.id)"
              class="m-0 text-danger"
              role="alert"
            >
              {{ rowError.text }}
            </p>

            <RowList
              v-if="items.length || loading || errorText"
              framed
              :loading="loading && !items.length"
              :error="items.length ? '' : errorText"
              @retry="retry"
            >
              <FollowUserItem
                v-for="user in items"
                :key="user.id"
                :user="user"
                :is-self="user.id === auth.user?.id"
                :pending="pendingIds.has(user.id) || loading"
                :error="rowError?.id === user.id ? rowError.text : ''"
                @toggle="toggle"
              />
            </RowList>
            <EmptyState v-else class="mt-0!" :message="t.empty" data-empty>
              <template v-if="isMe" #action>
                <BaseButton :to="PEOPLE" data-action="find-people">사람 찾기</BaseButton>
              </template>
            </EmptyState>

            <!-- 이미 보인 사람이 있는데 이어 부르기나 머리가 실패한 경우 -->
            <RowList v-if="items.length && errorText" :error="errorText" @retry="retry" />
            <div v-else-if="hasMore && items.length" class="flex justify-center">
              <BaseButton
                variant="secondary"
                data-action="more"
                :loading="loading"
                :disabled="pendingIds.size > 0"
                loading-label="불러오는 중…"
                @click="list.more()"
                >더 보기</BaseButton
              >
            </div>
          </div>
        </template>
      </BaseTabs>
    </template>
  </section>
</template>
