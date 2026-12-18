<script setup>
// "내 말로 설명하기" (WP-7 AC32·AC33, G10). 카드를 내 말로 쓰면 AI가 맞게 짚은 점·빠진 점·틀린 점과 복습 평가 제안을 준다.
// 카드 상세(SC-10)와 오늘 복습(SC-29)이 함께 쓴다. 처리 중이면 2초마다 다시 부르고, 결과의 제안 평가는 부모에게 알린다
// (오늘 복습은 그 버튼을 강조만 하고 평가는 사람이 누른다). 내 글은 나만 보고 지울 수 있다(오늘 사용 횟수는 그대로).
// 비회원에게는 부모가 그리지 않는다.
// NU-3 AC34: 카드 상세(compact 아님)는 받은 최근 5개 중 피드백을 받은(DONE) 기록을 "지난 설명 보기"(접힘)에 날짜·제안 평가로 보이고,
// 2개 이상이면 "설명 기록 비교"로 ExplanationDiff(단어 diff·결과 수 변화)를 연다. 오늘 복습(compact)은 그대로다.
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { usePolling } from '@/composables/usePolling'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import {
  deleteSelfExplanation,
  fetchMySelfExplanations,
  fetchSelfExplanation,
  requestSelfExplanation,
} from '@/api/concepts'
import { errorDetails, errorMessage } from '@/api/http'
import BaseButton from '@/components/common/BaseButton.vue'
import ExplanationDiff from '@/components/concept/ExplanationDiff.vue'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import { useAiUsageStore } from '@/stores/aiUsage'
import { GRADES, monthDayLabel } from '@/utils/reviewGrade'

const MIN = 30
const MAX = 1000
const POLL_MS = 2000
/** 폴링 중 오류를 몇 번까지 다시 부를지 (한 번 실패로 영영 멈추지 않게) */
const POLL_RETRIES = 1

const props = defineProps({
  conceptId: { type: Number, required: true },
  /** 오늘 복습 안에서 쓰면 제목을 작게, 지난 설명은 오늘 쓴 것만 불러온다 */
  compact: { type: Boolean, default: false },
  /** 같은 경로에서도 이 쿼리가 바뀌면 떠나기로 보고 묻는다 (NU-3: 복습 한 화면의 탭 ?tab=, Codex P2) */
  guardQuery: { type: Array, default: () => [] },
})

/** 결과의 제안 평가('AGAIN'|'HARD'|'GOOD'|'EASY') 또는 null */
const emit = defineEmits(['suggest'])

const usage = useAiUsageStore()
const draft = ref('')
// UC-5 P2: 보내지 않은 설명이 있으면 다른 화면으로 갈 때 묻는다
const {
  open: leaveOpen,
  stay: leaveStay,
  leave: leaveGo,
  dialog: leaveDialog,
} = useLeaveGuard(() => draft.value.trim().length > 0, { queryKeys: props.guardQuery })
const current = ref(null)
const sending = ref(false)
const deleting = ref(false)
const error = ref('')
const fieldError = ref('')
let disposed = false
let pollErrors = 0
/** 새로 보내기 시작했으면 늦게 온 지난 목록으로 덮어쓰지 않는다 (Codex 리뷰) */
let sentHere = false
/** 다시 시도까지 실패해 폴링이 멈췄다: 다시 불러오기를 보인다 (Codex 리뷰) */
const stalled = ref(false)

const length = computed(() => [...draft.value.trim()].length)
const tooShort = computed(() => length.value < MIN)
const tooLong = computed(() => length.value > MAX)
const pending = computed(() => current.value?.status === 'PENDING')
const blocked = computed(() => usage.isBlocked('SELF_EXPLANATION'))
const canSend = computed(
  () =>
    !sending.value &&
    !deleting.value &&
    !pending.value &&
    !blocked.value &&
    !tooShort.value &&
    !tooLong.value,
)
const noteId = computed(() => `self-explain-remaining-${props.conceptId}`)

