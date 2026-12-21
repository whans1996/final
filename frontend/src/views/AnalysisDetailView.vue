<script setup>
// SC-07 분석 상세.
// 진행 중: 상태를 바로 1회, 이후 2초마다 조회하고 DONE·FAILED·404이거나 화면을 떠나면 멈춘다 (F-05a AC15).
// DONE: 상세를 1회 불러와 "개요"·"코드 지도"(WP-5 AC5, ?tab=structure)·"파일"·"실행 흐름"·"개념"·"퀴즈" 탭을 보여 준다. 탭과 선택 파일은 쿼리(?tab=files&file=123)에 둔다
// (F-06 AC13~AC15, F-21a AC14, F-07 AC14, F-08 AC8, F-14 AC9).
// FAILED도 상세를 1회 불러와 주인에게 관리 영역(삭제)을 보여 준다. 남의 공개 분석은 읽기 전용이다: 관리·메모·퀴즈 탭이 없고
// 실행 흐름은 카드만 보인다 (F-19 AC13·AC14). 내 분석이 DONE이면 진행 중인 분석 챌린지 달성도를 보인다 (#211).
// FAILED인 내 URL 분석은 같은 설정으로 다시 실행해 새 분석으로 바꾸고, ZIP 분석은 다시 올리라고 안내한다 (L-1a AC9).
// 제목 근처에 "프로젝트 이름 · v번호"를 보이고 주인에게만 프로젝트 상세 링크로 준다 (P-1a AC16).
// 주인에게만 "면접 준비" 탭(?tab=interview)을 보인다. 면접 질문 근거는 ?tab=files&file=..&lines=12-30으로 들어와 그 줄들을 강조하고,
// 다른 파일을 고르면 lines를 지운다 (I-1a AC12·AC13·AC15).
// 증분 재분석했거나(baseVersionNumber) 비교할 이전 분석이 있는(canCompare, WP-11) 내 분석에는 "바뀐 부분" 탭(?tab=changes)을 개요·코드 지도 다음에 보인다 (P-1b AC12, WP-5 AC5).
// 버전 2 이상인 내 분석도 그 탭을 보이고, 비교할 이전 분석은 ?base=에 둔다 (WP-11 AC17). 파일 탭 위에 코드 검색(AC14),
// 완료된 내 분석의 머리에 "Markdown으로 내보내기"(AC15)를 둔다.
// 로그인한 회원에게 "묻기" 탭(?tab=qa, WP-11 K2)을 보인다. 파일 탭에서 줄을 칠했으면 "이 줄에 대해 묻기"로 그 파일·줄을 붙인 채 묻기 탭으로 간다 (AC30~AC32).
// 진행 중에는 단계 목록(받기 → … → 파일 설명 n/m → 개념 → 퀴즈)을 보이고, 개요가 저장되면(overviewReady) 상세를 한 번 더 불러
// "개요 미리 보기"를 보인다. DONE이면 커버리지(인덱스 m개 중 선별·설명 수, 제외 수)를 보인다 (F-28a AC9·AC10, #113).
// FAILED URL 분석의 "다시 실행"은 오늘 남은 분석 횟수를 보이고 다 썼으면 막는다 (F-28a AC11).
// 비회원도 공개·DONE 분석을 본다 (WP-1 AC6): 주인 전용 상태 API 대신 상세를 1회 불러오고, 위에 가입 안내를 보인다.
// 404면 "볼 수 없는 분석이에요"와 로그인 버튼을 보인다. 남·비회원에게는 선별 밖 파일 목록을 숨긴다 (서버가 빈 목록을 준다, AC3).
// DONE이면 개요·파일·흐름 탭 위에 설명 수준 전환(LevelSwitcher)을 둔다. 지금 수준은 ?level=에 두고(원래 수준이면 뺀다),
// 볼 수 없는 수준(작업 없음·만든 것 없이 끝남)이면 원래 수준으로 보인다. 화면을 떠나면 수준 폴링을 멈춘다 (WP-6 AC13·AC14).
// 진행 중에는 대기 순번(QUEUED), 읽은 파일 기록, 알림 받기·분석 취소를 보이고, 탭 제목에 진행률을 넣는다. 알림을 켰으면 숨긴 탭에서도
// 10초마다 확인해 끝나면 알린다 (WP-4 AC8·AC10·AC11·AC12).
// 진행 중에는 "약 n분 남음"(estimatedSecondsLeft), 같은 커밋·같은 수준의 이전 분석이 있으면 진행·결과 화면 모두에 안내와 링크를 둔다 (WP-4 AC20·AC21).
// ?sample=1(샘플 체험 목록에서 옴)이면 탭 위에 "1 설명 → 2 개념 카드 → 3 퀴즈" 띠를 두고, 퀴즈 탭은 샘플 퀴즈(화면에서만 채점)다 (WP-4 AC16·AC17).
// AX-1 C6 (AC40~AC43): 결과 머리는 한 줄 바(ResultHeaderBar: 상태 · 수준 ▾ · 다음 할 일 하나)이고 수준 3칸·고른 기준은 ▾ 안에 둔다.
// "관리·공유"는 제목 옆 ⋯ 버튼. 탭은 6개(이해: 코드 지도·파일·실행 흐름 → 확인: 개념·퀴즈 → 묻기)이고 개요는 코드 지도 탭 맨 위
// "프로젝트 한눈에" 접힘 카드로 옮겼다. 예전 주소 ?tab=overview는 코드 지도(카드 펼침, ?glance=1), ?tab=changes는 코드 지도
// "바뀐 파일만"(?changed=1, base 유지), ?tab=interview는 프로젝트 면접 화면으로 바꿔 보낸다 (AC42).
// UX-8 AC23~AC34 흐름 단원: 흐름 목록 API가 ui=FLOW_UNITS이고 흐름이 있으면(또는 고르는 중이면) 첫 화면은 탭 대신
// "한눈에 + 흐름 목록"(FlowUnitHome), ?flow={unitId}면 흐름 하나(FlowUnitView, ?stage=·?step=)다. 맨 위 학습 길 막대는 흐름 진행 한 문장으로 바뀐다.
// 보조 도구(?tab=…)를 누르면 지금 탭 화면을 "흐름으로 돌아가기"와 함께 보인다 (그때 ?flow=는 예전처럼 실행 흐름 id).
// AC27 되돌리기: ui=CLASSIC · status OFF·NONE · ?view=classic · 목록 API 실패 · 샘플 둘러보기면 지금(UX-7) 화면 그대로다.
import TabActiveScope from '@/components/common/TabActiveScope.vue'
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  fetchAnalysis,
  fetchAnalysisFiles,
  fetchAnalysisStatus,
  fetchFlowUnits,
  fetchFullRun,
  rerunAnalysis,
  startFlowUnits,
} from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { shareTokenOf } from '@/api/shareToken'
import { usePolling } from '@/composables/usePolling'
import { usePageTitle } from '@/composables/usePageTitle'
import { useCompletionNotice } from '@/composables/useCompletionNotice'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { isInProgress } from '@/utils/analysisStatus'
import { estimateLabel } from '@/utils/analysisEstimate'
import { layerLabel, sortByLayer } from '@/utils/layers'
import { useAiUsageStore } from '@/stores/aiUsage'
import { useAuthStore } from '@/stores/auth'
import { useJourney } from '@/composables/useJourney'
import { journeyAction } from '@/utils/journeyNext'
import JourneyBar from '@/components/analysis/JourneyBar.vue'
import FlowUnitHome from '@/components/analysis/flow/FlowUnitHome.vue'
import FlowUnitView from '@/components/analysis/flow/FlowUnitView.vue'
import FlowSummaryLine from '@/components/analysis/flow/FlowSummaryLine.vue'
import { stageOfNext } from '@/components/analysis/flow/flowStages'
import { isViewableLevel, useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { parseLines } from '@/utils/interviewFormat'
import AnalysisStatusBadge from '@/components/analysis/AnalysisStatusBadge.vue'
import AnalysisProgressSteps from '@/components/analysis/AnalysisProgressSteps.vue'
import AnalysisProgressLog from '@/components/analysis/AnalysisProgressLog.vue'
import AnalysisProgressControls from '@/components/analysis/AnalysisProgressControls.vue'
import SampleTourBand from '@/components/analysis/SampleTourBand.vue'
import SampleQuiz from '@/components/analysis/SampleQuiz.vue'
import AiRemainingNote from '@/components/usage/AiRemainingNote.vue'
import AnalysisOverviewTab from '@/components/analysis/AnalysisOverviewTab.vue'
import LevelSwitcher from '@/components/analysis/LevelSwitcher.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import AnalysisNextAction from '@/components/analysis/AnalysisNextAction.vue'
import ResultHeaderBar from '@/components/analysis/ResultHeaderBar.vue'
import ProjectGlance from '@/components/analysis/ProjectGlance.vue'
import AnalysisStructureTab from '@/components/analysis/AnalysisStructureTab.vue'
import AnalysisFilesTab from '@/components/analysis/AnalysisFilesTab.vue'
import AnalysisFlowsTab from '@/components/analysis/AnalysisFlowsTab.vue'
import AnalysisConceptsTab from '@/components/analysis/AnalysisConceptsTab.vue'
import AnalysisConceptRerun from '@/components/analysis/AnalysisConceptRerun.vue'
import AnalysisExportButton from '@/components/analysis/AnalysisExportButton.vue'
import CodeSearchBox from '@/components/analysis/CodeSearchBox.vue'
import CodeQaPanel from '@/components/analysis/CodeQaPanel.vue'
import ExcludedFilesNote from '@/components/analysis/ExcludedFilesNote.vue'
import AnalysisQuizTab from '@/components/analysis/AnalysisQuizTab.vue'
import PracticeTasks from '@/components/analysis/PracticeTasks.vue'
import AnalysisPortfolioButton from '@/components/analysis/AnalysisPortfolioButton.vue'
import AnalysisManagePanel from '@/components/analysis/AnalysisManagePanel.vue'
import JobFocusNote from '@/components/job/JobFocusNote.vue'
import { useJobFocus } from '@/components/job/useJobFocus'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import BackLink from '@/components/common/BackLink.vue'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseTabs from '@/components/common/BaseTabs.vue'
import { LEVELS } from '@/utils/authValidation'

const POLL_INTERVAL_MS = 2000
// UC-5 D5: 상태 조회가 실패하면 2 → 4 → 8 → 16 → 30초(상한)로 늦추고, 연속 실패가 이 수에 이르면 멈추고 "다시 시도"를 보인다
const POLL_BACKOFF_MAX_MS = 30000
const POLL_MAX_FAILURES = 5
// 알림을 켰을 때 숨긴 탭에서 확인하는 간격 (WP-4 AC12)
const HIDDEN_POLL_INTERVAL_MS = 10000
// WP-5 AC5: 구조 탭을 "코드 지도"로 부르고 개요 다음 두 번째에 둔다 (주소는 예전 링크대로 ?tab=structure)
// AX-1 AC41 → UX-7 AC53: 학습 길 4단계 이름으로 묶는다. 읽기(코드 지도·파일·실행 흐름) → 정리(개념) → 풀기(퀴즈),
// 말하기는 프로젝트 면접 화면이라 탭 줄 끝 링크다. 묻기는 탭이 아니라 어디서나 여는 오른쪽 아래 버튼(AC58)
const TABS = [
  { name: 'structure', label: '코드 지도', group: 'read' },
  { name: 'files', label: '파일', group: 'read' },
  { name: 'flows', label: '실행 흐름', group: 'read' },
  { name: 'concepts', label: '개념', group: 'organize' },
  { name: 'quiz', label: '퀴즈', group: 'solve' },
]
const TAB_GROUPS = { read: '읽기', organize: '정리', solve: '풀기' }
// UX-7 AC58: 예전 묻기 탭 주소(?tab=qa·ask·question)는 지금 탭 위에 묻기 패널을 연다 (?ask=1)
const QA_TAB_NAMES = ['qa', 'ask', 'question']
const DEFAULT_TAB = 'structure'
// 예전 탭 주소 (AX-1 AC42). 지금 탭으로 바꿔 보낸다
const LEGACY_TABS = ['overview', 'changes', 'interview']
// 설명 수준이 바꾸는 탭 (WP-6 AC13). 코드 지도는 맨 위 "프로젝트 한눈에"(옛 개요)
const LEVEL_TABS = ['structure', 'files', 'flows']
// 주인만 보는 탭: 퀴즈는 주인만 푼다 (F-14, F-19 AC14)
const OWNER_TABS = ['quiz']
// 로그인한 회원만 보는 탭 (코드에 묻기는 UX-7 AC58부터 패널이라 없음)
const MEMBER_TABS = []

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const guest = computed(() => !auth.isLoggedIn)
// 이 탭에 이 분석의 비밀 링크 토큰이 있다 (WP-1 AC18·AC19). /status는 토큰을 보지 않으므로 로그인했어도 공개 상세로 읽는다
const viaShareLink = ref(false)
// 상세를 1회만 읽는 화면: 비회원이거나 비밀 링크로 열었을 때. 링크는 DONE 분석만 만들 수 있어 폴링할 것이 없다
const readOnce = computed(() => guest.value || viaShareLink.value)

const status = ref(null)
const loading = ref(true)
const notFound = ref(false)
const loadError = ref('')

const analysis = ref(null)
const detailLoading = ref(false)
const detailError = ref('')

const rerunning = ref(false)
const rerunError = ref('')
const aiUsage = useAiUsageStore()
const analysisExhausted = computed(() => aiUsage.isBlocked('ANALYSIS'))

const isDone = computed(() => status.value?.status === 'DONE')
const isFailed = computed(() => status.value?.status === 'FAILED')
const mine = computed(() => analysis.value?.mine === true)
const title = computed(() => {
  if (!analysis.value) return '분석 결과'
  return analysis.value.title ?? analysis.value.projectName ?? '제목 없는 분석'
})
// 진행 화면의 탭 제목 (WP-4 AC11). 진행 중이던 화면이 끝나면 ✓·✕를 붙이고, 처음부터 DONE이면 제목만
const sawProgress = ref(false)
const cancelled = computed(() => isFailed.value && status.value?.errorCode === 'ANALYSIS_021')
const notice = useCompletionNotice()
usePageTitle(() => {
  const s = status.value
  if (!s || readOnce.value || !analysis.value) return null
  if (s.status === 'DONE') return sawProgress.value ? `✓ 분석 완료 · ${title.value}` : title.value
  if (s.status === 'FAILED') return `✕ 분석 실패 · ${title.value}`
  if (s.status === 'QUEUED') return `대기 중 · ${title.value}`
  return `[${s.progress}%] 분석 진행 · ${title.value}`
})
// QUEUED의 "앞에 n개" (queuePosition은 내 순번, WP-4 AC8)
const queueAhead = computed(() =>
  status.value?.status === 'QUEUED' && status.value.queuePosition != null
    ? Math.max(0, status.value.queuePosition - 1)
    : null,
)

// 관리 영역은 상세를 불러온 뒤의 상태 변화(진행 중 → DONE·FAILED)를 따라야 하므로 폴링한 상태를 덮어쓴다
// 이슈 467: 관리·공유(제목·메모, 공개, 삭제, 비밀 링크, 내보내기, 커뮤니티 질문)는 접어 두어 학습 내용(수준·탭)이 첫 화면에 오게 한다.
// Esc로 닫으면 포커스를 버튼으로 돌린다. 삭제 확인 창은 body로 옮겨 그려져 그 안의 Esc는 여기 오지 않는다
const manageOpen = ref(false)
const manageToggle = ref(null)

function closeManage() {
  if (!manageOpen.value) return
  manageOpen.value = false
  nextTick(() => manageToggle.value?.focus())
}

const manageDetail = computed(() =>
  analysis.value && status.value ? { ...analysis.value, status: status.value.status } : null,
)
// URL 분석의 정규화한 저장소 주소 (F-05b AC14, FAILED는 F-19 AC12). 서버가 https 주소만 저장하지만 href에 넣으므로 한 번 더 거른다
const sourceLink = computed(() => {
  const url = status.value?.sourceUrl ?? analysis.value?.sourceUrl
  return typeof url === 'string' && url.startsWith('https://') ? url : null
})
// AU-1 AC18: 크기 때문에 실패(아카이브 상한)
const tooLarge = computed(() => status.value?.errorCode === 'ANALYSIS_413')
// 진행 중 "개요 미리 보기" (F-28a AC9): 요약과 레이어 구조만
const previewLayers = computed(() => sortByLayer(analysis.value?.overview?.layers ?? []))
// 완료 화면의 커버리지 (F-28a AC10). F-26a 이전 분석(indexedFileCount null)은 예전 문구
// AU-1 AC17: 고정 문구("1분 안에 끝나요") 대신 파일 수·모든 파일 해설 여부로 범위를 보인다 (진행 중일 때만)
const etaLabel = computed(() => {
  const st = status.value
  if (!st || !isInProgress(st.status)) return ''
  return estimateLabel(st.indexedFileCount ?? st.selectedFileCount ?? 0, st.fullAnalysis === true)
})
// WP-4 AC20: 진행 중에는 상태, 결과 화면에서는 상세의 값을 쓴다
const sameCommitAnalysisId = computed(
  () => status.value?.sameCommitAnalysisId ?? analysis.value?.sameCommitAnalysisId ?? null,
)
const coverage = computed(() => {
  const a = analysis.value
  if (!a || a.indexedFileCount == null) return null
  return { indexed: a.indexedFileCount, dropped: a.droppedFileCount ?? 0 }
})
// 파일 탭의 "분석에서 고르지 않은 파일" 수 (F-28b AC11). F-26a 이전 분석은 null이라 영역을 숨긴다
const unselectedCount = computed(() => {
  const a = analysis.value
  if (!a || a.indexedFileCount == null) return null
  return Math.max(0, a.indexedFileCount - (a.fileCount ?? 0))
})
// WP-5 AC36: 분석에 든 파일 중 설명을 만들지 못한 파일 수 (설명한 파일 = 요약이 있는 분석 파일).
// 방금 넣어 설명을 만드는 중(PENDING)인 파일은 "못 만든" 파일이 아니라 뺀다
const explainingFileIds = ref(new Set())
const failedFileCount = computed(() => {
  const a = analysis.value
  if (!a || a.fileCount == null || a.explainedFileCount == null) return 0
  return Math.max(0, a.fileCount - a.explainedFileCount - explainingFileIds.value.size)
})
function trackExplaining(file, explaining) {
  if (file?.id == null) return
  const next = new Set(explainingFileIds.value)
  if (explaining) next.add(file.id)
  else next.delete(file.id)
  explainingFileIds.value = next
  if (next.size > 0) explainPolling.start({ delay: POLL_INTERVAL_MS })
  else explainPolling.stop()
}
// 설명을 만드는 중인 파일은 어느 탭에 있든 파일 목록(본문 없음)으로 끝났는지 본다. 파일 탭의 요청 폴링은
// 그 탭을 떠나면 멈추므로, 코드 지도에서 넣고 개요로 와도 실패한 파일이 "못 만든 파일"로 세지게 한다 (PR③ Codex)
const explainPolling = usePolling(
  async (isCurrent) => {
    const id = currentId
    if (explainingFileIds.value.size === 0) return false
    try {
      const files = await fetchAnalysisFiles(id)
      if (!isCurrent() || id !== currentId) return false
      const pending = new Set(
        (files ?? []).filter((f) => f.explainStatus === 'PENDING').map((f) => f.id),
      )
      const next = new Set([...explainingFileIds.value].filter((fileId) => pending.has(fileId)))
      if (next.size !== explainingFileIds.value.size) {
        explainingFileIds.value = next
        refreshCounts()
      }
      return next.size > 0
    } catch {
      // 일시적인 조회 실패는 다음 주기에 다시 본다
      return isCurrent()
    }
  },
  { interval: POLL_INTERVAL_MS },
)
function onSelectionChanged(file) {
  trackExplaining(file, file?.selected === true && file?.explainStatus === 'PENDING')
  refreshCounts()
}
// UC-5 D4: 파일 탭은 숨겨 두고 다시 그리지 않으므로, 지도에서 넣거나 뺀 것을 알려 목록을 다시 부르게 한다 (PR #499 Codex)
const filesSelectionVersion = ref(0)
// 개념 연결을 숨기거나 되살리면 직무 연결과 파일 탭 코드 줄 근거를 다시 부른다 (NU-1e, Codex #525)
const conceptLinksVersion = ref(0)
function onConceptLinksChanged() {
  conceptLinksVersion.value++
  loadJobFocus()
}
const mapDataVersion = ref(0)
// 한 탭이 분석 데이터(선별 파일·실행 흐름)를 바꾸면, 숨겨 둔 다른 탭은 지우고 다시 열 때 새로 그린다.
// 코드 지도만은 들어간 폴더를 지키려고 지우지 않고 구조·흐름을 다시 받는다 (mapDataVersion, PR #499 Codex)
// 선별 파일·흐름에 기대는 탭만 지운다. 묻기·면접 탭은 쓰던 글이 있어 남긴다
const DATA_DEPENDENT_TABS = new Set(['files', 'flows', 'concepts'])
// 지금 보이는 탭이 데이터에 기대는데 바꾼 곳이 다른 탭(숨긴 지도의 흐름 만들기 등)이면 다시 그려 새로 받게 한다 (PR 499 Codex)
const panelEpoch = ref({})
function invalidateOtherTabs(source) {
  const current = activeTab.value
  if (current !== source && DATA_DEPENDENT_TABS.has(current)) {
    panelEpoch.value = { ...panelEpoch.value, [current]: (panelEpoch.value[current] ?? 0) + 1 }
  }
  visitedTabs.value = new Set(
    [...visitedTabs.value].filter(
      (t) => t === source || t === activeTab.value || !DATA_DEPENDENT_TABS.has(t),
    ),
  )
  if (source !== 'structure') mapDataVersion.value++
}
function onMapSelectionChanged(file) {
  filesSelectionVersion.value++
  invalidateOtherTabs('structure')
  onSelectionChanged(file)
}
function onFilesSelectionChanged(file) {
  invalidateOtherTabs('files')
  onSelectionChanged(file)
}
function onFileExplained(file) {
  trackExplaining(file, false)
  refreshCounts()
}
// 샘플 체험 (WP-4 AC16). 퀴즈 탭은 주인이 아니어도 샘플 퀴즈로 보인다
const sampleMode = computed(() => route.query.sample === '1')
const tabs = computed(() =>
  TABS.filter(
    (t) => mine.value || !OWNER_TABS.includes(t.name) || (sampleMode.value && t.name === 'quiz'),
  ).filter((t) => !MEMBER_TABS.includes(t.name) || auth.isLoggedIn),
)
// UC-4 M7: 사람이 부르기 쉬운 이름도 받는다 (?tab=map → 코드 지도)
// AU-1 AC58: ?tab=ask도 묻기 탭을 연다
// UX-7 AC26: 단수형·흔한 이름(flow·file·concept·quizzes·question)도 그 탭으로 (안내 없이)
const TAB_ALIASES = {
  map: 'structure',
  flow: 'flows',
  file: 'files',
  concept: 'concepts',
  quizzes: 'quiz',
}
const activeTab = computed(() => {
  const tab = TAB_ALIASES[route.query.tab] ?? route.query.tab
  return tabs.value.some((t) => t.name === tab) ? tab : DEFAULT_TAB
})
// UX-7 AC49~AC52 학습 길 진행: 끝난 분석을 로그인 회원이 볼 때만. 퀴즈·개념·흐름이 바뀌면 다시 받는다
const journeyAnalysisId = computed(() =>
  isDone.value && auth.isLoggedIn && analysis.value && !sampleMode.value ? analysis.value.id : null,
)
const journey = useJourney(journeyAnalysisId)
watch(journeyAnalysisId, (id) => id != null && journey.load({ force: true }), { immediate: true })
// UX-7 AC52: 머리 바 "다음" 버튼은 학습 길 next로 간다. 진행을 못 받으면 예전 판단(AnalysisNextAction)
const headerNextAction = computed(() => {
  const j = journey.journey.value
  const action =
    j && analysis.value
      ? journeyAction(analysis.value.id, j.next, analysis.value.project?.id ?? null)
      : null
  if (!action) return nextAction.value
  // UX-8 AC38: 흐름 단원 다음은 그 흐름의 목적 단계(?stage=)까지 연다. journeyNext는 ?flow=만 주므로, 이미 그 흐름을
  // 보고 있으면 처음 연 단계로 돌아가 버린다 (Codex P2)
  const to =
    j.next.kind === 'FLOW_UNIT' && j.next.stage && j.next.stage !== 'DONE'
      ? { ...action.to, query: { ...action.to.query, stage: stageOfNext(j.next.stage) } }
      : action.to
  return { kind: `journey-${j.next.kind.toLowerCase()}`, ...action, to }
})
// 퀴즈 제출·개념 읽기 등은 다른 탭·화면에서 바뀌므로 탭을 옮길 때 진행을 다시 받는다 (가벼운 GET 한 번)
watch(activeTab, () => {
  if (journeyAnalysisId.value != null) journey.load({ force: true })
})
// 탭 안에서 퀴즈를 다 제출하면 학습 길(풀기 → 말하기)을 바로 다시 받는다 (같은 탭이라 탭 변경 watch가 안 돈다)
function onQuizSubmitted({ partial } = {}) {
  if (!partial && journeyAnalysisId.value != null) journey.load({ force: true })
}
function onTourDone() {
  if (auth.isLoggedIn) journey.finishTour()
}

// ── UX-8 흐름 단원 ──
// 끝난 분석을 열면 흐름 목록을 한 번 받는다 (샘플 둘러보기·?view=classic은 부르지 않는다). 고르는 중이면 3초마다 다시 받는다.
const FLOW_POLL_MS = 3000
const classicRequested = computed(() => route.query.view === 'classic')
const flowAnalysisId = computed(() =>
  isDone.value && analysis.value && !sampleMode.value && !classicRequested.value
    ? analysis.value.id
    : null,
)
const flowList = ref(null)
const flowListFailed = ref(false)
const flowFullRun = ref(null)
const flowLatest = useLatestRequest()
const flowPicking = computed(() => ['PENDING', 'RUNNING'].includes(flowList.value?.status))
async function loadFlowList() {
  const id = flowAnalysisId.value
  if (id == null) return false
  const req = flowLatest.begin()
  try {
    const list = await fetchFlowUnits(id, { signal: req.signal })
    if (!req.isCurrent()) return false
    flowList.value = list
    flowListFailed.value = false
    // CLASSIC(스위치 꺼짐)은 탭 화면 그대로라 고르는 중이어도 다시 받지 않는다
    if (list.ui === 'FLOW_UNITS' && ['PENDING', 'RUNNING'].includes(list.status)) {
      const run = await fetchFullRun(id).catch(() => null)
      if (!req.isCurrent()) return false
      flowFullRun.value = run
      return true
    }
    return false
  } catch {
    if (!req.isCurrent()) return false
    // 고르는 중에 한 번 실패하면 멈추지 않고 다음 폴링에서 다시 받는다 (끝난 목록으로 넘어가게, Codex P2)
    if (flowPicking.value) return true
    // AC27: 목록을 못 받으면 지금 화면 그대로 (탭)
    flowListFailed.value = true
    return false
  }
}
const flowPolling = usePolling(() => loadFlowList(), { interval: FLOW_POLL_MS })
watch(
  flowAnalysisId,
  (id) => {
    flowLatest.invalidate()
    flowList.value = null
    flowListFailed.value = false
    flowFullRun.value = null
    if (id != null) flowPolling.start()
    else flowPolling.stop()
  },
  { immediate: true },
)
// 흐름 화면을 쓰는가 (ui=FLOW_UNITS, 흐름이 있거나 고르는 중)
const flowMode = computed(() => {
  const list = flowList.value
  if (flowAnalysisId.value == null || !list || list.ui !== 'FLOW_UNITS') return false
  if (flowPicking.value) return true
  return ['DONE', 'PARTIAL'].includes(list.status) && (list.units?.length ?? 0) > 0
})
// 목록을 기다리는 중 (탭이 먼저 그려졌다 흐름 화면으로 바뀌는 깜빡임을 막는다)
const flowListLoading = computed(
  () => flowAnalysisId.value != null && flowList.value == null && !flowListFailed.value,
)
const flowUnitId = computed(() => {
  if (!flowMode.value || route.query.tab) return null
  const id = Number(route.query.flow)
  return Number.isInteger(id) && id > 0 ? id : null
})
const flowStep = computed(() => {
  const n = Number(route.query.step)
  return Number.isInteger(n) && n > 0 ? n : null
})
// 보조 도구(지금 탭 화면)를 보는 중
const flowTools = computed(() => flowMode.value && Boolean(route.query.tab))
// AC27: 흐름을 찾지 못한 분석 (지도 위 한 줄, 주인에게 "흐름 만들기")
const flowNone = computed(
  () => flowList.value?.ui === 'FLOW_UNITS' && flowList.value.status === 'NONE',
)
function flowQuery() {
  const query = { ...route.query }
  for (const key of ['tab', 'flow', 'stage', 'step']) delete query[key]
  return query
}
function openFlowUnit(unit) {
  router.push({ query: { ...flowQuery(), flow: String(unit.id) } })
}
function navigateFlowUnit({ stage, step, replace = false }) {
  const query = { ...flowQuery(), flow: String(flowUnitId.value) }
  if (stage) query.stage = stage
  if (step != null) query.step = String(step)
  if (replace) router.replace({ query })
  else router.push({ query })
}
function backToFlows() {
  router.push({ query: flowQuery() })
}
function openFlowTool(tab) {
  router.push({ query: { ...flowQuery(), tab } })
}
// 흐름 화면에서 진행이 바뀌면 목록(한 문장·점)과 학습 길(머리 바 다음)을 다시 받는다
function onFlowChanged() {
  loadFlowList()
  if (journeyAnalysisId.value != null) journey.load({ force: true })
}
// 흐름 만들기 (AC10·AC27, 주인)
const flowStarting = ref(false)
const flowStartError = ref('')
async function makeFlows() {
  if (flowStarting.value || !analysis.value) return
  flowStarting.value = true
  flowStartError.value = ''
  try {
    await startFlowUnits(analysis.value.id)
    flowPolling.start()
  } catch (error) {
    flowStartError.value = errorMessage(error)
  } finally {
    flowStarting.value = false
  }
}
// AX-1 AC42: 예전 주소를 지금 화면으로 바꿔 보낸다 (기록을 쌓지 않게 replace). 면접 준비는 프로젝트 면접 화면으로 옮겨
// 프로젝트를 알아야 하므로 상세를 불러온 뒤에 보낸다. 프로젝트가 없거나 남의 분석이면 코드 지도로
watch(
  [() => route.query.tab, analysis],
  ([tab]) => {
    if (!LEGACY_TABS.includes(tab)) return
    const query = { ...route.query, tab: DEFAULT_TAB }
    if (tab === 'interview') {
      if (!analysis.value) return
      const projectId = analysis.value.project?.id
      if (mine.value && projectId != null) {
        router.replace({
          name: 'project-interview',
          params: { id: projectId },
          query: { analysisId: String(analysis.value.id) },
        })
        return
      }
    }
    if (tab === 'overview') query.glance = '1'
    if (tab === 'changes') query.changed = '1'
    router.replace({ query })
  },
  { immediate: true },
)
// "프로젝트 한눈에" 카드 (옛 개요). 예전 개요 주소(?glance=1)로 오면 접었어도 다시 펼친다
// AU-1 AC28: 기본으로 펼친다 (접으면 이번 방문 동안 접힌 채)
const glanceOpen = ref(true)
watch(
  () => route.query.glance,
  (value) => {
    if (value === '1') glanceOpen.value = true
  },
)
// UX-7 AC10: 직무 고르기 접힘 (?job=으로 오면 펼친다)
const jobFocusOpen = ref(Boolean(route.query.job))
// 예전 "바뀐 부분" 주소면 코드 지도의 "바뀐 파일만"을 켠 채 연다
const changedOnlyInitial = computed(() => route.query.changed === '1')
// AC42 기준 유지: 예전 ?tab=changes&base= 주소의 base를 지도·줄 비교까지 넘긴다 (Codex 리뷰)
const changedBase = computed(() => {
  const n = Number(route.query.base)
  return Number.isInteger(n) && n > 0 ? n : null
})
// 머리 바의 ▾ (수준 3칸·고른 기준)
const resultDetailsOpen = ref(false)
const tabsEl = ref(null)
// UC-5 D6 → UX-7 AC26: 볼 수 없는 탭 값이면 안내 없이 코드 지도를 보인다 ("볼 수 없는 탭" 문구가 입문자를 헷갈리게 했다)
// UC-5 D4: 열어 본 탭 (BaseTabs keep-mounted와 함께 처음 열 때만 그린다)
const visitedTabs = ref(new Set())
watch(
  activeTab,
  (name) => {
    if (!visitedTabs.value.has(name)) visitedTabs.value = new Set([...visitedTabs.value, name])
  },
  { immediate: true },
)
// 다른 분석으로 가면 숨겨 둔 이전 분석의 탭을 지운다
watch(
  () => route.params.id,
  () => {
    visitedTabs.value = new Set([activeTab.value])
  },
)
// WP-5 AC5 (U19): 탭 줄은 BaseTabs가 맡는다 (← → Home End). 고르면 주소(?tab=)를 바꾼다
// AX-1 AC41: 묶음의 첫 탭 앞에 묶음 이름(::before, 대체 글 ""라 읽기 이름은 탭 이름만)과, 두 번째 묶음부터 얇은 길 선을 붙인다
const GROUP_FIRST =
  'before:me-2 before:text-xs before:font-medium before:text-text-muted before:content-[attr(data-group-label)_/_""]'
const GROUP_DIVIDER = 'ms-2 border-l border-l-primary'
const tabItems = computed(() =>
  tabs.value.map((t, i) => {
    const groupStart = i === 0 || tabs.value[i - 1].group !== t.group
    const attrs = { 'data-tab': t.name, 'data-tab-group': t.group }
    if (groupStart) {
      // AU-1 AC58: 묶음 이름이 탭 이름과 같으면(묻기) 이름 없이 길 선만 (머리말 "묻기 묻기" 겹침 제거)
      const named = TAB_GROUPS[t.group] !== t.label
      if (named) attrs['data-group-label'] = TAB_GROUPS[t.group]
      const cls = [named ? GROUP_FIRST : '', i > 0 ? GROUP_DIVIDER : ''].filter(Boolean).join(' ')
      if (cls) attrs.class = cls
    }
    return { value: t.name, label: t.label, attrs }
  }),
)
// 화살표 키로 탭을 옮길 때는 방문 기록을 쌓지 않는다 (Reka 자동 활성화라 키 한 번마다 탭이 바뀐다, WP-5 리뷰).
// 누른 탭은 지금처럼 기록에 남아 뒤로 가기로 돌아온다
let tabKeyNav = false
const tabModel = computed({
  get: () => activeTab.value,
  set: (name) => {
    selectTab(name, { replace: tabKeyNav })
    tabKeyNav = false
  },
})
// WP-8 AC24 직무 강조: 완료된 분석에서만 job-focus를 부른다. 개요 위 한 줄과 개념·파일 탭 "내 직무" 배지가 같은 응답을 쓰고,
// 실패해도 다른 탭은 그대로다
const {
  focus: jobFocus,
  error: jobFocusError,
  selectedJob: jobFocusSelected,
  jobs: jobFocusJobs,
  load: loadJobFocus,
  selectJob: selectFocusJob,
  conceptIds: jobConceptIds,
  fileIds: jobFileIds,
} = useJobFocus(() => (isDone.value && analysis.value ? analysis.value.id : null))
// 프로젝트·버전 (P-1a AC16). 버전이 아직 없으면(FETCHING·버전 전 실패) 이름만
const projectLabel = computed(() => {
  const project = analysis.value?.project
  if (!project) return null
  const version = analysis.value.version
  return version ? `${project.name} · v${version.number}` : project.name
})

// 좁은 화면에서 탭 줄이 가로로 스크롤되므로 선택된 탭이 보이게 한다 (?tab=quiz로 바로 들어온 경우 포함)
watch(
  [activeTab, analysis],
  async () => {
    await nextTick()
    tabsEl.value?.$el
      ?.querySelector?.('[role="tab"][aria-selected="true"]')
      ?.scrollIntoView?.({ block: 'nearest', inline: 'nearest' })
  },
  { flush: 'post' },
)

// WP-5 AC6: 코드 지도에 겹친 흐름 (?flow=). 새로고침·뒤로 가기에서 복원된다
// WP-5 AC26: 실행 흐름 탭도 같은 ?flow=로 시나리오를 고르고, ?step=(1부터)이면 그 단계로 재생을 연다
const selectedFlowId = computed(() => {
  const id = Number(route.query.flow)
  return Number.isInteger(id) && id > 0 ? id : null
})
const selectedStep = computed(() => {
  const step = Number(route.query.step)
  return selectedFlowId.value && Number.isInteger(step) && step > 0 ? step : null
})

const selectedFileId = computed(() => {
  const id = Number(route.query.file)
  return Number.isInteger(id) && id > 0 ? id : null
})
// 팀 프로젝트 "내 분석에서 보기"의 레이어 (T-1a AC15). file이 있으면 file이 먼저다
const focusLayer = computed(() =>
  selectedFileId.value === null && typeof route.query.layer === 'string' ? route.query.layer : null,
)
// 형식이 틀리면 null(강조 없음). 파일 줄 수를 넘는지는 CodeViewer가 본다 (I-1a AC15)
const highlightLines = computed(() => (selectedFileId.value ? parseLines(route.query.lines) : null))
// "묻기" 탭에 붙인 파일·줄 범위 (WP-11 AC32): 파일 탭에서 칠한 줄을 그대로 ?tab=qa&file=&lines=로 가져온다
// UX-7 AC58: 묻기 패널을 열 때 파일 탭에서 보던 파일이 있으면 (줄을 칠하지 않았어도) 그 파일을 맥락으로 붙인다
const qaAttach = computed(() => {
  if (!qaOpen.value || selectedFileId.value == null) return null
  if (qaAttachDismissed.value === selectedFileId.value) return null
  if (highlightLines.value) {
    return {
      fileId: selectedFileId.value,
      startLine: highlightLines.value.start,
      endLine: highlightLines.value.end,
    }
  }
  return activeTab.value === 'files'
    ? { fileId: selectedFileId.value, startLine: null, endLine: null }
    : null
})

// 설명 수준 (WP-6 AC13). 이 분석의 수준 목록을 받은 뒤에만 정한다
const levelStore = useAnalysisExplanationsStore()
const levelsReady = computed(
  () => levelStore.levels !== null && levelStore.analysisId === analysis.value?.id,
)
const displayLevel = computed(() => {
  if (!levelsReady.value) return null
  const wanted = route.query.level
  if (typeof wanted === 'string' && isViewableLevel(levelStore.entry(wanted))) return wanted
  return levelStore.originalLevel
})
watch(displayLevel, (level) => levelStore.setCurrent(level), { immediate: true })
// 볼 수 없는 수준이 주소에 있으면 원래 수준을 보이고 주소에서도 지운다 (공유한 링크와 화면이 같게)
watch(
  () => (levelsReady.value ? route.query.level : undefined),
  (wanted) => {
    if (typeof wanted !== 'string' || wanted === displayLevel.value) return
    const query = { ...route.query }
    delete query.level
    router.replace({ query })
  },
  { immediate: true },
)
watch(
  () => (isDone.value && analysis.value ? analysis.value.id : null),
  (id) => {
    if (id) levelStore.open(id, { mine: mine.value, loggedIn: !guest.value })
    else levelStore.leave()
  },
  { immediate: true },
)
onBeforeUnmount(() => levelStore.leave())

function selectLevel(level) {
  const query = { ...route.query }
  if (level === levelStore.originalLevel) delete query.level
  else query.level = level
  router.push({ query })
}

// 상세는 첫 상태를 받으면 1회(진행 중이면 관리 영역용, F-19 AC13), 진행 중에 불러왔으면 개요가 저장된 뒤 미리 보기를 위해
// 1회(F-28a AC9), DONE·FAILED가 된 뒤 결과를 위해 1회 더 불러온다 (결과는 다시 바뀌지 않는다). 단계는 요청할 때 정해 실패해도 같은 단계에서 다시 부르지 않는다
// 다른 분석으로 옮기면 이전 상세 요청을 취소하고 늦게 온 응답은 버린다 (V-4)
const detailLatest = useLatestRequest()
let detailStage = null

function stageOf(s) {
  if (s?.status === 'DONE' || s?.status === 'FAILED') return 'finished'
  return s?.overviewReady ? 'overview' : 'progress'
}

async function loadDetail() {
  const id = currentId
  explainingFileIds.value = new Set()
  explainPolling.stop()
  const request = detailLatest.begin()
  detailStage = stageOf(status.value)
  detailLoading.value = true
  detailError.value = ''
  try {
    const result = await fetchAnalysis(id, { signal: request.signal })
    if (request.isCurrent()) analysis.value = result
  } catch (error) {
    if (request.isCurrent()) detailError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) detailLoading.value = false
  }
}

