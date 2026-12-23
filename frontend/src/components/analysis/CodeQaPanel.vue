<script setup>
// 대화 목록·질문 칸 2단은 화면 폭이 아니라 담는 칸 폭(@container, 48rem 이상)으로 정한다: 분석 상세 오른쪽 패널(28rem)에서는 한 칸 (UX-7)
// 분석 상세 "묻기" 탭: 코드 Q&A 챗봇 (WP-11 K2 AC30~AC32, WP-15 AC15·AC16). 이 분석의 코드에 묻고 파일:줄 출처가 붙은 답을 받는다.
// UX-17 AC36: 위에서부터 대화 고르기 · 맥락 한 줄 · 읽는 칸(혼자 스크롤) · 쓰는 칸(늘 아래)으로 나눈다. 높이는 담는 칸(서랍)이 정한다.
// 내 질문은 오른쪽 짧은 말풍선, 답은 말풍선 없는 본문(CodeQaAnswerText) + 근거 한 묶음. 새 답은 답의 시작이 보이게 스크롤한다.
// 고른 대화는 부모가 ?tab=qa&conversation=<id>로 주소에 남긴다(prop conversationId, 바꿀 때 select-conversation). null이면 새 대화.
// 출처 `path:L12-30`을 누르면 select-file(fileId, '12-30')로 알려 부모가 ?tab=files&file=&lines=로 그 줄을 칠한다.
// 미리 정한 질문 버튼은 입력창만 채우고(바로 보내지 않음) 보낼 때 presetKey를 함께 보낸다 (학습설계 10.1 "버튼 자리만").
// 파일 탭 "이 줄에 대해 묻기"로 들어오면 attach(파일·줄 범위)가 대화 위 맥락 줄에 칩으로 붙고, ✕를 누르면 clear-attach로 알린다.
// 주인이 아니면 서버가 선정 파일만 근거로 쓰므로 그 안내를 보인다.
// FR-1c AC37: 방 옆 서랍이 넘기는 맥락(context, FR-1 0.2절)을 대화 위 한 줄에 방 이름 + 맥락 칩("지도 · AuthService.java:42-60")으로 보이고
// 보낼 때 room·context를 함께 보낸다. 칩의 ✕를 누르면 그 맥락 없이 묻는다(그 칩의 값이나 방이 바뀌면 다시 붙는다). 출처는 종류별로 CodeQaCitations가 그린다.
// 파일은 attach와 context.fileId 두 길로 들어온다(지도 방은 같은 파일을 둘 다 넘긴다). 같은 파일이면 붙인 파일 칩 하나만 보이고 ✕를 누르면
// 둘 다 보내지 않는다 (Codex 리뷰, UX-17 AC36).
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import {
  askQuestion,
  deleteConversation,
  fetchAnalysisFile,
  fetchConversation,
  fetchConversations,
} from '@/api/analyses'
import { errorCode, errorDetails, errorMessage } from '@/api/http'
import { X } from 'lucide-vue-next'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useAiUsageStore } from '@/stores/aiUsage'
import { formatLines, lineLabel } from '@/utils/interviewFormat'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { useLeaveGuard } from '@/composables/useLeaveGuard'
import CodeQaThreadList from '@/components/analysis/CodeQaThreadList.vue'
import CodeQaAnswerText from '@/components/analysis/CodeQaAnswerText.vue'
import CodeQaPresets from '@/components/analysis/CodeQaPresets.vue'
import CodeQaCitations from '@/components/analysis/CodeQaCitations.vue'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'

const props = defineProps({
  analysisId: { type: Number, required: true },
  /** 내 분석인지. 아니면 "공개된 선정 파일 안에서만 답해요" 안내 */
  mine: { type: Boolean, default: false },
  /** 붙인 파일·줄 범위 (AC32). { fileId, startLine, endLine } 또는 null */
  attach: { type: Object, default: null },
  /** 고른 대화 id (?conversation=). null이면 새 대화 (WP-15 AC15) */
  conversationId: { type: Number, default: null },
  /**
   * 서랍 맥락 (FR-1 0.2절 drawerContext, FR-1c AC37). { room: 'OVERVIEW'|'MAP'|'LEARN'|'TALK', fileId, startLine, endLine,
   * nodeId, flowUnitId, stepOrder, quizQuestionId, conceptId } 또는 null
   */
  context: { type: Object, default: null },
})
const emit = defineEmits(['select-file', 'clear-attach', 'select-conversation'])

/** 서버 질문 길이 (CodeQuestionService.QUESTION_MAX) */
const MAX = 500
/** 답 대신 힌트로 되묻기 (UX-18 AC23). 이 패널을 쓰는 동안만 켜져 있다 */
const hint = ref(false)

// AC31: 미리 정한 질문 3개 (presetKey는 서버 PRESET_KEYS)
const PRESETS = [
  { key: 'entry', text: '이 프로젝트는 어디서 시작하나요?' },
  { key: 'storage', text: '데이터는 어디에 저장되나요?' },
  { key: 'errors', text: '오류는 어떻게 처리하나요?' },
]

