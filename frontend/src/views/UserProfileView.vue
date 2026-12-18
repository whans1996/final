<script setup>
// SC-18 프로필 (F-03 AC9, F-12 찜한 카드 절 AC15, F-04 팔로우 영역 AC9). 누구나 볼 수 있다. 참여 챌린지 절은 F-25 AC15.
// NU-1h AC-H1 (시안 Q-Social 프로필): 머리 카드(머리 글자·닉네임·수준·팔로우·가입일), 학습 통계 3칸, 공개 분석·찜한 카드·참여 챌린지.
// 연출: 없음 (UX-1, AU-1 AC55에서 학습 통계 칸 사이 길 잇기를 뺐다).
// 동작 줄이기면 이어진 채로 보인다. 칸은 떠오르지 않는다(금지 목록 fade-up).
import { formatDate } from '@/utils/dateFormat'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchUser, fetchUserStats } from '@/api/users'
import { errorCode, errorMessage } from '@/api/http'
import { LEVELS } from '@/utils/authValidation'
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
const statItems = computed(() => [
  {
    label: '완료한 분석',
    value: stats.value?.analysisCount,
    attrs: { 'data-stat': 'analysisCount' },
  },
  {
    label: '학습한 카드',
    value: stats.value?.learnedConceptCount,
    attrs: { 'data-stat': 'learnedConceptCount' },
  },
  { label: '퀴즈 정답률', value: accuracy.value, attrs: { 'data-stat': 'quizAccuracy' } },
])

const initial = computed(() => ([...(profile.value?.nickname ?? '')][0] ?? '?').toUpperCase())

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
  <section class="mx-auto max-w-[1040px] py-8">
    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <p v-else-if="notFound" class="text-text-muted">탈퇴했거나 없는 사용자예요.</p>
    <p v-else-if="loadError" class="text-danger" role="alert">{{ loadError }}</p>

    <template v-else-if="profile">
      <header
        class="flex flex-col items-start gap-6 rounded-md border border-border bg-surface px-6 py-5 shadow-1 sm:flex-row sm:items-center"
        data-section="profile-head"
      >
        <span
          class="grid size-21 flex-none place-items-center rounded-full border border-border bg-surface-2 font-num text-2xl font-bold"
          aria-hidden="true"
          >{{ initial }}</span
        >
        <div class="flex min-w-0 flex-col gap-1.5">
          <div class="flex flex-wrap items-center gap-3">
            <h1 class="m-0 text-2xl font-black tracking-[-0.02em] wrap-anywhere">
              {{ profile.nickname }}
            </h1>
            <span
              class="inline-flex h-7 items-center rounded-full border border-primary px-2.5 text-xs leading-none font-bold text-primary"
              >{{ levelLabel }}</span
            >
          </div>
          <FollowSummary :user-id="userId" :is-me="isMe" />
          <p class="m-0 text-text-muted">{{ joinedAt }} 가입</p>
          <p v-if="profile.bio" class="m-0 whitespace-pre-wrap">{{ profile.bio }}</p>
          <RouterLink v-if="isMe" :to="{ name: 'my-settings' }" class="self-start">
            정보 수정
          </RouterLink>
        </div>
      </header>

      <section class="mt-10" aria-labelledby="profile-stats-h">
        <h2 id="profile-stats-h" class="mt-0 mb-3.5 text-xl font-bold tracking-[-0.02em]">
          학습 통계
        </h2>
        <!-- UX-1 (AU-1 AC55): 칸 사이 장식 선(길 잇기)은 뺐다. 숫자 3칸만 고르게 둔다 -->
        <dl class="m-0 grid grid-cols-3 gap-3 sm:gap-4" data-role="learning-stats">
          <div
            v-for="item in statItems"
            :key="item.label"
            class="flex flex-col-reverse items-center gap-0.5 rounded-md border border-border bg-surface px-3 py-5 text-center"
            v-bind="item.attrs"
          >
            <dt class="text-sm font-medium text-text-muted">{{ item.label }}</dt>
            <dd class="m-0 font-num text-xl leading-[1.1] font-bold text-primary sm:text-2xl">
              {{ item.value ?? '-' }}
            </dd>
          </div>
        </dl>
      </section>

      <UserPublicAnalyses :user-id="userId" :is-me="isMe" />
      <UserWishes :user-id="userId" :is-me="isMe" />
      <UserChallenges :user-id="userId" :is-me="isMe" />
    </template>
  </section>
</template>
