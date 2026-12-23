<script setup>
// SC-07 "파일" 탭 (F-06 AC14·AC15): 레이어별 파일 목록 + 선택한 파일의 설명과 코드.
// 선택 파일과 강조할 줄은 부모가 route query(`file`·`lines`)로 관리한다. 여기서는 `select` 이벤트로 알리기만 한다.
// 면접 질문 근거(I-1a AC13·AC15)로 들어오면 highlight 범위를 코드에서 형광펜 색으로 강조한다.
// 분석·파일을 바꾸면 이전 요청을 취소하고 늦은 응답은 버린다 (V-4, #250).
// 팀 프로젝트의 "내 분석에서 보기"(T-1a AC15)로 들어오면 focusLayer 묶음으로 스크롤하고 묶음 제목을 강조한다.
// 선별 파일 아래에 접힌 "분석에서 고르지 않은 파일" 목록(F-28b AC11)을 두고, 설명이 없는 파일은 주인에게 "AI 설명 받기"를 보인다(AC12·AC13).
// 다른 수준을 보고 있으면 선택 파일의 역할·요약·왜·흔한 오해를 그 수준 글로 바꾸고, 만드는 중이면 원래 글을 흐리게,
// 그 수준에 빠졌으면 "이 수준 설명이 없어요"를 보인다 (WP-6 AC13·AC14). 코드는 수준과 무관하다.
// NU-1e AC-E2·AC-E3: 설명 아래 "코드 줄로 확인한 설명"(CodeEvidenceList)은 이미 받는 개념 위치·흐름 단계 중 이 파일 것이다.
// 항목에 포인터·포커스를 두면 근거선(EvidenceLine)이 코드 범위까지 그려지고 0.42초 뒤(done) 그 줄을 칠한다. 누르면 주소의 lines로 고정한다.
// AU-1 AC30: AI 설명(요약·왜·흔한 오해)은 기본으로 펼쳐 두고, 주인에게는 그 아래 "내 말로 설명하기"(FileSelfExplain) 선택 칸을 둔다.
// 설명이 없는 선별 밖 파일은 안내 아래에 같은 칸을 둔다. 주인이 아니면 칸이 없다.
// AU-1 AC29: 파일 목록은 접을 수 있는 서랍(파일을 고른 채 열면 접힘)이고, 경로는 한 줄(끝 쪽 이름 + title)이다.
// 큰 화면(1024 이상)은 [설명 | 코드] 2열(코드 상자가 스스로 스크롤), 좁은 화면은 요약 → 근거 목록 → 코드 → 왜·오해 순이고 선은 숨긴다.
// UX-7 AC54: 로그인 회원은 해설 끝에 "읽음으로 표시"/"읽음 취소"가 있고, 해설 끝(ExplainEndMark)이 화면에 들어오면 안 읽은 파일을 한 번 읽음으로 남긴다
// (사용자가 취소한 파일은 다시 저절로 남기지 않는다). 진행은 useJourney로 개요 읽는 순서 체크·맨 위 막대와 같은 값을 쓴다.
// UX-7 AC55: 해설 끝 "다음 읽을 파일 →"은 개요 읽는 순서(readingOrder)의 다음, 없으면 같은 층 목록의 다음 파일이다. 둘 다 없으면 숨긴다.
// UX-7 AC56: 입문·주니어 수준의 내 분석은 AI 해설(요약·왜·흔한 오해) 전에 "먼저 내 말로 써 보기 / 바로 보기"를 고른다 (분석마다 기억).
// "먼저 써 보기"면 내 말 칸으로 가고 해설은 "AI 해설 보기"로 접힌다(첨삭이 끝나도 펼친다). 숙련 수준·남의 분석(내 말 칸이 없음)은 바로 펼친다.
// UX-7 AC57: 해설 속 코드의 메서드 이름을 누르면 그 줄을 주소의 lines로 고정한다 (근거 줄 인용과 같은 길).
import { computed, nextTick, ref, useId, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useJourney } from '@/composables/useJourney'
import { codeSymbols } from '@/utils/symbolLines'
import { nextReadingFileId, readExplainGate, saveExplainGate } from '@/utils/fileReading'
import ExplainEndMark from '@/components/analysis/ExplainEndMark.vue'
import StateIcon from '@/components/common/StateIcon.vue'
import { middleEllipsis } from '@/utils/studyMap'
import { baseName } from '@/utils/progressLayers'
import {
  fetchAnalysisConcepts,
  fetchAnalysisFile,
  fetchAnalysisFiles,
  fetchAnalysisFlows,
  fetchFileDigest,
  updateFileSelected,
} from '@/api/analyses'
import { linesQuery } from '@/utils/flowEvidence'
import CodeEvidenceList, { evidenceForFile } from '@/components/analysis/CodeEvidenceList.vue'
import EvidenceLine from '@/components/motion/EvidenceLine.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import { errorCode, errorMessage } from '@/api/http'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { groupByLayer, layerLabel } from '@/utils/layers'
import BaseBadge from '@/components/common/BaseBadge.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import CodeViewer from '@/components/analysis/CodeViewer.vue'
import FileExplainRequest from '@/components/analysis/FileExplainRequest.vue'
import FileSelfExplain from '@/components/analysis/FileSelfExplain.vue'
import UnselectedFileList from '@/components/analysis/UnselectedFileList.vue'
import LevelMissingNote from '@/components/analysis/LevelMissingNote.vue'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import ExplanationParagraph from '@/components/analysis/ExplanationParagraph.vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'
import WaySign from '@/components/way/WaySign.vue'
import JobBadge from '@/components/job/JobBadge.vue'
import InlineCode from '@/components/common/InlineCode.vue'

// UX-2 목록 항목: 파일 이름과 그 폴더(없으면 빈 글자)
const fileName = (path) => baseName(path ?? '')
function folderOf(path) {
  const at = String(path ?? '').lastIndexOf('/')
  return at > 0 ? path.slice(0, at) : ''
}

