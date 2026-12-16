<script setup>
// SC-12 챌린지 카드 (F-25 AC12). 공개 목록 항목(ChallengeSummaryResponse)과 내 챌린지 항목(MyChallengeResponse)을 함께 받는다.
// 내 챌린지 항목은 progress가 있으므로 참여자 수 대신 달성도 바를 보여 준다.
// NU-1h AC-H1 (시안 Q-Social 챌린지): 3열 카드. 이미지가 없으면 목표 유형 아이콘 칩, 상태·참여·달성 칩, 제목·기간·D-n·목표.
// 연출(이 화면 하나): 카드에 처음 포인터가 오거나 포커스가 오면 진행 막대에 빛이 한 번 지나간다 (ChallengeProgressBar shine).
// 카드마다 처음 한 번만 돌고, 그 뒤 포인터·포커스에는 다시 돌지 않는다.
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { Check, Users } from 'lucide-vue-next'
import { goalLabel, goalTypeLabel, periodLabel, statusLabel } from '@/components/challenge/labels'
import { goalTypeIcon } from '@/components/challenge/goalIcons'
import ChallengeProgressBar from '@/components/challenge/ChallengeProgressBar.vue'
import { dDayLabel, todayInSeoul } from '@/utils/seoulDate'

const props = defineProps({
  challenge: { type: Object, required: true },
})

const isMine = computed(() => typeof props.challenge.progress === 'number')

const dDay = computed(() => {
  const c = props.challenge
  if (c.status === 'ONGOING') return dDayLabel(todayInSeoul(), c.endDate)
  if (c.status === 'UPCOMING') return dDayLabel(todayInSeoul(), c.startDate)
  return ''
})

// 처음 포인터·포커스가 들어올 때 한 번만 늘려 막대 빛을 한 번 지나가게 한다
const shine = ref(0)
const play = () => {
  if (shine.value === 0) shine.value = 1
}

const CHIP =
  'inline-flex h-7 items-center gap-1 rounded-full border px-2.5 text-xs leading-none font-bold whitespace-nowrap'
</script>

<template>
  <RouterLink
    :to="`/challenges/${challenge.id}`"
    class="flex h-full flex-col gap-2.5 rounded-md border border-border bg-surface px-5 pt-5 pb-5 text-text no-underline shadow-1 transition-colors duration-300 hover:border-primary focus-visible:border-primary"
    :data-challenge-id="challenge.id"
    @pointerenter="play"
    @focus="play"
  >
    <img
      v-if="challenge.imageUrl"
      class="block aspect-video w-full rounded-sm object-cover"
      :src="challenge.imageUrl"
      alt=""
      loading="lazy"
    />
    <span
      v-else
      class="inline-flex h-11 items-center gap-2 self-start rounded-sm bg-primary-soft ps-2.5 pe-3.5 text-primary"
      :data-thumb="challenge.goalType"
    >
      <component :is="goalTypeIcon(challenge.goalType)" class="size-5" aria-hidden="true" />
      <small class="text-sm font-bold">{{ goalTypeLabel(challenge.goalType) }}</small>
    </span>

    <span class="flex flex-wrap items-center gap-1.5">
      <span v-if="challenge.status" :class="[CHIP, 'border-border']" data-field="status">{{
        statusLabel(challenge.status)
      }}</span>
      <span
        v-if="challenge.joined"
        :class="[CHIP, 'border-primary text-primary']"
        data-badge="joined"
        >참여 중</span
      >
      <span
        v-if="challenge.completedAt"
        :class="[CHIP, 'border-success text-success']"
        data-badge="completed"
        ><Check class="size-3.5" aria-hidden="true" />달성</span
      >
    </span>

    <h2 class="m-0 text-lg font-bold wrap-anywhere" data-field="title">{{ challenge.title }}</h2>

    <span class="flex flex-wrap items-center gap-x-3.5 gap-y-1 text-sm text-text-muted">
      <span data-field="period">{{ periodLabel(challenge.startDate, challenge.endDate) }}</span>
      <b v-if="dDay" class="font-num font-bold" data-field="dday">{{ dDay }}</b>
    </span>
    <span class="flex flex-wrap items-center gap-x-3.5 gap-y-1 text-sm text-text-muted">
      <span data-field="goal">{{ goalLabel(challenge.goalType, challenge.goalValue) }}</span>
      <span v-if="!isMine" class="inline-flex items-center gap-1"
        ><Users class="size-4" aria-hidden="true" /><span data-field="participants"
          >참여자 {{ challenge.participantCount }}명</span
        ></span
      >
    </span>
    <ChallengeProgressBar
      v-if="isMine"
      class="mt-auto pt-1.5"
      :progress="challenge.progress"
      :goal-value="challenge.goalValue"
      :shine="shine"
    />
  </RouterLink>
</template>