const ERROR_TEXT = {
  QA_429: '오늘 코드 질문 횟수를 모두 썼어요. 내일 다시 물을 수 있어요.',
  QA_502: '답을 만들지 못했어요. 횟수는 차감되지 않았어요. 잠시 뒤 다시 보내 주세요.',
  LLM_001: 'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
}

const LATE_TEXT =
  '답이 늦어지고 있어요. 서버가 답을 만들면 대화에 보여요. 보이지 않으면 잠시 뒤 다시 보내 주세요.'
const LONG_TEXT = '대화가 길어요. 위의 "새 대화"를 눌러 새로 시작해 주세요.'
const OTHER_TEXT =
  '앞 대화에서 보낸 질문은 답을 받지 못했어요. 그 대화를 다시 골라 한 번 더 물어보세요.'
const GONE_TEXT = '이 대화가 지워졌어요. 새 대화로 시작해 주세요.'

const usage = useAiUsageStore()
const draft = ref('')
// UC-5 P2: 보내지 않은 질문이 있으면 다른 화면으로 갈 때 묻는다 (분석 상세 안 탭 이동은 D4로 남으므로 묻지 않는다).
// 같은 분석의 방(한눈에·지도·배우기·말하기)은 한 부모 화면의 자식 route라 서랍과 쓰던 질문이 남는다
const sameAnalysisScreen = (to, from) =>
  to.matched[0] === from.matched[0] && to.params.id === from.params.id
const {
  open: leaveOpen,
  stay: leaveStay,
  leave: leaveGo,
  dialog: leaveDialog,
} = useLeaveGuard(() => draft.value.trim().length > 0, { keeps: sameAnalysisScreen })
const presetKey = ref(null)
const sending = ref(false)
const pendingQuestion = ref('')
/** 보내는 중인 질문이 어느 분석·대화 것인지. 그 대화를 보고 있을 때만 "답을 찾는 중…" 자리를 보인다 (PR 리뷰) */
const sendingIn = ref(null)
/** 화면 낭독기에 알릴 한 줄 (답을 받음). 턴 목록 전체를 aria-live로 두면 대화를 바꿀 때마다 모두 읽는다 (PR 리뷰) */
const announce = ref('')
const sendError = ref('')
/** 실패 문구 옆 버튼: 'resend' 그대로 다시 보내기 · 'check' 늦은 답이 왔는지 다시 보기(또 보내면 횟수가 두 번 줄 수 있다) · '' 없음 */
const recovery = ref('')
const tooLong = ref(false)
const threads = ref([])
const threadsLoading = ref(false)
const threadsError = ref('')
const threadsTotal = ref(0)
const turns = ref([])
const turnsLoading = ref(false)
const turnsError = ref('')
/** 지금 turns가 어느 대화 것인지. 보낸 뒤 고른 대화를 바꿀 때 다시 불러오지 않으려고 둔다 */
const shown = ref(null)
const attachPath = ref('')
/** 맥락 칩의 파일 경로 (맥락에는 fileId만 있다) */
const contextPath = ref('')
/**
 * 칩 ✕로 뺀 맥락 묶음 → 뺄 때의 값 (file·node·flow·quiz·card, chipSnapshot). 그 묶음의 값이나 방이 바뀌면 다시 붙는다.
 * 묶음마다 따로 기억해서, 파일을 뺀 뒤 주소에서 줄(lines)만 지워져도 다른 칩까지 되살아나지 않는다
 */
const removed = ref({})

const ROOM_LABEL = { OVERVIEW: '한눈에', MAP: '지도', LEARN: '배우기', TALK: '말하기' }
/** 칩 묶음별로 context에서 빼는 필드 */
const CHIP_FIELDS = {
  file: ['fileId', 'startLine', 'endLine'],
  node: ['nodeId'],
  flow: ['flowUnitId', 'stepOrder'],
  quiz: ['quizQuestionId'],
  card: ['conceptId'],
}
const roomLabel = computed(() => ROOM_LABEL[props.context?.room] ?? null)
/** 고른 것 칩 (FR-1 UI 4.3절: 파일:줄·노드·흐름 단계·문항, 각각 ✕로 뺀다) */
const contextChips = computed(() => {
  const ctx = props.context
  if (!ctx) return []
  const chips = []
  if (ctx.fileId != null) {
    const name = contextPath.value ? contextPath.value.split('/').pop() : `파일 ${ctx.fileId}`
    chips.push({
      key: 'file',
      label: ctx.startLine != null ? `${name}:${lineLabel(ctx)}` : name,
      mono: true,
    })
  }
  if (ctx.nodeId) chips.push({ key: 'node', label: ctx.nodeId, mono: true })
  if (ctx.flowUnitId != null) {
    chips.push({ key: 'flow', label: ctx.stepOrder != null ? `흐름 ${ctx.stepOrder}단계` : '흐름' })
  }
  if (ctx.quizQuestionId != null) chips.push({ key: 'quiz', label: '푸는 문항' })
  if (ctx.conceptId != null) chips.push({ key: 'card', label: '연 개념 카드' })
  return chips.filter((c) => !isRemoved(c.key) && !(c.key === 'file' && attachSameFile.value))
})