const props = defineProps({
  analysisId: { type: Number, required: true },
  selectedFileId: { type: Number, default: null },
  highlight: { type: Object, default: null },
  /** 스크롤해 강조할 레이어 (T-1a AC15). 없는 레이어면 아무 일도 하지 않는다 */
  focusLayer: { type: String, default: null },
  /** 내 분석인지 (설명 요청 버튼, F-28b AC12) */
  mine: { type: Boolean, default: false },
  /** 선별 밖 파일 수. null(F-26a 이전 분석)이거나 0이면 목록 영역을 숨긴다 (F-28b AC11) */
  unselectedCount: { type: Number, default: null },
  /** 내 직무와 이어지는 파일 id (WP-8 AC24 job-focus). 해당 행에 "내 직무" 배지 */
  jobFileIds: { type: Array, default: () => [] },
  /** 다른 탭(코드 지도)에서 파일을 넣거나 빼면 부모가 올린다. 숨겨 둔 이 탭의 목록을 다시 부른다 (UC-5 D4, PR #499 Codex) */
  selectionVersion: { type: Number, default: 0 },
  /** 개념 탭에서 개념 연결을 숨기거나 되살리면 부모가 올린다. 코드 줄 근거 목록을 다시 부른다 (NU-1e, Codex #525) */
  evidenceVersion: { type: Number, default: 0 },
  /** 개요의 읽는 순서 [{ fileId, path }] (UX-7 AC55 "다음 읽을 파일"). 없으면 같은 층 목록의 다음 파일 */
  readingOrder: { type: Array, default: () => [] },
})

// explained: 요청 설명이 끝남 (부모가 분석 상세의 설명 수·간이 모드를 다시 불러온다, Codex P2)
// selection-changed: 분석에 넣거나 뺌 (부모가 파일 수를 다시 불러온다, WP-5 AC30·AC31)
const emit = defineEmits(['select', 'explained', 'selection-changed'])

const files = ref([])
const listLoading = ref(true)
const listError = ref('')

const file = ref(null)
const fileLoading = ref(false)
const fileError = ref('')
const fileNotFound = ref(false)

const groups = computed(() => groupByLayer(files.value))
// AU-1 AC29: 파일을 고른 채 열면 목록 서랍을 접어 설명·코드를 넓게 본다 (고른 파일이 없으면 펼친다)
const listOpen = ref(props.selectedFileId == null)
const listId = `file-list-${useId()}`

// AU-1 AC30: AI 설명은 늘 펼쳐 보이고 "내 말로 설명하기"는 그 아래 선택 칸이다 (AX-1 AC34의 접힘·기억은 뺐다)
const fileLineCount = computed(() => {
  const c = file.value?.content ?? ''
  if (!c) return 0
  const n = c.split(/\r?\n/).length
  return c.endsWith('\n') ? n - 1 : n
})
function onCite(range) {
  if (file.value) emit('select', file.value.id, linesQuery(range.start, range.end))
}

const levelStore = useAnalysisExplanationsStore()
// 설명이 없는 파일(원래 수준에도 없음)은 수준과 무관하게 원래 안내·설명 요청을 보인다
const levelView = computed(() =>
  file.value?.summary
    ? levelStore.fileView(props.analysisId, file.value.id)
    : { state: 'original', item: null },
)
const shown = computed(() => {
  const f = file.value
  const v = levelView.value
  if (!f || v.state !== 'level') return f
  return {
    ...f,
    role: v.item.role ?? f.role,
    summary: v.item.summary?.text ?? f.summary,
    whyThisWay: v.item.whyThisWay?.text ?? null,
    commonMisconception: v.item.commonMisconception?.text ?? null,
  }
})
const dimmed = computed(() => levelView.value.state === 'pending')
// 백틱으로 감싼 이름 (정규식 글자로 쓰면 sourceScan 주석 제거가 홀수 백틱에서 어긋난다)
const QUOTED = new RegExp('`[^`\\n]+`', 'g')
// TR-1 AC7: 지금 보이는 설명의 백틱 이름 중 코드에 없는 것. 응답은 모든 수준을 합친 목록이라 보이는 글에 있는 것만 고른다
// 글은 문단이 알려 준다: 주인이 고친 글이면 고친 글, "원본 보기"면 AI 원문
const summaryText = ref('')
const guessedNames = computed(() => {
  const quoted = (summaryText.value.match(QUOTED) ?? []).flatMap(
    (piece) => piece.match(/[A-Za-z_$][\w$]*/g) ?? [],
  )
  return (file.value?.unverifiedNames ?? []).filter((name) => quoted.includes(name))
})
// 파일을 연 뒤에 만든 수준 글의 이름은 처음 받은 목록에 없다 → 글이 준비되면 목록만 다시 받는다
watch(
  () => levelView.value.state,
  (now, before) => {
    if (before === 'pending' && now === 'level') refreshNames()
  },
)
// 같은 파일·수준에서 글이 바뀌면(주인이 고침·되돌림) 새 글의 이름으로 다시 확인받는다
watch(
  () => [
    file.value?.id,
    levelStore.shownLevel,
    levelStore.paragraph(props.analysisId, {
      targetType: 'FILE',
      targetId: file.value?.id,
      field: 'summary',
    })?.text,
  ],
  ([id, level, text], [oldId, oldLevel, oldText]) => {
    if (id === oldId && level === oldLevel && text && oldText && text !== oldText) refreshNames()
  },
)
async function refreshNames() {
  const target = file.value
  if (!target) return
  try {
    const fresh = await fetchAnalysisFile(props.analysisId, target.id)
    if (file.value?.id === target.id) file.value.unverifiedNames = fresh?.unverifiedNames ?? []
  } catch {
    // 못 받으면 표시만 늦는다 (파일을 다시 열면 나온다)
  }
}
// 고치기·틀렸어요는 원래 글이나 그 수준 글이 보일 때만 (WP-6 AC20·AC24)
const paragraphActive = computed(() => ['original', 'level'].includes(levelView.value.state))

