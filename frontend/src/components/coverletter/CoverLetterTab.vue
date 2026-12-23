<script setup>
// SC-31 "자소서" 탭 (WP-9 AC22~AC26). 자소서를 고쳐 주지 않고 검증한다: 문장마다 내 코드 근거 라벨·면접 질문·과장 경고·빠진 강점.
// 화면은 입력(처음) 또는 결과 하나와, 그 아래 확인 기록이다. 보낸 뒤나 기록에서 PENDING을 열면 3초마다 다시 조회하고(최대 120회,
// 면접 탭과 같다) DONE·FAILED면 멈춘 뒤 기록과 남은 횟수를 다시 부른다. 처음 열 때 이 분석에 처리 중 검증이 있으면 그것을 이어 본다.
// 입력 칸에 글이 있고 보내지 않았으면 떠나기 경고(useLeaveGuard)를 걸고, 탭·분석을 바꾸는 쿼리 이동은 부모가 dirty로 묻는다.
// 원문은 서버만 정책대로 지운다. 화면은 보낸 뒤 입력 칸을 비운다 (FAILED에서 다시 보내기는 원문을 저장했을 때만 채운다).
// 자소서가 없으면 "쓸 거리 찾기"(MATERIAL, AC38): 동의 체크 뒤 보내고 결과는 소재·빈칸 질문·STAR 뼈대다.
import { computed, onMounted, ref, watch } from 'vue'
import { fetchCoverLetter, fetchCoverLetters, requestCoverLetter } from '@/api/coverLetters'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import { usePolling } from '@/composables/usePolling'
import { useAiUsageStore } from '@/stores/aiUsage'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import CoverLetterHistory from '@/components/coverletter/CoverLetterHistory.vue'
import CoverLetterInput from '@/components/coverletter/CoverLetterInput.vue'
import CoverLetterMaterial from '@/components/coverletter/CoverLetterMaterial.vue'
import CoverLetterResult from '@/components/coverletter/CoverLetterResult.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'

const POLL_INTERVAL_MS = 3000
const MAX_PENDING_POLLS = 120

const props = defineProps({
  analysisId: { type: Number, required: true },
})

const emit = defineEmits(['dirty'])
const aiUsage = useAiUsageStore()

// 입력
const text = ref('')
const saveOriginal = ref(false)
const consent = ref(false)
const submitting = ref(false)
const requestError = ref('')
const fieldErrors = ref({})

// 지금 보는 검증 (null이면 입력 화면)
const current = ref(null)
const currentId = ref(null)
const loadError = ref('')
const timedOut = ref(false)
let pendingPolls = 0

// 결과를 보는 중이어도 보내지 않은 글이 남아 있으면 경고를 유지한다 (보낸 글은 응답 뒤 비우므로 걸리지 않는다, Codex 리뷰)
const dirty = computed(() => text.value.trim().length > 0)
watch(dirty, (value) => emit('dirty', value))

const { open: leaveOpen, stay, leave, dialog: leaveDialog } = useLeaveGuard(dirty)
const leaveDialogProps = { ...leaveDialog, title: '저장하지 않은 자소서가 사라져요' }

const latest = useLatestRequest()

async function poll(isCurrent) {
  const id = currentId.value
  if (id == null) return false
  const request = latest.begin()
  try {
    const result = await fetchCoverLetter(id, { signal: request.signal })
    if (!request.isCurrent() || !isCurrent()) return false
    const previous = current.value?.status
    current.value = result
    loadError.value = ''
    if (result.status !== 'PENDING') {
      if (previous === 'PENDING') finished()
      return false
    }
    pendingPolls += 1
    if (pendingPolls >= MAX_PENDING_POLLS) {
      timedOut.value = true
      return false
    }
    return true
  } catch (error) {
    if (!request.isCurrent()) return false
    throw error // 몇 번까지 다시 볼지는 usePolling이 정한다 (강사 리뷰 14)
  }
}

const polling = usePolling(poll, {
  interval: POLL_INTERVAL_MS,
  // 보일 것이 아직 없으면 첫 실패부터 알리고(뒤에서는 계속 다시 본다), 있으면 멈췄을 때만 알린다
  onError: (error, { stopped }) => {
    if (stopped || current.value === null) loadError.value = errorMessage(error)
  },
})

function openCheck(id, placeholder = null) {
  latest.invalidate()
  currentId.value = id
  current.value = placeholder
  loadError.value = ''
  pendingPolls = 0
  timedOut.value = false
  polling.start()
}

function recheck() {
  pendingPolls = 0
  timedOut.value = false
  polling.start()
}