/** 칩 묶음의 지금 값: [방, ...필드] */
function chipSnapshot(key, ctx) {
  return [ctx.room ?? null, ...CHIP_FIELDS[key].map((field) => ctx[field] ?? null)]
}

/** 뺀 칩이 아직 빠져 있는지: 뺄 때와 같은 값이면 빠진 채다 (서랍이 같은 내용의 객체를 새로 넘겨도) */
function isRemoved(key) {
  const snap = removed.value[key]
  const ctx = props.context
  if (!snap || !ctx) return false
  const now = chipSnapshot(key, ctx)
  // 파일은 줄만 빠졌으면 뺀 채로 둔다: 붙인 줄을 빼면 부모가 주소의 lines만 지우고 file은 남긴다 (Codex 리뷰).
  // 같은 파일에서 줄을 새로 고르면 다시 붙는다
  if (key === 'file' && now[0] === snap[0] && now[1] === snap[1] && now[2] == null) return true
  return now.every((value, i) => value === snap[i])
}

function markRemoved(key) {
  if (props.context) removed.value = { ...removed.value, [key]: chipSnapshot(key, props.context) }
}

/** 붙인 파일·줄 칩의 ✕: 같은 파일이 맥락에도 있으면 맥락에서도 뺀다 (Codex 리뷰) */
function removeAttach() {
  if (props.attach && props.context?.fileId === props.attach.fileId) markRemoved('file')
  emit('clear-attach')
}

/** 보낼 첨부: 같은 파일의 맥락 칩을 뺐으면 보내지 않는다 (부모가 clear-attach를 처리하기 전에도) */
const sentAttach = computed(() => {
  const attach = props.attach
  if (!attach) return null
  if (attach.fileId === props.context?.fileId && isRemoved('file')) return null
  return attach
})

/** 보낼 맥락: 뺀 칩의 필드를 지운 사본 */
function sentContext() {
  const ctx = { ...props.context }
  for (const key of Object.keys(removed.value)) {
    if (isRemoved(key)) for (const field of CHIP_FIELDS[key]) delete ctx[field]
  }
  return ctx
}
/** 지도 방은 같은 파일을 붙인 파일과 맥락 둘 다로 넘긴다. 그때 칩은 하나만 (UX-17 AC36) */
const attachSameFile = computed(
  () => sentAttach.value != null && sentAttach.value.fileId === props.context?.fileId,
)
/** 붙인 파일 칩의 글: 파일 이름과 줄만 보이고 폴더는 낭독기·툴팁으로 알린다 (한 줄에 들어가게) */
const attachLabel = computed(() => {
  const attach = sentAttach.value
  if (!attach) return null
  const path = attachPath.value || `파일 ${attach.fileId}`
  const cut = path.lastIndexOf('/') + 1
  const lines = attach.startLine != null ? `:${lineLabel(attach)}` : ''
  return { folder: path.slice(0, cut), name: `${path.slice(cut)}${lines}` }
})
const deleting = ref(null)
const deleteBusy = ref(false)
const threadsRequest = useLatestRequest()
/**
 * 대화 목록을 서버에서 받은 횟수. 보내는 동안 목록을 다시 받았으면 그 목록이 이 답을 담았는지 시각으로는 알 수 없어(같은 초)
 * 턴 수를 더하지 않고 목록을 새로 받는다. 받지 않았으면 목록은 답 저장 전 것이라 1을 더한다 (이슈 453, Codex 리뷰)
 */
let threadsVersion = 0
const turnsRequest = useLatestRequest()

const length = computed(() => [...draft.value.trim()].length)
const blocked = computed(() => usage.isBlocked('QA'))
// 고른 대화를 불러오는 중이거나 못 불러왔으면 보내지 않는다: 답이 이전 대화 화면에 붙거나 조회 결과에 덮인다 (Codex 리뷰)
const canSend = computed(
  () =>
    !sending.value &&
    !turnsLoading.value &&
    !turnsError.value &&
    !blocked.value &&
    length.value > 0 &&
    length.value <= MAX,
)
const noteId = computed(() => `qa-remaining-${props.analysisId}`)
const inputId = computed(() => `qa-question-${props.analysisId}`)
const showPending = computed(
  () =>
    sending.value &&
    sendingIn.value?.analysisId === props.analysisId &&
    sendingIn.value?.conversationId === props.conversationId,
)
const hasMoreThreads = computed(() => threads.value.length < threadsTotal.value)
const isEmpty = computed(
  () => !turnsLoading.value && !turnsError.value && turns.value.length === 0 && !showPending.value,
)
/** 고를 지난 대화가 없으면 좁은 칸에서는 대화 고르기 줄을 접는다 */
const noThreads = computed(
  () => threads.value.length === 0 && !threadsError.value && props.conversationId == null,
)

const scroller = ref(null)
const input = ref(null)
/** 답 위로 질문을 남겨 보일 높이 (읽는 칸의 비율). 질문이 길면 답의 시작을 먼저 보인다 */
const QUESTION_PEEK = 0.3
/** 턴 위에 비워 둘 여백(px) */
const TURN_GAP = 16

