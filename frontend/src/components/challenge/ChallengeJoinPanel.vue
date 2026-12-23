<script setup>
// SC-13 챌린지 참여 영역 (F-25 AC13). 참여·취소 결과(ParticipationResponse)는 change로 올려 상세 화면이 반영한다.
// 참여 중인 진행 중 챌린지를 아직 달성하지 않았으면 목표를 채우러 갈 링크를 함께 보인다 (#211).
// NU-1h AC-H1: 달성도는 진행 길(ChallengeProgressPath, "?" 고리 → 선 → 5번마다 정거장)과 "n번 남았어요"로 보인다.
// 취소는 ConfirmDialog(danger라 처음 포커스가 "닫기", WP-12a AC24 N16)로 확인한다. 409(종료·달성)와 그 밖의 에러는 버튼 아래에 서버 메시지를 보인다.
import { formatMonthDay } from '@/utils/dateFormat'
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { cancelChallenge, joinChallenge } from '@/api/challenges'
import { errorMessage } from '@/api/http'
import ChallengeProgressPath from '@/components/challenge/ChallengeProgressPath.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { goalAction } from '@/components/challenge/labels'
import { useAuthStore } from '@/stores/auth'

const props = defineProps({
  /** ChallengeDetailResponse */
  challenge: { type: Object, required: true },
})

const emit = defineEmits(['change'])

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const busy = ref(false)
const error = ref('')
const confirming = ref(false)

const participation = computed(() => props.challenge.participation)
const ended = computed(() => props.challenge.status === 'ENDED')
const action = computed(() =>
  props.challenge.status === 'ONGOING' && participation.value && !participation.value.completedAt
    ? goalAction(props.challenge.goalType)
    : null,
)

const monthDay = formatMonthDay

async function run(action) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    emit('change', await action(props.challenge.id))
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

function join() {
  if (!auth.isLoggedIn) {
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  run(joinChallenge)
}

// 주황 판 위라 주 버튼은 잉크로 둔다
const INK = 'min-h-14! px-7! text-lg! bg-night! text-night-text! hover:bg-night-2!'

function askCancel() {
  error.value = ''
  confirming.value = true
}

async function confirmCancel() {
  await run(cancelChallenge)
  confirming.value = false
}
</script>

<template>
  <div class="flex flex-col items-stretch gap-3">
    <template v-if="participation">
      <ChallengeProgressPath
        :progress="participation.progress"
        :goal-value="participation.goalValue"
        :show-remaining="!participation.completedAt && !ended"
      />
      <!-- BaseBadge는 작은 글자라 달성 완료 표시는 본문 크기 토큰 클래스로 둔다 -->
      <span
        v-if="participation.completedAt"
        class="inline-flex min-h-11 items-center gap-1 self-start rounded-full bg-success-soft px-5 font-bold text-success"
        data-badge="completed"
      >
        달성 완료 · {{ monthDay(participation.completedAt) }}
      </span>
      <p v-else-if="ended" class="m-0 font-semibold">종료된 챌린지예요.</p>
      <div class="flex flex-wrap items-center gap-2">
        <BaseButton v-if="action" :class="INK" :to="action.to" data-action="go-goal">
          {{ action.label }}
        </BaseButton>
        <BaseButton
          v-if="!participation.completedAt && !ended"
          variant="ghost"
          class="text-on-way! hover:bg-on-way/10!"
          data-action="cancel"
          :disabled="busy"
          @click="askCancel"
        >
          참여 취소
        </BaseButton>
      </div>
    </template>
    <p v-else-if="ended" class="m-0 font-semibold">종료된 챌린지예요.</p>
    <BaseButton
      v-else
      class="self-start max-sm:w-full"
      :class="INK"
      data-action="join"
      :disabled="busy"
      @click="join"
      >참여하기</BaseButton
    >

    <p
      v-if="error"
      class="m-0 self-start rounded-full bg-surface px-5 py-2 text-danger"
      role="alert"
      data-testid="join-error"
    >
      {{ error }}
    </p>

    <ConfirmDialog
      v-model:open="confirming"
      title="참여를 취소할까요?"
      message="지금까지의 달성도는 사라지고, 다시 참여하면 시작일부터 다시 세어요."
      confirm-label="참여 취소"
      cancel-label="닫기"
      danger
      :loading="busy"
      @confirm="confirmCancel"
    >
      <p class="m-0 font-bold wrap-anywhere">{{ challenge.title }}</p>
    </ConfirmDialog>
  </div>
</template>