// 지난 설명 (AC34, compact 아님): 최근 순. 새 설명이 DONE이 되면 앞에 더하고 지우면 뺀다
const history = ref([])
const comparing = ref(false)
const doneHistory = computed(() => history.value.filter((item) => item.status === 'DONE'))
const canCompare = computed(() => doneHistory.value.length >= 2)
const compareReasonId = computed(() => `self-explain-compare-reason-${props.conceptId}`)
function historyDate(item) {
  const at = typeof item.requestedAt === 'string' ? item.requestedAt : ''
  return at ? `${monthDayLabel(at.slice(0, 10))} ${at.slice(11, 16)}`.trim() : ''
}
function remember(explanation) {
  if (props.compact || explanation?.status !== 'DONE') return
  history.value = [explanation, ...history.value.filter((item) => item.id !== explanation.id)]
}
function forget(id) {
  history.value = history.value.filter((item) => item.id !== id)
  if (!canCompare.value) comparing.value = false
}
const gradeLabel = (value) => GRADES.find((g) => g.value === value)?.label ?? value

const FAILED_TEXT = {
  LLM_502: 'AI 응답을 읽지 못했어요. 다시 요청해 주세요 (횟수는 차감하지 않았어요).',
  CONCEPT_404: '카드가 비공개로 바뀌어 피드백을 만들지 못했어요.',
}

/** 브라우저 기준 오늘(YYYY-MM-DD) */
function today() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

function show(explanation) {
  current.value = explanation
  pollErrors = 0
  stalled.value = false
  emit('suggest', explanation?.status === 'DONE' ? explanation.result?.suggestedGrade : null)
  remember(explanation)
  if (explanation?.status === 'PENDING') {
    if (!disposed) polling.start({ delay: POLL_MS })
  } else {
    polling.stop()
    if (explanation) usage.refresh()
  }
}

// 처리 중이면 2초마다 다시 부른다. 끝나면(DONE·FAILED) 멈추고, 화면을 떠나면 usePolling이 멈춘다
const polling = usePolling(
  async (isCurrent) => {
    if (!current.value || disposed) return false
    try {
      const next = await fetchSelfExplanation(current.value.id)
      if (!isCurrent()) return false
      pollErrors = 0
      current.value = next
      if (next.status === 'PENDING') return true
      show(next)
    } catch (e) {
      if (!isCurrent()) return false
      if (pollErrors < POLL_RETRIES) {
        pollErrors += 1
        return true
      }
      error.value = errorMessage(e)
      stalled.value = true
    }
    return false
  },
  { interval: POLL_MS },
)

async function load() {
  try {
    const { items } = await fetchMySelfExplanations(props.conceptId)
    if (!props.compact && !disposed) {
      // 방금 보낸 설명이 먼저 DONE이 됐으면 그것을 앞에 남긴다
      const known = new Set(history.value.map((item) => item.id))
      history.value = [...history.value, ...(items ?? []).filter((item) => !known.has(item.id))]
    }
    // 오늘 복습은 답을 보기 전에 떠올려 쓰는 자리라, 지난날 결과(빠진 점·틀린 점)와 그때의 제안을 미리 보이지 않는다
    const last = props.compact
      ? items.find((item) => item.requestedAt?.startsWith(today()))
      : items[0]
    if (last && !disposed && !sentHere) show(last)
  } catch {
    // 지난 설명을 못 불러와도 새로 쓰는 데는 지장이 없다
  }
}

async function send() {
  if (!canSend.value) return
  sentHere = true
  sending.value = true
  error.value = ''
  fieldError.value = ''
  try {
    const text = draft.value.trim()
    const { id } = await requestSelfExplanation(props.conceptId, text)
    usage.refresh()
    draft.value = ''
    let first
    try {
      first = await fetchSelfExplanation(id)
    } catch {
      // 접수는 됐으니 처리 중으로 두고 폴링이 다시 부른다
      first = { id, conceptId: props.conceptId, status: 'PENDING', text, result: null }
    }
    if (!disposed) show(first)
  } catch (e) {
    fieldError.value = errorDetails(e)?.text ?? ''
    error.value = fieldError.value ? '' : errorMessage(e)
    usage.refresh()
  } finally {
    sending.value = false
  }
}