// 파일 탭에서 요청 설명이 끝나면 설명 수·간이 모드만 조용히 다시 불러온다 (F-28b, Codex P2). 화면 전체 로딩은 띄우지 않는다.
// WP-5 AC30·AC31: 분석에 넣거나 빼면 파일 수(고르지 않은 파일 수)도 다시 받는다
const countsLatest = useLatestRequest()
async function refreshCounts() {
  const request = countsLatest.begin()
  try {
    const result = await fetchAnalysis(currentId, { signal: request.signal })
    if (!request.isCurrent() || analysis.value?.id !== result.id) return
    analysis.value = {
      ...analysis.value,
      fileCount: result.fileCount,
      explainedFileCount: result.explainedFileCount,
      liteMode: result.liteMode,
    }
  } catch {
    // 다시 불러오지 못하면 이전 값을 그대로 둔다
  }
}

// 흐름 탭에서 흐름이 새로 끝나면 올려 "다음 행동"이 다시 판단하게 한다 (Codex #434)
const flowsDoneTick = ref(0)
// NU-1e AC-E1: 다음 할 일 카드가 고른 행동 (탭 바 알약)
const nextAction = ref(null)

// NU-1e AC-E6 분석 진행: 개요 미리 보기 판이 처음 보일 때 한 번만 기운 판에서 평평하게 내려앉는다 (Web Animations, 반복 없음)
const reducedMotion = useReducedMotion()
let settledPreview = null
function settlePreview(el) {
  if (!el || el === settledPreview) return
  settledPreview = el
  if (reducedMotion.value || typeof el.animate !== 'function') return
  el.animate(
    [
      { transform: 'perspective(1200px) rotateX(38deg) translateY(-16px)', opacity: 0.3 },
      { transform: 'none', opacity: 1 },
    ],
    { duration: 900, easing: 'cubic-bezier(.16,1,.3,1)' },
  )
}
function onFlowsDone() {
  flowsDoneTick.value++
  invalidateOtherTabs('flows')
}

