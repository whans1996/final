<script setup>
// SC-12 챌린지 카드 (F-25 AC12). 공개 목록 항목(ChallengeSummaryResponse)과 내 챌린지 항목(MyChallengeResponse)을 함께 받는다.
// 내 챌린지 항목은 progress가 있으므로 참여자 수 대신 달성도 바를 보여 준다.
// UX-17 시안 Challenge: 가로 띠 카드. 첫 줄 상태·D-n·목표 유형·참여·달성, 둘째 줄 큰 제목과 기간·목표·참여자.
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
  /** 지금 참여 중인 하나를 주황 판으로 크게 (UX-17) */
  featured: { type: Boolean, default: false },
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
  'inline-flex min-h-8 items-center gap-1 rounded-full px-3.5 text-sm font-semibold whitespace-nowrap'
</script>

<template>
  <RouterLink
    :to="`/challenges/${challenge.id}`"
    class="flex min-w-0 gap-5 rounded-md p-5 no-underline transition-shadow duration-300 focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary max-sm:flex-col sm:p-7"
    :class="
      featured
        ? 'bg-way text-on-way hover:ring-3 hover:ring-ink'
        : 'bg-surface text-text hover:ring-2 hover:ring-rail'
    "
    :data-challenge-id="challenge.id"
    :data-featured="featured ? '' : undefined"
    @pointerenter="play"
    @focus="play"
  >
    <img
      v-if="challenge.imageUrl"
      class="block aspect-video w-full flex-none rounded-[22px] object-cover sm:w-48"
      :src="challenge.imageUrl"
      alt=""
      loading="lazy"
    />
    <span class="flex min-w-0 flex-1 flex-col gap-3">
      <span class="flex flex-wrap items-center gap-x-3 gap-y-2">
        <span
          v-if="challenge.status"
          :class="[CHIP, featured ? 'bg-night text-night-text' : 'bg-ink text-bg']"
          data-field="status"
          >{{ statusLabel(challenge.status) }}</span
        >
        <b v-if="dDay" class="font-num text-lg font-bold" data-field="dday">{{ dDay }}</b>
        <span
          v-if="challenge.joined"
          :class="[
            CHIP,
            featured ? 'ring-2 ring-on-way ring-inset' : 'bg-primary-soft text-primary',
          ]"
          data-badge="joined"
          >참여 중</span
        >
        <span
          v-if="challenge.completedAt"
          :class="[CHIP, 'bg-success-soft text-success']"
          data-badge="completed"
          ><Check class="size-4" aria-hidden="true" />달성</span
        >
        <span
          v-if="!challenge.imageUrl"
          class="ms-auto inline-flex items-center gap-1.5 text-sm font-semibold"
          :data-thumb="challenge.goalType"
        >
          <component :is="goalTypeIcon(challenge.goalType)" class="size-5" aria-hidden="true" />
          {{ goalTypeLabel(challenge.goalType) }}
        </span>
      </span>

      <span class="flex flex-wrap items-center gap-x-7 gap-y-1.5">
        <h2
          class="m-0 min-w-0 flex-[1_1_18rem] text-xl font-black wrap-anywhere"
          data-field="title"
        >
          {{ challenge.title }}
        </h2>
        <span data-field="period">{{ periodLabel(challenge.startDate, challenge.endDate) }}</span>
        <span data-field="goal">{{ goalLabel(challenge.goalType, challenge.goalValue) }}</span>
        <span v-if="!isMine" class="inline-flex items-center gap-1.5"
          ><Users class="size-4.5" aria-hidden="true" /><span data-field="participants"
            >참여자 {{ challenge.participantCount }}명</span
          ></span
        >
      </span>
      <ChallengeProgressBar
        v-if="isMine"
        :progress="challenge.progress"
        :goal-value="challenge.goalValue"
        :shine="shine"
        :on-way="featured"
        segmented
      />
    </span>
  </RouterLink>
</template>
