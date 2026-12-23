<script setup>
// UX-8 AC31 흐름 "내 말로" 단계: 쓰는 칸 위에 도움 한 줄, 제출(202) → PENDING이면 2초마다 내 설명 목록을 다시 불러 첨삭을 기다린다.
// 첨삭은 내 글 구절에 빨간 펜(RedPen, 판정 글자 함께) + 짚은 것·빠진 것·틀린 말 세 판(UX-17 시안 S-Proof. 항목의 "N단계"를 누르면 그 단계 읽기 화면). passed면 "설명할 수 있음" 배지와 면접 단계 버튼, 아니면 빠진 점·틀린 점과 "다시 써 보기".
// FAILED면 "다시 시도"(오늘 횟수에 세지 않음), 429면 한도 문구(서버 메시지).
import { computed, onMounted, ref, watch } from 'vue'
import { fetchFlowSelfExplanations, requestFlowSelfExplanation } from '@/api/analyses'
import { transcribeFlowExplanation } from '@/api/interviews'
import { errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import { LEAVE_DIALOG, useLeaveGuard } from '@/composables/useLeaveGuard'
import { useSessionDraft } from '@/composables/useSessionDraft'
import { useAuthStore } from '@/stores/auth'
import { ArrowRight, Check, Plus, X } from 'lucide-vue-next'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import RedPen from '@/components/motion/RedPen.vue'
import VoiceAnswerRecorder from '@/components/interview/voice/VoiceAnswerRecorder.vue'
import CodeNameChips from '@/components/interview/voice/CodeNameChips.vue'
import { codeNames } from '@/utils/codeNames'
import FlowBar from './FlowBar.vue'
import FlowCelebration from './FlowCelebration.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  unitId: { type: Number, required: true },
  /** 이 흐름이 지나는 파일 경로. 받아쓴 코드 이름을 고칠 때 이름으로 보인다 */
  paths: { type: Array, default: () => [] },
  title: { type: String, default: '' },
})
const emit = defineEmits(['next', 'go-step', 'explained', 'back'])

const MIN = 30
const MAX = 1000
const VERDICT = {
  CORRECT: { label: '맞음', mark: '○', variant: 'underline', tone: 'ok' },
  PARTIAL: { label: '부분', mark: '△', variant: 'underline', tone: 'pen' },
  MISSING: { label: '빠짐', mark: '＋', variant: 'underline', tone: 'pen' },
  WRONG: { label: '틀린 말', mark: '／', variant: 'strike', tone: 'pen' },
}

// 쓰던 글은 sessionStorage vibenote.flowExplain.{회원 id}.{분석 id}.{흐름 id}에 두어, 읽기 단계로 코드를 다시 보러 갔다 와도 남는다 (Codex P2).
// 제출에 성공하면 지운다
const auth = useAuthStore()
const draftKey = () =>
  `vibenote.flowExplain.${auth.user?.id ?? 0}.${props.analysisId}.${props.unitId}`
const { text, reload: reloadDraft, discard: discardDraft } = useSessionDraft(draftKey)
const sending = ref(false)
const error = ref('')
const loadError = ref('')
const latest = ref(null)
const loaded = ref(false)
/** "다시 써 보기"를 누르면 지난 결과 대신 쓰는 칸을 보인다 */
// 쓰던 초안이 있으면 지난 결과 대신 쓰는 칸을 연다
const rewriting = ref(text.value.trim() !== '')
let waitingId = null

// UX-17 AC32: 말로 설명하면 받아쓴 글을 쓰던 글 아래에 붙인다 (쓰던 글은 지우지 않는다)
const recording = ref(false)
/** 녹음 중·받아쓰는 중. 보내지 못한 녹음만 남았으면 거짓이라 글로 쓴 설명은 보낼 수 있다 */
const speaking = ref(false)
const {
  open: leaveOpen,
  stay: leaveStay,
  leave: leaveGo,
} = useLeaveGuard(recording, { queryKeys: ['stage'] })
const leaveDialog = {
  ...LEAVE_DIALOG,
  title: '녹음이 사라져요',
  message: '아직 글로 받아쓰지 않은 녹음이 있어요. 떠나면 녹음은 되돌릴 수 없어요.',
}
const voiceNote = ref('')
const textarea = ref(null)
const names = computed(() => codeNames(props.paths))
const transcribe = (blob, seconds) =>
  transcribeFlowExplanation(props.analysisId, props.unitId, blob, seconds)
function onTranscribed({ text: said, sample }) {
  if (!said.trim()) return
  const before = text.value.trim()
  text.value = before ? `${before}\n${said.trim()}` : said.trim()
  voiceNote.value = sample
    ? '연습용 서버라 실제 목소리 대신 예시 글을 넣었어요. 배포된 사이트에서는 말한 내용을 받아써요.'
    : '말한 대로 받아쓴 글이에요. 다르게 적힌 곳이 있으면 고친 뒤 첨삭을 받아 보세요.'
}