const unselectedList = ref(null)

// ---------- UX-7 AC54 읽음 ----------
const auth = useAuthStore()
const { journey, isRead, load: loadJourney, setRead } = useJourney(() => props.analysisId)
watch(
  () => props.analysisId,
  (id) => {
    if (id == null || !auth.isLoggedIn || journey.value) return
    // 진행을 못 불러와도 파일 탭은 그대로 쓴다
    Promise.resolve()
      .then(() => loadJourney())
      .catch(() => {})
  },
  { immediate: true },
)
const canMarkRead = computed(() => journey.value != null && file.value?.selected !== false)
const fileRead = computed(() => file.value != null && isRead(file.value.id))
const marking = ref(false)
// 저절로 남기기를 이미 해 봤거나 사용자가 직접 바꾼 파일 (취소한 파일을 다시 남기지 않는다)
const autoTried = new Set()

async function toggleRead() {
  const target = file.value
  if (!target || marking.value) return
  autoTried.add(target.id)
  marking.value = true
  try {
    await setRead(target.id, !isRead(target.id))
  } finally {
    marking.value = false
  }
}

function onExplainEndSeen() {
  const id = file.value?.id
  if (id == null || autoTried.has(id)) return
  autoTried.add(id)
  if (!isRead(id)) setRead(id, true)
}

// ---------- UX-7 AC55 다음 읽을 파일 ----------
const orderedFiles = computed(() => groups.value.flatMap((g) => g.items))
const nextFileId = computed(() =>
  nextReadingFileId(file.value?.id ?? null, props.readingOrder, orderedFiles.value),
)
const nextFileName = computed(() => {
  const id = nextFileId.value
  if (id == null) return ''
  const path =
    orderedFiles.value.find((f) => f.id === id)?.path ??
    props.readingOrder.find((item) => item?.fileId === id)?.path ??
    ''
  return fileName(path)
})

function goNext() {
  const id = nextFileId.value
  if (id == null) return
  scrollAfterLoad = 'top'
  emit('select', id)
}

// ---------- UX-7 AC56 먼저 내 말로 ----------
const GATED_LEVELS = ['BEGINNER', 'JUNIOR']
const gateChoice = ref(readExplainGate(props.analysisId))
watch(
  () => props.analysisId,
  (id) => {
    gateChoice.value = readExplainGate(id)
  },
)
const revealed = ref(false)
const gated = computed(
  () =>
    props.mine &&
    !!shown.value?.summary &&
    levelStore.analysisId === props.analysisId &&
    GATED_LEVELS.includes(levelStore.shownLevel),
)
const explainOpen = computed(() => !gated.value || gateChoice.value === 'show' || revealed.value)
const selfSection = ref(null)

function chooseShow() {
  gateChoice.value = 'show'
  saveExplainGate(props.analysisId, 'show')
}

async function chooseSelf() {
  gateChoice.value = 'self'
  saveExplainGate(props.analysisId, 'self')
  await nextTick()
  selfSection.value?.scrollIntoView?.({ block: 'start' })
  selfSection.value?.querySelector('textarea')?.focus?.({ preventScroll: true })
}

// ---------- UX-7 AC57 메서드 이름 → 코드 줄 ----------
const symbols = computed(() => codeSymbols(file.value?.content ?? ''))
function onGotoLine(line) {
  onCite({ start: line, end: line })
}

/** 요청 설명이 끝나면 상세·목록 항목을 고친다 (F-28b AC13). */
// 설명이 끝나면 스크린 리더에 알린다 (요청 영역은 설명이 생기면 사라진다, reviewer 권장)
const explainNotice = ref('')

function onExplained(updated) {
  explainNotice.value = updated.explainStatus === 'DONE' ? 'AI 설명을 받았어요.' : ''
  if (file.value?.id === updated.id) {
    file.value = { ...file.value, ...updated }
    // 직접 요청해 받은 설명은 바로 보인다 (AX-1 AC34)
  }
  const index = files.value.findIndex((f) => f.id === updated.id)
  if (index !== -1) {
    files.value[index] = {
      ...files.value[index],
      role: updated.role,
      summary: updated.summary,
      explainStatus: updated.explainStatus,
    }
  }
  unselectedList.value?.updateItem(updated)
  // 새 문단에 고치기·신고가 붙게 원래 수준 설명을 다시 읽는다 (WP-6 PR② Codex)
  if (updated.explainStatus === 'DONE') levelStore.refreshOriginal(props.analysisId)
  emit('explained', updated)
}

// WP-5 AC30: 고르지 않은 파일을 분석에 넣으면 목록을 다시 불러 그 파일을 연다. 설명이 필요하면 PENDING이라
// 열린 상세의 "AI 설명 받기"가 F-28b처럼 끝날 때까지 기다린다
function onIncluded(updated) {
  loadFiles()
  emit('selection-changed', updated)
  if (props.selectedFileId === updated.id) loadFile()
  else emit('select', updated.id)
}

// WP-5 AC31 분석에서 빼기: 확인 창 한 번 → PATCH false. 설명·개념 연결·흐름은 그대로 남는다.
// 마지막 1개(409 ANALYSIS_026) 같은 거절은 서버 문구를 보인다
const excludeOpen = ref(false)
const excluding = ref(false)
const excludeError = ref('')
// 빼면 고르지 않은 목록이 바뀌므로 다시 그려 처음 펼칠 때 새로 불러오게 한다
const unselectedKey = ref(0)

async function confirmExclude() {
  const target = file.value
  if (!target) return
  excluding.value = true
  excludeError.value = ''
  try {
    const updated = await updateFileSelected(props.analysisId, target.id, false)
    if (file.value?.id === updated.id) file.value = { ...file.value, ...updated }
    unselectedKey.value++
    loadFiles()
    emit('selection-changed', updated)
  } catch (error) {
    excludeError.value = errorMessage(error)
  } finally {
    excluding.value = false
    excludeOpen.value = false
  }
}

