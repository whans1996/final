<script setup>
// SC-18 프로필 닉네임 아래 "팔로워 N · 팔로잉 N"과 팔로우 버튼 (F-04 AC9).
// 응답을 받은 뒤에 버튼·숫자를 바꾼다 (요청 중 비활성). 비로그인은 요청 없이 로그인 화면으로 보낸다.
// 상태 조회·요청이 실패해도 프로필은 그대로 두고 이 영역에만 서버 message를 보인다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { fetchFollowStatus, follow, unfollow } from '@/api/follows'
import { errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import { useAuthStore } from '@/stores/auth'
import { useLatestRequest } from '@/composables/useLatestRequest'

const props = defineProps({
  userId: { type: Number, required: true },
  isMe: { type: Boolean, default: false },
})

const auth = useAuthStore()
const router = useRouter()

const status = ref(null)
const loadError = ref('')
const pending = ref(false)
const actionError = ref('')
const hovering = ref(false)

const label = computed(() => {
  if (!status.value?.following) return '팔로우'
  return hovering.value ? '언팔로우' : '팔로잉'
})

// userId를 빠르게 바꾸거나 컴포넌트가 사라지면 늦게 도착한 이전 요청의 응답은 버린다 (V-4)
const latest = useLatestRequest()

async function load(id) {
  const request = latest.begin()
  status.value = null
  loadError.value = ''
  actionError.value = ''
  hovering.value = false
  try {
    const result = await fetchFollowStatus(id)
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
  const id = props.userId
  pending.value = true
  actionError.value = ''
  try {
    const result = status.value.following ? await unfollow(id) : await follow(id)
    if (id === props.userId) {
      status.value = result
      // 누를 때 마우스가 버튼 위에 있으므로, 팔로우 직후에는 "언팔로우"가 아니라 "팔로잉"을 보인다
      hovering.value = false
    }
  } catch (e) {
    if (id === props.userId) actionError.value = errorMessage(e)
  } finally {
    pending.value = false
  }
}

watch(() => props.userId, load, { immediate: true })
</script>

<template>
  <!-- 480px는 이전 전 @media(max-width:480px) 배치를 그대로 지키려고 남긴 임의 브레이크포인트다 (sm: 640이면 480~640px 배치가 바뀜, CD-1b) -->
  <div
    class="flex flex-col flex-wrap items-start gap-3 min-[480px]:flex-row min-[480px]:items-center"
    data-section="follow"
  >
    <p v-if="loadError" class="m-0 text-danger" role="alert">{{ loadError }}</p>
    <template v-else-if="status">
      <!-- NU-1h AC-H1 (시안 Q-Social 프로필): 잉크 글자 링크 + 굵은 숫자, 44px 누를 자리 -->
      <p class="m-0 flex flex-wrap items-center gap-2.5">
        <RouterLink
          :to="{ path: `/users/${userId}/follows`, query: { tab: 'followers' } }"
          class="inline-flex min-h-11 items-center gap-1 text-text no-underline hover:underline"
          data-link="followers"
          >팔로워 <b class="font-num">{{ status.followerCount }}</b></RouterLink
        >
        <span aria-hidden="true">·</span>
        <RouterLink
          :to="{ path: `/users/${userId}/follows`, query: { tab: 'followings' } }"
          class="inline-flex min-h-11 items-center gap-1 text-text no-underline hover:underline"
          data-link="followings"
          >팔로잉 <b class="font-num">{{ status.followingCount }}</b></RouterLink
        >
      </p>
      <div v-if="!isMe" class="flex flex-wrap items-center gap-2">
        <BaseButton
          size="sm"
          :variant="status.following ? 'secondary' : 'primary'"
          class="min-w-[6.5em]"
          :class="{
            'hover:border-danger hover:text-danger focus-visible:text-danger': status.following,
          }"
          :disabled="pending"
          :aria-pressed="status.following ? 'true' : 'false'"
          data-action="follow"
          @click="toggle"
          @mouseenter="hovering = true"
          @mouseleave="hovering = false"
          @focus="hovering = true"
          @blur="hovering = false"
        >
          {{ label }}
        </BaseButton>
        <span v-if="actionError" class="m-0 text-danger" role="alert">{{ actionError }}</span>
      </div>
    </template>
  </div>
</template>