const length = computed(() => [...text.value.trim()].length)
const canSend = computed(
  () => length.value >= MIN && length.value <= MAX && !sending.value && !speaking.value,
)
const pending = computed(() => latest.value?.status === 'PENDING')
const result = computed(() => (latest.value?.status === 'DONE' ? latest.value.result : null))
const passed = computed(() => latest.value?.status === 'DONE' && latest.value.passed === true)
// FR-1d AC51: 축하는 이 화면에서 보낸 설명이 통과한 그때만 (다시 연 통과 결과에는 없다)
const celebrating = ref(false)
const showForm = computed(
  () => !pending.value && (rewriting.value || !latest.value || latest.value.status === 'FAILED'),
)

const formId = computed(() => `flow-explain-form-${props.unitId}`)
const GROUPS = [
  {
    key: 'hit',
    label: '짚은 것',
    icon: Check,
    tone: 'bg-success-soft',
    of: ['CORRECT', 'PARTIAL'],
  },
  { key: 'missing', label: '빠진 것', icon: Plus, tone: 'bg-primary-soft', of: ['MISSING'] },
  { key: 'wrong', label: '틀린 말', icon: X, tone: 'bg-danger-soft', of: ['WRONG'] },
]
const groups = computed(() => {
  const list = (result.value?.items ?? []).map((item, i) => ({
    key: `flow-self-${i}`,
    verdict: item.verdict,
    partial: item.verdict === 'PARTIAL',
    comment: item.comment,
    stepOrder: item.stepOrder ?? null,
  }))
  return GROUPS.map((g) => ({ ...g, items: list.filter((i) => g.of.includes(i.verdict)) }))
})

/** 내 글을 첨삭 구절로 나눈다 (FileSelfExplain과 같은 규칙: 처음 나온 곳 하나, 겹치면 앞 것) */
const segments = computed(() => {
  const body = latest.value?.text ?? ''
  const marks = []
  for (const item of result.value?.items ?? []) {
    if (!item.quote) continue
    const at = body.indexOf(item.quote)
    if (at < 0) continue
    let end = at + item.quote.length
    // 문장 끝 부호까지 함께 표시한다. 두면 표시 뒤에서 줄이 바뀌어 다음 줄이 "."으로 시작한다
    while (/[.,!?]/.test(body[end] ?? '')) end += 1
    if (marks.some((m) => at < m.end && end > m.start)) continue
    marks.push({ start: at, end, verdict: item.verdict })
  }
  marks.sort((a, b) => a.start - b.start)
  const out = []
  let pos = 0
  for (const m of marks) {
    if (m.start > pos) out.push({ text: body.slice(pos, m.start) })
    out.push({ text: body.slice(m.start, m.end), verdict: m.verdict })
    pos = m.end
  }
  if (pos < body.length) out.push({ text: body.slice(pos) })
  return out
})

const polling = usePolling(
  async (isCurrent) => {
    const { items: list } = await fetchFlowSelfExplanations(props.analysisId, props.unitId)
    if (!isCurrent()) return false
    loaded.value = true
    loadError.value = ''
    latest.value = list[0] ?? null
    // 다시 연 화면에서 만난 처리 중 첨삭도 기다린다: 끝나면 통과를 부모 진행에 알린다 (Codex P2)
    if (latest.value?.status === 'PENDING') {
      waitingId = latest.value.id
      return true
    }
    if (waitingId != null && latest.value?.id === waitingId) {
      waitingId = null
      if (latest.value.status === 'DONE' && latest.value.passed) {
        celebrating.value = true
        emit('explained')
      }
      // 첨삭 생성이 실패하면 보낸 글을 쓰는 칸에 되돌려 다시 쓰지 않아도 되게 (Codex P2)
      if (latest.value.status === 'FAILED' && !text.value.trim())
        text.value = latest.value.text ?? ''
    }
    return false
  },
  {
    // 몇 번까지 다시 볼지는 usePolling이 정한다 (강사 리뷰 14). 첫 조회부터 실패하면 바로, 첨삭을 기다리던 중이면 멈췄을 때 알린다
    onError: (e, { stopped }) => {
      if (stopped || latest.value === null) {
        loaded.value = true
        loadError.value = errorMessage(e)
      }
    },
  },
)

function recheck() {
  loadError.value = ''
  polling.start()
}

