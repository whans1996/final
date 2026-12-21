<script setup>
// UX-8 AC31 흐름 "내 말로" 단계: 쓰는 칸 위에 도움 한 줄, 제출(202) → PENDING이면 2초마다 내 설명 목록을 다시 불러 첨삭을 기다린다.
// 첨삭은 파일 단위 내 말로 설명(FileSelfExplain)과 같은 모양: 내 글 구절에 빨간 펜(RedPen, 판정 글자 함께) + 근거 항목(EvidenceLink,
// stepOrder는 "N단계" 칩. 누르면 그 단계 읽기 화면). passed면 "설명할 수 있음" 배지와 면접 단계 버튼, 아니면 빠진 점·틀린 점과 "다시 써 보기".
// FAILED면 "다시 시도"(오늘 횟수에 세지 않음), 429면 한도 문구(서버 메시지).
import { computed, onMounted, ref, watch } from 'vue'
import { fetchFlowSelfExplanations, requestFlowSelfExplanation } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import { useAuthStore } from '@/stores/auth'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import EvidenceLink from '@/components/analysis/EvidenceLink.vue'
import RedPen from '@/components/motion/RedPen.vue'
import FlowCelebration from './FlowCelebration.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  unitId: { type: Number, required: true },
})
const emit = defineEmits(['next', 'go-step', 'explained'])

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
function readDraft() {
  try {
    return sessionStorage.getItem(draftKey()) ?? ''
  } catch {
    return ''
  }
}
const text = ref(readDraft())
watch(text, (value) => {
  try {
    if (value.trim()) sessionStorage.setItem(draftKey(), value)
    else sessionStorage.removeItem(draftKey())
  } catch {
    // 저장소를 못 쓰면 초안만 남지 않는다
  }
})
const sending = ref(false)
const error = ref('')
const loadError = ref('')
const latest = ref(null)
const loaded = ref(false)
/** "다시 써 보기"를 누르면 지난 결과 대신 쓰는 칸을 보인다 */
// 쓰던 초안이 있으면 지난 결과 대신 쓰는 칸을 연다
const rewriting = ref(text.value.trim() !== '')
let waitingId = null

const length = computed(() => [...text.value.trim()].length)
const canSend = computed(() => length.value >= MIN && length.value <= MAX && !sending.value)
const pending = computed(() => latest.value?.status === 'PENDING')
const result = computed(() => (latest.value?.status === 'DONE' ? latest.value.result : null))
const passed = computed(() => latest.value?.status === 'DONE' && latest.value.passed === true)
// FR-1d AC51: 축하는 이 화면에서 보낸 설명이 통과한 그때만 (다시 연 통과 결과에는 없다)
const celebrating = ref(false)
const showForm = computed(
  () => !pending.value && (rewriting.value || !latest.value || latest.value.status === 'FAILED'),
)

const tally = computed(() => {
  const items = result.value?.items ?? []
  const count = (...v) => items.filter((i) => v.includes(i.verdict)).length
  return { hit: count('CORRECT', 'PARTIAL'), missing: count('MISSING'), wrong: count('WRONG') }
})