/** 그 턴의 답이 시작하는 곳을 읽는 칸 위쪽에 둔다 */
async function scrollToTurn(id) {
  await nextTick()
  const box = scroller.value
  const turn = box?.querySelector(`[data-question="${id}"]`)
  const answer = turn?.querySelector('[data-bubble="answer"]')
  if (!answer) return
  const offset = (el) => el.getBoundingClientRect().top - box.getBoundingClientRect().top
  const start = Math.max(offset(turn), offset(answer) - box.clientHeight * QUESTION_PEEK)
  box.scrollTop = Math.max(0, box.scrollTop + start - TURN_GAP)
}

async function scrollToEnd() {
  await nextTick()
  if (scroller.value) scroller.value.scrollTop = scroller.value.scrollHeight
}

const deleteOpen = computed({
  get: () => deleting.value != null,
  set: (open) => {
    if (!open) deleting.value = null
  },
})

/** 대화 목록 쪽 크기 (서버 기본값) */
const THREAD_PAGE = 20

/**
 * 대화 목록 첫 쪽. more면 다음 쪽을 뒤에 붙인다 (PR 리뷰: 21번째 대화부터 갈 길이 없었다).
 * 다음 쪽 번호는 지금 받은 개수로 정하고 겹치는 대화는 버린다: 지우거나 새로 만들어 서버 쪽 경계가 밀려도 건너뛰는 대화가 없다 (Codex 리뷰)
 */
async function loadThreads({ more = false } = {}) {
  const request = threadsRequest.begin()
  const page = more ? Math.floor(threads.value.length / THREAD_PAGE) + 1 : 1
  threadsLoading.value = true
  threadsError.value = ''
  try {
    const result = await fetchConversations(props.analysisId, { page }, { signal: request.signal })
    if (!request.isCurrent()) return
    threadsVersion += 1
    if (more) {
      const known = new Set(threads.value.map((t) => t.conversationId))
      threads.value = [
        ...threads.value,
        ...result.items.filter((t) => !known.has(t.conversationId)),
      ]
    } else {
      threads.value = result.items
    }
    threadsTotal.value = result.total
  } catch (e) {
    if (!request.isCurrent()) return
    threadsError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) threadsLoading.value = false
  }
}

async function loadTurns() {
  const id = props.conversationId
  // 먼저 begin: 다른 대화를 부르는 중에 이미 보이는 대화로 돌아오면 그 조회를 무효로 한다 (Codex 리뷰)
  const request = turnsRequest.begin()
  turnsError.value = ''
  if (id === shown.value) {
    turnsLoading.value = false
    return
  }
  if (id == null) {
    turns.value = []
    shown.value = null
    turnsLoading.value = false
    return
  }
  turnsLoading.value = true
  try {
    const list = await fetchConversation(props.analysisId, id, { signal: request.signal })
    if (!request.isCurrent()) return
    turns.value = list
    shown.value = id
    // 불러오는 중 표시가 사라진 뒤(finally) 마지막 답의 시작으로
    turnsLoading.value = false
    if (list.length) scrollToTurn(list.at(-1).id)
  } catch (e) {
    if (!request.isCurrent()) return
    if (errorCode(e) === 'ANALYSIS_404') {
      // 다른 탭에서 지운 대화: 목록을 다시 받고 새 대화로 (AC16)
      sendError.value = GONE_TEXT
      startNew()
      loadThreads()
      return
    }
    turnsError.value = errorMessage(e)
  } finally {
    if (request.isCurrent()) turnsLoading.value = false
  }
}

function retryTurns() {
  shown.value = undefined
  loadTurns()
}

// 붙인 파일의 경로를 칩에 보인다 (주소에는 id만 있다)
async function loadAttachPath() {
  attachPath.value = ''
  const attach = props.attach
  if (!attach) return
  try {
    const file = await fetchAnalysisFile(props.analysisId, attach.fileId)
    if (props.attach?.fileId === attach.fileId) attachPath.value = file.path
  } catch {
    // 경로를 못 읽어도 줄 범위는 보낸다 (볼 수 없는 파일이면 서버가 404)
  }
}

/** 추천 질문이 덮은, 쓰던 글 { text, presetKey, by: 덮은 추천 문장 }. 되돌리기 한 번 (UX-17 AC36) */
const replaced = ref(null)

function usePreset(preset) {
  if (replaced.value) {
    // 추천 질문끼리 바꾸는 중이면 처음 쓰던 글을 그대로 지킨다
    replaced.value = { ...replaced.value, by: preset.text }
  } else if (draft.value.trim() && !PRESETS.some((item) => item.text === draft.value)) {
    replaced.value = { text: draft.value, presetKey: presetKey.value, by: preset.text }
  }
  draft.value = preset.text
  presetKey.value = preset.key
  input.value?.focus()
}

function restoreDraft() {
  const { text, presetKey: key } = replaced.value
  replaced.value = null
  draft.value = text
  presetKey.value = key
  input.value?.focus()
}