function onUpdated(changes) {
  analysis.value = { ...analysis.value, ...changes }
}

async function rerun() {
  if (analysisExhausted.value) return
  rerunning.value = true
  rerunError.value = ''
  try {
    const result = await rerunAnalysis(currentId)
    aiUsage.refresh()
    // 실패한 분석은 지워졌으므로 뒤로 가기로 돌아오지 않게 바꿔 넣는다. 새 id로 바뀌면 폴링이 다시 시작된다
    await router.replace({ name: 'analysis-detail', params: { id: String(result.analysisId) } })
  } catch (error) {
    rerunError.value = errorMessage(error)
    if (['ANALYSIS_429', 'LLM_001'].includes(errorCode(error))) aiUsage.refresh()
  } finally {
    rerunning.value = false
  }
}

function onDeleted() {
  router.push({ name: 'analyses' })
}

function levelLabel(level) {
  return LEVELS.find((l) => l.value === level)?.label ?? level
}

function selectTab(name, { replace = false } = {}) {
  if (name === activeTab.value) return
  // 묻기 패널은 탭을 바꿔도 열린 채 대화(?conversation)를 그대로 둔다 (UX-7 AC58)
  const query = { ...route.query, tab: name }
  const to = { query }
  if (replace) router.replace(to)
  else router.push(to)
}

