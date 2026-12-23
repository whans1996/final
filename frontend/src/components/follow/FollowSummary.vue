<script setup>
// SC-18 프로필 닉네임 아래 "팔로워 N"·"팔로잉 N" 버튼(누르면 목록)과 팔로우 버튼 (F-04 AC9, UX-17 AC38).
// 응답을 받은 뒤에 버튼·숫자를 바꾸고 결과를 글자로 알린다 (요청 중 비활성). 비로그인은 요청 없이 로그인 화면으로 보낸다.
// 상태 조회·요청이 실패해도 프로필은 그대로 두고 이 영역에만 서버 message를 보인다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { fetchFollowStatus, follow, unfollow } from '@/api/follows'
import { errorMessage } from '@/api/http'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FollowButton from '@/components/follow/FollowButton.vue'
import { useAuthStore } from '@/stores/auth'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  userId: { type: Number, required: true },
  isMe: { type: Boolean, default: false },
  nickname: { type: String, default: '' },
})

const auth = useAuthStore()
const router = useRouter()

const status = ref(null)
const loadError = ref('')
const pending = ref(false)
const actionError = ref('')
/** 방금 한 일: '' | 'followed' | 'unfollowed' */
const done = ref('')
const who = computed(() => (props.nickname ? `${props.nickname}님` : ''))

// userId를 빠르게 바꾸거나 컴포넌트가 사라지면 늦게 도착한 이전 요청의 응답은 버린다 (V-4)
const latest = useLatestRequest()
const action = useLatestRequest()

async function load() {
  const request = latest.begin()
  // 앞 회원에게 보낸 팔로우 요청이 새 회원의 버튼을 막거나 바꾸지 않게 한다
  action.invalidate()
  pending.value = false
  status.value = null
  loadError.value = ''
  actionError.value = ''
  done.value = ''
  try {
    const result = await fetchFollowStatus(props.userId)
    if (request.isCurrent()) status.value = result
  } catch (e) {
    if (request.isCurrent()) loadError.value = errorMessage(e)
  }
}

async function toggle() {
  if (!auth.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: `/users/${props.userId}` } })
    return
  }
  const request = action.begin()
  const removing = status.value.following
  pending.value = true
  actionError.value = ''
  done.value = ''
  try {
    const result = await (removing ? unfollow(props.userId) : follow(props.userId))
    if (!request.isCurrent()) return
    status.value = result
    done.value = removing ? 'unfollowed' : 'followed'
  } catch (e) {
    if (request.isCurrent()) actionError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) pending.value = false
  }
}

// 로그인이 뒤늦게 복원되면 내가 팔로우 중인지가 달라지므로 다시 부른다
watch([() => props.userId, () => auth.isLoggedIn], load, { immediate: true })
</script>

<template>
  <div class="mt-2 flex flex-col items-start gap-2" data-section="follow">
    <div v-if="loadError" class="flex flex-wrap items-center gap-3">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton size="sm" variant="secondary" data-action="retry-follow" @click="load">
        다시 시도
      </BaseButton>
    </div>
    <template v-else-if="status">
      <div class="flex flex-wrap items-center gap-2">
        <BaseButton
          size="sm"
          variant="secondary"
          class="text-base!"
          :to="{ path: `/users/${userId}/follows`, query: { tab: 'followers' } }"
          data-link="followers"
          >팔로워 <b class="font-num">{{ status.followerCount }}</b></BaseButton
        >
        <BaseButton
          size="sm"
          variant="secondary"
          class="text-base!"
          :to="{ path: `/users/${userId}/follows`, query: { tab: 'followings' } }"
          data-link="followings"
          >팔로잉 <b class="font-num">{{ status.followingCount }}</b></BaseButton
        >
        <template v-if="!isMe">
          <FollowButton
            primary
            :following="status.following"
            :pending="pending"
            data-action="follow"
            @click="toggle"
          />
          <BaseBadge v-if="status.following" tone="info" data-role="following">팔로우 중</BaseBadge>
        </template>
      </div>
      <p v-if="actionError" class="m-0 text-danger" role="alert">{{ actionError }}</p>
      <p v-if="done === 'followed'" class="m-0" role="status" data-message="follow">
        {{ who ? `${who}을 팔로우했어요.` : '팔로우했어요.' }}
        <RouterLink to="/feed" class="font-semibold">소식에서 활동 보기</RouterLink>
      </p>
      <p v-else-if="done === 'unfollowed'" class="m-0" role="status" data-message="follow">
        {{ who ? `${who} 팔로우를 취소했어요.` : '팔로우를 취소했어요.' }}
      </p>
    </template>
  </div>
</template>