// 미리 정한 문장을 고친 뒤 보내도 presetKey는 버튼을 누른 사실로 남긴다. 입력을 다 지우면 잊는다
watch(draft, (value) => {
  if (value.trim() === '') presetKey.value = null
  // 추천 문장을 고치거나 보내서 비면 되돌릴 자리를 치운다
  if (replaced.value && value !== replaced.value.by) replaced.value = null
})

function select(id) {
  tooLong.value = false
  sendError.value = ''
  recovery.value = ''
  emit('select-conversation', id)
}

function startNew() {
  tooLong.value = false
  turns.value = []
  shown.value = null
  emit('select-conversation', null)
}

/**
 * 보낸 턴을 목록 맨 위로 올린다. 새 대화면 맨 위에 새로 만든다 (AC15).
 * 이어 물은 대화가 아직 받지 않은 쪽에 있으면 제목·턴 수를 모르므로 지어내지 않고 첫 쪽을 다시 받는다 (Codex 리뷰)
 */
function touchThread(answer, isNew, listVersion) {
  if (listVersion !== threadsVersion) {
    loadThreads()
    return
  }
  const rest = threads.value.filter((t) => t.conversationId !== answer.conversationId)
  const old = threads.value.find((t) => t.conversationId === answer.conversationId)
  if (!old && !isNew) {
    loadThreads()
    return
  }
  threads.value = [
    {
      conversationId: answer.conversationId,
      title: old?.title ?? answer.question,
      turns: (old?.turns ?? 0) + 1,
      lastAskedAt: answer.createdAt,
    },
    ...rest,
  ]
  if (!old) threadsTotal.value += 1
}

async function send() {
  if (!canSend.value) return
  sending.value = true
  sendError.value = ''
  recovery.value = ''
  tooLong.value = false
  const question = draft.value.trim()
  pendingQuestion.value = question
  sendingIn.value = { analysisId: props.analysisId, conversationId: props.conversationId }
  announce.value = ''
  scrollToEnd()
  const body = { question, presetKey: presetKey.value }
  if (props.conversationId != null) body.conversationId = props.conversationId
  const attach = sentAttach.value
  if (attach) {
    body.fileId = attach.fileId
    body.startLine = attach.startLine
    body.endLine = attach.endLine
  }
  if (props.context?.room) body.room = props.context.room
  if (props.context) body.context = sentContext()
  if (hint.value) body.context = { ...body.context, hint: true }
  const analysisId = props.analysisId
  const conversationId = props.conversationId
  const listVersion = threadsVersion
  try {
    const answer = await askQuestion(analysisId, body)
    // 보내는 사이 다른 분석·다른 대화로 옮겼으면 지금 화면에 넣지 않는다 (목록만 고친다)
    if (analysisId !== props.analysisId) return
    touchThread(answer, conversationId == null, listVersion)
    // 보내는 사이 입력창에 새 글을 썼으면 지우지 않는다 (PR 리뷰)
    if (draft.value.trim() === question) {
      draft.value = ''
      presetKey.value = null
    }
    usage.refresh()
    if (conversationId !== props.conversationId) return
    announce.value = '답을 받았어요.'
    if (conversationId != null && (turnsLoading.value || shown.value !== conversationId)) {
      // 보내는 사이 다른 대화에 갔다 돌아와 이 대화를 다시 부르는 중이면, 그 조회는 답 저장 전일 수 있어 새로 부른다 (Codex 리뷰)
      retryTurns()
      return
    }
    // 돌아와 부른 조회가 답 저장 뒤에 끝나 이미 이 턴을 담았으면 다시 붙이지 않는다 (이슈 453)
    if (!turns.value.some((t) => t.id === answer.id)) turns.value = [...turns.value, answer]
    scrollToTurn(answer.id)
    shown.value = answer.conversationId
    if (conversationId == null) emit('select-conversation', answer.conversationId)
  } catch (e) {
    if (analysisId !== props.analysisId) return
    if (!e?.response) {
      // 응답 없이 끊김(시간 초과·연결): 서버는 답을 만들어 저장했을 수 있으니 목록·대화와 남은 횟수를 다시 본다
      sendError.value = LATE_TEXT
      recovery.value = 'check'
      reloadAll()
      return
    }
    if (conversationId !== props.conversationId) {
      // 보내는 사이 다른 대화로 옮겼다: 여기서 "다시 보내기"를 하면 앞 대화의 질문이 이 대화로 간다
      sendError.value = OTHER_TEXT
      usage.refresh()
      return
    }
    const code = errorCode(e)
    if (code === 'COMMON_400' && errorDetails(e)?.conversationId) {
      // AC16: 대화가 10턴이면 "새 대화"를 강조한다
      tooLong.value = true
      sendError.value = LONG_TEXT
      return
    }
    if (code === 'ANALYSIS_404' && conversationId != null) {
      // AC16: 다른 탭에서 지운 대화. 목록을 다시 받고 새 대화로
      sendError.value = GONE_TEXT
      recovery.value = 'resend'
      startNew()
      loadThreads()
      return
    }
    // QA_409는 서버 문구("앞 질문의 답을 기다리는 중이에요")를 그대로 (AC16)
    sendError.value = ERROR_TEXT[code] ?? errorMessage(e)
    // 그대로 다시 보내면 될 수 있는 실패만 (한도·입력값 오류는 또 보내도 같다)
    if (code === 'QA_409' || e.response.status >= 500) recovery.value = 'resend'
    if (code === 'QA_429' || code === 'QA_502' || code === 'LLM_001') usage.refresh()
  } finally {
    sending.value = false
    pendingQuestion.value = ''
    sendingIn.value = null
  }
}

