<script setup>
// AX-1 AC34~AC36 "먼저 내 말로 설명해 보기" (파일 단위). 주인만 쓴다 (부모가 mine일 때만 둔다).
// 30~1,000자 글과 근거 줄 칩(0~5개)을 보내면 202로 받고, 그 파일의 내 설명 목록을 2초마다 다시 불러 첨삭 결과를 기다린다.
// 결과는 내 글의 해당 구절에 빨간 펜(RedPen, 판정마다 글자도 함께), 근거 줄 링크(EvidenceLink), "짚은 것 n · 빠진 것 n · 틀린 말 n" 줄로 보인다.
// 이번에 보낸 글의 첨삭이 끝나면 done을 내 부모가 AI 설명을 펼친다. 근거 줄을 누르면 cite({start,end})로 부모가 코드 줄을 고정한다.
// 쓰던 글은 sessionStorage vibenote.fileExplain.{회원 id}.{분석 id}.{파일 id}에 둔다: 다른 파일을 보고 오거나 AI 설명이 도착해
// 이 칸이 다시 만들어져도 남는다. 보내면 지우고, 첨삭이 FAILED로 끝나면 보낸 글을 되돌린다 (강사 리뷰 6, FlowExplainStep과 같음).
// 근거 칩은 지금 코드에 칠한 줄(highlight)을 넣거나 시작·끝 줄 번호를 적어 넣는다.
import { computed, onMounted, ref, watch } from 'vue'
import { fetchFileSelfExplanations, requestFileSelfExplanation } from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import { useSessionDraft } from '@/composables/useSessionDraft'
import { useAuthStore } from '@/stores/auth'
import BaseButton from '@/components/common/BaseButton.vue'
import EvidenceLink from '@/components/analysis/EvidenceLink.vue'
import RedPen from '@/components/motion/RedPen.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  fileId: { type: Number, required: true },
  /** 파일 줄 수 (근거 칩 범위 확인) */
  lineCount: { type: Number, default: 0 },
  /** 지금 코드에 칠한 줄 { start, end } */
  highlight: { type: Object, default: null },
})

const emit = defineEmits(['done', 'cite'])

const MIN = 30
const MAX = 1000
const MAX_CHIPS = 5
const VERDICT = {
  CORRECT: { label: '맞음', mark: '○', variant: 'underline', tone: 'ok' },
  PARTIAL: { label: '부분', mark: '△', variant: 'underline', tone: 'pen' },
  MISSING: { label: '빠짐', mark: '＋', variant: 'underline', tone: 'pen' },
  WRONG: { label: '틀린 말', mark: '／', variant: 'strike', tone: 'pen' },
}

const auth = useAuthStore()
const draftKey = () =>
  `vibenote.fileExplain.${auth.user?.id ?? 0}.${props.analysisId}.${props.fileId}`
const { text, reload: reloadDraft, discard: discardDraft } = useSessionDraft(draftKey)
const chips = ref([])
const startInput = ref(null)
const endInput = ref(null)
const chipError = ref('')
const sending = ref(false)
const error = ref('')
const pollError = ref('')
const latest = ref(null)
// 첨삭을 기다리는 설명 id (그 결과가 오면 done). 다시 만들어진 칸에서 만난 처리 중 첨삭도 기다린다
let waitingId = null

const length = computed(() => [...text.value.trim()].length)
const canSend = computed(() => length.value >= MIN && length.value <= MAX && !sending.value)
const pending = computed(() => latest.value?.status === 'PENDING')
const result = computed(() => (latest.value?.status === 'DONE' ? latest.value.result : null))

const tally = computed(() => {
  const items = result.value?.items ?? []
  const count = (...v) => items.filter((i) => v.includes(i.verdict)).length
  return { hit: count('CORRECT', 'PARTIAL'), missing: count('MISSING'), wrong: count('WRONG') }
})

/** 내 글을 첨삭 구절 기준으로 나눈다. 구절은 앞에서부터 처음 나온 곳 하나만, 겹치면 앞 것을 쓴다 */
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

const evidenceItems = computed(() =>
  (result.value?.items ?? []).map((item, i) => ({
    key: `self-${i}`,
    kind: VERDICT[item.verdict]?.label ?? item.verdict,
    name: item.comment,
    startLine: item.startLine,
    endLine: item.endLine,
    grade: null,
    description: null,
  })),
)

const lines = (c) =>
  c.startLine === c.endLine ? `${c.startLine}줄` : `${c.startLine}–${c.endLine}줄`