// 끝나면(DONE·FAILED) 기록의 상태·라벨 수와 남은 횟수(실패는 세지 않는다)를 다시 부른다
function finished() {
  loadHistory()
  aiUsage.refresh()
}

function newCheck() {
  polling.stop()
  latest.invalidate()
  currentId.value = null
  current.value = null
  loadError.value = ''
}

// 쓰던 새 글(보내지 않음)이 있으면 그대로 두고 입력 화면만 연다. 없을 때만 저장한 원문으로 채운다 (Codex 리뷰)
function resend() {
  const original = current.value?.originalSaved ? (current.value.originalText ?? '') : ''
  newCheck()
  if (!text.value.trim()) text.value = original
}

async function submit() {
  submitting.value = true
  requestError.value = ''
  fieldErrors.value = {}
  // 보낸 글을 따로 둔다. 응답을 기다리는 동안 고친 글은 지우지 않는다 (InterviewAnswerBox send()와 같게, Codex 리뷰)
  const sent = text.value
  try {
    const result = await requestCoverLetter(props.analysisId, {
      mode: 'CHECK',
      text: sent,
      saveOriginal: saveOriginal.value,
      consent: consent.value,
    })
    if (text.value === sent) text.value = ''
    openCheck(result.id, { id: result.id, status: result.status })
    loadHistory()
    aiUsage.refresh()
  } catch (error) {
    const details = errorDetails(error)
    if (details && Object.keys(details).length) fieldErrors.value = details
    else requestError.value = errorMessage(error)
    if (errorCode(error) === 'LLM_001' || errorCode(error) === 'COVER_LETTER_429') {
      await aiUsage.refresh()
    }
  } finally {
    submitting.value = false
  }
}

// 쓸 거리 찾기 (MATERIAL, AC38)
const materialOpen = ref(false)
const materialConsent = ref(false)
const materialSubmitting = ref(false)
const materialError = ref('')
// 남은 횟수 0·AI 멈춤이면 CHECK 버튼처럼 막는다 (리뷰 반영)
const materialBlocked = computed(() => aiUsage.isBlocked('COVER_LETTER'))

async function submitMaterial() {
  materialSubmitting.value = true
  materialError.value = ''
  requestError.value = ''
  try {
    const result = await requestCoverLetter(props.analysisId, {
      mode: 'MATERIAL',
      consent: materialConsent.value,
    })
    materialOpen.value = false
    materialConsent.value = false
    openCheck(result.id, { id: result.id, mode: 'MATERIAL', status: result.status })
    loadHistory()
    aiUsage.refresh()
  } catch (error) {
    const details = errorDetails(error)
    materialError.value = details?.consent ?? errorMessage(error)
    if (errorCode(error) === 'LLM_001' || errorCode(error) === 'COVER_LETTER_429') {
      await aiUsage.refresh()
    }
  } finally {
    materialSubmitting.value = false
  }
}

// 확인 기록
const history = ref([])
const historyLoading = ref(true)
const historyError = ref('')
const historyLatest = useLatestRequest()

async function loadHistory({ resume = false } = {}) {
  const request = historyLatest.begin()
  historyError.value = ''
  try {
    const items = await fetchCoverLetters(props.analysisId, { signal: request.signal })
    if (!request.isCurrent()) return
    history.value = items
    // 처음 열 때 처리 중인 검증이 있으면 그것을 이어 본다 (요청 중에 화면을 떠났다 돌아온 경우)
    const pendingItem = items.find((i) => i.status === 'PENDING')
    if (resume && pendingItem && currentId.value === null) {
      openCheck(pendingItem.id, { id: pendingItem.id, status: 'PENDING' })
    }
  } catch (error) {
    if (request.isCurrent()) historyError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) historyLoading.value = false
  }
}

function onHistoryChanged({ type, id }) {
  if (id === currentId.value) {
    if (type === 'delete') newCheck()
    else openCheck(id)
  }
  loadHistory()
}

onMounted(() => loadHistory({ resume: true }))

// 확인이 끝난 자소서는 "새 자소서 확인하기"를 결과의 첫 줄(복습에 추가 옆)에 둔다 (UX-17)
const checkDone = computed(
  () => current.value?.status === 'DONE' && current.value.mode !== 'MATERIAL',
)
</script>

