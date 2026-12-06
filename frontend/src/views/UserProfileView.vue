<script setup>
// SC-18 프로필 (F-03 AC9, F-12 찜한 카드 절 AC15, F-04 팔로우 영역 AC9). 누구나 볼 수 있다. 참여 챌린지 절은 F-25 AC15.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchUser, fetchUserStats } from '@/api/users'
import { errorCode, errorMessage } from '@/api/http'
import { LEVELS } from '@/utils/authValidation'
import BaseBadge from '@/components/common/BaseBadge.vue'
import UserWishes from '@/components/concept/UserWishes.vue'
import FollowSummary from '@/components/follow/FollowSummary.vue'
import UserChallenges from '@/components/challenge/UserChallenges.vue'
import UserPublicAnalyses from '@/components/user/UserPublicAnalyses.vue'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { usePageTitle } from '@/composables/usePageTitle'

const route = useRoute()
const auth = useAuthStore()

const profile = ref(null)
usePageTitle(() => profile.value?.nickname) // WP-12b AC14 탭 제목
const stats = ref(null)
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')

const userId = computed(() => Number(route.params.id))
const isMe = computed(() => auth.user?.id === userId.value)
const levelLabel = computed(() => LEVELS.find((l) => l.value === profile.value?.level)?.label ?? '')
const joinedAt = computed(() => formatDate(profile.value?.createdAt))
const accuracy = computed(() =>
  stats.value?.quizAccuracy == null ? '-' : `${stats.value.quizAccuracy}%`,
)

/** '2026-11-18T10:30:00+09:00' → '2026.11.18' (서버 서울 날짜) */
function formatDate(value) {
  return value ? value.slice(0, 10).replaceAll('-', '.') : ''
}

// 늦게 도착한 이전 요청의 응답은 버린다 (A→B→A처럼 같은 id로 돌아와도 구분된다). 화면을 떠나도 버린다 (V-4)
const latest = useLatestRequest()

async function load(id) {
  // 프로필이 아닌 주소로 나가는 중이면 params.id가 없어 NaN이 된다
  if (!Number.isInteger(id)) return
  const request = latest.begin()
  loading.value = true
  notFound.value = false
  loadError.value = ''
  profile.value = null
  stats.value = null
  try {
    const [user, userStats] = await Promise.all([fetchUser(id), fetchUserStats(id)])
    if (!request.isCurrent()) return
    profile.value = user
    stats.value = userStats
  } catch (error) {
    if (!request.isCurrent()) return
    if (errorCode(error) === 'USER_404') notFound.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(userId, load, { immediate: true })
</script>

<template>
  <section class="mx-auto max-w-[720px] py-8">
    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <p v-else-if="notFound" class="text-text-muted">탈퇴했거나 없는 사용자입니다.</p>
    <p v-else-if="loadError" class="text-danger" role="alert">{{ loadError }}</p>

    <template v-else-if="profile">
      <header class="flex flex-col gap-2 border-b border-border pb-6" data-section="profile-head">
        <div class="flex flex-wrap items-center gap-3">
          <h1 class="m-0">{{ profile.nickname }}</h1>
          <BaseBadge tone="primary">{{ levelLabel }}</BaseBadge>
        </div>
        <FollowSummary :user-id="userId" :is-me="isMe" />
        <p class="m-0 text-text-muted">{{ joinedAt }} 가입</p>
        <p v-if="profile.bio" class="m-0 whitespace-pre-wrap">{{ profile.bio }}</p>
        <RouterLink v-if="isMe" :to="{ name: 'my-settings' }" class="self-start">
          정보 수정
        </RouterLink>
      </header>

      <h2 class="mt-6 text-lg">학습 통계</h2>
      <!-- 480px는 이전 전 @media(max-width:480px) 배치를 그대로 지키려고 남긴 임의 브레이크포인트다 (sm: 640이면 480~640px 배치가 바뀜, CD-1b) -->
      <ul class="mt-3 mb-0 grid list-none grid-cols-1 gap-3 p-0 min-[480px]:grid-cols-3">
        <li
          data-stat="analysisCount"
          class="flex flex-col gap-1 rounded-sm border border-border bg-surface p-4"
        >
          <strong class="text-xl">{{ stats.analysisCount }}</strong>
          <span class="text-sm text-text-muted">완료한 분석</span>
        </li>
        <li
          data-stat="learnedConceptCount"
          class="flex flex-col gap-1 rounded-sm border border-border bg-surface p-4"
        >
          <strong class="text-xl">{{ stats.learnedConceptCount }}</strong>
          <span class="text-sm text-text-muted">학습한 카드</span>
        </li>
        <li
          data-stat="quizAccuracy"
          class="flex flex-col gap-1 rounded-sm border border-border bg-surface p-4"
        >
          <strong class="text-xl">{{ accuracy }}</strong>
          <span class="text-sm text-text-muted">퀴즈 정답률</span>
        </li>
      </ul>

      <UserPublicAnalyses :user-id="userId" :is-me="isMe" />
      <UserWishes :user-id="userId" :is-me="isMe" />
      <UserChallenges :user-id="userId" :is-me="isMe" />
    </template>
  </section>
</template>