function addChip(start, end) {
  chipError.value = ''
  const s = Number(start)
  const e = Number(end ?? start)
  if (chips.value.length >= MAX_CHIPS) {
    chipError.value = `근거 줄은 ${MAX_CHIPS}개까지 넣을 수 있어요.`
    return
  }
  if (!Number.isInteger(s) || !Number.isInteger(e) || s < 1 || e < s || e > props.lineCount) {
    chipError.value = `1~${props.lineCount}줄 안에서 골라 주세요.`
    return
  }
  if (chips.value.some((c) => c.startLine === s && c.endLine === e)) return
  chips.value.push({ startLine: s, endLine: e })
  startInput.value = null
  endInput.value = null
}

function addHighlight() {
  if (props.highlight) addChip(props.highlight.start, props.highlight.end ?? props.highlight.start)
}

function removeChip(i) {
  chips.value.splice(i, 1)
}

const polling = usePolling(
  async (isCurrent) => {
    const { items } = await fetchFileSelfExplanations(props.analysisId, props.fileId)
    if (!isCurrent()) return false
    pollError.value = ''
    latest.value = items[0] ?? null
    if (latest.value?.status === 'PENDING') {
      waitingId = latest.value.id
      return true
    }
    if (waitingId != null && latest.value?.id === waitingId) {
      waitingId = null
      if (latest.value.status === 'DONE') emit('done')
      if (latest.value.status === 'FAILED' && !text.value.trim())
        text.value = latest.value.text ?? ''
    }
    return false
  },
  {
    // 몇 번까지 다시 볼지는 usePolling이 정한다. 보일 것이 아직 없으면 첫 실패부터, 있으면 멈췄을 때만 알린다 (강사 리뷰 14)
    onError: (e, { stopped }) => {
      if (stopped || latest.value === null) pollError.value = errorMessage(e)
    },
  },
)

async function send() {
  if (!canSend.value) return
  sending.value = true
  error.value = ''
  const sent = { text: text.value.trim(), citedLines: chips.value }
  const sentKey = draftKey()
  try {
    const accepted = await requestFileSelfExplanation(props.analysisId, props.fileId, sent)
    // 기다리는 사이 다른 파일로 옮겼거나 칸이 사라졌어도 보낸 파일의 초안은 지운다. 같은 칸에서 고친 글은 남긴다
    const moved = sentKey !== draftKey()
    if (moved || text.value.trim() === sent.text) discardDraft(sentKey)
    if (moved) return
    waitingId = accepted.id
    latest.value = { id: accepted.id, status: 'PENDING', ...sent, result: null }
    chips.value = []
    pollError.value = ''
    polling.start()
  } catch (e) {
    if (sentKey === draftKey()) error.value = errorMessage(e)
  } finally {
    sending.value = false
  }
}

onMounted(() => polling.start())
watch(
  () => props.fileId,
  () => {
    latest.value = null
    waitingId = null
    error.value = ''
    pollError.value = ''
    reloadDraft()
    chips.value = []
    polling.start()
  },
)
</script>

