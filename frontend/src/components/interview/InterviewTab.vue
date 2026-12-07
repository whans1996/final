<script setup>
// SC-07 "면접 준비" 탭 (I-1a AC12~AC14). 주인 + DONE 분석에서만 보인다 (부모가 정한다).
// NONE이면 안내 + 만들기, PENDING이면 3초마다 다시 조회해 끝나면 멈춘다 (탭을 떠나면 unmount로 멈춤).
// 120회(6분) 넘게 PENDING이면 멈추고 "상태 다시 확인"을 보인다. 조회는 useLatestRequest로 늦은 응답을 버린다.
// 질문마다 내 답·피드백(I-1b)이 붙는다. 답이 있으면 다시 만들기 전에 "답이 지워진다"를 먼저 보이고(AC14),
// 피드백을 만드는 중인 답이 있으면 다시 만들기를 막는다. 프로젝트 면접 화면(SC-31)도 이 탭을 그대로 쓴다.
// 상태가 바뀌면 부모에 알린다 (SC-31 면접 질문 갱신 안내, I-2 AC17).
// 탭을 열 때 남은 피드백 횟수를 한 번 다시 불러온다: 탭을 떠난 사이 실패한 피드백은 세지 않아 횟수가 돌아왔을 수 있다.
// 질문 카드(InterviewAnswerBox)들은 load()로 이 값을 함께 쓴다 (F-28a AC12, Codex P2).
import { computed, onBeforeMount, onMounted, reactive, ref, watch } from 'vue'
import { fetchInterview, requestInterview } from '@/api/interviews'
import { errorCode, errorMessage } from '@/api/http'
import { PAUSED_NOTE } from '@/utils/aiUsageText'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usePolling } from '@/composables/usePolling'
import { groupByCategory } from '@/utils/interviewFormat'
import AsyncState from '@/components/common/AsyncState.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import FilePath from '@/components/analysis/FilePath.vue'
import InterviewQuestionCard from '@/components/interview/InterviewQuestionCard.vue'

const POLL_INTERVAL_MS = 3000
const MAX_PENDING_POLLS = 120

const props = defineProps({
  analysisId: { type: Number, required: true },
})

const emit = defineEmits(['status'])
const aiUsage = useAiUsageStore()

const interview = ref(null)
const loading = ref(true)
const loadError = ref('')
const requestError = ref('')
const submitting = ref(false)
const timedOut = ref(false)
let pendingPolls = 0

watch(
  () => interview.value?.status,
  (status, previous) => {
    if (status) emit('status', status)
    // 다시 만들기는 성공이든 실패든 이전 답을 지워(I-1b AC11) 피드백 사용량이 줄어든다 (F-28a, Codex P2)
    if (previous === 'PENDING' && status && status !== 'PENDING') aiUsage.refresh()
  },
)

const groups = computed(() => groupByCategory(interview.value?.questions ?? []))

// 질문 id → { pending, count } (답 영역이 알려 준다)
const answerState = reactive({})
const confirmingRegenerate = ref(false)
const currentStates = computed(() =>
  (interview.value?.questions ?? []).map((q) => answerState[q.id]).filter(Boolean),
)
const answerTotal = computed(() => currentStates.value.reduce((sum, st) => sum + st.count, 0))
const feedbackPending = computed(() => currentStates.value.some((st) => st.pending))

function onAnswersChange(questionId, state) {
  answerState[questionId] = state
}

function regenerate() {
  if (answerTotal.value > 0 && !confirmingRegenerate.value) {
    confirmingRegenerate.value = true
    return
  }
  confirmingRegenerate.value = false
  create()
}
const latest = useLatestRequest()

async function poll(isCurrent) {
  const request = latest.begin()
  try {
    const result = await fetchInterview(props.analysisId, { signal: request.signal })
    if (!request.isCurrent() || !isCurrent()) return false
    interview.value = result
    loadError.value = ''
    if (result.status !== 'PENDING') return false
    pendingPolls += 1
    if (pendingPolls >= MAX_PENDING_POLLS) {
      timedOut.value = true
      return false
    }
    return true
  } catch (error) {
    if (request.isCurrent() && isCurrent()) loadError.value = errorMessage(error)
    return false
  } finally {
    if (request.isCurrent()) loading.value = false
  }
}

const polling = usePolling(poll, { interval: POLL_INTERVAL_MS })

function reload() {
  pendingPolls = 0
  timedOut.value = false
  requestError.value = ''
  polling.start()
}

async function create() {
  submitting.value = true
  requestError.value = ''
  try {
    const result = await requestInterview(props.analysisId)
    latest.invalidate()
    interview.value = result
    pendingPolls = 0
    timedOut.value = false
    // 방금 받은 응답이 최신이므로 다음 조회는 한 주기 뒤에 한다
    polling.start({ delay: POLL_INTERVAL_MS })
  } catch (error) {
    requestError.value = errorMessage(error)
    // 비상 스위치·하루 상한(WP-2b #383): 사용량을 다시 불러 다시 만들기를 끈다. 멈춤이 확인되면 다시 만들기 자리에
    // 같은 안내가 보이므로 서버 문구를 비운다 (사용량을 못 불러오면 서버 문구를 그대로 둔다)
    if (errorCode(error) === 'LLM_001') {
      await aiUsage.refresh()
      if (aiUsage.isPaused()) requestError.value = ''
    }
  } finally {
    submitting.value = false
  }
}

onBeforeMount(() => {
  aiUsage.refresh()
})

onMounted(reload)
</script>

