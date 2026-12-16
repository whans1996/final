<script setup>
// SC-13 챌린지 상세 (F-25 AC13). 누구나 볼 수 있다. 참여·취소 버튼은 ChallengeJoinPanel이 맡고, 결과로 참여자 수·달성도를 바꾼다.
// D-n은 서울 오늘 기준이다: 진행 중은 종료일까지, 예정은 시작일까지, 종료는 없다.
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import { fetchChallenge } from '@/api/challenges'
import { errorCode, errorMessage } from '@/api/http'
import ChallengeJoinPanel from '@/components/challenge/ChallengeJoinPanel.vue'
import { ChevronLeft } from 'lucide-vue-next'
import {
  goalCriterion,
  goalLabel,
  goalTypeLabel,
  periodLabel,
  statusLabel,
} from '@/components/challenge/labels'
import { goalTypeIcon } from '@/components/challenge/goalIcons'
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
  <!-- NU-1h AC-H1 (시안 Q-Social 챌린지 상세): 뒤로 링크, 큰 목표 칩 + 상태·제목, 사실 카드(기간·목표·참여 | 설명), 내 진행 길.
       연출은 진행 길 그리기 하나 (ChallengeProgressPath) -->
  <section class="mx-auto flex max-w-[1040px] flex-col gap-4 py-8">
    <!-- UC-5 U15: 목록으로 돌아가는 길, 오류면 다시 시도, 없으면 목록 링크 -->
    <RouterLink
      :to="{ name: 'challenge-list' }"
      class="inline-flex min-h-11 items-center gap-1 self-start text-sm font-semibold text-text-muted no-underline hover:text-text"
      data-action="back-to-challenges"
      ><ChevronLeft class="size-[18px]" aria-hidden="true" />챌린지</RouterLink
    >
    <p v-if="loading" class="text-text-muted">불러오는 중…</p>
    <div
      v-else-if="notFound"
      class="flex flex-col items-start gap-2"
      data-message="challenge-not-found"
    >
      <p class="m-0 text-text-muted">챌린지를 찾을 수 없어요.</p>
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
        class="block aspect-video w-full max-w-[720px] rounded-md object-cover"
        :src="challenge.imageUrl"
        alt=""
      />

      <header class="mt-1 mb-2 flex flex-wrap items-center gap-5">
        <span
          v-if="!challenge.imageUrl"
          class="inline-flex h-16 items-center gap-2 rounded-sm bg-primary-soft ps-3.5 pe-4.5 text-primary"
          :data-thumb="challenge.goalType"
        >
          <component :is="goalTypeIcon(challenge.goalType)" class="size-7" aria-hidden="true" />
          <small class="text-base font-bold">{{ goalTypeLabel(challenge.goalType) }}</small>
        </span>
        <div class="flex min-w-0 flex-col items-start">
          <span
            class="inline-flex h-7 items-center rounded-full border border-border px-2.5 text-xs leading-none font-bold whitespace-nowrap"
            data-field="status"
            >{{ statusLabel(challenge.status) }}</span
          >
          <h1 class="m-0 mt-1.5 text-2xl font-black tracking-[-0.02em] wrap-anywhere">
            {{ challenge.title }}
          </h1>
        </div>
      </header>

      <div
        class="grid gap-8 rounded-md border border-border bg-surface px-6 py-5 shadow-1 lg:grid-cols-[1fr_380px]"
      >
        <dl class="m-0 grid grid-cols-[72px_1fr] gap-x-5 gap-y-2.5 sm:grid-cols-[120px_1fr]">
          <dt class="text-sm font-bold text-text-muted">기간</dt>
          <dd class="m-0 flex flex-wrap gap-2">
            <span data-field="period">{{
              periodLabel(challenge.startDate, challenge.endDate)
            }}</span>
            <b v-if="dDay" class="font-num font-bold text-primary" data-field="dday">{{ dDay }}</b>
          </dd>
          <dt class="text-sm font-bold text-text-muted">목표</dt>
          <dd class="m-0">
            <span data-field="goal">{{ goalLabel(challenge.goalType, challenge.goalValue) }}</span>
            <p
              v-if="goalCriterion(challenge.goalType)"
              class="m-0 text-sm text-text-muted"
              data-field="goal-criterion"
            >
              {{ goalCriterion(challenge.goalType) }}
            </p>
          </dd>
          <dt class="text-sm font-bold text-text-muted">참여</dt>
          <dd class="m-0" data-field="participants">참여자 {{ challenge.participantCount }}명</dd>
        </dl>
        <!-- pre-wrap이라 템플릿 줄바꿈이 보이지 않게 v-text로 넣는다 -->
        <p
          v-if="challenge.description"
          class="m-0 border-border leading-[1.8] whitespace-pre-wrap wrap-anywhere border-t pt-4 lg:border-t-0 lg:border-l lg:pt-0 lg:ps-6"
          data-field="description"
          v-text="challenge.description"
        />
      </div>

      <ChallengeJoinPanel :challenge="challenge" @change="applyParticipation" />
    </template>
  </section>
</template>
