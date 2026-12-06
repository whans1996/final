<script setup>
// SC-13 챌린지 참여 영역 (F-25 AC13). 참여·취소 결과(ParticipationResponse)는 change로 올려 상세 화면이 반영한다.
// 참여 중인 진행 중 챌린지를 아직 달성하지 않았으면 목표를 채우러 갈 링크를 함께 보인다 (#211).
// 취소는 ConfirmDialog(danger라 처음 포커스가 "닫기", WP-12a AC24 N16)로 확인한다. 409(종료·달성)와 그 밖의 에러는 버튼 아래에 서버 메시지를 보인다.
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { cancelChallenge, joinChallenge } from '@/api/challenges'
import { errorMessage } from '@/api/http'
import ChallengeProgressBar from '@/components/challenge/ChallengeProgressBar.vue'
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

/** '2026-11-24T10:15:00+09:00' → '11월 24일' (서버가 준 서울 날짜 그대로) */
function monthDay(value) {
  const [, m, d] = value.slice(0, 10).split('-').map(Number)
  return `${m}월 ${d}일`
}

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
      <ChallengeProgressBar
        :progress="participation.progress"
        :goal-value="participation.goalValue"
      />
      <!-- BaseBadge는 작은 글자라 달성 완료 표시는 본문 크기 토큰 클래스로 둔다 -->
      <span
        v-if="participation.completedAt"
        class="self-start rounded-full bg-success-soft px-3 py-1 font-bold text-success"
        data-badge="completed"
      >
        달성 완료 · {{ monthDay(participation.completedAt) }}
      </span>
      <p v-else-if="ended" class="text-text-muted">종료된 챌린지입니다.</p>
      <BaseButton v-if="action" :to="action.to" class="self-start" data-action="go-goal">
        {{ action.label }}
      </BaseButton>
      <BaseButton
        v-if="!participation.completedAt && !ended"
        variant="secondary"
        class="self-start"
        data-action="cancel"
        :disabled="busy"
        @click="askCancel"
      >
        참여 취소
      </BaseButton>
    </template>
    <p v-else-if="ended" class="text-text-muted">종료된 챌린지입니다.</p>
    <BaseButton v-else data-action="join" :disabled="busy" @click="join">참여하기</BaseButton>

    <p v-if="error" class="text-danger" role="alert" data-testid="join-error">{{ error }}</p>

    <ConfirmDialog
      v-model:open="confirming"
      title="참여를 취소할까요?"
      message="지금까지의 달성도는 사라지고, 다시 참여하면 시작일부터 다시 셉니다."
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