<template>
  <div class="mx-auto flex w-full max-w-[60rem] flex-col gap-6" data-section="cover-letter">
    <div
      v-if="requestError"
      class="rounded-md bg-danger-soft p-5"
      role="alert"
      data-error="request"
    >
      <p class="m-0 text-danger">{{ requestError }}</p>
    </div>

    <template v-if="currentId === null">
      <h2 class="m-0 text-xl leading-tight font-black">자소서 문장이 코드와 맞는지 봐요</h2>
      <p class="m-0 -mt-3 text-text-muted">
        자소서 문장마다 이 분석의 코드에서 근거를 찾아 확인됨·일부·못 찾음을 붙이고, 그 문장에서
        나올 면접 질문을 보여 드려요.
      </p>
      <CoverLetterInput
        v-model:text="text"
        v-model:save-original="saveOriginal"
        v-model:consent="consent"
        :submitting="submitting"
        :field-errors="fieldErrors"
        @submit="submit"
      />

      <section
        class="flex flex-col items-start gap-4"
        :class="materialOpen ? 'motion-drop rounded-sm bg-code-bg p-5' : ''"
        data-section="material"
      >
        <BaseButton
          v-if="!materialOpen"
          variant="secondary"
          size="sm"
          data-action="open-material"
          @click="materialOpen = true"
        >
          자소서가 아직 없어요 → 쓸 거리 찾기
        </BaseButton>
        <template v-else>
          <p class="m-0 text-text-muted">
            이 분석의 코드에서 자소서에 쓸 만한 소재를 찾아 드려요. 자소서를 대신 쓰지는 않아요.
          </p>
          <label class="flex min-h-11 cursor-pointer items-center gap-3">
            <input
              v-model="materialConsent"
              type="checkbox"
              class="size-5 shrink-0 accent-primary"
              data-input="material-consent"
            />
            <span>코드 요약이 AI(외부 LLM)로 보내져요. 결과는 나만 봐요</span>
          </label>
          <p
            v-if="materialError"
            class="m-0 text-sm text-danger"
            role="alert"
            data-error="material"
          >
            {{ materialError }}
          </p>
          <div class="flex flex-wrap items-center gap-2">
            <BaseButton
              :disabled="!materialConsent || materialBlocked"
              :loading="materialSubmitting"
              aria-describedby="cover-letter-material-remaining"
              data-action="submit-material"
              @click="submitMaterial"
            >
              쓸 거리 찾기
            </BaseButton>
            <AiRemainingNote id="cover-letter-material-remaining" kind="COVER_LETTER" />
          </div>
        </template>
      </section>
    </template>

    <template v-else>
      <BaseButton
        v-if="!checkDone"
        variant="secondary"
        size="sm"
        class="self-start"
        data-action="new-check"
        @click="newCheck"
      >
        새 자소서 확인하기
      </BaseButton>

      <div
        v-if="loadError"
        class="flex flex-col items-start gap-3 rounded-md bg-danger-soft p-5"
        role="alert"
        data-error="load"
      >
        <p class="m-0 text-danger">{{ loadError }}</p>
        <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="recheck">
          다시 시도
        </BaseButton>
      </div>

      <p v-if="current === null && !loadError" role="status" class="m-0 text-text-muted">
        불러오는 중
      </p>
      <div
        v-else-if="current?.status === 'PENDING'"
        class="flex flex-col items-start gap-4"
        data-state="pending"
      >
        <WayBuddy :size="124" prop="scarf" pose="tilt" mood="think" />
        <p role="status" class="m-0 text-xl font-bold">
          {{ current.mode === 'MATERIAL' ? '코드에서 쓸 거리를 찾는 중…' : '코드와 대조하는 중…' }}
        </p>
        <template v-if="timedOut">
          <p class="m-0 text-warning" data-message="timeout">예상보다 오래 걸리고 있어요.</p>
          <BaseButton variant="secondary" size="sm" data-action="recheck" @click="recheck">
            상태 다시 확인
          </BaseButton>
        </template>
      </div>
      <div
        v-else-if="current?.status === 'FAILED'"
        class="flex flex-col items-start gap-5"
        data-state="failed"
      >
        <p class="m-0 text-danger">{{ current.errorMessage }}</p>
        <BaseButton data-action="resend" @click="resend">다시 보내기</BaseButton>
      </div>
      <CoverLetterMaterial
        v-else-if="current?.status === 'DONE' && current.mode === 'MATERIAL'"
        :check="current"
      />
      <CoverLetterResult v-else-if="current?.status === 'DONE'" :check="current">
        <template #actions>
          <BaseButton variant="secondary" size="sm" data-action="new-check" @click="newCheck">
            새 자소서 확인하기
          </BaseButton>
        </template>
      </CoverLetterResult>
    </template>

    <CoverLetterHistory
      :items="history"
      :current-id="currentId"
      :loading="historyLoading"
      :error="historyError"
      @open="openCheck"
      @changed="onHistoryChanged"
      @retry="loadHistory"
    />

    <ConfirmDialog
      v-model:open="leaveOpen"
      v-bind="leaveDialogProps"
      @confirm="leave"
      @cancel="stay"
    />
  </div>
</template>