/** 멈춘 폴링을 같은 설명으로 다시 시작한다 */
function resume() {
  error.value = ''
  stalled.value = false
  pollErrors = 0
  polling.start()
}

async function remove() {
  if (!current.value) return
  // 지우는 사이 새 설명이 보이게 됐으면(보내기와 겹침) 늦게 끝난 삭제가 그것을 비우지 않는다 (#431)
  const id = current.value.id
  deleting.value = true
  error.value = ''
  try {
    await deleteSelfExplanation(id)
    forget(id)
    if (current.value?.id !== id) return
    polling.stop()
    current.value = null
    emit('suggest', null)
  } catch (e) {
    if (current.value?.id === id) error.value = errorMessage(e)
  } finally {
    deleting.value = false
  }
}

onMounted(load)
onBeforeUnmount(() => {
  disposed = true
})
</script>

<template>
  <section :class="compact ? 'mt-4 min-w-0' : 'mt-8 min-w-0'" data-section="self-explain">
    <component :is="compact ? 'h3' : 'h2'" :class="compact ? 'm-0 text-base' : 'mt-0 mb-1 text-lg'">
      내 말로 설명하기
    </component>
    <p class="m-0 mb-2 text-sm text-text-muted">
      카드를 보지 않고 내 말로 설명해 보세요. AI가 빠진 점과 틀린 점을 짚고 복습 평가를 제안해요.
      글은 나만 봐요.
    </p>

    <label :for="`self-explain-${conceptId}`" class="sr-only">내 설명</label>
    <textarea
      :id="`self-explain-${conceptId}`"
      v-model="draft"
      name="text"
      rows="4"
      :readonly="sending || pending"
      :aria-invalid="tooLong || Boolean(fieldError) || undefined"
      :aria-describedby="`self-explain-count-${conceptId} ${noteId}`"
      class="w-full rounded-sm border border-border bg-surface px-3 py-2 text-text read-only:bg-bg read-only:text-text-muted"
      placeholder="예: 이 개념은 … 할 때 쓰고, … 때문에 필요하다."
    />
    <div class="mt-1 flex flex-wrap items-center justify-between gap-2">
      <p
        :id="`self-explain-count-${conceptId}`"
        class="m-0 text-xs"
        :class="tooLong ? 'text-danger' : 'text-text-muted'"
      >
        {{ length }}/{{ MAX }}자 · {{ MIN }}자 이상
      </p>
      <BaseButton
        size="sm"
        :disabled="!canSend"
        :loading="sending"
        loading-label="보내는 중…"
        data-action="self-explain"
        @click="send"
      >
        피드백 받기
      </BaseButton>
    </div>
    <AiRemainingNote :id="noteId" kind="SELF_EXPLANATION" class="mt-1" />
    <p v-if="fieldError" class="m-0 mt-1 text-sm text-danger" data-field-error="text">
      {{ fieldError }}
    </p>
    <p v-if="error" class="m-0 mt-1 text-sm text-danger" role="alert">{{ error }}</p>

    <div
      v-if="current"
      class="mt-3 rounded-sm border border-border bg-bg p-3"
      data-self-explanation
      :data-status="current.status"
    >
      <p class="m-0 text-xs text-text-muted">내가 쓴 설명</p>
      <p class="m-0 mt-1 break-words whitespace-pre-wrap text-text">{{ current.text }}</p>

      <template v-if="pending">
        <p class="m-0 mt-3 text-sm text-text-muted" role="status">AI가 설명을 읽는 중이에요…</p>
        <BaseButton
          v-if="stalled"
          variant="secondary"
          size="sm"
          class="mt-2"
          data-action="self-explain-resume"
          @click="resume"
        >
          다시 불러오기
        </BaseButton>
      </template>
      <p
        v-else-if="current.status === 'FAILED'"
        class="m-0 mt-3 text-sm text-warning"
        role="status"
      >
        {{
          FAILED_TEXT[current.errorCode] ??
          '피드백을 만들지 못했어요. 다시 요청해 주세요 (횟수는 차감하지 않았어요).'
        }}
      </p>
      <div v-else-if="current.result" class="mt-3 flex flex-col gap-2 text-sm" role="status">
        <p class="m-0" data-suggested-grade>
          제안 평가:
          <strong class="text-primary">{{ gradeLabel(current.result.suggestedGrade) }}</strong>
          <span class="text-text-muted"> (평가는 직접 눌러요)</span>
        </p>
        <div v-if="current.result.covered.length" data-list="covered">
          <p class="m-0 font-semibold text-success">맞게 짚은 점</p>
          <ul class="m-0 pl-5">
            <li v-for="(item, i) in current.result.covered" :key="`c${i}`">{{ item }}</li>
          </ul>
        </div>
        <div v-if="current.result.missing.length" data-list="missing">
          <p class="m-0 font-semibold text-warning">빠진 점</p>
          <ul class="m-0 pl-5">
            <li v-for="(item, i) in current.result.missing" :key="`m${i}`">{{ item }}</li>
          </ul>
        </div>
        <div v-if="current.result.incorrect.length" data-list="incorrect">
          <p class="m-0 font-semibold text-danger">틀린 설명</p>
          <ul class="m-0 pl-5">
            <li v-for="(item, i) in current.result.incorrect" :key="`i${i}`">{{ item }}</li>
          </ul>
        </div>
        <p class="m-0 text-text">{{ current.result.feedback }}</p>
      </div>

      <BaseButton
        v-if="!pending"
        class="mt-3"
        size="sm"
        variant="ghost"
        :loading="deleting"
        data-action="self-explain-delete"
        @click="remove"
      >
        내 글 지우기
      </BaseButton>
    </div>
    <details
      v-if="!compact && doneHistory.length > 0"
      class="mt-3 rounded-sm border border-border bg-surface px-3 [&[open]]:pb-3"
      data-section="self-explain-history"
    >
      <summary
        class="-mx-3 flex min-h-11 cursor-pointer items-center rounded-sm px-3 text-sm font-semibold text-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      >
        지난 설명 보기 ({{ doneHistory.length }})
      </summary>
      <ol class="m-0 flex list-none flex-col gap-1 p-0 text-sm">
        <li
          v-for="item in doneHistory"
          :key="item.id"
          :data-history-id="item.id"
          class="flex flex-wrap items-baseline gap-x-2"
        >
          <span class="font-num text-text-muted">{{ historyDate(item) }}</span>
          <span>제안 평가 {{ gradeLabel(item.result?.suggestedGrade) }}</span>
          <span class="min-w-0 flex-1 truncate text-text-muted">{{ item.text }}</span>
        </li>
      </ol>
      <div class="mt-2 flex flex-wrap items-center gap-2">
        <BaseButton
          size="sm"
          variant="secondary"
          :disabled="!canCompare"
          :aria-expanded="canCompare ? String(comparing) : undefined"
          :aria-describedby="canCompare ? undefined : compareReasonId"
          data-action="compare-explanations"
          @click="comparing = !comparing"
        >
          설명 기록 비교
        </BaseButton>
        <p v-if="!canCompare" :id="compareReasonId" class="m-0 text-xs text-text-muted">
          피드백을 받은 설명이 2개 이상 있어야 비교할 수 있어요
        </p>
      </div>
      <ExplanationDiff v-if="comparing && canCompare" :items="doneHistory" />
    </details>
    <ConfirmDialog
      v-model:open="leaveOpen"
      v-bind="leaveDialog"
      @confirm="leaveGo"
      @cancel="leaveStay"
    />
  </section>
</template>