// ---------- NU-1e 코드 줄 근거 ----------
const evidenceSources = ref({ concepts: [], flows: [] })
const evidenceLatest = useLatestRequest()

async function loadEvidenceSources() {
  const request = evidenceLatest.begin()
  evidenceSources.value = { concepts: [], flows: [] }
  // 개념·흐름을 못 불러와도 파일 설명은 그대로 쓴다 (목록만 비어 "AI 해석만" 안내가 나온다)
  const [concepts, flows] = await Promise.allSettled([
    Promise.resolve().then(() => fetchAnalysisConcepts(props.analysisId)),
    Promise.resolve().then(() => fetchAnalysisFlows(props.analysisId)),
  ])
  if (!request.isCurrent()) return
  evidenceSources.value = {
    concepts: concepts.status === 'fulfilled' ? (concepts.value?.items ?? []) : [],
    flows: flows.status === 'fulfilled' && Array.isArray(flows.value) ? flows.value : [],
  }
}

const evidence = computed(() =>
  evidenceForFile(
    file.value?.id ?? null,
    evidenceSources.value.concepts,
    evidenceSources.value.flows,
  ),
)
const pinnedItem = computed(() => {
  const h = props.highlight
  if (!h) return null
  return evidence.value.find((e) => e.startLine === h.start && e.endLine === h.end) ?? null
})
const hoveredKey = ref(null)
const activeItem = computed(
  () => evidence.value.find((e) => e.key === hoveredKey.value) ?? pinnedItem.value,
)
const evidenceGrid = ref(null)
const evidenceList = ref(null)
const codeViewer = ref(null)
const lineFrom = ref(null)
const lineTo = ref(null)
const lit = ref(false)

// 미리 보기 범위: 근거선이 다 그려지면(lit) 그 줄을, 그 전에는 아무 줄도 칠하지 않는다. 고정한 항목은 주소의 highlight가 칠한다
// 미리 볼 첫 줄: 긴 파일에서 그 줄이 그리는 창 밖이면 CodeViewer가 창을 옮긴다 (Codex #525)
const previewAt = computed(() => {
  const item = activeItem.value
  return item && item !== pinnedItem.value ? item.startLine : null
})
const codePreview = computed(() => {
  const item = activeItem.value
  if (!item || item === pinnedItem.value) return null
  return lit.value ? { start: item.startLine, end: item.endLine } : false
})

function onPreview(item) {
  hoveredKey.value = item.key
}
function onLeave(item) {
  if (hoveredKey.value === item.key) hoveredKey.value = null
}
// 목록에서 누른 고정은 포커스를 근거 목록에 둔다 (키보드로 다음 항목을 이어 보게). 다른 곳(면접 근거 등)에서 온 줄은 지금처럼 첫 줄로 옮긴다
const listPin = ref(null)
const focusCode = computed(() => {
  const h = props.highlight
  return !(h && listPin.value === `${h.start}-${h.end}`)
})

function onPin(item) {
  hoveredKey.value = null
  listPin.value = `${item.startLine}-${item.endLine}`
  if (!file.value) return
  emit('select', file.value.id, linesQuery(item.startLine, item.endLine))
}

watch(
  activeItem,
  async (item, prev) => {
    lit.value = false
    lineFrom.value = null
    lineTo.value = null
    if (!item) return
    await nextTick()
    if (activeItem.value !== item) return
    // 미리 본 항목, 또는 미리 보기를 끝내고 고정한 항목으로 돌아올 때 그 범위로 상자를 옮긴다.
    // 고정 범위 자체가 바뀔 때는 CodeViewer가 highlight를 보고 옮긴다 (Codex #525)
    // 방금 누른 항목(listPin)에서 넘어올 때는 새 고정 범위가 곧 오므로 예전 고정으로 옮기지 않는다
    const backToPin =
      item === pinnedItem.value &&
      prev &&
      prev !== item &&
      listPin.value !== `${prev.startLine}-${prev.endLine}`
    if (item !== pinnedItem.value || backToPin)
      codeViewer.value?.reveal(item.startLine, item.endLine)
    const to = codeViewer.value?.lineEls(item.startLine, item.endLine) ?? null
    const from = evidenceList.value?.itemEl(item.key) ?? null
    // 잴 수 없으면(긴 파일의 그리지 않은 줄 등) 선 없이 바로 칠한다
    if (!to || !from) {
      lit.value = true
      return
    }
    lineFrom.value = from
    lineTo.value = to
  },
  { flush: 'post' },
)
watch(
  () => file.value?.id,
  () => {
    hoveredKey.value = null
    listPin.value = null
    revealed.value = false
  },
)

const listLatest = useLatestRequest()
const fileLatest = useLatestRequest()
// AX-1 AC34: 상세 설명이 없는 선별 밖 파일은 전체 실행이 만든 간단 해설을 보이고 그 아래에 "먼저 내 말로 설명해 보기" 칸 (Codex 리뷰)
const digest = ref(null)
const digestLatest = useLatestRequest()

async function loadDigest(target) {
  const request = digestLatest.begin()
  digest.value = null
  if (!target || target.selected !== false || target.summary) return
  try {
    const result = await fetchFileDigest(props.analysisId, target.id)
    if (request.isCurrent()) digest.value = result?.summary ? result : null
  } catch {
    // 아직 해설이 없으면(404) 안내만 보인다
  }
}

async function loadFiles() {
  const request = listLatest.begin()
  listLoading.value = true
  listError.value = ''
  try {
    const result = await fetchAnalysisFiles(props.analysisId)
    if (request.isCurrent()) files.value = result
  } catch (error) {
    if (request.isCurrent()) listError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) listLoading.value = false
  }
}