// 흐름을 바꾸면 기록에 남겨(push) 뒤로 가기로 이전 시나리오·단계로 돌아간다. 재생 단계 이동·닫기는 replace (WP-5 AC26)
function selectFlow(flowId, { step = null, replace = false } = {}) {
  const query = { ...route.query }
  delete query.step
  if (flowId == null) delete query.flow
  else {
    query.flow = String(flowId)
    if (step != null) query.step = String(step)
  }
  if (replace) router.replace({ query })
  else router.push({ query })
}

// 지운 흐름이 주소에 있으면 뺀다 (WP-5 AC27)
function onFlowDeleted(flowId) {
  invalidateOtherTabs('flows')
  if (selectedFlowId.value === flowId) selectFlow(null, { replace: true })
}

// lines(WP-5 AC10, `12-30`·`18`)가 있으면 파일 탭이 그 줄을 칠하고 가운데로 옮긴다. 없으면 파일만 연다
function selectFile(fileId, lines = null) {
  const query = { ...route.query, tab: 'files', file: String(fileId) }
  delete query.lines
  delete query.flow
  delete query.step
  delete query.stage
  if (lines) query.lines = String(lines)
  router.push({ query })
}

// 파일 탭 "이 줄에 대해 묻기" (WP-11 AC32): 파일·줄은 그대로 두고 묻기 패널을 연다 (UX-7 AC58)
function askAboutLines() {
  openQa()
}

