<script setup>
// SC-18 프로필 (F-03 AC9, F-12 찜한 카드 절 AC15, F-04 팔로우 영역 AC9). 누구나 볼 수 있다. 참여 챌린지 절은 F-25 AC15.
// NU-1h AC-H1 (시안 Q-Social 프로필): 머리 카드(머리 글자·닉네임·수준·팔로우·가입일), 학습 통계 3칸, 공개 분석·찜한 카드·참여 챌린지.
// 연출: 없음 (UX-1, AU-1 AC55에서 학습 통계 칸 사이 길 잇기를 뺐다).
// 동작 줄이기면 이어진 채로 보인다. 칸은 떠오르지 않는다(금지 목록 fade-up).
import { formatDate } from '@/utils/dateFormat'
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchUser, fetchUserStats } from '@/api/users'
import { errorCode, errorMessage } from '@/api/http'
import { LEVELS } from '@/utils/authValidation'
import UserWishes from '@/components/concept/UserWishes.vue'
import BaseButton from '@/components/common/BaseButton.vue'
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
  <!-- UX-17 시안 Me: 한 줄 머리(얼굴·이름·소개 | 숫자 셋 | 정보 수정) 아래 공개 분석·찜한 카드·챌린지 세 판 -->
  <section class="flex min-w-0 flex-col gap-4 pt-6 pb-8 sm:gap-5 sm:pt-7">
    <p v-if="loading" class="m-0 text-text-muted">불러오는 중…</p>
    <!-- UX-17 AC38: 막다른 화면이 되지 않게 다시 시도와 사람 찾기로 가는 길을 둔다 -->
    <div
      v-else-if="notFound || loadError"
      class="flex flex-col items-start gap-4 rounded-md bg-surface p-5 sm:p-7"
      data-section="profile-problem"
    >
      <p v-if="notFound" class="m-0 text-lg font-bold">탈퇴했거나 없는 사용자예요.</p>
      <p v-else class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <div class="flex flex-wrap gap-3">
        <BaseButton v-if="!notFound" data-action="retry-profile" @click="load(userId)">
          다시 시도
        </BaseButton>
        <BaseButton
          variant="secondary"
          :to="{ path: '/feed', query: { tab: 'people' } }"
          data-action="find-people"
        >
          사람 찾기
        </BaseButton>
      </div>
    </div>

    <template v-else-if="profile">
      <header
        class="flex min-w-0 flex-wrap items-center gap-x-8 gap-y-5 rounded-md bg-surface p-5 sm:p-7"
        data-section="profile-head"
      >
        <div class="flex min-w-0 flex-[1_1_24rem] items-center gap-5 max-sm:items-start">
          <span
            class="grid size-16 flex-none place-items-center rounded-full bg-primary-soft text-2xl font-black text-primary sm:size-24 sm:text-3xl"
            aria-hidden="true"
            >{{ initial }}</span
          >
          <div class="flex min-w-0 flex-col gap-0.5">
            <h1 class="m-0 text-xl font-black wrap-anywhere sm:text-2xl">{{ profile.nickname }}</h1>
            <p v-if="profile.bio" class="m-0 whitespace-pre-wrap wrap-anywhere">
              {{ profile.bio }}
            </p>
            <p class="m-0 text-text-muted">{{ levelLabel }} · {{ joinedAt }} 가입</p>
            <FollowSummary :user-id="userId" :is-me="isMe" :nickname="profile.nickname" />
          </div>
        </div>
        <section aria-labelledby="profile-stats-h" class="max-sm:w-full">
          <h2 id="profile-stats-h" class="sr-only">학습 통계</h2>
          <!-- UX-1 (AU-1 AC55): 칸 사이 장식 선(길 잇기)은 뺐다. 숫자 3칸만 고르게 둔다 -->
          <dl class="m-0 grid grid-cols-3 gap-4 sm:gap-8" data-role="learning-stats">
            <div
              v-for="item in statItems"
              :key="item.label"
              class="flex flex-col-reverse items-center gap-1 text-center"
              v-bind="item.attrs"
            >
              <dt>{{ item.label }}</dt>
              <dd class="m-0 font-num text-xl leading-none font-black sm:text-2xl">
                {{ item.value ?? '-' }}
              </dd>
            </div>
          </dl>
        </section>
        <BaseButton
          v-if="isMe"
          variant="secondary"
          :to="{ name: 'my-settings' }"
          class="max-sm:w-full"
          >정보 수정</BaseButton
        >
      </header>

      <div class="grid min-w-0 items-start gap-4 sm:gap-5 lg:grid-cols-3">
        <UserPublicAnalyses :user-id="userId" :is-me="isMe" />
        <UserWishes :user-id="userId" :is-me="isMe" />
        <UserChallenges :user-id="userId" :is-me="isMe" />
      </div>
    </template>
  </section>
</template>