// 목록에서 고른 파일의 상세로 스크롤한다 (F-28b ui 점검). 640px 미만은 상세가 긴 목록 아래에 있어 누른 뒤 보이지 않는다.
// 640px 이상은(UC-5 D1, 1024 → 640) 상세가 화면에 붙어 있으므로(sticky) 스크롤하지 않는다. 주소로 바로 들어온 경우(면접 근거 등)는 건드리지 않는다.
const detailRoot = ref(null)
let scrollAfterLoad = false

function isWide() {
  return typeof window !== 'undefined' && window.matchMedia?.('(min-width: 640px)').matches === true
}

function scrollToDetail() {
  if (!isWide()) detailRoot.value?.scrollIntoView?.({ block: 'start' })
}

// UC-5 D1: 1단에서 상세를 읽은 뒤 목록으로 돌아간다
// AU-1 AC29: 주소로 연 파일은 목록이 접혀(v-show) 있어 펼친 뒤 그려지면 스크롤한다 (Codex #549)
async function backToList() {
  listOpen.value = true
  await nextTick()
  listRoot.value?.scrollIntoView?.({ block: 'start' })
}

function selectFromList(id) {
  if (id === props.selectedFileId) {
    scrollToDetail()
    return
  }
  scrollAfterLoad = true
  emit('select', id)
}

async function loadFile() {
  const fileId = props.selectedFileId
  explainNotice.value = ''
  excludeError.value = ''
  const request = fileLatest.begin()
  file.value = null
  fileError.value = ''
  fileNotFound.value = false
  if (fileId == null) {
    fileLoading.value = false
    return
  }
  fileLoading.value = true
  try {
    const result = await fetchAnalysisFile(props.analysisId, fileId)
    if (request.isCurrent()) {
      file.value = result
      loadDigest(result)
      if (scrollAfterLoad) {
        // 'top': 해설 끝 "다음 읽을 파일"에서 왔다 (화면 너비와 상관없이 새 파일 머리로)
        const mode = scrollAfterLoad
        scrollAfterLoad = false
        await nextTick()
        if (mode === 'top') detailRoot.value?.scrollIntoView?.({ block: 'start' })
        else scrollToDetail()
      }
    }
  } catch (error) {
    if (!request.isCurrent()) return
    scrollAfterLoad = false
    if (errorCode(error) === 'ANALYSIS_001') fileNotFound.value = true
    else fileError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) fileLoading.value = false
  }
}

watch(() => props.analysisId, loadFiles, { immediate: true })
// 개념 탭에서 연결을 숨기거나 되살리면(evidenceVersion) 근거 목록을 다시 부른다. 파일 패널은 keepMounted라 analysisId만으로는 모른다 (Codex #525)
watch([() => props.analysisId, () => props.evidenceVersion], loadEvidenceSources, {
  immediate: true,
})

const listRoot = ref(null)

watch(
  () => [files.value, props.focusLayer],
  async ([, layer]) => {
    if (!layer) return
    await nextTick()
    const sections = listRoot.value?.querySelectorAll('[data-layer]') ?? []
    const section = [...sections].find((el) => el.dataset.layer === layer)
    section?.scrollIntoView?.({ block: 'start' })
  },
  { flush: 'post' },
)
watch(() => [props.analysisId, props.selectedFileId], loadFile, { immediate: true })
watch(
  () => props.selectionVersion,
  () => {
    unselectedKey.value++
    loadFiles()
    if (props.selectedFileId != null) loadFile()
  },
)
</script>