// UX-7 AC58: 묻기 패널. 탭 위에 겹쳐 열고(?ask=1), 닫으면 대화 id를 기억했다가 다시 열 때 그 대화로 (UC-5 D6, PR 499 Codex)
const qaOpen = computed(
  () => auth.isLoggedIn && (route.query.ask === '1' || QA_TAB_NAMES.includes(route.query.tab)),
)
function openQa() {
  if (qaOpen.value) return
  const query = { ...route.query, ask: '1' }
  if (pendingQaConversation != null) {
    query.conversation = String(pendingQaConversation)
    pendingQaConversation = null
  }
  router.push({ query })
}
// 묻기 패널을 한 번이라도 열었는지 (닫으면 숨기기만). 다른 분석으로 가면 새로 그린다
const qaMounted = ref(false)
watch(
  () => qaOpen.value,
  (open) => {
    if (open) qaMounted.value = true
  },
  { immediate: true },
)
watch(
  () => route.params.id,
  () => {
    qaMounted.value = qaOpen.value
  },
)
function closeQa() {
  const query = { ...route.query }
  if (route.query.conversation) pendingQaConversation = Number(route.query.conversation)
  delete query.ask
  delete query.conversation
  if (QA_TAB_NAMES.includes(query.tab)) query.tab = DEFAULT_TAB
  router.push({ query })
}
// 예전 묻기 탭 주소는 지금 탭(파일을 골랐으면 파일 탭) + 묻기 패널로 바꿔 보낸다 (기록을 쌓지 않게 replace)
watch(
  () => route.query.tab,
  (tab) => {
    if (!QA_TAB_NAMES.includes(tab)) return
    const query = { ...route.query, ask: '1', tab: route.query.file ? 'files' : DEFAULT_TAB }
    router.replace({ query })
  },
  { immediate: true },
)

// 묻기 탭에서 고른 대화 (WP-15 AC15): ?conversation=<id>로 남겨 새로 고침 뒤에도 같은 대화를 연다
const qaConversation = computed(() => {
  const id = Number(route.query.conversation)
  return Number.isInteger(id) && id > 0 ? id : null
})

// UC-5 D4: 숨겨 둔 탭의 늦은 응답(넣기 뒤 파일 열기·여기서 시작 뒤 흐름 고르기)은 지금 탭을 바꾸지 않는다 (템플릿에서 activeTab으로 거른다).
// 묻기 탭을 숨겨 둔 동안 새 대화 응답이 오면 탭을 바꾸지 않고 기억했다가 묻기 탭을 다시 열 때 그 대화를 연다 (PR #499 Codex)
let pendingQaConversation = null
function selectQaConversation(id) {
  if (!qaOpen.value) {
    pendingQaConversation = id
    return
  }
  pendingQaConversation = null
  const query = { ...route.query, ask: '1' }
  if (id == null) delete query.conversation
  else query.conversation = String(id)
  router.replace({ query })
}

// 묻기 패널에서 붙인 맥락을 뺀다. 칠한 줄이면 줄만 빼고(파일 탭 선택은 그대로), 파일 전체면 이 파일을 다시 고를 때까지 붙이지 않는다
const qaAttachDismissed = ref(null)
watch(selectedFileId, () => {
  qaAttachDismissed.value = null
})
function clearQaAttach() {
  if (highlightLines.value) {
    const query = { ...route.query }
    delete query.lines
    router.replace({ query })
  }
  qaAttachDismissed.value = selectedFileId.value
}

// 비회원은 /status(주인 전용, 401)를 부르지 않고 공개 상세를 1회만 불러온다 (WP-1 AC6). 공개 분석은 늘 DONE이라 폴링할 것이 없다.
// 비밀 링크로 연 회원도 같다: /status는 토큰을 보지 않아 비공개 분석이면 404가 된다 (AC18)
async function loadGuest(id, isCurrent) {
  try {
    const result = await fetchAnalysis(id)
    if (!isCurrent()) return false
    analysis.value = result
    status.value = { analysisId: result.id, status: result.status, progress: result.progress }
    detailStage = 'finished'
    loadError.value = ''
  } catch (error) {
    if (!isCurrent()) return false
    if (errorCode(error) === 'ANALYSIS_404') notFound.value = true
    else loadError.value = errorMessage(error)
  } finally {
    if (isCurrent()) loading.value = false
  }
  return false
}

// 연속 실패 수 (UC-5 D5). 0이면 원래 간격
const pollFailures = ref(0)
const pollStopped = computed(() => pollFailures.value >= POLL_MAX_FAILURES)
function pollDelay() {
  if (pollFailures.value === 0) return POLL_INTERVAL_MS
  return Math.min(POLL_INTERVAL_MS * 2 ** pollFailures.value, POLL_BACKOFF_MAX_MS)
}

function retryGuest() {
  pollFailures.value = 0
  loadError.value = ''
  loading.value = true
  polling.start()
}

async function poll(id, isCurrent) {
  if (readOnce.value) return loadGuest(id, isCurrent)
  try {
    const result = await fetchAnalysisStatus(id)
    if (!isCurrent()) return false
    const wasInProgress = status.value != null && isInProgress(status.value.status)
    status.value = result
    loadError.value = ''
    pollFailures.value = 0
    if (isInProgress(result.status)) sawProgress.value = true
    else if (wasInProgress) notifyFinished(result)
    if (detailStage !== 'finished' && detailStage !== stageOf(result)) loadDetail()
    return isInProgress(result.status)
  } catch (error) {
    if (!isCurrent()) return false
    if (errorCode(error) === 'ANALYSIS_404') {
      notFound.value = true
      return false
    }
    // 일시적인 오류일 수 있으니 메시지를 보여 주고 간격을 늘려 다시 조회한다. 계속 실패하면 멈추고 다시 시도를 보인다 (UC-5 D5)
    loadError.value = errorMessage(error)
    pollFailures.value += 1
    return pollFailures.value < POLL_MAX_FAILURES
  } finally {
    if (isCurrent()) loading.value = false
  }
}

