<script setup>
// SC-13 챌린지 상세 (F-25 AC13). 누구나 볼 수 있다. 참여·취소 버튼은 ChallengeJoinPanel이 맡고, 결과로 참여자 수·달성도를 바꾼다.
// D-n은 서울 오늘 기준이다: 진행 중은 종료일까지, 예정은 시작일까지, 종료는 없다.
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import { fetchChallenge } from '@/api/challenges'
import { errorCode, errorMessage } from '@/api/http'
import ChallengeJoinPanel from '@/components/challenge/ChallengeJoinPanel.vue'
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
import BackLink from '@/components/common/BackLink.vue'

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
  <!-- UX-17 시안 Challenge(상세): 큰 주황 판에 제목·기간·목표·진행 길·버튼, 아래 흰 판에 세는 기준과 설명.
       연출은 진행 길 그리기 하나 (ChallengeProgressPath) -->
  <section class="flex min-w-0 flex-col gap-4 pt-4 pb-8 sm:pt-5">
    <!-- UC-5 U15: 목록으로 돌아가는 길, 오류면 다시 시도, 없으면 목록 링크 -->
    <BackLink class="-mb-3" :to="{ name: 'challenge-list' }" data-action="back-to-challenges"
      >챌린지</BackLink
    >
    <p v-if="loading" class="m-0 text-text-muted">불러오는 중…</p>
    <div
      v-else-if="notFound"
      class="flex flex-col items-start gap-2"
      data-message="challenge-not-found"
    >
      <p class="m-0 text-text-muted">챌린지를 찾을 수 없어요.</p>
      <BaseButton variant="secondary" :to="{ name: 'challenge-list' }">
        챌린지 목록 보기
      </BaseButton>
    </div>
    <div v-else-if="loadError" class="flex flex-col items-start gap-2">
      <p class="m-0 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton variant="secondary" data-action="retry-challenge" @click="load(challengeId)">
        다시 시도
      </BaseButton>
    </div>

    <template v-else-if="challenge">
      <div
        class="flex min-w-0 flex-col gap-6 rounded-md p-5 sm:p-10"
        :class="challenge.status === 'ENDED' ? 'bg-surface text-text' : 'bg-way text-on-way'"
        data-section="challenge"
      >
        <div class="flex min-w-0 gap-6 max-lg:flex-col-reverse lg:items-start">
          <header class="flex min-w-0 flex-1 flex-col items-start gap-3">
            <span class="flex flex-wrap items-center gap-x-3 gap-y-2">
              <span
                class="inline-flex min-h-8 items-center rounded-full px-3.5 text-sm font-semibold whitespace-nowrap"
                :class="
                  challenge.status === 'ENDED' ? 'bg-ink text-bg' : 'bg-night text-night-text'
                "
                data-field="status"
                >{{ statusLabel(challenge.status) }}</span
              >
              <b v-if="dDay" class="font-num text-lg font-bold" data-field="dday">{{ dDay }}</b>
              <span
                v-if="!challenge.imageUrl"
                class="inline-flex items-center gap-1.5 font-semibold"
                :data-thumb="challenge.goalType"
              >
                <component
                  :is="goalTypeIcon(challenge.goalType)"
                  class="size-5"
                  aria-hidden="true"
                />
                {{ goalTypeLabel(challenge.goalType) }}
              </span>
            </span>
            <h1 class="m-0 text-2xl leading-[1.15] font-black wrap-anywhere lg:text-3xl">
              {{ challenge.title }}
            </h1>
            <dl class="m-0 flex flex-wrap gap-x-7 gap-y-2 text-lg">
              <div>
                <dt class="sr-only">기간</dt>
                <dd class="m-0" data-field="period">
                  {{ periodLabel(challenge.startDate, challenge.endDate) }}
                </dd>
              </div>
              <div>
                <dt class="sr-only">목표</dt>
                <dd class="m-0 font-bold" data-field="goal">
                  {{ goalLabel(challenge.goalType, challenge.goalValue) }}
                </dd>
              </div>
              <div>
                <dt class="sr-only">참여</dt>
                <dd class="m-0" data-field="participants">
                  참여자 {{ challenge.participantCount }}명
                </dd>
              </div>
            </dl>
          </header>
          <img
            v-if="challenge.imageUrl"
            class="block aspect-video w-full flex-none rounded-[22px] object-cover lg:w-80"
            :src="challenge.imageUrl"
            alt=""
          />
        </div>

        <ChallengeJoinPanel :challenge="challenge" @change="applyParticipation" />
      </div>

      <div
        v-if="challenge.description || goalCriterion(challenge.goalType)"
        class="flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
      >
        <h2 class="m-0 text-lg font-bold">이렇게 세어요</h2>
        <p
          v-if="goalCriterion(challenge.goalType)"
          class="m-0 max-w-[60em]"
          data-field="goal-criterion"
        >
          {{ goalCriterion(challenge.goalType) }}
        </p>
        <!-- pre-wrap이라 템플릿 줄바꿈이 보이지 않게 v-text로 넣는다 -->
        <p
          v-if="challenge.description"
          class="m-0 max-w-[60em] leading-[1.75] whitespace-pre-wrap wrap-anywhere"
          data-field="description"
          v-text="challenge.description"
        />
      </div>
    </template>
  </section>
</template>
