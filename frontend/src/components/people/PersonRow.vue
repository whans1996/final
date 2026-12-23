<script setup>
// 함께하는 사람 한 행 (WP-13b AC19): 닉네임(프로필 링크)·수준·소개 한 줄·팔로워 수·팔로우 버튼, 추천이면 이유 한 줄.
// 팔로우·취소는 바로 바꾸고 기존 API를 부른다. 실패하면 되돌리고 행 안에 알린다.
// NU-1h AC-H1 (시안 Q-Social 사람): 머리 글자 동그라미 · 닉네임·수준 칩·이유 · 팔로우 버튼.
// UX-17 AC38: 상태("팔로우 중" ✓)는 이름 줄에, 버튼은 누르면 일어나는 일("팔로우 취소")을 적는다. 결과도 글자로 알린다.
// 연출(이 화면 하나): 팔로우를 누르면 상태의 체크를 한 번 그린다 (vn-draw). 동작 줄이기면 체크가 바로 보인다.
import { computed, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { RouterLink } from 'vue-router'
import RowItem from '@/components/common/RowItem.vue'
import FollowButton from '@/components/follow/FollowButton.vue'
import { follow, unfollow } from '@/api/follows'
import { errorMessage } from '@/api/http'
import { LEVELS } from '@/utils/authValidation'

const props = defineProps({
  /** 검색 결과 또는 추천 항목 (reason·mutualCount·via가 있으면 추천) */
  person: { type: Object, required: true },
})

/** 팔로우 상태가 서버에서 바뀌었을 때 { id, following, followerCount } */
const emit = defineEmits(['change'])

const following = ref(props.person.following)
const followerCount = ref(props.person.followerCount)
const pending = ref(false)
const error = ref('')
const message = ref('')

watch(
  () => props.person,
  (person) => {
    following.value = person.following
    followerCount.value = person.followerCount
  },
)

const levelLabel = computed(
  () => LEVELS.find((l) => l.value === props.person.level)?.label ?? props.person.level,
)

const reason = computed(() => {
  const { reason: kind, via, mutualCount } = props.person
  // 내가 방금 한 팔로우는 빼고 센다
  const followers = props.person.followerCount - (props.person.following ? 1 : 0)
  // POPULAR는 팔로워 많은 순으로 빈자리를 채우므로 팔로워 0명도 온다. 그때는 이유를 적지 않는다 (ST-1)
  if (kind === 'POPULAR') return followers > 0 ? '팔로워가 많은 회원' : ''
  if (kind !== 'FOLLOWED_BY_FOLLOWING' || !via) return ''
  return mutualCount > 1
    ? `${via.nickname}님 외 ${mutualCount - 1}명이 팔로우해요`
    : `${via.nickname}님이 팔로우해요`
})

const initial = computed(() => ([...(props.person.nickname ?? '')][0] ?? '?').toUpperCase())

// 누를 때만 체크를 그린다 (처음 그릴 때 이미 팔로잉이면 다 그린 채로)
const reduced = useReducedMotion()
const checkPlays = ref(0)
const checkStyle = computed(() =>
  checkPlays.value && !reduced.value
    ? { strokeDasharray: 1, strokeDashoffset: 0, animation: 'vn-draw 450ms var(--vn-ease) both' }
    : { strokeDasharray: 1, strokeDashoffset: 0 },
)

async function toggle() {
  if (pending.value) return
  const next = !following.value
  if (next) checkPlays.value++
  error.value = ''
  message.value = ''
  following.value = next
  pending.value = true
  try {
    const status = await (next ? follow(props.person.id) : unfollow(props.person.id))
    following.value = status.following
    followerCount.value = status.followerCount
    message.value = status.following
      ? '팔로우했어요. 이제 소식에 활동이 보여요.'
      : '팔로우를 취소했어요.'
    emit('change', {
      id: props.person.id,
      following: status.following,
      followerCount: status.followerCount,
    })
  } catch (e) {
    following.value = !next
    error.value = `${next ? '팔로우' : '팔로우 취소'}하지 못했어요. ${errorMessage(e)}`
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <RowItem :data-person-id="person.id" class="px-0!">
    <div class="flex items-center gap-3.5">
      <span
        class="grid size-11 flex-none place-items-center rounded-full bg-primary-soft text-lg font-bold text-primary"
        aria-hidden="true"
        >{{ initial }}</span
      >
      <div class="min-w-0 flex-1">
        <p class="m-0 flex flex-wrap items-center gap-x-2 gap-y-1">
          <RouterLink
            :to="`/users/${person.id}`"
            class="font-bold text-text no-underline hover:underline"
          >
            {{ person.nickname }}
          </RouterLink>
          <span class="font-semibold">{{ levelLabel }}</span>
          <span class="text-text-muted"
            >팔로워 <span class="font-num">{{ followerCount }}</span></span
          >
          <span
            v-if="following"
            class="inline-flex items-center gap-1 font-semibold text-primary"
            data-role="following"
          >
            <svg
              class="size-4"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2.5"
              stroke-linecap="round"
              stroke-linejoin="round"
              aria-hidden="true"
              data-role="follow-check"
            >
              <path d="M20 6 9 17l-5-5" pathLength="1" :style="checkStyle" />
            </svg>
            팔로우 중
          </span>
        </p>
        <p v-if="person.bio" class="m-0 truncate text-text-muted">{{ person.bio }}</p>
        <p v-if="reason" class="m-0 text-text-muted" data-role="reason">{{ reason }}</p>
        <p v-if="message" class="m-0" role="status">{{ message }}</p>
        <p v-if="error" class="m-0 text-danger" role="alert">{{ error }}</p>
      </div>
      <!-- 행마다 반복되는 버튼이라 주황(primary)을 쓰지 않는다 (ST-1) -->
      <FollowButton
        :following="following"
        :nickname="person.nickname"
        :pending="pending"
        @click="toggle"
      />
    </div>
  </RowItem>
</template>
