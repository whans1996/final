<script setup>
// 함께하는 사람 한 행 (WP-13b AC19): 닉네임(프로필 링크)·수준·소개 한 줄·팔로워 수·팔로우 버튼, 추천이면 이유 한 줄.
// 팔로우·취소는 바로 바꾸고 기존 API를 부른다. 실패하면 되돌리고 행 안에 알린다.
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import RowItem from '@/components/common/RowItem.vue'
import { follow, unfollow } from '@/api/follows'
import { errorMessage } from '@/api/http'
import { LEVELS } from '@/utils/authValidation'

const props = defineProps({
  /** 검색 결과 또는 추천 항목 (reason·mutualCount·via가 있으면 추천) */
  person: { type: Object, required: true },
})

const following = ref(props.person.following)
const followerCount = ref(props.person.followerCount)
const pending = ref(false)
const error = ref('')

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
  const { reason: kind, via, mutualCount, followerCount: followers } = props.person
  // POPULAR는 팔로워 많은 순으로 빈자리를 채우므로 팔로워 0명도 온다. 그때는 이유를 적지 않는다 (ST-1)
  if (kind === 'POPULAR') return followers > 0 ? '팔로워가 많은 회원' : ''
  if (kind !== 'FOLLOWED_BY_FOLLOWING' || !via) return ''
  return mutualCount > 1
    ? `${via.nickname}님 외 ${mutualCount - 1}명이 팔로우해요`
    : `${via.nickname}님이 팔로우해요`
})

async function toggle() {
  if (pending.value) return
  const next = !following.value
  error.value = ''
  following.value = next
  pending.value = true
  try {
    const status = await (next ? follow(props.person.id) : unfollow(props.person.id))
    following.value = status.following
    followerCount.value = status.followerCount
  } catch (e) {
    following.value = !next
    error.value = `${next ? '팔로우' : '팔로우 취소'}하지 못했어요. ${errorMessage(e)}`
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <RowItem :data-person-id="person.id">
    <div class="flex items-center gap-3">
      <div class="min-w-0 flex-1">
        <p class="m-0 flex flex-wrap items-baseline gap-x-2">
          <RouterLink :to="`/users/${person.id}`" class="font-semibold text-text">
            {{ person.nickname }}
          </RouterLink>
          <span class="text-sm text-text-muted">{{ levelLabel }} · 팔로워 {{ followerCount }}</span>
        </p>
        <p v-if="person.bio" class="m-0 truncate text-sm text-text-muted">{{ person.bio }}</p>
        <p v-if="reason" class="m-0 text-xs text-text-muted" data-role="reason">{{ reason }}</p>
        <p v-if="error" class="m-0 text-sm text-danger" role="alert">{{ error }}</p>
      </div>
      <!-- 행마다 반복되는 버튼이라 검정(primary)을 쓰지 않는다. 팔로우는 테두리, 팔로잉은 테두리 없이 (ST-1) -->
      <BaseButton
        :variant="following ? 'ghost' : 'secondary'"
        size="sm"
        data-action="toggle-follow"
        :aria-pressed="following ? 'true' : 'false'"
        :disabled="pending"
        @click="toggle"
      >
        {{ following ? '팔로잉' : '팔로우' }}
      </BaseButton>
    </div>
  </RowItem>
</template>
