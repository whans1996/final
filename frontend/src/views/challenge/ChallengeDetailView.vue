<script setup>
// SC-13 챌린지 상세 (F-25 AC13). 누구나 볼 수 있다. 참여·취소 버튼은 ChallengeJoinPanel이 맡고, 결과로 참여자 수·달성도를 바꾼다.
// D-n은 서울 오늘 기준이다: 진행 중은 종료일까지, 예정은 시작일까지, 종료는 없다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import { fetchChallenge } from '@/api/challenges'
import { errorCode, errorMessage } from '@/api/http'
import ChallengeJoinPanel from '@/components/challenge/ChallengeJoinPanel.vue'
import BaseBadge from '@/components/common/BaseBadge.vue'
import {
  goalCriterion,
  goalIcon,
  goalLabel,
  periodLabel,
  statusLabel,
} from '@/components/challenge/labels'
import { dDayLabel, todayInSeoul } from '@/utils/seoulDate'
import { useLatestRequest } from '@/composables/useLatestRequest'

const route = useRoute()

const challenge = ref(null)
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')

const challengeId = computed(() => Number(route.params.id))

const dDay = computed(() => {
  const c = challenge.value
  if (c?.status === 'ONGOING') return dDayLabel(todayInSeoul(), c.endDate)
  if (c?.status === 'UPCOMING') return dDayLabel(todayInSeoul(), c.startDate)
  return ''
})

// 상태 배지 색: 예정은 정보, 진행 중은 성공, 종료는 중립
const STATUS_TONES = { UPCOMING: 'info', ONGOING: 'success' }
const statusTone = computed(() => STATUS_TONES[challenge.value?.status] ?? 'neutral')

// 늦게 도착한 이전 요청의 응답은 버리고, 화면을 떠나면 진행 중 요청을 무효로 한다
const latest = useLatestRequest()

async function load(id) {
  // 상세가 아닌 주소로 나가는 중이면 params.id가 없어 NaN이 된다
  if (!Number.isInteger(id)) return
  const request = latest.begin()
  loading.value = true
  notFound.value = false
  loadError.value = ''
  challenge.value = null
  try {
    const result = await fetchChallenge(id)
    if (!request.isCurrent()) return
    challenge.value = result
  } catch (error) {
    if (!request.isCurrent()) return
    if (errorCode(error) === 'CHALLENGE_404') notFound.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

watch(challengeId, load, { immediate: true })

/** 참여·취소 응답(ParticipationResponse)을 반영한다 */
function applyParticipation({ participantCount, participation }) {
  challenge.value = { ...challenge.value, participantCount, participation }
}
</script>

<template>
  <section class="mx-auto flex max-w-[720px] flex-col gap-4 py-8">
    <!-- UC-5 U15: 목록으로 돌아가는 길, 오류면 다시 시도, 없으면 목록 링크 -->
    <RouterLink
      :to="{ name: 'challenge-list' }"
      class="self-start text-sm text-text-muted"
      data-action="back-to-challenges"
      >← 챌린지</RouterLink
    >
    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <div
      v-else-if="notFound"
      class="flex flex-col items-start gap-2"
      data-message="challenge-not-found"
    >
      <p class="m-0 text-text-muted">챌린지를 찾을 수 없습니다.</p>
      <BaseButton variant="secondary" size="sm" :to="{ name: 'challenge-list' }">
        챌린지 목록 보기
      </BaseButton>
    </div>
    <div v-else-if="loadError" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton
        variant="secondary"
        size="sm"
        data-action="retry-challenge"
        @click="load(challengeId)"
      >
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="challenge">
      <img
        v-if="challenge.imageUrl"
        class="block aspect-video w-full rounded-sm object-cover"
        :src="challenge.imageUrl"
        alt=""
      />
      <div
        v-else
        class="flex aspect-video w-full items-center justify-center rounded-sm bg-bg text-[4rem]"
        :data-thumb="challenge.goalType"
        aria-hidden="true"
      >
        {{ goalIcon(challenge.goalType) }}
      </div>

      <header class="flex flex-col items-start gap-2">
        <BaseBadge :tone="statusTone" data-field="status">{{
          statusLabel(challenge.status)
        }}</BaseBadge>
        <h1 class="wrap-anywhere">{{ challenge.title }}</h1>
      </header>

      <dl class="flex flex-col gap-2">
        <div class="flex gap-4">
          <dt class="w-12 shrink-0 text-text-muted">기간</dt>
          <dd class="flex flex-wrap gap-2">
            <span data-field="period">{{
              periodLabel(challenge.startDate, challenge.endDate)
            }}</span>
            <span v-if="dDay" class="font-bold text-primary" data-field="dday">{{ dDay }}</span>
          </dd>
        </div>
        <div class="flex gap-4">
          <dt class="w-12 shrink-0 text-text-muted">목표</dt>
          <dd class="flex flex-wrap gap-2" data-field="goal">
            {{ goalLabel(challenge.goalType, challenge.goalValue) }}
          </dd>
          <dd
            v-if="goalCriterion(challenge.goalType)"
            class="flex flex-wrap gap-2 text-sm text-text-muted"
            data-field="goal-criterion"
          >
            {{ goalCriterion(challenge.goalType) }}
          </dd>
        </div>
        <div class="flex gap-4">
          <dt class="w-12 shrink-0 text-text-muted">참여</dt>
          <dd class="flex flex-wrap gap-2" data-field="participants">
            참여자 {{ challenge.participantCount }}명
          </dd>
        </div>
      </dl>

      <ChallengeJoinPanel :challenge="challenge" @change="applyParticipation" />

      <!-- pre-wrap이라 템플릿 줄바꿈이 보이지 않게 v-text로 넣는다 -->
      <p
        v-if="challenge.description"
        class="border-t border-border pt-4 whitespace-pre-wrap wrap-anywhere"
        data-field="description"
        v-text="challenge.description"
      />
    </template>
  </section>
</template>