<template>
  <div class="flex flex-col gap-3">
    <!-- AU-1 AC29: 파일 목록 서랍 -->
    <button
      type="button"
      class="inline-flex min-h-11 items-center gap-1.5 self-start rounded-sm py-1 text-sm font-semibold hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:min-h-0"
      :aria-expanded="listOpen ? 'true' : 'false'"
      :aria-controls="listId"
      data-action="toggle-file-list"
      @click="listOpen = !listOpen"
    >
      <span aria-hidden="true" class="font-mono">{{ listOpen ? '◂' : '▸' }}</span>
      파일 목록 {{ listOpen ? '접기' : '펼치기' }}
      <span v-if="files.length" class="font-normal text-text-muted">({{ files.length }}개)</span>
    </button>
    <div
      class="grid grid-cols-1 items-start gap-6"
      :class="
        listOpen
          ? 'sm:grid-cols-[minmax(200px,300px)_minmax(0,1fr)] lg:grid-cols-[20rem_minmax(0,1fr)]'
          : ''
      "
    >
      <nav
        v-show="listOpen"
        :id="listId"
        ref="listRoot"
        class="flex min-w-0 scroll-mt-28 flex-col gap-4 sm:sticky sm:pe-2 sm:top-32 sm:max-h-[calc(100dvh-9rem)] sm:overflow-y-auto"
        aria-label="파일 목록"
        data-section="file-list"
      >
        <p v-if="listLoading" class="text-text-muted">파일 목록을 불러오는 중…</p>
        <div v-else-if="listError" class="flex flex-col items-start gap-2">
          <p class="text-danger" role="alert">{{ listError }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-files" @click="loadFiles">
            다시 시도
          </BaseButton>
        </div>
        <p v-else-if="!files.length" class="text-text-muted">저장된 파일이 없어요.</p>
        <template v-else>
          <section
            v-for="group in groups"
            :key="group.layer"
            class="scroll-mt-28"
            :data-layer="group.layer"
            :data-focused="group.layer === focusLayer ? 'true' : undefined"
          >
            <h3
              class="mb-1 text-sm"
              :class="
                group.layer === focusLayer
                  ? 'rounded-sm bg-highlight px-1 font-semibold text-on-highlight'
                  : 'text-text-muted'
              "
            >
              {{ group.label }}
            </h3>
            <ul class="flex list-none flex-col gap-1 ps-0">
              <li v-for="item in group.items" :key="item.id">
                <button
                  type="button"
                  class="grid w-full cursor-pointer items-start gap-x-3 rounded-sm border-2 px-2.5 py-2 text-left hover:bg-code-bg"
                  :class="[
                    item.id === selectedFileId
                      ? 'border-way bg-way-soft/40'
                      : 'border-transparent bg-transparent',
                    journey ? 'grid-cols-[auto_minmax(0,1fr)]' : 'grid-cols-1',
                  ]"
                  :data-file-id="item.id"
                  :aria-current="item.id === selectedFileId ? 'true' : undefined"
                  :title="item.path"
                  @click="selectFromList(item.id)"
                >
                  <!-- UX-18: 읽은 파일은 주황 !, 아직이면 파란 ? 표지판 (기록이 있는 사람에게만) -->
                  <span
                    v-if="journey"
                    class="mt-0.5"
                    :data-read="isRead(item.id) ? 'true' : 'false'"
                    ><WaySign :known="isRead(item.id)" :size="30" /><span class="sr-only">{{
                      isRead(item.id) ? '읽은 파일' : '아직 안 읽은 파일'
                    }}</span></span
                  >
                  <span class="flex min-w-0 flex-col">
                    <!-- UX-2: 좁은 목록에서 전체 경로가 4줄씩 꺾이던 것을 이름 한 줄 + 흐린 폴더 한 줄로 -->
                    <span
                      class="font-mono text-sm font-semibold wrap-anywhere"
                      data-field="file-name"
                      >{{ fileName(item.path) }}</span
                    >
                    <span
                      v-if="folderOf(item.path)"
                      class="truncate font-mono text-sm text-text-muted"
                      dir="rtl"
                      data-field="file-dir"
                      ><bdi>{{ folderOf(item.path) }}</bdi></span
                    >
                    <span v-if="item.role" class="text-sm text-text-muted">{{ item.role }}</span>
                    <!-- WP-4 AC18: AI가 앞부분만 읽고 설명한 파일 -->
                    <BaseBadge
                      v-if="item.truncated"
                      class="mt-1 self-start"
                      data-badge="truncated"
                      title="파일이 길어 AI가 import를 빼고 본문 앞부분만 읽고 설명했어요"
                      >앞부분만 읽음</BaseBadge
                    >
                    <!-- WP-5 AC36: 분석 때 설명을 만들지 못한 파일 (상세에서 "다시 설명 받기") -->
                    <BaseBadge
                      v-if="mine && !item.summary && item.explainStatus !== 'PENDING'"
                      class="mt-1 self-start"
                      data-badge="no-summary"
                      >설명 없음</BaseBadge
                    >
                    <JobBadge v-if="jobFileIds.includes(item.id)" class="mt-1 self-start" />
                  </span>
                </button>
              </li>
            </ul>
          </section>
        </template>
        <UnselectedFileList
          v-if="!listLoading && !listError && unselectedCount > 0"
          ref="unselectedList"
          :key="unselectedKey"
          :analysis-id="analysisId"
          :count="unselectedCount"
          :selected-file-id="selectedFileId"
          :mine="mine"
          @select="selectFromList"
          @included="onIncluded"
        />
      </nav>

      <article
        ref="detailRoot"
        class="flex min-w-0 scroll-mt-28 flex-col gap-4 sm:sticky sm:top-28 sm:max-h-[calc(100dvh-8rem)] sm:overflow-y-auto lg:static lg:max-h-none lg:overflow-visible"
        data-section="file-detail"
      >
        <button
          v-if="selectedFileId != null"
          type="button"
          class="self-start text-sm text-text-muted underline sm:hidden"
          data-action="back-to-list"
          @click="backToList"
        >
          ↑ 목록으로
        </button>
        <p class="sr-only" role="status" data-notice="explained">{{ explainNotice }}</p>
        <div
          v-if="selectedFileId == null"
          class="flex flex-col items-start gap-4 rounded-md bg-surface-2 p-5 sm:p-7"
          data-state="no-file"
        >
          <p class="m-0">목록에서 파일을 고르면 설명과 코드를 보여 줘요.</p>
          <BaseButton
            v-if="groups[0]?.items.length"
            variant="secondary"
            data-action="open-first-file"
            @click="selectFromList(groups[0].items[0].id)"
          >
            {{ fileName(groups[0].items[0].path) }}부터 보기
          </BaseButton>
        </div>
        <p v-else-if="fileLoading" class="text-text-muted">파일을 불러오는 중…</p>
        <!-- 남·비회원에게는 선별 밖 파일도 ANALYSIS_001이다 (WP-1 AC3·AC6) -->
        <p v-else-if="fileNotFound && !mine" class="text-text-muted" data-message="file-outside">
          공개 범위 밖 파일이에요
        </p>
        <p v-else-if="fileNotFound" class="text-danger">파일을 찾을 수 없어요.</p>
        <div v-else-if="fileError" class="flex flex-col items-start gap-2">
          <p class="text-danger" role="alert">{{ fileError }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-file" @click="loadFile">
            다시 시도
          </BaseButton>
        </div>
        <template v-else-if="file">
          <header class="flex flex-col gap-1">
            <h2 class="m-0 text-xl wrap-anywhere sm:text-2xl" data-field="file-title">
              {{ fileName(file.path) }}
            </h2>
            <span class="self-start rounded-[8px] bg-surface-2 px-2.5 py-0.5 text-sm font-bold">
              {{ layerLabel(file.layer) }}
            </span>
            <h3
              class="m-0 overflow-hidden font-mono text-sm font-normal whitespace-nowrap text-text-muted"
              :title="file.path"
              data-field="file-path"
            >
              {{ middleEllipsis(file.path, 64) }}
            </h3>
            <!-- WP-5 AC31: 분석에 든 파일은 주인이 뺄 수 있다. UX-7 AC12: 읽는 중에 눈에 띄지 않게 "⋯ 관리" 안에 둔다 -->
            <details
              v-if="mine && file.selected !== false"
              class="self-start text-sm"
              data-fold="file-manage"
            >
              <summary
                class="inline-flex min-h-11 cursor-pointer list-none items-center rounded-sm px-2 text-text-muted hover:bg-primary-soft sm:min-h-8 [&::-webkit-details-marker]:hidden"
                aria-label="이 파일 관리"
              >
                ⋯ 관리
              </summary>
              <div class="mt-1 flex flex-col items-start gap-1 rounded-sm bg-surface-2 p-3">
                <BaseButton
                  variant="ghost"
                  size="sm"
                  data-action="exclude-file"
                  @click="excludeOpen = true"
                >
                  분석에서 빼기
                </BaseButton>
                <p class="m-0 text-sm text-text-muted">
                  AI 설명·퀴즈 대상에서 이 파일을 빼요. 받은 설명은 남고 다시 넣을 수 있어요.
                </p>
              </div>
            </details>
            <p
              v-if="excludeError"
              class="m-0 text-sm text-danger"
              role="alert"
              data-error="exclude"
            >
              {{ excludeError }}
            </p>
            <p v-if="shown.role" class="text-sm text-text-muted" :class="{ 'opacity-60': dimmed }">
              {{ shown.role }}
            </p>
            <p
              v-if="file.truncated"
              class="flex flex-wrap items-center gap-2 text-sm text-text-muted"
            >
              <BaseBadge
                data-badge="truncated"
                title="파일이 길어 AI가 import를 빼고 본문 앞부분만 읽고 설명했어요"
                >앞부분만 읽음</BaseBadge
              >
              <span data-notice="truncated"
                >AI는 import를 빼고 본문 앞
                {{ (file.aiReadChars ?? 0).toLocaleString('ko-KR') }}자만 읽고 설명했어요</span
              >
            </p>
          </header>
          <LevelMissingNote v-if="levelView.state === 'missing'" />
          <p v-if="dimmed" class="sr-only" data-state="level-pending">
            이 수준 설명을 만드는 중이라 원래 수준 글을 흐리게 보여요
          </p>
          <div
            ref="evidenceGrid"
            class="relative flex min-w-0 flex-col gap-4 lg:grid lg:grid-cols-[minmax(15rem,1fr)_minmax(0,44rem)] lg:items-start lg:gap-x-8"
            data-section="file-body"
          >
            <div class="contents lg:flex lg:min-w-0 lg:flex-col lg:gap-4">
              <div class="order-1 flex min-w-0 flex-col gap-4">
                <!-- WP-5 AC8: 파일 설명은 코드로 확인하지 않은 AI 글이다 -->
                <template v-if="shown.summary && explainOpen">
                  <!-- UX-8 AC36: 선별 밖 파일인데 전체 실행(EXPLAIN)이 자세한 해설을 만들었으면 "전체 해설" 배지 -->
                  <div class="flex flex-wrap items-center gap-2">
                    <EvidenceMark kind="ai" class="text-sm" data-e2e="summary-grade" />
                    <BaseBadge
                      v-if="file.explanationSource === 'FULL_RUN'"
                      data-badge="full-explain"
                      >전체 해설</BaseBadge
                    >
                    <BaseBadge v-if="guessedNames.length" data-badge="guess">추정</BaseBadge>
                  </div>
                  <p
                    v-if="guessedNames.length"
                    class="m-0 text-sm text-text-muted"
                    data-message="unverified-names"
                  >
                    코드에서 찾지 못한 이름이 있어요: {{ guessedNames.join(', ') }}
                  </p>
                  <ExplanationParagraph
                    :analysis-id="analysisId"
                    target-type="FILE"
                    :target-id="file.id"
                    field="summary"
                    :fallback="shown.summary"
                    :active="paragraphActive"
                    :text-class="{ 'opacity-60': dimmed }"
                    :symbols="symbols"
                    @goto-line="onGotoLine"
                    @shown-text="summaryText = $event"
                  />
                </template>
                <!-- UX-7 AC56: 입문·주니어 내 분석은 해설 전에 고른다 -->
                <div
                  v-else-if="shown.summary"
                  class="flex flex-col items-start gap-2 rounded-md bg-surface-2 p-5"
                  data-section="explain-gate"
                >
                  <template v-if="gateChoice === 'self'">
                    <p class="m-0 text-sm text-text-muted">
                      아래에 내 말로 먼저 써 본 뒤 AI 해설과 비교해 보세요.
                    </p>
                    <BaseButton
                      variant="secondary"
                      size="sm"
                      data-action="reveal-explain"
                      @click="revealed = true"
                    >
                      AI 해설 보기
                    </BaseButton>
                  </template>
                  <template v-else>
                    <p class="m-0 text-sm font-semibold">AI 해설을 보기 전에 골라 주세요</p>
                    <p class="m-0 text-sm text-text-muted">
                      내 말로 먼저 써 보면 더 오래 기억에 남아요.
                    </p>
                    <div class="flex flex-wrap items-center gap-2">
                      <BaseButton size="sm" data-action="self-first" @click="chooseSelf">
                        먼저 내 말로 써 보기
                      </BaseButton>
                      <BaseButton
                        variant="secondary"
                        size="sm"
                        data-action="show-explain"
                        @click="chooseShow"
                      >
                        바로 보기
                      </BaseButton>
                    </div>
                  </template>
                </div>
                <template v-else>
                  <div v-if="digest" class="flex flex-col gap-1" data-section="digest-summary">
                    <div class="flex flex-wrap items-center gap-2">
                      <BaseBadge>간단 해설</BaseBadge>
                      <BaseBadge v-if="!digest.grounded">추정</BaseBadge>
                    </div>
                    <p v-if="digest.role" class="m-0 font-medium" data-field="digest-role">
                      {{ digest.role }}
                    </p>
                    <p class="m-0" data-field="digest-summary">
                      <InlineCode :text="digest.summary" />
                    </p>
                  </div>
                  <p v-else class="text-text-muted" data-state="no-summary">
                    {{
                      file.selected === false
                        ? '분석 때 설명하지 않은 파일이에요.'
                        : '이 파일은 설명을 만들지 못했어요.'
                    }}
                  </p>
                  <FileExplainRequest
                    v-if="mine"
                    :key="file.id"
                    :analysis-id="analysisId"
                    :file="file"
                    @explained="onExplained"
                  />
                  <FileSelfExplain
                    v-if="mine"
                    :analysis-id="analysisId"
                    :file-id="file.id"
                    :line-count="fileLineCount"
                    :highlight="highlight"
                    @cite="onCite"
                  />
                </template>
              </div>
              <CodeEvidenceList
                ref="evidenceList"
                class="order-2"
                :items="evidence"
                :active-key="activeItem?.key ?? null"
                :pinned-key="pinnedItem?.key ?? null"
                @preview="onPreview"
                @leave="onLeave"
                @pin="onPin"
              />
              <div class="order-4 flex min-w-0 flex-col gap-4">
                <section
                  v-if="shown.whyThisWay && explainOpen"
                  class="flex flex-col gap-1"
                  :class="{ 'opacity-60': dimmed }"
                  data-section="why-this-way"
                >
                  <h4 class="text-sm font-semibold text-text-muted">왜 이렇게 썼나요</h4>
                  <ExplanationParagraph
                    :analysis-id="analysisId"
                    target-type="FILE"
                    :target-id="file.id"
                    field="whyThisWay"
                    :fallback="shown.whyThisWay"
                    :active="paragraphActive"
                    :symbols="symbols"
                    @goto-line="onGotoLine"
                  />
                </section>
                <section
                  v-if="shown.commonMisconception && explainOpen"
                  class="flex flex-col gap-1"
                  :class="{ 'opacity-60': dimmed }"
                  data-section="common-misconception"
                >
                  <h4 class="text-sm font-semibold text-text-muted">흔한 오해</h4>
                  <ExplanationParagraph
                    :analysis-id="analysisId"
                    target-type="FILE"
                    :target-id="file.id"
                    field="commonMisconception"
                    :fallback="shown.commonMisconception"
                    :active="paragraphActive"
                    :symbols="symbols"
                    @goto-line="onGotoLine"
                  />
                </section>
                <!-- UX-7 AC54·AC55: 해설 끝. 보이면 읽음으로 남기고, 다음 읽을 파일로 간다 -->
                <ExplainEndMark
                  v-if="canMarkRead || nextFileId != null"
                  :key="file.id"
                  class="flex flex-col items-start gap-2"
                  :active="canMarkRead && !!shown.summary && explainOpen"
                  @seen="onExplainEndSeen"
                >
                  <div v-if="canMarkRead" class="flex flex-wrap items-center gap-2 text-sm">
                    <span
                      v-if="fileRead"
                      class="inline-flex items-center gap-1"
                      data-role="read-state"
                      ><StateIcon state="done" />읽었어요</span
                    >
                    <BaseButton
                      variant="ghost"
                      size="sm"
                      :aria-pressed="fileRead ? 'true' : 'false'"
                      :disabled="marking"
                      data-action="mark-read"
                      @click="toggleRead"
                    >
                      {{ fileRead ? '읽음 취소' : '읽음으로 표시' }}
                    </BaseButton>
                  </div>
                  <!-- 가운데 칸이 좁아 파일 이름이 길면 버튼 높이를 넘었다: 이름은 둘째 줄에 두고 높이를 글자에 맞춘다 -->
                  <BaseButton
                    v-if="nextFileId != null"
                    class="h-auto max-w-full py-2.5 text-left"
                    data-action="next-file"
                    @click="goNext"
                  >
                    <span class="flex min-w-0 flex-col items-start gap-0.5">
                      <span>다음 읽을 파일 →</span>
                      <span v-if="nextFileName" class="font-mono text-sm font-normal break-all">{{
                        nextFileName
                      }}</span>
                    </span>
                  </BaseButton>
                </ExplainEndMark>
                <!-- AU-1 AC30: AI 설명 아래 선택 칸 -->
                <section
                  v-if="mine && shown.summary && (explainOpen || gateChoice === 'self')"
                  ref="selfSection"
                  class="flex scroll-mt-28 flex-col gap-2 border-t border-border pt-4"
                  data-section="self-explain-optional"
                >
                  <h4 class="m-0 text-sm font-semibold text-text-muted">
                    내 말로 설명하기 <span class="font-normal">(선택)</span>
                  </h4>
                  <FileSelfExplain
                    :analysis-id="analysisId"
                    :file-id="file.id"
                    :line-count="fileLineCount"
                    :highlight="highlight"
                    @cite="onCite"
                    @done="revealed = true"
                  />
                </section>
              </div>
            </div>
            <div class="order-3 min-w-0 lg:sticky lg:top-32">
              <CodeViewer
                ref="codeViewer"
                :content="file.content ?? ''"
                :label="`${file.path} 코드`"
                :highlight="highlight"
                :preview="codePreview"
                :window-at="previewAt"
                :focus-on-highlight="focusCode"
                boxed
                fold-header
                :scroll-ready="!listLoading"
              />
            </div>
            <!-- 근거선은 큰 화면 2열에서만 보인다 (좁은 화면에서는 코드를 가로지른다). done은 숨겨도 시간으로 온다 -->
            <div class="hidden lg:contents">
              <EvidenceLine
                v-if="lineFrom && lineTo"
                :from="lineFrom"
                :to="lineTo"
                :container="evidenceGrid"
                @done="lit = true"
              />
            </div>
          </div>
        </template>
      </article>

      <ConfirmDialog
        v-if="mine"
        v-model:open="excludeOpen"
        title="이 파일을 분석에서 뺄까요?"
        message="받은 설명과 개념 연결, 실행 흐름은 그대로 남아요. 나중에 다시 넣을 수 있어요."
        confirm-label="빼기"
        :loading="excluding"
        @confirm="confirmExclude"
      />
    </div>
  </div>
</template>