<template>
  <section
    class="flex flex-col gap-3 rounded-md border border-border bg-surface p-4"
    data-section="self-explain"
  >
    <h4 class="m-0 text-sm font-semibold">먼저 내 말로 설명해 보기</h4>
    <p class="m-0 text-sm text-text-muted">
      AI 설명을 보기 전에 이 파일이 하는 일을 내 말로 써 보세요. 코드 줄을 근거로 넣으면 그 줄도
      함께 봐요.
    </p>
    <form class="flex flex-col gap-2" data-form="self-explain" @submit.prevent="send">
      <label class="sr-only" :for="`self-explain-${fileId}`">내 말로 쓴 설명</label>
      <textarea
        :id="`self-explain-${fileId}`"
        v-model="text"
        rows="4"
        :maxlength="MAX + 50"
        class="rounded-sm border border-border bg-bg p-2 text-sm"
        placeholder="예: 이 컨트롤러는 /api/todos 요청을 받아 서비스에 넘기고 목록을 JSON으로 돌려준다."
        data-field="self-explain-text"
      />
      <p
        class="m-0 text-xs"
        :class="length > MAX ? 'text-danger' : 'text-text-muted'"
        data-field="length"
      >
        {{ length }} / {{ MAX }}자 (30자 이상)
      </p>
      <div class="flex flex-wrap items-center gap-2" data-section="cite-chips">
        <span
          v-for="(c, i) in chips"
          :key="`${c.startLine}-${c.endLine}`"
          class="inline-flex items-center gap-1 rounded-full bg-primary-soft px-2 text-xs text-primary"
          data-chip="cited"
        >
          {{ lines(c) }}
          <button
            type="button"
            class="cursor-pointer"
            :aria-label="`${lines(c)} 근거 빼기`"
            data-action="remove-chip"
            @click="removeChip(i)"
          >
            ×
          </button>
        </span>
        <BaseButton
          v-if="highlight"
          type="button"
          variant="ghost"
          size="sm"
          data-action="cite-highlight"
          title="코드에서 칠한 줄 범위를 내 설명의 근거로 붙여요"
          @click="addHighlight"
        >
          칠한 줄 근거로 넣기
        </BaseButton>
        <!-- AU-1 AC32: 줄 범위 칸에 보이는 라벨. UX-2: 칸 높이는 옆 sm 버튼과 같게(640 미만 44px·이상 32px, 글자 높이만이면 알약처럼 보였다), 4자리 줄 번호가 들어가게 w-20 -->
        <label class="flex items-center gap-1 text-xs text-text-muted">
          시작 줄
          <input
            v-model.number="startInput"
            type="number"
            min="1"
            :max="lineCount"
            class="min-h-11 w-20 rounded-full border border-border-input bg-field px-3.5 text-sm text-text sm:h-8 sm:min-h-0"
            aria-label="근거 시작 줄"
            data-field="cite-start"
          />
        </label>
        <label class="flex items-center gap-1 text-xs text-text-muted">
          끝 줄
          <input
            v-model.number="endInput"
            type="number"
            min="1"
            :max="lineCount"
            class="min-h-11 w-20 rounded-full border border-border-input bg-field px-3.5 text-sm text-text sm:h-8 sm:min-h-0"
            aria-label="근거 끝 줄"
            data-field="cite-end"
          />
        </label>
        <BaseButton
          type="button"
          variant="ghost"
          size="sm"
          :disabled="startInput == null"
          data-action="cite-lines"
          title="적은 줄 범위를 내 설명의 근거로 붙여요"
          @click="addChip(startInput, endInput ?? startInput)"
        >
          근거로 넣기
        </BaseButton>
      </div>
      <p v-if="chipError" class="m-0 text-xs text-danger" role="alert" data-error="chip">
        {{ chipError }}
      </p>
      <BaseButton
        type="submit"
        size="sm"
        class="self-start"
        :disabled="!canSend"
        :loading="sending"
        data-action="send-self-explain"
      >
        첨삭 받기
      </BaseButton>
      <p v-if="error" class="m-0 text-sm text-danger" role="alert" data-error="self-explain">
        {{ error }}
      </p>
    </form>

    <div v-if="pollError" class="flex flex-wrap items-center gap-3">
      <p class="m-0 text-sm text-danger" role="alert" data-error="poll">{{ pollError }}</p>
      <BaseButton variant="secondary" size="sm" data-action="retry-poll" @click="polling.start()">
        다시 확인
      </BaseButton>
    </div>
    <p v-if="pending" class="m-0 text-sm text-text-muted" role="status" data-state="pending">
      첨삭하는 중이에요…
    </p>
    <p
      v-else-if="latest?.status === 'FAILED'"
      class="m-0 text-sm text-danger"
      role="status"
      data-state="failed"
    >
      첨삭을 만들지 못했어요. 오늘 횟수에는 세지 않아요. 다시 보내 주세요.
    </p>
    <div v-else-if="result" class="flex flex-col gap-3" data-section="self-explain-result">
      <p class="m-0 text-sm font-semibold" data-field="tally">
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
      <ul class="m-0 flex list-none flex-col gap-2 p-0" data-section="self-explain-items">
        <li
          v-for="(item, i) in evidenceItems"
          :key="item.key"
          :data-verdict="result.items[i].verdict"
        >
          <EvidenceLink
            v-if="item.startLine != null"
            :item="item"
            @pin="emit('cite', { start: item.startLine, end: item.endLine })"
          />
          <p v-else class="m-0 text-sm">
            <span class="font-semibold">{{ item.kind }}</span> · {{ item.name }}
          </p>
        </li>
      </ul>
      <p class="m-0 text-sm" data-field="feedback">{{ result.feedback }}</p>
    </div>
  </section>
</template>