<template>
  <div class="flex flex-col gap-4" data-section="interview">
    <div
      v-if="requestError"
      class="flex flex-col items-start gap-2 rounded-md border border-danger/30 bg-danger-soft px-4 py-3"
      role="alert"
      data-error="request"
    >
      <p class="text-danger">{{ requestError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="reload">
        다시 시도
      </BaseButton>
    </div>

    <AsyncState
      :loading="loading && !interview"
      :error="interview ? '' : loadError"
      @retry="reload"
    >
      <template v-if="interview">
        <!-- 이미 받은 상태가 있는데 다시 조회(폴링)가 실패하면 폴링이 멈추므로 다시 시도를 준다 (AC14, Codex 리뷰) -->
        <div
          v-if="loadError"
          class="flex flex-col items-start gap-2 rounded-md border border-danger/30 bg-danger-soft px-4 py-3"
          role="alert"
          data-error="load"
        >
          <p class="text-danger">{{ loadError }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-poll" @click="reload">
            다시 시도
          </BaseButton>
        </div>

        <div
          v-if="interview.status === 'NONE'"
          class="flex flex-col items-start gap-3"
          data-state="none"
        >
          <p class="text-text-muted">
            이 프로젝트 코드로 면접 예상 질문을 만들어요. 질문마다 근거 코드와 답의 핵심 포인트를
            함께 보여 드려요.
          </p>
          <BaseButton :loading="submitting" data-action="create" @click="create">
            면접 질문 만들기
          </BaseButton>
        </div>

        <div
          v-else-if="interview.status === 'PENDING'"
          class="flex flex-col items-start gap-3"
          data-state="pending"
        >
          <p role="status" class="text-text-muted">면접 질문을 만드는 중입니다…</p>
          <template v-if="timedOut">
            <p class="text-warning" data-message="timeout">예상보다 오래 걸리고 있습니다.</p>
            <BaseButton variant="secondary" size="sm" data-action="recheck" @click="reload">
              상태 다시 확인
            </BaseButton>
          </template>
        </div>

        <div
          v-else-if="interview.status === 'FAILED'"
          class="flex flex-col items-start gap-3"
          data-state="failed"
        >
          <p class="text-danger">{{ interview.errorMessage }}</p>
          <BaseButton
            :loading="submitting"
            :disabled="aiUsage.isPaused()"
            data-action="retry-failed"
            @click="create"
          >
            다시 만들기
          </BaseButton>
          <p v-if="aiUsage.isPaused()" class="text-text-muted" data-message="paused">
            {{ PAUSED_NOTE }}
          </p>
        </div>

        <template v-else-if="interview.status === 'DONE'">
          <div class="flex flex-wrap items-center gap-3" data-state="done">
            <BaseButton
              variant="secondary"
              size="sm"
              :loading="submitting"
              :disabled="interview.regenerationsLeft <= 0 || feedbackPending"
              data-action="regenerate"
              @click="regenerate"
            >
              다시 만들기 (남은 {{ interview.regenerationsLeft }}회)
            </BaseButton>
            <p
              v-if="interview.regenerationsLeft <= 0"
              class="text-sm text-text-muted"
              data-message="no-regenerations"
            >
              다시 만들기 횟수를 모두 썼습니다.
            </p>
            <p
              v-else-if="feedbackPending"
              class="text-sm text-text-muted"
              data-message="feedback-pending"
            >
              피드백을 만드는 중에는 다시 만들 수 없어요.
            </p>
          </div>
          <div
            v-if="confirmingRegenerate && !feedbackPending"
            class="flex flex-col items-start gap-2 rounded-md border border-warning/30 bg-warning-soft px-4 py-3"
            role="alert"
            data-confirm="regenerate"
          >
            <p class="text-sm">
              작성한 답 {{ answerTotal }}개와 피드백이 지워집니다. 복습에 넣은 계획은 남아요.
            </p>
            <div class="flex flex-wrap gap-2">
              <BaseButton
                variant="danger"
                size="sm"
                :loading="submitting"
                data-action="confirm-regenerate"
                @click="regenerate"
              >
                지우고 다시 만들기
              </BaseButton>
              <BaseButton
                variant="secondary"
                size="sm"
                data-action="cancel-regenerate"
                @click="confirmingRegenerate = false"
              >
                취소
              </BaseButton>
            </div>
          </div>
          <div
            v-if="interview.ownedPaths?.length"
            class="flex flex-wrap items-center gap-2 text-sm text-text-muted"
            data-owned-paths
          >
            <span>담당 폴더 기준으로 만든 질문입니다:</span>
            <span
              v-for="path in interview.ownedPaths"
              :key="path"
              class="inline max-w-full rounded-sm border border-border bg-code-bg px-2 py-0.5 font-mono text-xs text-code-text box-decoration-clone"
              data-owned-path
              ><FilePath :path="path"
            /></span>
          </div>
          <!-- 팀 프로젝트 분석일 때만 담당을 고르라는 안내 (WP-9 AC27, T4. 개인 프로젝트에는 담당이 없다) -->
          <p
            v-else-if="interview.teamProject"
            class="text-sm text-text-muted"
            data-message="no-ownership"
          >
            팀 프로젝트에서 담당 폴더를 고른 뒤 다시 만들면 '내가 안 만든 부분' 질문도 만들어요.
          </p>
          <section
            v-for="group in groups"
            :key="group.category"
            class="flex flex-col gap-3"
            :data-category="group.category"
          >
            <h3 class="text-lg">{{ group.label }}</h3>
            <InterviewQuestionCard
              v-for="q in group.items"
              :key="q.id"
              :question="q"
              :analysis-id="analysisId"
              @answers-change="onAnswersChange(q.id, $event)"
            />
          </section>
        </template>
      </template>
    </AsyncState>
  </div>
</template>