async function send() {
  if (!canSend.value) return
  sending.value = true
  error.value = ''
  const body = text.value.trim()
  const sentKey = draftKey()
  try {
    const accepted = await requestFlowSelfExplanation(props.analysisId, props.unitId, body)
    // 기다리는 사이 다른 흐름으로 옮겼거나 단계를 떠났어도 보낸 글의 초안은 지운다. 고친 글은 남긴다
    const moved = sentKey !== draftKey()
    if (moved || text.value.trim() === body) discardDraft(sentKey)
    if (moved) return
    waitingId = accepted.id
    latest.value = { id: accepted.id, status: 'PENDING', text: body, result: null, passed: null }
    rewriting.value = false
    polling.start()
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    sending.value = false
  }
}

function rewrite() {
  rewriting.value = true
  text.value = text.value || (latest.value?.text ?? '')
}

onMounted(() => polling.start())
watch(
  () => props.unitId,
  () => {
    latest.value = null
    loaded.value = false
    waitingId = null
    reloadDraft()
    rewriting.value = text.value.trim() !== ''
    polling.start()
  },
)
</script>

<template>
  <div class="flex min-w-0 flex-1 flex-col" data-section="flow-explain">
    <div class="mx-auto flex w-full max-w-[45rem] min-w-0 flex-col gap-4 pb-6">
      <p v-if="!loaded" class="m-0 text-text-muted">불러오는 중…</p>
      <template v-else>
        <div v-if="loadError" class="flex flex-wrap items-center gap-3">
          <p class="m-0 text-sm text-danger" role="alert">{{ loadError }}</p>
          <BaseButton
            type="button"
            variant="secondary"
            size="sm"
            data-action="recheck"
            @click="recheck"
            >다시 확인</BaseButton
          >
        </div>
        <form
          v-if="showForm"
          :id="formId"
          class="flex flex-col gap-3"
          data-form="flow-explain"
          @submit.prevent="send"
        >
          <!-- 캐릭터가 묻고 내가 설명한다 (시안 explain) -->
          <div class="flex items-center gap-4 pb-1 sm:gap-6">
            <WayBuddy :size="168" mood="curious" class="max-sm:hidden" />
            <WayBuddy :size="96" mood="curious" class="sm:hidden" />
            <label
              class="way-pop relative min-w-0 rounded-md rounded-bl-[4px] bg-primary px-5 py-4 text-lg leading-snug font-black break-keep text-on-solid sm:px-6 sm:py-5 sm:text-xl"
              :for="`flow-explain-${unitId}`"
            >
              요청이 들어와서 돌아갈 때까지, 내 말로 쓰거나 말해 보세요
            </label>
          </div>
          <textarea
            :id="`flow-explain-${unitId}`"
            ref="textarea"
            v-model="text"
            rows="7"
            :maxlength="MAX + 50"
            class="min-h-40 rounded-sm border-2 border-border-input bg-bg p-4 text-base leading-relaxed focus-visible:outline-2 sm:p-5 focus-visible:outline-offset-2 focus-visible:outline-primary"
            placeholder="예: 버튼을 누르면 화면이 어떤 주소로 무엇을 보내고, 컨트롤러는 무엇을 검사하고, 서비스는 무엇을 확인한 뒤 DB에서 무엇을 읽거나 저장하는지 차례로 써 보세요."
            data-field="flow-explain-text"
          />
          <p v-if="voiceNote" class="m-0 text-base" role="status" data-message="transcript">
            {{ voiceNote }}
          </p>
          <CodeNameChips v-if="voiceNote" v-model="text" :names="names" :input="textarea" />
          <div class="flex flex-wrap items-center justify-between gap-3">
            <VoiceAnswerRecorder
              :transcribe="transcribe"
              label="말로 설명하기"
              :disabled="sending"
              @started="voiceNote = ''"
              @transcribed="onTranscribed"
              @busy="recording = $event"
              @working="speaking = $event"
            />
            <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-error="flow-explain">
              {{ error }}
            </p>
            <p
              v-else-if="latest?.status === 'FAILED'"
              class="m-0 text-sm text-danger"
              role="status"
              data-state="failed"
            >
              첨삭을 만들지 못했어요. 오늘 횟수에는 세지 않아요. 다시 보내 주세요.
            </p>
            <p
              class="m-0 ms-auto font-num text-xs"
              :class="length > MAX ? 'text-danger' : 'text-text-muted'"
              data-field="length"
            >
              {{ length }} / {{ MAX }}자 (30자 이상)
            </p>
          </div>
        </form>

        <div v-if="pending" class="flex flex-col items-center gap-6 py-8 text-center">
          <WayBuddy :size="168" mood="think" />
          <p class="m-0 text-xl font-black" role="status" data-state="pending">
            첨삭하는 중이에요…
          </p>
        </div>
        <section
          v-else-if="result && !rewriting"
          class="flex flex-col gap-5"
          aria-label="첨삭 결과"
          data-section="flow-explain-result"
        >
          <FlowCelebration v-if="celebrating && passed" :title="title" :unit-id="unitId" />
          <p
            class="m-0 rounded-md border-2 border-border px-5 py-4 text-base leading-relaxed wrap-anywhere whitespace-pre-wrap sm:px-6 sm:py-5"
            data-field="my-text"
          >
            <template v-for="(s, i) in segments" :key="i">
              <span v-if="s.verdict" :data-mark="s.verdict" :title="VERDICT[s.verdict]?.label">
                <RedPen
                  :variant="VERDICT[s.verdict].variant"
                  :tone="VERDICT[s.verdict].tone"
                  :label="VERDICT[s.verdict].label"
                  play
                  >{{ s.text
                  }}<sup class="text-pen" aria-hidden="true">{{
                    `\u2060${VERDICT[s.verdict].mark}`
                  }}</sup></RedPen
                >
              </span>
              <template v-else>{{ s.text }}</template>
            </template>
          </p>
          <!-- UX-17 시안 S-Proof: 짚은 것·빠진 것·틀린 말을 한 줄에. 누르면 근거 단계로 간다 -->
          <div class="flex flex-col gap-3" data-field="tally">
            <section
              v-for="g in groups"
              :key="g.key"
              class="flex min-w-0 flex-col gap-2 rounded-md px-5 py-4"
              :class="g.items.length ? g.tone : 'bg-surface-2 text-text-muted'"
              :data-group="g.key"
            >
              <h3 class="m-0 flex items-center gap-2 text-base font-black">
                <component
                  :is="g.icon"
                  class="size-5 shrink-0"
                  stroke-width="3"
                  aria-hidden="true"
                />
                {{ g.label }} <span class="ms-auto font-num">{{ g.items.length }}</span>
              </h3>
              <ul
                v-if="g.items.length"
                class="m-0 flex list-none flex-col gap-1 p-0 text-sm"
                data-section="flow-explain-items"
              >
                <li v-for="item in g.items" :key="item.key" :data-verdict="item.verdict">
                  <button
                    v-if="item.stepOrder != null"
                    type="button"
                    class="-mx-2 flex min-h-11 w-[calc(100%+1rem)] cursor-pointer flex-col items-start justify-center rounded-sm px-2 py-1 text-left hover:bg-text/8 focus-visible:outline-2 focus-visible:outline-primary"
                    :data-evidence="item.key"
                    @click="emit('go-step', item.stepOrder)"
                  >
                    <span class="wrap-anywhere"><InlineCode :text="item.comment" /></span>
                    <span class="text-sm font-semibold underline underline-offset-4"
                      >{{ item.stepOrder }}단계{{ item.partial ? ' · 부분만 맞음' : '' }}</span
                    >
                  </button>
                  <p v-else class="m-0 py-1 wrap-anywhere">
                    <InlineCode :text="item.comment" />{{ item.partial ? ' (부분만 맞음)' : '' }}
                  </p>
                </li>
              </ul>
            </section>
          </div>
          <p class="m-0 flex flex-wrap items-center gap-2 text-base" data-field="feedback">
            <BaseBadge v-if="passed" tone="success" data-badge="explained"
              >설명할 수 있음</BaseBadge
            >
            <span class="wrap-anywhere">{{ result.feedback }}</span> <FactBadge kind="ai" />
          </p>
        </section>
      </template>
    </div>
    <FlowBar>
      <template #back><slot name="back" /></template>
      <BaseButton
        v-if="showForm"
        type="submit"
        :form="formId"
        :disabled="!canSend"
        :loading="sending"
        data-action="send-flow-explain"
      >
        첨삭 받기
      </BaseButton>
      <BaseButton
        v-if="celebrating && passed && result && !rewriting"
        variant="ghost"
        class="max-sm:hidden"
        data-action="explain-back"
        @click="emit('back')"
      >
        배우기로
      </BaseButton>
      <template v-if="!showForm && result && !rewriting">
        <BaseButton
          v-if="!(celebrating && passed)"
          :variant="passed ? 'secondary' : 'primary'"
          data-action="explain-rewrite"
          @click="rewrite"
        >
          다시 써 보기
        </BaseButton>
        <BaseButton v-if="passed" data-action="explain-next" @click="emit('next')">
          면접 질문으로 <ArrowRight class="size-5" aria-hidden="true" />
        </BaseButton>
      </template>
    </FlowBar>
    <ConfirmDialog
      v-model:open="leaveOpen"
      v-bind="leaveDialog"
      @confirm="leaveGo"
      @cancel="leaveStay"
    />
  </div>
</template>