function reloadAll() {
  loadThreads()
  retryTurns()
  usage.refresh()
}

/** 늦은 답이 저장됐는지 다시 본다 */
function checkLate() {
  sendError.value = ''
  recovery.value = ''
  reloadAll()
}

async function confirmDelete() {
  const id = deleting.value
  if (id == null) return
  deleteBusy.value = true
  try {
    await deleteConversation(props.analysisId, id)
    removeThread(id)
  } catch (e) {
    if (errorCode(e) === 'ANALYSIS_404') {
      removeThread(id)
    } else {
      // QA_409: 그 대화에 답을 기다리는 질문이 있으면 서버 문구 그대로
      sendError.value = errorMessage(e)
      recovery.value = ''
    }
  } finally {
    deleteBusy.value = false
    deleting.value = null
  }
}

function removeThread(id) {
  if (threads.value.some((t) => t.conversationId === id)) threadsTotal.value -= 1
  threads.value = threads.value.filter((t) => t.conversationId !== id)
  if (props.conversationId === id) startNew()
}

function codeSources(turn) {
  return turn.citations.filter((c) => (c.kind ?? 'CODE') === 'CODE')
}

function openCitation(citation) {
  emit('select-file', citation.fileId, formatLines(citation))
}

watch(
  () => props.analysisId,
  () => {
    threads.value = []
    threadsTotal.value = 0
    turns.value = []
    shown.value = null
    loadThreads()
    loadTurns()
  },
)
watch(() => props.conversationId, loadTurns)
watch(() => props.attach, loadAttachPath, { deep: true })

async function loadContextPath() {
  contextPath.value = ''
  const fileId = props.context?.fileId
  if (fileId == null) return
  try {
    const file = await fetchAnalysisFile(props.analysisId, fileId)
    if (props.context?.fileId === fileId) contextPath.value = file.path
  } catch {
    // 경로를 못 읽어도 맥락은 보낸다
  }
}
// 맥락 내용이 바뀌면 값이 달라진 묶음만 다시 붙인다 (다른 파일·다른 줄을 고르면 그 파일 칩도 다시 붙는다).
// 서랍이 같은 내용의 맥락 객체를 새로 만들어 넘기면 ✕로 뺀 칩은 그대로다 (리뷰)
watch(
  () => JSON.stringify(props.context ?? null),
  () => {
    // 빠진 채로 남는 묶음은 지금 값으로 다시 적는다: 파일을 뺀 뒤 주소에서 줄만 지워졌다가 같은 줄을 다시 고르면 다시 붙는다
    removed.value = Object.fromEntries(
      Object.entries(removed.value)
        .filter(([key]) => isRemoved(key))
        .map(([key]) => [key, chipSnapshot(key, props.context)]),
    )
    loadContextPath()
  },
)

onMounted(() => {
  loadThreads()
  loadTurns()
  loadAttachPath()
  loadContextPath()
})
</script>