/** 내 글을 첨삭 구절로 나눈다 (FileSelfExplain과 같은 규칙: 처음 나온 곳 하나, 겹치면 앞 것) */
const segments = computed(() => {
  const body = latest.value?.text ?? ''
  const marks = []
  for (const item of result.value?.items ?? []) {
    if (!item.quote) continue
    const at = body.indexOf(item.quote)
    if (at < 0) continue
    const end = at + item.quote.length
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

const items = computed(() =>
  (result.value?.items ?? []).map((item, i) => ({
    verdict: item.verdict,
    stepOrder: item.stepOrder ?? null,
    link: {
      key: `flow-self-${i}`,
      kind: [
        item.stepOrder != null ? `${item.stepOrder}단계` : null,
        VERDICT[item.verdict]?.label ?? item.verdict,
      ]
        .filter(Boolean)
        .join(' · '),
      name: item.comment,
      startLine: item.startLine,
      endLine: item.endLine,
      grade: null,
      description: null,
    },
  })),
)

const polling = usePolling(async (isCurrent) => {
  try {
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
  } catch (e) {
    if (!isCurrent()) return false
    loaded.value = true
    loadError.value = errorMessage(e)
    // 첨삭을 기다리는 중이면 한 번 실패해도 다음 폴링에서 다시 확인한다 (Codex P2)
    return latest.value?.status === 'PENDING'
  }
})

async function send() {
  if (!canSend.value) return
  sending.value = true
  error.value = ''
  const body = text.value.trim()
  try {
    const accepted = await requestFlowSelfExplanation(props.analysisId, props.unitId, body)
    waitingId = accepted.id
    latest.value = { id: accepted.id, status: 'PENDING', text: body, result: null, passed: null }
    rewriting.value = false
    text.value = ''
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
    text.value = readDraft()
    rewriting.value = text.value.trim() !== ''
    polling.start()
  },
)
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4" data-section="flow-explain">
    <p v-if="!loaded" class="m-0 text-sm text-text-muted">불러오는 중…</p>
    <template v-else>
      <p v-if="loadError" class="m-0 text-sm text-danger" role="alert">{{ loadError }}</p>
      <form
        v-if="showForm"
        class="flex flex-col gap-2"
        data-form="flow-explain"
        @submit.prevent="send"
      >
        <label class="text-sm font-semibold" :for="`flow-explain-${unitId}`">
          요청이 어디로 들어와서 어디를 거쳐 무엇을 돌려주는지 써 보세요
        </label>
        <textarea
          :id="`flow-explain-${unitId}`"
          v-model="text"
          rows="5"
          :maxlength="MAX + 50"
          class="rounded-sm border border-border bg-bg p-2 text-sm"
          placeholder="예: 화면의 addTodo가 POST /api/todos로 보내면 컨트롤러가 @Valid로 검사하고, 서비스가 사용자 id를 붙여 매퍼로 저장해요."
          data-field="flow-explain-text"
        />
        <p
          class="m-0 text-xs"
          :class="length > MAX ? 'text-danger' : 'text-text-muted'"
          data-field="length"
        >
          {{ length }} / {{ MAX }}자 (30자 이상)
        </p>
        <BaseButton
          type="submit"
          class="self-start"
          :disabled="!canSend"
          :loading="sending"
          data-action="send-flow-explain"
        >
          첨삭 받기
        </BaseButton>
        <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-error="flow-explain">
          {{ error }}
        </p>
        <p
          v-if="latest?.status === 'FAILED'"
          class="m-0 text-sm text-danger"
          role="status"
          data-state="failed"
        >
          첨삭을 만들지 못했어요. 오늘 횟수에는 세지 않아요. 다시 보내 주세요.
        </p>
      </form>

      <p v-if="pending" class="m-0 text-sm text-text-muted" role="status" data-state="pending">
        첨삭하는 중이에요…
      </p>
      <section
        v-else-if="result && !rewriting"
        class="flex flex-col gap-3"
        aria-label="첨삭 결과"
        data-section="flow-explain-result"
      >
        <FlowCelebration v-if="celebrating && passed" />
        <p class="m-0 flex flex-wrap items-center gap-2 text-sm font-semibold" data-field="tally">
          <BaseBadge v-if="passed" tone="success" data-badge="explained">설명할 수 있음</BaseBadge>
          짚은 것 {{ tally.hit }} · 빠진 것 {{ tally.missing }} · 틀린 말 {{ tally.wrong }}
        </p>
        <p class="m-0 text-sm leading-relaxed whitespace-pre-wrap" data-field="my-text">
          <template v-for="(s, i) in segments" :key="i">
            <span v-if="s.verdict" :data-mark="s.verdict" :title="VERDICT[s.verdict]?.label">
              <RedPen
                :variant="VERDICT[s.verdict].variant"
                :tone="VERDICT[s.verdict].tone"
                :label="VERDICT[s.verdict].label"
                play
                >{{ s.text }}</RedPen><sup class="text-pen" aria-hidden="true">{{
                VERDICT[s.verdict].mark
              }}</sup>
            </span>
            <template v-else>{{ s.text }}</template>
          </template>
        </p>
        <ul class="m-0 flex list-none flex-col gap-2 p-0" data-section="flow-explain-items">
          <li v-for="item in items" :key="item.link.key" :data-verdict="item.verdict">
            <EvidenceLink
              v-if="item.link.startLine != null"
              :item="item.link"
              @pin="item.stepOrder != null && emit('go-step', item.stepOrder)"
            />
            <p v-else class="m-0 text-sm">
              <span class="font-semibold">{{ item.link.kind }}</span> · {{ item.link.name }}
            </p>
          </li>
        </ul>
        <p class="m-0 text-sm" data-field="feedback">
          {{ result.feedback }} <FactBadge kind="ai" class="ms-1 align-middle" />
        </p>
        <div class="flex flex-wrap items-center gap-4">
          <BaseButton v-if="passed" data-action="explain-next" @click="emit('next')">
            면접 질문으로
          </BaseButton>
          <BaseButton
            :variant="passed ? 'secondary' : 'primary'"
            data-action="explain-rewrite"
            @click="rewrite"
          >
            다시 써 보기
          </BaseButton>
        </div>
      </section>
    </template>
  </div>
</template>
