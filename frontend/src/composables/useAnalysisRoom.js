// FR-1a 분석 방 네 개가 함께 쓰는 상태. 부모 화면(AnalysisDetailView)이 provideAnalysisRoom()으로 한 번 만들고
// 방 View는 useAnalysisRoomContext()로 받는다. 예전 AnalysisDetailView의 불러오기·폴링 규칙을 그대로 옮겼다:
// - 진행 중: 상태를 바로 1회, 이후 2초마다 조회하고 DONE·FAILED·404이거나 화면을 떠나면 멈춘다 (F-05a AC15).
//   실패하면 2 → 4 → 8 → 16 → 30초로 늦추고 5번 연속 실패면 멈춘다 (UC-5 D5). 알림을 켰으면 숨긴 탭에서도 10초마다 (WP-4 AC12).
// - 상세는 첫 상태 1회, 개요가 저장되면 1회(F-28a AC9), DONE·FAILED 뒤 1회 (V-4: 다른 분석으로 가면 이전 요청 취소).
// - 비회원·비밀 링크는 /status 대신 공개 상세를 1회만 (WP-1 AC6·AC18·AC19).
// - 설명 수준(?level=, WP-6 AC13·AC14), 학습 길 진행(UX-7 AC49~AC52), 흐름 단원 목록(UX-8 AC23~AC34)을 받는다.
import { computed, inject, onBeforeUnmount, provide, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  fetchAnalysis,
  fetchAnalysisFiles,
  fetchAnalysisStatus,
  fetchFlowUnits,
  fetchFullRun,
  startFlowUnits,
} from '@/api/analyses'
import { errorCode, errorMessage } from '@/api/http'
import { shareTokenOf } from '@/api/shareToken'
import { usePolling } from '@/composables/usePolling'
import { usePageTitle } from '@/composables/usePageTitle'
import { useCompletionNotice } from '@/composables/useCompletionNotice'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { useJourney } from '@/composables/useJourney'
import { useJobFocus } from '@/components/job/useJobFocus'
import { changingFields, isInProgress, isMakingFlows } from '@/utils/analysisStatus'
import { journeyAction } from '@/utils/journeyNext'
import { legacyRoomTarget } from '@/utils/codeLink'
import { stageOfNext } from '@/components/analysis/flow/flowStages'
import { useAuthStore } from '@/stores/auth'
import { isViewableLevel, useAnalysisExplanationsStore } from '@/stores/analysisExplanations'

const ROOM_KEY = Symbol('analysis-room')
const POLL_INTERVAL_MS = 2000
const POLL_BACKOFF_MAX_MS = 30000
const POLL_MAX_FAILURES = 5
const HIDDEN_POLL_INTERVAL_MS = 10000
const FLOW_POLL_MS = 3000

export function useAnalysisRoomContext() {
  const ctx = inject(ROOM_KEY, null)
  if (!ctx) throw new Error('useAnalysisRoomContext: AnalysisDetailView 안에서만 쓴다')
  return ctx
}

/** 서랍이 닫았다 다시 열 때 붙일 묻기 대화 기억 (분석 화면 하나에 한 칸, 없으면 null) */
export const useDrawerMemory = () => inject(ROOM_KEY, null)?.drawerMemory ?? null
/** 흐름 단원 목록 (분석 화면 밖이면 빈 목록). 완료 화면의 표지판 줄이 쓴다 */
export const useRoomFlowUnits = () => inject(ROOM_KEY, null)?.flowUnits ?? ref([])

/**
 * 방을 다녀와도 남아야 하는 화면 상태 (#589). 방을 옮기면 방 화면을 새로 그리므로(FR-1 spec 10절) 풀던 답처럼
 * 잃으면 안 되는 것만 분석 화면이 살아 있는 동안 여기 둔다. 다른 분석으로 가면 버린다 (새로고침에도 남지 않는다).
 * 분석 화면 밖(단독으로 그린 부품)에서는 그 컴포넌트만의 상태다.
 * @param {string} key 쓰는 곳 이름
 * @param {() => any} init 처음 값
 */
export function useRoomMemory(key, init) {
  const memory = inject(ROOM_KEY, null)?.roomMemory
  if (!memory) return ref(init())
  if (!memory.has(key)) memory.set(key, ref(init()))
  return memory.get(key)
}