function notifyFinished(result) {
  const done = result.status === 'DONE'
  notice.notify(done ? '분석이 끝났어요' : '분석이 실패했어요', title.value)
}

// 취소 API가 준 상태(FAILED·ANALYSIS_021)로 바로 바꾼다. 취소는 내가 한 것이라 알리지 않는다 (WP-4 AC10)
function onCancelled(result) {
  polling.stop()
  status.value = { ...status.value, ...result }
  detailStage = null
  loadDetail()
}

let currentId = null
const polling = usePolling((isCurrent) => poll(currentId, isCurrent), {
  interval: pollDelay,
  hiddenInterval: () => (notice.enabled.value ? HIDDEN_POLL_INTERVAL_MS : 0),
})

watch(
  () => Number(route.params.id),
  (id) => {
    // 상세가 아닌 주소로 나가는 중이면 params.id가 없어 NaN이 된다
    if (!Number.isInteger(id)) return
    currentId = id
    viaShareLink.value = shareTokenOf(id) !== null
    status.value = null
    analysis.value = null
    detailLatest.invalidate()
    detailStage = null
    detailLoading.value = false
    detailError.value = ''
    rerunError.value = ''
    sawProgress.value = false
    pollFailures.value = 0 // 다른 분석의 실패 횟수를 이어받지 않는다 (PR 501 Codex)
    pendingQaConversation = null // 다른 분석의 대화 id를 새 분석 주소에 붙이지 않는다 (PR 499 Codex)
    notFound.value = false
    loadError.value = ''
    loading.value = true
    polling.start()
  },
  { immediate: true },
)
</script>

