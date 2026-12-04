<script setup>
// SC-13 챌린지 참여 영역 (F-25 AC13). 참여·취소 결과(ParticipationResponse)는 change로 올려 상세 화면이 반영한다.
// 참여 중인 진행 중 챌린지를 아직 달성하지 않았으면 목표를 채우러 갈 링크를 함께 보인다 (#211).
// 취소는 브라우저 confirm 대신 화면 안 대화상자로 확인한다. 409(종료·달성)와 그 밖의 에러는 버튼 아래에 서버 메시지를 보인다.
import { computed, nextTick, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { cancelChallenge, joinChallenge } from '@/api/challenges'
import { errorMessage } from '@/api/http'
import ChallengeProgressBar from '@/components/challenge/ChallengeProgressBar.vue'
import BaseButton from '@/components/common/BaseButton.vue'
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
// 대화상자가 열리면 되돌릴 수 없는 취소 대신 "닫기"에 포커스를 둔다
const closeButton = ref(null)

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

async function askCancel() {
  error.value = ''
  confirming.value = true
  await nextTick()
  closeButton.value?.focus()
}

function closeDialog() {
  if (!busy.value) confirming.value = false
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

    <!-- "닫기"에 포커스를 두려고 ConfirmDialog(Reka, 포털) 대신 화면 안 대화상자를 토큰 클래스로 그린다 -->
    <div
      v-if="confirming"
      class="fixed inset-0 z-100 flex items-center justify-center bg-black/40 p-4"
      @click.self="closeDialog"
    >
      <div
        class="w-full max-w-[420px] rounded-sm border border-border bg-surface p-6 text-text shadow-2 dark:bg-surface-raised"
        role="dialog"
        aria-modal="true"
        aria-labelledby="cancel-dialog-title"
        @keydown.esc="closeDialog"
      >
        <h2 id="cancel-dialog-title" class="mb-3 text-lg">참여를 취소할까요?</h2>
        <p class="mb-3 font-bold wrap-anywhere">{{ challenge.title }}</p>
        <p class="mb-3">지금까지의 달성도는 사라지고, 다시 참여하면 시작일부터 다시 셉니다.</p>
        <div class="mt-4 flex justify-end gap-2">
          <!-- ref로 포커스를 옮겨야 해서 BaseButton(secondary)과 같은 모양의 버튼으로 둔다 -->
          <button
            ref="closeButton"
            type="button"
            class="inline-flex h-10 cursor-pointer items-center justify-center rounded-sm border border-border bg-surface px-4 font-semibold text-text hover:bg-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-not-allowed disabled:opacity-50"
            data-action="close-dialog"
            :disabled="busy"
            @click="closeDialog"
          >
            닫기
          </button>
          <BaseButton
            variant="danger"
            data-action="confirm-cancel"
            :disabled="busy"
            @click="confirmCancel"
          >
            참여 취소
          </BaseButton>
        </div>
      </div>
    </div>
  </div>
</template>