export function provideAnalysisRoom() {
  const route = useRoute()
  const router = useRouter()
  const auth = useAuthStore()
  const guest = computed(() => !auth.isLoggedIn)
  const viaShareLink = ref(false)
  const readOnce = computed(() => guest.value || viaShareLink.value)

  const status = ref(null)
  const loading = ref(true)
  const notFound = ref(false)
  const loadError = ref('')
  const analysis = ref(null)
  const detailLoading = ref(false)
  const detailError = ref('')

  const isDone = computed(() => status.value?.status === 'DONE')
  const isFailed = computed(() => status.value?.status === 'FAILED')
  const mine = computed(() => analysis.value?.mine === true)
  const sampleMode = computed(() => route.query.sample === '1')
  const title = computed(() => {
    if (!analysis.value) return '분석 결과'
    return analysis.value.title ?? analysis.value.projectName ?? '제목 없는 분석'
  })
  const sawProgress = ref(false)
  const notice = useCompletionNotice()
  usePageTitle(() => {
    const s = status.value
    if (!s || readOnce.value || !analysis.value) return null
    if (s.status === 'DONE') return sawProgress.value ? `✓ 분석 완료 · ${title.value}` : title.value
    if (s.status === 'FAILED') return `✕ 분석 실패 · ${title.value}`
    if (s.status === 'QUEUED') return `대기 중 · ${title.value}`
    return `[${s.progress}%] 분석 진행 · ${title.value}`
  })

  // ── 설명을 만드는 중인 파일 (WP-5 AC36): 어느 방에 있든 끝났는지 본다 ──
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
        const next = new Set([...explainingFileIds.value].filter((fid) => pending.has(fid)))
        if (next.size !== explainingFileIds.value.size) {
          explainingFileIds.value = next
          refreshCounts()
        }
        return next.size > 0
      } catch {
        return isCurrent()
      }
    },
    { interval: POLL_INTERVAL_MS },
  )
  function onSelectionChanged(file) {
    trackExplaining(file, file?.selected === true && file?.explainStatus === 'PENDING')
    refreshCounts()
  }
  function onFileExplained(file) {
    trackExplaining(file, false)
    refreshCounts()
  }

  // ── 학습 길 진행 (UX-7 AC49~AC52): 끝난 분석을 로그인 회원이 볼 때만 ──
  const journeyAnalysisId = computed(() =>
    isDone.value && auth.isLoggedIn && analysis.value && !sampleMode.value
      ? analysis.value.id
      : null,
  )
  const journey = useJourney(journeyAnalysisId)
  watch(journeyAnalysisId, (id) => id != null && journey.load({ force: true }), { immediate: true })
  function reloadJourney() {
    if (journeyAnalysisId.value != null) journey.load({ force: true })
  }
  // 학습 길을 못 받으면 예전 판단(AnalysisNextAction headless)이 정한 행동
  const fallbackNextAction = ref(null)
  // 흐름을 새로 만들면 올린다: 예전 판단이 방금 한 일(흐름 만들기)을 계속 권하지 않게 (Codex #434)
  const flowsDoneTick = ref(0)
  // 직무로 보기(F-25): 지도 방에서 고른 직무를 배우기 방 개념 강조도 같이 쓴다 (예전 한 화면의 한 인스턴스, PR #584 Codex)
  const jobFocus = useJobFocus(() => analysis.value?.id ?? null)
  // 예전 판단은 같은 화면 쿼리(?tab=flows)를 주므로 방 주소로 바로 바꾼다 (FR-1a AC14)
  function directFallback() {
    const fallback = fallbackNextAction.value
    const to = fallback?.to
    if (!fallback || !analysis.value || !to || to.path || to.name || !to.query) return fallback
    return { ...fallback, to: legacyRoomTarget(analysis.value.id, to.query) ?? to }
  }
  const nextAction = computed(() => {
    const j = journey.journey.value
    const action =
      j && analysis.value
        ? journeyAction(analysis.value.id, j.next, analysis.value.project?.id ?? null)
        : null
    if (!action) return directFallback()
    // UX-8 AC38: 흐름 단원 다음은 그 흐름의 목적 단계(?stage=)까지 연다
    const to =
      j.next.kind === 'FLOW_UNIT' && j.next.stage && j.next.stage !== 'DONE'
        ? { ...action.to, query: { ...action.to.query, stage: stageOfNext(j.next.stage) } }
        : action.to
    return { kind: `journey-${j.next.kind.toLowerCase()}`, ...action, to }
  })

  // ── 흐름 단원 목록 (UX-8): 끝난 분석이면 한 번, 고르는 중이면 3초마다 ──
  const flowAnalysisId = computed(() =>
    isDone.value && analysis.value && !sampleMode.value ? analysis.value.id : null,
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
      const wasMaking = isMakingFlows(flowList.value)
      flowList.value = list
      flowListFailed.value = false
      if (wasMaking && !isMakingFlows(list)) refreshCounts()
      if (['PENDING', 'RUNNING'].includes(list.status)) {
        const run = await fetchFullRun(id).catch(() => null)
        if (!req.isCurrent()) return false
        flowFullRun.value = run
        return true
      }
      // FR-1d AC48: 만드는 중인 선택 단원이 있으면 끝날 때까지 목록을 다시 불러 방을 오가도 새 단원이 보인다
      return isMakingFlows(list)
    } catch {
      if (!req.isCurrent()) return false
      if (flowPicking.value) return true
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
  const flowUnits = computed(() => flowList.value?.units ?? [])
  // 흐름 단원이 있거나 고르는 중 (되돌리기 스위치는 없다, FR-1 결정 5)
  const flowMode = computed(() => {
    const list = flowList.value
    if (flowAnalysisId.value == null || !list) return false
    if (flowPicking.value) return true
    return ['DONE', 'PARTIAL'].includes(list.status) && flowUnits.value.length > 0
  })
  const flowListLoading = computed(
    () => flowAnalysisId.value != null && flowList.value == null && !flowListFailed.value,
  )
  const flowNone = computed(() => flowList.value?.status === 'NONE')
  function onFlowChanged() {
    // 폴링을 다시 시작한다: 바로 한 번 불러오고, 만드는 중인 단원이 있으면 끝날 때까지 이어 간다
    flowPolling.start()
    reloadJourney()
  }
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

  // ── 설명 수준 (WP-6 AC13): 이 분석의 수준 목록을 받은 뒤에만 정한다 ──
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

  // ── 불러오기·폴링 ──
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
  const countsLatest = useLatestRequest()
  async function refreshCounts() {
    const request = countsLatest.begin()
    try {
      const result = await fetchAnalysis(currentId, { signal: request.signal })
      if (!request.isCurrent() || analysis.value?.id !== result.id) return
      analysis.value = { ...analysis.value, ...changingFields(result) }
    } catch {
      // 다시 불러오지 못하면 이전 값을 그대로 둔다
    }
  }
  function onUpdated(changes) {
    analysis.value = { ...analysis.value, ...changes }
  }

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

  const pollFailures = ref(0)
  const pollStopped = computed(() => pollFailures.value >= POLL_MAX_FAILURES)
  function pollDelay() {
    if (pollFailures.value === 0) return POLL_INTERVAL_MS
    return Math.min(POLL_INTERVAL_MS * 2 ** pollFailures.value, POLL_BACKOFF_MAX_MS)
  }
  function retry() {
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
      else if (wasInProgress)
        notice.notify(
          result.status === 'DONE' ? '분석이 끝났어요' : '분석이 실패했어요',
          title.value,
        )
      if (detailStage !== 'finished' && detailStage !== stageOf(result)) loadDetail()
      return isInProgress(result.status)
    } catch (error) {
      if (!isCurrent()) return false
      if (errorCode(error) === 'ANALYSIS_404') {
        notFound.value = true
        return false
      }
      loadError.value = errorMessage(error)
      pollFailures.value += 1
      return pollFailures.value < POLL_MAX_FAILURES
    } finally {
      if (isCurrent()) loading.value = false
    }
  }
  // 취소 API가 준 상태(FAILED·ANALYSIS_021)로 바로 바꾼다. 취소는 내가 한 것이라 알리지 않는다 (WP-4 AC10)
  function onCancelled(result) {
    polling.stop()
    status.value = { ...status.value, ...result }
    detailStage = null
    loadDetail()
  }

  const roomMemory = new Map()
  let currentId = null
  const polling = usePolling((isCurrent) => poll(currentId, isCurrent), {
    interval: pollDelay,
    hiddenInterval: () => (notice.enabled.value ? HIDDEN_POLL_INTERVAL_MS : 0),
  })
  watch(
    () => Number(route.params.id),
    (id) => {
      if (!Number.isInteger(id) || id === currentId) return
      currentId = id
      roomMemory.clear()
      viaShareLink.value = shareTokenOf(id) !== null
      status.value = null
      analysis.value = null
      detailLatest.invalidate()
      detailStage = null
      detailLoading.value = false
      detailError.value = ''
      sawProgress.value = false
      pollFailures.value = 0
      notFound.value = false
      loadError.value = ''
      loading.value = true
      polling.start()
    },
    { immediate: true },
  )

  const ctx = {
    auth,
    guest,
    readOnce,
    status,
    loading,
    notFound,
    loadError,
    analysis,
    detailLoading,
    detailError,
    isDone,
    isFailed,
    mine,
    sampleMode,
    title,
    notice,
    pollStopped,
    retry,
    loadDetail,
    refreshCounts,
    onUpdated,
    onCancelled,
    restartPolling: () => polling.start(),
    failedFileCount,
    onSelectionChanged,
    onFileExplained,
    journey,
    reloadJourney,
    nextAction,
    fallbackNextAction,
    flowsDoneTick,
    jobFocus,
    flowList,
    flowUnits,
    flowFullRun,
    flowMode,
    flowPicking,
    flowListLoading,
    // UX-17 AC39: 한 번도 못 받았을 때만 실패로 알린다 (이미 받은 목록은 그대로 보인다)
    flowListError: computed(() => flowListFailed.value && flowList.value == null),
    reloadFlows: () => flowPolling.start(),
    flowNone,
    onFlowChanged,
    flowStarting,
    flowStartError,
    makeFlows,
    levelStore,
    levelsReady,
    displayLevel,
    selectLevel,
    // 서랍 묻기 대화 기억: 다른 분석으로 옮기면 버린다 (UC-5 AC6, PR 499 Codex)
    drawerMemory: { analysisId: null, conversation: null },
    // 방을 다녀와도 남기는 화면 상태 (useRoomMemory, #589)
    roomMemory,
  }
  provide(ROOM_KEY, ctx)
  return ctx
}