<template>
  <section
    class="grid h-full min-h-0 min-w-0 grid-rows-[auto_minmax(0,1fr)] bg-surface @3xl:grid-cols-[16rem_minmax(0,1fr)] @3xl:grid-rows-1"
    data-section="code-qa"
    aria-label="코드에 묻기"
  >
    <CodeQaThreadList
      :class="{ '@max-3xl:hidden': noThreads }"
      :items="threads"
      :selected-id="conversationId"
      :loading="threadsLoading"
      :error="threadsError"
      :emphasize-new="tooLong"
      :has-more="hasMoreThreads"
      @select="select"
      @new="startNew"
      @delete="(id) => (deleting = id)"
      @retry="loadThreads()"
      @more="loadThreads({ more: true })"
    />

    <div class="row-start-2 flex min-h-0 min-w-0 flex-col @3xl:row-start-1" data-role="qa-body">
      <!-- 지금 무엇에 대해 묻는지 한 줄 -->
      <div
        v-if="roomLabel || attachLabel || !mine"
        class="flex shrink-0 flex-col gap-1 border-b-2 border-border px-4 py-2 text-sm"
        data-role="qa-about"
      >
        <div
          v-if="roomLabel || attachLabel"
          class="flex flex-wrap items-center gap-x-2 gap-y-1"
          role="group"
          aria-label="질문에 함께 보내는 맥락"
        >
          <div
            v-if="roomLabel"
            class="flex min-w-0 flex-wrap items-center gap-x-2 gap-y-1"
            data-context
          >
            <span class="text-text-muted max-sm:sr-only">질문에 함께 보내요</span>
            <span class="rounded-[0.6rem] bg-surface-2 px-3 py-1 font-semibold" data-room>{{
              roomLabel
            }}</span>
            <span
              v-for="chip in contextChips"
              :key="chip.key"
              class="flex max-w-full min-w-0 items-center rounded-[0.6rem] bg-surface-2 ps-3"
              :data-context-chip="chip.key"
            >
              <span class="truncate" :class="{ 'font-mono': chip.mono }" :title="chip.label">{{
                chip.label
              }}</span>
              <button
                type="button"
                class="grid size-8 shrink-0 cursor-pointer place-items-center rounded-[0.6rem] hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary max-sm:size-11"
                :aria-label="`맥락에서 ${chip.label} 빼기`"
                :data-action="`clear-context-${chip.key}`"
                @click="markRemoved(chip.key)"
              >
                <X class="size-4" aria-hidden="true" />
              </button>
            </span>
          </div>
          <p
            v-if="attachLabel"
            class="m-0 flex max-w-full min-w-0 items-center rounded-[0.6rem] bg-surface-2 ps-3 font-mono"
            data-attach
          >
            <span class="truncate" :title="attachLabel.folder + attachLabel.name"
              ><span class="sr-only">{{ attachLabel.folder }}</span
              >{{ attachLabel.name }}</span
            >
            <button
              type="button"
              class="grid size-8 shrink-0 cursor-pointer place-items-center rounded-[0.6rem] hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-primary max-sm:size-11"
              aria-label="붙인 줄 범위 빼기"
              data-action="clear-attach"
              @click="removeAttach"
            >
              <X class="size-4" aria-hidden="true" />
            </button>
          </p>
        </div>
        <p v-if="!mine" class="m-0 text-text-muted" data-message="selected-only">
          공개된 선정 파일 안에서만 답해요.
        </p>
      </div>

      <!-- 읽는 칸 -->
      <div
        ref="scroller"
        class="flex min-h-0 flex-1 flex-col gap-6 overflow-y-auto overscroll-contain px-4 py-5 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary sm:px-5"
        role="region"
        aria-label="대화 내용"
        tabindex="0"
        data-role="qa-reading"
      >
        <p v-if="turnsLoading" role="status" class="m-0 text-base text-text-muted">불러오는 중</p>
        <div v-else-if="turnsError" role="alert" class="flex flex-wrap items-center gap-3">
          <p class="m-0 text-base text-danger">{{ turnsError }}</p>
          <BaseButton size="sm" variant="secondary" @click="retryTurns"> 다시 시도 </BaseButton>
        </div>
        <div v-else-if="isEmpty" class="flex flex-col gap-4" data-empty="turns">
          <div class="flex items-end gap-4">
            <WayBuddy :size="104" mood="curious" class="shrink-0" />
            <div class="flex min-w-0 flex-col gap-1 pb-3">
              <p class="m-0 text-lg font-black break-keep">무엇이든 물어봐요</p>
              <p class="m-0 text-sm text-text-muted">
                코드에 대해 궁금한 것을 물어보세요. 이어서 물으면 앞 질문을 기억하고 답해요.
              </p>
            </div>
          </div>
          <CodeQaPresets :items="PRESETS" @pick="usePreset" />
        </div>

        <p class="sr-only" aria-live="polite">{{ announce }}</p>
        <ol
          v-if="!turnsLoading && !isEmpty"
          class="m-0 flex list-none flex-col gap-10 ps-0"
          data-list="turns"
        >
          <li
            v-for="item in turns"
            :key="item.id"
            class="flex min-w-0 flex-col gap-5"
            :data-question="item.id"
          >
            <p
              class="m-0 max-w-[85%] self-end rounded-md rounded-br-sm bg-way-soft px-4 py-2.5 text-base wrap-anywhere whitespace-pre-line text-text"
              data-bubble="question"
            >
              <span class="sr-only">내 질문: </span>{{ item.question }}
            </p>
            <div
              class="flex w-full min-w-0 flex-col gap-4 self-start"
              role="group"
              aria-label="AI 답"
              data-bubble="answer"
            >
              <p
                v-if="
                  item.context?.hint ||
                  (item.room === 'LEARN' && item.context?.quizQuestionId != null)
                "
                class="m-0 self-start rounded-[0.6rem] bg-way-soft px-3 py-1 text-sm font-bold text-text"
                data-badge="hint-mode"
              >
                힌트 모드 — 정답 대신 되물어요
              </p>
              <CodeQaAnswerText
                :class="item.found ? 'text-text' : 'text-text-muted'"
                :data-found="String(item.found)"
                :text="item.answer"
                :sources="codeSources(item)"
                @open-code="openCitation"
              />
              <CodeQaCitations :turn="item" @open-code="openCitation" />
            </div>
          </li>
          <li v-if="showPending" class="flex min-w-0 flex-col gap-5" data-pending>
            <p
              class="m-0 max-w-[85%] self-end rounded-md rounded-br-sm bg-way-soft px-4 py-2.5 text-base wrap-anywhere whitespace-pre-line text-text"
            >
              <span class="sr-only">내 질문: </span>{{ pendingQuestion }}
            </p>
            <div class="flex items-end gap-4">
              <WayBuddy :size="84" mood="think" pose="tilt" class="shrink-0" />
              <div class="flex min-w-0 flex-col gap-1 pb-2" role="status">
                <p class="m-0 text-base font-semibold">답을 찾는 중…</p>
                <p class="m-0 text-sm text-text-muted">
                  질문과 맞는 코드를 고른 뒤 그 줄을 근거로 답을 써요. 그동안 코드를 계속 읽어도
                  돼요.
                </p>
              </div>
            </div>
          </li>
        </ol>
        <BaseDisclosure
          v-if="turns.length && !turnsLoading && !showPending"
          label="추천 질문 보기"
          data-role="more-presets"
        >
          <CodeQaPresets :items="PRESETS" @pick="usePreset" />
        </BaseDisclosure>
        <!-- UC-5 N2: 질문 검색(임베딩)은 Google Gemini로 보낸다 -->
        <p class="m-0 mt-auto text-sm text-text-muted" data-role="embedding-notice">
          관련 코드를 찾으려고 질문과 코드 조각을 Google Gemini에 보내요.
        </p>
      </div>

      <!-- 쓰는 칸: 늘 아래 -->
      <form
        class="flex shrink-0 flex-col gap-2 bg-bg px-4 py-3 sm:px-5"
        data-role="qa-writing"
        @submit.prevent="send"
      >
        <div
          v-if="sendError"
          class="flex flex-wrap items-center justify-between gap-2 rounded-sm bg-danger-soft px-4 py-2"
        >
          <p class="m-0 min-w-0 flex-1 basis-56 text-sm text-danger" role="alert" data-error="ask">
            {{ sendError }}
          </p>
          <BaseButton
            v-if="recovery === 'resend'"
            size="sm"
            variant="secondary"
            :disabled="!canSend"
            data-action="resend-question"
            @click="send"
          >
            다시 보내기
          </BaseButton>
          <BaseButton
            v-else-if="recovery === 'check'"
            size="sm"
            variant="secondary"
            data-action="check-answer"
            @click="checkLate"
          >
            답이 왔는지 보기
          </BaseButton>
        </div>
        <p
          v-if="replaced"
          class="m-0 flex flex-wrap items-center gap-x-2 text-sm"
          role="status"
          data-role="replaced-draft"
        >
          쓰던 글을 추천 질문으로 바꿨어요.
          <button
            type="button"
            class="min-h-11 cursor-pointer rounded-sm px-2 font-semibold text-primary underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-primary"
            data-action="restore-draft"
            @click="restoreDraft"
          >
            되돌리기
          </button>
        </p>
        <label
          class="flex min-h-11 w-fit cursor-pointer items-center gap-2.5 text-sm font-semibold text-text"
        >
          <input
            v-model="hint"
            type="checkbox"
            role="switch"
            class="size-5 accent-primary"
            data-action="hint-mode"
          />
          답 대신 힌트로 되묻기
        </label>
        <label class="sr-only" :for="inputId">
          <!-- UX-7 AC27: "새 대화"가 버튼·목록·라벨에 겹쳐 나왔다 → 라벨은 "질문" -->
          {{ conversationId == null ? '질문' : '이어서 묻기' }}
        </label>
        <div
          class="flex items-end gap-2 rounded-sm border-2 border-border-input bg-bg p-1.5 focus-within:border-primary focus-within:outline-1 focus-within:outline-primary"
        >
          <textarea
            :id="inputId"
            ref="input"
            v-model="draft"
            name="question"
            rows="2"
            :maxlength="MAX"
            :placeholder="
              conversationId == null
                ? '예: 주문 저장은 어디서 트랜잭션을 거나요?'
                : '예: 그럼 거기서 롤백은 언제 되나요?'
            "
            class="field-sizing-content max-h-40 min-h-16 min-w-0 flex-1 resize-none border-0 bg-transparent px-2 py-1 text-base text-text placeholder:text-text-muted focus:outline-none"
            @keydown.ctrl.enter.prevent="send"
            @keydown.meta.enter.prevent="send"
          />
          <BaseButton
            type="submit"
            size="sm"
            class="shrink-0"
            :disabled="!canSend"
            :loading="sending"
            loading-label="답을 찾는 중…"
            :aria-describedby="noteId"
            title="Ctrl+Enter로도 보낼 수 있어요"
            data-action="ask-question"
          >
            보내기
          </BaseButton>
        </div>
        <AiRemainingNote :id="noteId" kind="QA" />
      </form>
    </div>

    <ConfirmDialog
      v-model:open="deleteOpen"
      title="이 대화를 지울까요?"
      message="대화의 질문과 답이 모두 지워져요. 오늘 쓴 질문 횟수는 돌아오지 않아요."
      confirm-label="지우기"
      danger
      :loading="deleteBusy"
      @confirm="confirmDelete"
    />
    <ConfirmDialog
      v-model:open="leaveOpen"
      v-bind="leaveDialog"
      @confirm="leaveGo"
      @cancel="leaveStay"
    />
  </section>
</template>