<template>
  <section class="mx-auto flex flex-col py-8" :class="isDone ? 'max-w-6xl' : 'max-w-3xl'">
    <!-- 진행 중·실패 화면은 주인만 본다. 남의 것으로 확인된 공개 분석만 숨기고, 아래 소유자 줄로 돌아간다 (#200) -->
    <!-- 비회원 가입 안내 (WP-1 AC6) -->
    <div
      v-if="guest && !notFound"
      class="mb-4 flex flex-col gap-2 rounded-md bg-primary-soft px-4 py-3 sm:flex-row sm:items-center sm:justify-between"
      data-section="guest-banner"
    >
      <p class="m-0 text-sm text-text">
        AI가 쓴 코드를 내 수준에 맞게 설명받고 퀴즈로 복습해요.
        <!-- 비밀 링크로 연 비공개 분석은 "공개된" 분석이 아니다 (WP-1 AC19) -->
        {{
          analysis?.isPublic === false
            ? '링크를 받은 사람만 보는 분석이에요.'
            : '지금 보는 것은 공개된 분석이에요.'
        }}
      </p>
      <BaseButton :to="{ name: 'signup' }" size="sm" class="shrink-0" data-action="guest-signup">
        가입하고 내 코드로 분석하기
      </BaseButton>
    </div>
    <BackLink
      v-if="!guest && (!isDone || analysis?.mine !== false)"
      :to="{ name: 'analyses' }"
      data-action="back-to-mine"
      >내 프로젝트</BackLink
    >
    <!-- 비회원은 진행 중 화면을 보지 않는다 (공개 분석은 늘 DONE). 불러오는 중·404에는 "공개 분석" -->
    <div class="mt-2 flex items-start justify-between gap-3">
      <h1 class="m-0 min-w-0 wrap-anywhere">
        <!-- UC-5 D7: 첫 상태를 받기 전에는 "분석 진행 상태"를 먼저 그리지 않는다 (끝난 분석에서 깜빡임) -->
        {{ isDone ? title : guest ? '공개 분석' : status ? '분석 진행' : '분석' }}
      </h1>
      <!-- AX-1 AC40: 관리·공유는 제목 옆 ⋯ -->
      <button
        v-if="mine && manageDetail"
        ref="manageToggle"
        type="button"
        class="inline-flex min-h-11 min-w-11 shrink-0 cursor-pointer items-center justify-center rounded-sm border border-border bg-surface text-lg font-bold text-text hover:border-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
        :aria-expanded="manageOpen ? 'true' : 'false'"
        aria-controls="analysis-manage"
        data-action="toggle-manage"
        @click="manageOpen = !manageOpen"
      >
        <span aria-hidden="true">⋯</span>
        <span class="sr-only">관리·공유</span>
      </button>
    </div>
    <template v-if="projectLabel">
      <RouterLink
        v-if="mine"
        :to="{ name: 'project-detail', params: { id: analysis.project.id } }"
        class="mt-1 self-start text-sm font-semibold wrap-anywhere"
        data-section="project"
        >{{ projectLabel }}</RouterLink
      >
      <p v-else class="mt-1 text-sm wrap-anywhere text-text-muted" data-section="project">
        {{ projectLabel }}
      </p>
    </template>
    <p v-if="analysis && !mine" class="mt-2" data-section="owner">
      <RouterLink :to="{ name: 'user-profile', params: { id: analysis.owner.id } }">
        {{ analysis.owner.nickname }}님의 분석
      </RouterLink>
    </p>
    <p
      v-if="mine && analysis.memo"
      class="mt-2 wrap-anywhere whitespace-pre-line text-text-muted"
      data-section="memo"
    >
      {{ analysis.memo }}
    </p>
    <a
      v-if="(isDone || isFailed) && sourceLink"
      :href="sourceLink"
      target="_blank"
      rel="noopener noreferrer"
      class="mt-2 self-start text-sm"
      data-action="source"
    >
      저장소 보기
    </a>

    <div
      v-if="mine && manageDetail"
      class="mt-3 flex flex-col items-start gap-2"
      @keydown.esc="closeManage"
    >
      <div
        v-show="manageOpen"
        id="analysis-manage"
        class="flex flex-col items-start gap-2 self-stretch"
      >
        <AnalysisManagePanel
          :detail="manageDetail"
          class="self-stretch"
          @updated="onUpdated"
          @deleted="onDeleted"
        />
        <!-- NU-3 #537: 저장소 정보를 넘겨 "Markdown 복사"가 공개 URL 분석이면 저장소 링크를 넣은 채 시작한다 -->
        <AnalysisExportButton
          v-if="isDone"
          :analysis-id="analysis.id"
          :level="displayLevel"
          :source-type="analysis.sourceType"
          :source-url="analysis.sourceUrl"
          :is-public="analysis.isPublic === true"
        />
        <!-- UX-7 AC90: 포트폴리오 Markdown (주인만, 요약·스택·한 장 그림·증명된 역량·내가 답한 면접 질문) -->
        <AnalysisPortfolioButton v-if="isDone && mine" :analysis-id="analysis.id" :ready="isDone" />
        <RouterLink
          v-if="isDone"
          :to="{ name: 'post-write', query: { analysisId: String(analysis.id) } }"
          class="font-semibold"
          data-action="ask-community"
        >
          커뮤니티에 질문하기
        </RouterLink>
      </div>
    </div>
    <ChallengeProgressNotice v-if="mine && isDone" goal-type="ANALYSIS_COUNT" class="mt-2" />

    <div
      v-if="notFound && guest"
      class="mt-6 flex flex-col items-start gap-3"
      data-message="not-found"
    >
      <p class="m-0 text-danger">볼 수 없는 분석이에요</p>
      <p class="m-0 text-sm text-text-muted">
        비공개이거나 지워진 분석일 수 있어요. 내 분석이라면 로그인해 주세요.
      </p>
      <BaseButton
        :to="{ name: 'login', query: { redirect: route.fullPath } }"
        size="sm"
        data-action="guest-login"
      >
        로그인
      </BaseButton>
    </div>
    <p v-else-if="notFound" class="mt-6 text-danger" data-message="not-found">
      분석을 찾을 수 없어요.
    </p>
    <p v-else-if="loading" class="mt-6 text-text-muted">불러오는 중…</p>

    <template v-else>
      <p v-if="loadError" class="mt-4 text-danger" role="alert">{{ loadError }}</p>
      <BaseButton
        v-if="loadError && (readOnce || pollStopped)"
        variant="secondary"
        size="sm"
        class="mt-2 self-start"
        data-action="retry-guest"
        @click="retryGuest"
      >
        다시 시도
      </BaseButton>

      <div v-if="status && isDone" class="result mt-4 flex flex-col gap-4">
        <!-- AX-1 AC40·AC43: 머리 한 줄 바. "다음 할 일"은 이 바 한 곳에만 있다 (샘플 둘러보기에서는 띠가 대신 안내한다) -->
        <ResultHeaderBar
          v-model:open="resultDetailsOpen"
          :status="status.status"
          :progress="status.progress"
          :level-label="analysis ? levelLabel(displayLevel ?? analysis.level) : ''"
          :next-action="sampleMode ? null : headerNextAction"
        >
          <p v-if="analysis" class="m-0 text-sm text-text-muted" data-message="coverage">
            <template v-if="coverage">
              {{ levelLabel(analysis.level) }} 수준 · 파일 {{ coverage.indexed }}개 중 중요한
              {{ analysis.fileCount }}개를 골라 {{ analysis.explainedFileCount }}개를 설명했어요
            </template>
            <template v-else>
              {{ levelLabel(analysis.level) }} 수준 · 설명한 파일
              {{ analysis.explainedFileCount }}/{{ analysis.fileCount }}개
            </template>
          </p>
          <!-- WP-5 AC12: 고른 기준은 접어 둔다 (U10, 내부 용어 대신 쉬운 말) -->
          <div v-if="coverage" data-role="how-selected-wrap">
            <BaseDisclosure label="어떻게 골랐나요?" data-section="how-selected">
              <p class="m-0 text-sm text-text-muted">
                컨트롤러·서비스·매퍼처럼 요청이 지나가는 층의 파일을 먼저 보고, 다른 파일과 많이
                이어진 파일일수록 앞에 두었어요.
                <template v-if="mine">고르지 않은 파일도 파일 탭에서 코드를 볼 수 있어요.</template>
              </p>
            </BaseDisclosure>
          </div>
          <LevelSwitcher
            v-if="
              analysis &&
              !detailLoading &&
              !detailError &&
              levelsReady &&
              LEVEL_TABS.includes(activeTab)
            "
            :model-value="displayLevel"
            :mine="mine"
            :focus-file-id="activeTab === 'files' ? selectedFileId : null"
            @update:model-value="selectLevel"
          />
        </ResultHeaderBar>
        <!-- WP-5 AC11 다음 행동 (B6). 카드는 그리지 않고 판단만 받아 머리 바에 보인다 (AX-1 AC43) -->
        <AnalysisNextAction
          v-if="analysis && !sampleMode"
          :key="analysis.id"
          headless
          :analysis-id="analysis.id"
          :mine="mine"
          :quiz-status="analysis.quizStatus ?? null"
          :refresh-key="flowsDoneTick"
          :project-id="analysis.project?.id ?? null"
          :level="analysis.level ?? null"
          @decided="nextAction = $event"
        />
        <!-- UX-7 AC52: 학습 길 4단계 막대 (로그인 회원, 진행을 받았을 때만) -->
        <!-- UX-8 AC32: 흐름 화면이면 학습 길 막대 대신 흐름 진행 한 문장 -->
        <FlowSummaryLine v-if="flowMode" :summary="flowList.summary" :mine="mine" />
        <JourneyBar
          v-else-if="journey.journey.value"
          :journey="journey.journey.value"
          :project-id="mine ? (analysis?.project?.id ?? null) : null"
          :analysis-id="analysis?.id ?? null"
        />
        <ExcludedFilesNote
          v-if="coverage && coverage.dropped > 0"
          :analysis-id="analysis.id"
          :dropped="coverage.dropped"
          :mine="mine"
        />
        <p
          v-if="sameCommitAnalysisId != null"
          class="m-0 text-sm text-text-muted"
          data-message="same-commit"
        >
          이전 분석과 같은 커밋·같은 수준이에요. 바뀐 파일이 없어 설명은 재사용했어요.
          <RouterLink :to="{ name: 'analysis-detail', params: { id: sameCommitAnalysisId } }"
            >이전 분석 보기</RouterLink
          >
        </p>

        <p v-if="detailLoading" class="text-text-muted">결과를 불러오는 중…</p>
        <div v-else-if="detailError" class="flex flex-col items-start gap-3">
          <p class="text-danger" role="alert" data-error="detail">{{ detailError }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-detail" @click="loadDetail">
            다시 시도
          </BaseButton>
        </div>
        <template v-else-if="analysis">
          <!-- WP-5 AC32: 요청 때 적은 중점 -->
          <p v-if="analysis.focus" class="m-0 text-sm wrap-anywhere" data-section="focus">
            <span class="font-semibold">중점:</span> {{ analysis.focus }}
          </p>
          <!-- F-27 AC11: GMS 대신 Ollama로 만든 결과가 있으면 알린다 -->
          <p
            v-if="analysis.liteMode"
            class="rounded-sm bg-info-soft px-4 py-3 text-sm text-text"
            role="status"
            data-message="lite-mode"
          >
            일부 결과는 간이 모드(서버의 로컬 AI)로 만들어 설명이 짧거나 덜 정확할 수 있어요.
          </p>
          <SampleTourBand v-if="sampleMode" :tab="activeTab" :guest="guest" @select="selectTab" />
          <p v-if="flowListLoading" class="m-0 text-text-muted" data-state="flow-loading">
            결과를 불러오는 중…
          </p>
          <FlowUnitView
            v-else-if="flowUnitId != null"
            :analysis-id="analysis.id"
            :unit-id="flowUnitId"
            :stage="typeof route.query.stage === 'string' ? route.query.stage : null"
            :step="flowStep"
            :logged-in="auth.isLoggedIn"
            :project-id="mine ? (analysis.project?.id ?? null) : null"
            @navigate="navigateFlowUnit"
            @back="backToFlows"
            @changed="onFlowChanged"
            @select-file="selectFile"
          />
          <FlowUnitHome
            v-else-if="flowMode && !flowTools"
            :analysis="analysis"
            :list="flowList"
            :mine="mine"
            :full-run="flowFullRun"
            @open="openFlowUnit"
            @tool="openFlowTool"
          />
          <template v-else>
            <button
              v-if="flowTools"
              type="button"
              class="self-start text-sm font-medium text-primary underline-offset-4 hover:underline"
              data-action="back-to-flows"
              @click="backToFlows"
            >
              흐름으로 돌아가기
            </button>
            <div v-if="flowNone" class="flex flex-wrap items-center gap-3" data-section="flow-none">
              <p class="m-0 text-sm text-text-muted" data-message="flow-none">
                이 저장소에서는 요청 흐름을 찾지 못했어요.
              </p>
              <BaseButton
                v-if="mine"
                variant="secondary"
                size="sm"
                data-action="make-flows"
                :loading="flowStarting"
                loading-label="요청하는 중…"
                @click="makeFlows"
              >
                흐름 만들기
              </BaseButton>
              <p v-if="flowStartError" class="m-0 text-sm text-danger" role="alert">
                {{ flowStartError }}
              </p>
            </div>
            <BaseTabs
              ref="tabsEl"
              v-model="tabModel"
              :items="tabItems"
              keep-mounted
              @keydown.capture="tabKeyNav = true"
              @pointerdown.capture="tabKeyNav = false"
              label="분석 결과"
              data-tabs="analysis"
              bar
            >
              <template v-for="tab in tabs" :key="tab.name" #[tab.name]>
                <!-- UC-5 D4: 한 번 연 탭만 그리고, 다른 탭으로 가도 지우지 않는다 (다시 불러오지 않고 지도 위치 등 상태 유지) -->
                <!-- 숨긴 패널 안의 폴링(흐름·퀴즈·면접 피드백 등)은 TabActiveScope가 멈춘다 -->
                <TabActiveScope
                  v-if="visitedTabs.has(tab.name)"
                  :key="`${tab.name}:${panelEpoch[tab.name] ?? 0}`"
                  :active="activeTab === tab.name"
                  class="min-w-0 rounded-md border border-border bg-surface p-4 sm:p-6 dark:bg-surface-raised"
                  :data-panel="tab.name"
                >
                  <!-- AX-1 AC41: 옛 개요는 코드 지도 탭 "프로젝트 한눈에" 카드. AU-1 AC28: 기본으로 펼쳐 탭 맨 위에 두고 직무 고르기는 개요 아래 -->
                  <ProjectGlance
                    v-if="tab.name === 'structure'"
                    v-model:open="glanceOpen"
                    class="mb-4"
                  >
                    <AnalysisOverviewTab
                      :overview="analysis.overview"
                      :analysis-id="analysis.id"
                      :stack-summary="analysis.stackSummary ?? null"
                      :unsupported-files="analysis.unsupportedFiles ?? null"
                      :mine="mine"
                    />
                  </ProjectGlance>
                  <!-- WP-5 AC35·AC36: 코드 지도·개념 탭 위에 개념 추출 실패·설명 못 만든 파일 안내 -->
                  <AnalysisConceptRerun
                    v-if="mine && (tab.name === 'structure' || tab.name === 'concepts')"
                    class="mb-4"
                    :analysis-id="analysis.id"
                    :concept-status="analysis.conceptStatus ?? null"
                    :reruns-left="analysis.conceptRerunsLeft ?? 0"
                    :failed-file-count="failedFileCount"
                    @updated="onUpdated"
                    @open-files="selectTab('files')"
                  />
                  <AnalysisStructureTab
                    v-if="tab.name === 'structure'"
                    :analysis-id="analysis.id"
                    :flow-id="selectedFlowId"
                    :apis="analysis.overview?.apis ?? []"
                    :mine="mine"
                    :active="activeTab === 'structure'"
                    :data-version="mapDataVersion"
                    :total-files="analysis.indexedFileCount ?? null"
                    :initial-changed="changedOnlyInitial"
                    :initial-base="changedBase"
                    :concepts-version="conceptLinksVersion"
                    :auto-tour="route.query.tour === '1'"
                    @tour-done="onTourDone"
                    @select-flow="(...args) => activeTab === 'structure' && selectFlow(...args)"
                    @selection-changed="onMapSelectionChanged"
                    @flows-changed="invalidateOtherTabs('structure')"
                  />
                  <!-- UX-7 AC10: 직무 고르기는 지도 아래 "더 보기"로 내린다 (접혀도 DOM은 남아 주소 ?glance=1 등이 그대로) -->
                  <details
                    v-if="tab.name === 'structure'"
                    class="mt-4 rounded-sm border border-border px-3 py-2"
                    data-fold="job-focus"
                    :open="jobFocusOpen"
                    @toggle="jobFocusOpen = $event.target.open"
                  >
                    <summary class="cursor-pointer text-sm font-semibold">
                      더 보기: 내 직무에서 먼저 볼 파일
                    </summary>
                    <JobFocusNote
                      class="mt-2"
                      :focus="jobFocus"
                      :jobs="jobFocusJobs"
                      :selected-job="jobFocusSelected"
                      :error="jobFocusError"
                      @select-file="selectFile"
                      @select-job="selectFocusJob"
                      @retry="loadJobFocus"
                    />
                  </details>
                  <template v-else-if="tab.name === 'files'">
                    <CodeSearchBox
                      class="mb-4"
                      :analysis-id="analysis.id"
                      @select="(fileId, line) => selectFile(fileId, line)"
                    />
                    <div
                      v-if="auth.isLoggedIn && highlightLines"
                      class="mb-2 flex justify-end"
                      data-section="ask-lines"
                    >
                      <BaseButton
                        variant="secondary"
                        size="sm"
                        data-action="ask-lines"
                        @click="askAboutLines"
                      >
                        이 줄에 대해 묻기
                      </BaseButton>
                    </div>
                    <AnalysisFilesTab
                      :analysis-id="analysis.id"
                      :reading-order="analysis.overview?.readingOrder ?? []"
                      :selected-file-id="selectedFileId"
                      :highlight="highlightLines"
                      :focus-layer="focusLayer"
                      :mine="mine"
                      :unselected-count="mine ? unselectedCount : null"
                      :job-file-ids="jobFileIds"
                      :selection-version="filesSelectionVersion"
                      :evidence-version="conceptLinksVersion"
                      @select="(id, lines) => activeTab === 'files' && selectFile(id, lines)"
                      @explained="onFileExplained"
                      @selection-changed="onFilesSelectionChanged"
                    />
                  </template>
                  <AnalysisFlowsTab
                    v-else-if="tab.name === 'flows'"
                    :analysis-id="analysis.id"
                    :apis="analysis.overview?.apis ?? []"
                    :readonly="!mine"
                    :flow-id="selectedFlowId"
                    :step="selectedStep"
                    @select-file="selectFile"
                    @select-flow="selectFlow"
                    @flow-deleted="onFlowDeleted"
                    @flows-done="onFlowsDone"
                  />
                  <!-- WP-5 AC35: 다시 뽑기가 끝나 상태가 바뀌면 개념 목록을 새로 부른다 -->
                  <AnalysisConceptsTab
                    v-else-if="tab.name === 'concepts'"
                    :key="analysis.conceptStatus ?? 'none'"
                    :analysis-id="analysis.id"
                    :job-concept-ids="jobConceptIds"
                    :owner="mine"
                    :can-add-review="auth.isLoggedIn"
                    @links-changed="onConceptLinksChanged"
                    @select-file="selectFile"
                  />
                  <SampleQuiz
                    v-else-if="tab.name === 'quiz' && sampleMode"
                    :analysis-id="analysis.id"
                    :guest="guest"
                  />
                  <AnalysisQuizTab
                    v-else-if="mine"
                    :analysis-id="analysis.id"
                    :quiz-status="analysis.quizStatus ?? null"
                    :regenerations-left="analysis.quizRegenerationsLeft ?? 0"
                    :fail-reason="analysis.quizFailReason ?? null"
                    @updated="onUpdated"
                    @submitted="onQuizSubmitted"
                  />
                  <!-- UX-7 AC89: 풀기 묶음 끝에 실무 수준으로 고쳐 보기 과제 (규칙으로 찾음, 근거 줄은 파일 탭) -->
                  <PracticeTasks
                    v-if="tab.name === 'quiz' && mine && !sampleMode"
                    class="mt-8"
                    :analysis-id="analysis.id"
                    @select-file="selectFile"
                  />
                </TabActiveScope>
              </template>
              <!-- UX-7 AC53: 말하기는 프로젝트 면접 화면이라 탭 줄 끝 링크 -->
              <template v-if="mine && analysis.project?.id != null" #end>
                <RouterLink
                  :to="{
                    name: 'project-interview',
                    params: { id: analysis.project.id },
                    query: { analysisId: String(analysis.id) },
                  }"
                  class="text-sm font-medium"
                  data-action="journey-speak"
                >
                  <span class="text-xs text-text-muted">말하기</span> 면접 질문 →
                </RouterLink>
              </template>
            </BaseTabs>
          </template>
          <!-- UX-7 AC58: AI에게 묻기는 어느 탭에서나 오른쪽 아래 버튼으로 연다 -->
          <button
            v-if="auth.isLoggedIn && !qaOpen"
            type="button"
            class="fixed right-4 bottom-20 z-30 rounded-full bg-primary px-4 py-3 text-sm font-semibold text-on-solid shadow-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:bottom-6"
            data-action="open-qa"
            @click="openQa"
          >
            AI에게 묻기
          </button>
          <!-- 한 번 연 패널은 닫아도 지우지 않고 숨긴다: 보내지 않은 질문 초안이 남는다 (PR #561 Codex) -->
          <aside
            v-if="auth.isLoggedIn && qaMounted"
            v-show="qaOpen"
            :key="analysis.id"
            class="fixed inset-y-0 right-0 z-40 flex w-full flex-col border-l border-border bg-surface shadow-2 sm:w-[28rem]"
            aria-label="AI에게 묻기"
            data-role="qa-panel"
            @keydown.esc="closeQa"
          >
            <div class="flex items-center justify-between border-b border-border px-4 py-3">
              <h2 class="m-0 text-base font-semibold">AI에게 묻기</h2>
              <button
                type="button"
                class="text-sm underline"
                data-action="close-qa"
                @click="closeQa"
              >
                닫기
              </button>
            </div>
            <div class="@container min-h-0 flex-1 overflow-y-auto p-4">
              <CodeQaPanel
                :analysis-id="analysis.id"
                :mine="mine"
                :attach="qaAttach"
                :conversation-id="qaConversation"
                @select-file="selectFile"
                @clear-attach="clearQaAttach"
                @select-conversation="selectQaConversation"
              />
            </div>
          </aside>
        </template>
      </div>

      <div
        v-else-if="status"
        class="mt-6 flex flex-col gap-4 rounded-md border border-border bg-surface p-6 shadow-1 dark:bg-surface-raised"
      >
        <AnalysisStatusBadge :status="status.status" :progress="status.progress" />

        <div
          v-if="status.status === 'FAILED'"
          class="flex flex-col items-start gap-3"
          data-message="failed"
        >
          <p v-if="cancelled" class="font-semibold" data-message="cancelled">분석을 취소했어요</p>
          <p v-else class="text-danger">{{ status.errorMessage }}</p>
          <!-- AU-1 AC18: 크기 때문에 실패한 URL 분석은 같은 설정으로 다시 돌려도 또 실패하므로 줄이는 방법을 안내한다 -->
          <template v-if="mine && analysis.sourceType === 'URL' && tooLarge">
            <!-- 하위 폴더를 골라도 저장소 아카이브 전체를 받으므로 크기는 줄지 않는다: ZIP만 안내한다 (Codex #549) -->
            <p class="text-text-muted" data-message="too-large">
              저장소가 너무 커서 받지 못했어요. 필요한 폴더만 ZIP으로 묶어 올려 주세요. 저장소
              주소로는 하위 폴더를 골라도 저장소 전체를 받아서 크기가 줄지 않아요.
            </p>
            <div class="flex flex-wrap gap-2">
              <BaseButton
                :to="{ name: 'analysis-new', query: { source: 'ZIP' } }"
                data-action="zip"
              >
                ZIP으로 올리기
              </BaseButton>
            </div>
          </template>
          <template v-else-if="mine && analysis.sourceType === 'URL'">
            <BaseButton
              variant="secondary"
              size="sm"
              data-action="rerun"
              aria-describedby="ai-remaining-rerun"
              :disabled="rerunning || analysisExhausted"
              @click="rerun"
            >
              같은 설정으로 다시 실행
            </BaseButton>
            <!-- FAILED가 되면 이 줄이 새로 그려지며 다시 불러온다: 실패한 분석은 세지 않아 횟수가 돌아왔을 수 있다 -->
            <AiRemainingNote id="ai-remaining-rerun" kind="ANALYSIS" fresh />
            <p v-if="rerunError" class="text-danger" role="alert" data-error="rerun">
              {{ rerunError }}
            </p>
          </template>
          <template v-else-if="mine && analysis.sourceType === 'ZIP'">
            <p class="text-text-muted" data-message="zip-rerun">
              ZIP 분석은 원본을 보관하지 않아요. ZIP 파일을 다시 올려 주세요.
            </p>
            <!-- 같은 ZIP 프로젝트의 새 버전으로 올린다 (SC-26 "ZIP 다시 올리기"와 같게, P-1a AC4·AC15) -->
            <BaseButton
              :to="{
                name: 'analysis-new',
                query: analysis.project ? { projectId: String(analysis.project.id) } : {},
              }"
              data-action="retry"
            >
              ZIP 다시 올리기
            </BaseButton>
          </template>
          <BaseButton v-else :to="{ name: 'analysis-new' }" data-action="retry">
            다시 요청하기
          </BaseButton>
        </div>
        <template v-else>
          <p v-if="status.status === 'QUEUED'" class="m-0 font-semibold" data-message="queued">
            대기 중<template v-if="queueAhead != null">
              · {{ queueAhead > 0 ? `앞에 ${queueAhead}개` : '곧 시작해요' }}</template
            >
          </p>
          <p v-if="etaLabel" class="m-0 font-semibold" data-message="eta">{{ etaLabel }}</p>
          <p
            v-if="sameCommitAnalysisId != null"
            class="m-0 text-sm text-text-muted"
            data-message="same-commit"
          >
            이전 분석과 같은 커밋·같은 수준이에요. 바뀐 파일이 없어 설명은 재사용했어요.
            <RouterLink :to="{ name: 'analysis-detail', params: { id: sameCommitAnalysisId } }"
              >이전 분석 보기</RouterLink
            >
          </p>
          <p class="m-0 text-text-muted">
            {{ status.progress }}% · 화면을 닫아도 분석은 계속돼요. 내 프로젝트에서 다시 볼 수
            있어요.
          </p>
          <AnalysisProgressControls
            :analysis-id="status.analysisId"
            :notify-permission="notice.permission.value"
            :notify-enabled="notice.enabled.value"
            @enable-notify="notice.enable()"
            @cancelled="onCancelled"
            @refresh="polling.start()"
          />
        </template>

        <AnalysisProgressSteps :status="status" />
        <AnalysisProgressLog
          v-if="!isFailed && status.status !== 'QUEUED'"
          :files="status.recentFiles ?? []"
          :status="status.status"
        />

        <!-- 개요가 저장되면 끝나기 전에 요약·레이어 구조를 먼저 보여 준다 (F-28a AC9) -->
        <!-- NU-1e AC-E6: 개요 판이 기운 채로 들어와 한 번 평평하게 내려앉는다 (동작 줄이기면 바로 평평) -->
        <section
          v-if="!isFailed && status.overviewReady && analysis?.overview"
          :ref="settlePreview"
          class="flex flex-col gap-3 rounded-md border border-border bg-surface p-5 shadow-1"
          data-section="overview-preview"
        >
          <h2 class="m-0 text-lg">개요 미리 보기</h2>
          <p class="m-0 wrap-anywhere">{{ analysis.overview.summary }}</p>
          <ul v-if="previewLayers.length" class="m-0 flex list-none flex-col gap-2 p-0">
            <li
              v-for="layer in previewLayers"
              :key="layer.layer"
              class="flex flex-col gap-0.5 rounded-sm bg-bg px-3 py-2 text-sm sm:flex-row sm:gap-3"
              :data-preview-layer="layer.layer"
            >
              <strong class="shrink-0">{{ layerLabel(layer.layer) }}</strong>
              <span class="wrap-anywhere text-text-muted">{{ layer.role }}</span>
            </li>
          </ul>
          <p class="m-0 text-sm text-text-muted" data-message="preview-hint">
            분석이 끝나면 파일·흐름·개념·퀴즈가 열려요
          </p>
        </section>

        <!-- 진행 중·FAILED의 상세는 관리 영역용이다 (F-19 AC13) -->
        <div v-if="detailError" class="flex flex-col items-start gap-3">
          <p class="text-danger" role="alert" data-error="detail">{{ detailError }}</p>
          <BaseButton variant="secondary" size="sm" data-action="retry-detail" @click="loadDetail">
            다시 시도
          </BaseButton>
        </div>
      </div>
    </template>
  </section>
</template>
