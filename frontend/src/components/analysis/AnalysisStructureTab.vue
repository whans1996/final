<script setup>
// SC-07 "코드 지도" 탭 (F-21a AC14·AC15, WP-5 AC5·AC6). 파일 의존 그래프를 1회 불러와 그래프, 연결 목록, 확인하지 못한 연결을 보여 준다.
// WP-5 AC6: 흐름 목록도 불러와 "흐름 겹치기"에서 DONE 흐름 하나를 고르면 단계 파일에 번호 배지·이어진 단계 사이에 선로를 그린다.
// 고른 흐름은 부모가 주소(?flow=)에 둔다 (flowId prop, select-flow 이벤트). 흐름 목록을 못 받으면 겹치기만 숨긴다.
// 그래프는 U-1b Vue Flow(`components/graph/StructureGraphLoader.vue`, B)이고 이 탭을 열 때만 청크를 불러온다 (U-1b AC14·AC15).
// 아래 목록("연결 없는 파일", 간선이 없을 때 레이어별 목록)은 설명한(선별) 파일만 경로로 나열한다. 파일 이름은 파일 탭 링크다.
// (확대 지도는 간선 없는 파일·선별 밖 파일도 그린다: keepIsolated)
// WP-5 AC17·AC18: 구조는 scope=all(주인은 인덱스 전체, 남은 선별 파일만)로 받아 폴더 → 파일 → 메서드로 확대한다.
// 처음은 공통 폴더 아래 1단계 폴더, 폴더를 누르면 안으로, 파일은 더블클릭·+·"메서드 보기"로 메서드 목록, −·경로 표시줄로 위로.
// 메서드를 누르면 그 줄 범위로 파일 탭을 연다(?lines=). 흐름 겹치기는 단계가 든 폴더·파일을 칠한다.
// AX-1 AC18: 기본 보기는 층 → 모듈 → 파일 지도(FullRunMap)이고, 위 그래프는 "파일 관계" 보기로 옮겼다.
// NU-3 AC39: "표로 보기"는 같은 구조 응답을 CodeMapTable(파일 한 줄씩)로 보인다. 고른 보기는 localStorage
// `vibenote.mapView`에 남기고, 다시 열 때는 표만 되살린다(층 지도·파일 관계는 화면이 정한 기본을 따른다).
// AU-1 AC19: 기본 보기는 공부용 지도(선별 파일 10~15개를 층 순서로, StudyMap)이고 폴더 드릴다운은 "폴더로 보기"다.
// AU-1 AC22: 지도 안내는 mapNotice 한 줄만. AC23: 파일 더블클릭·"메서드 보기"는 지도를 두고 옆 패널(MapMethodPanel)을 연다.
import { computed, defineAsyncComponent, onBeforeUnmount, onMounted, ref, useId, watch } from 'vue'
import { ChevronRight } from 'lucide-vue-next'
import { RouterLink, useRoute } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import FilterTabs from '@/components/common/FilterTabs.vue'
import StructureGraphLoader from '@/components/graph/StructureGraphLoader.vue'
import {
  fetchAnalysisFlows,
  fetchAnalysisStructure,
  requestAnalysisFlows,
  updateFileSelected,
} from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import MapNodeActions from '@/components/analysis/MapNodeActions.vue'
import CodeMapTable from '@/components/analysis/map/CodeMapTable.vue'
import MapLegend from '@/components/analysis/map/MapLegend.vue'
import MapMethodPanel from '@/components/analysis/map/MapMethodPanel.vue'
import StudyMap from '@/components/analysis/map/StudyMap.vue'
import StudyMapList from '@/components/analysis/map/StudyMapList.vue'
import { defaultTour, flowTour } from '@/utils/mapTour'
import { fetchAnalysisConcepts } from '@/api/analyses'
import { mapNotice, studyLayout } from '@/utils/studyMap'
import { reachingControllers, startApis } from '@/utils/flowStart'
import { groupByLayer } from '@/utils/layers'
import { useHotkeys } from '@/composables/useHotkeys'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { flowOverlay } from '@/utils/structureGraph'
import { commonDir, projectOverlay, startTrail, zoomView } from '@/utils/structureZoom'
import { splitGenerated } from '@/utils/unresolvedGroups'
import { edgeTypeLabel, unresolvedReasonLabel } from '@/utils/structure'
import { flowKey, scenarioLabel, scenarioOf } from '@/utils/flowScenario'
import { keepRoomQuery } from '@/utils/codeLink'

const route = useRoute()

const props = defineProps({
  analysisId: { type: Number, required: true },
  // 겹친 흐름 id (?flow=). null이면 겹치지 않음
  flowId: { type: Number, default: null },
  // WP-5 AC29: 개요 apis (여기서 시작 후보). 주인(mine)에게만 노드 패널에 "여기서 시작"을 보인다
  apis: { type: Array, default: () => [] },
  mine: { type: Boolean, default: false },
  // UC-5 D4: 분석 상세가 탭을 숨겨 둘 때 false. 숨은 동안 단축키를 받지 않는다
  active: { type: Boolean, default: true },
  // UC-5 D4: 다른 탭에서 파일을 넣거나 빼고, 흐름을 만들거나 지우면 부모가 올린다. 들어온 폴더는 두고 구조·흐름만 다시 받는다 (PR #499 Codex)
  dataVersion: { type: Number, default: 0 },
  // 처음 보기. 'study'(공부용 지도, AU-1 AC19) | 'layers'(층 지도) | 'graph'(폴더로 보기)
  defaultMode: { type: String, default: 'study' },
  // AU-1 AC22: 인덱스 파일 수 ("N개 중 M개만 보여요"). 모르면 null
  totalFiles: { type: Number, default: null },
  // AX-1 AC42: 예전 "바뀐 부분" 주소(?tab=changes)로 오면 "바뀐 파일만"을 켠 채 연다
  initialChanged: { type: Boolean, default: false },
  // AX-1 AC42: 예전 바뀐 부분 주소의 기준 분석 ID
  initialBase: { type: Number, default: null },
  // 개념 탭에서 연결을 숨기거나 되살리면 부모가 올린다. 파일 패널의 관련 개념을 다시 받는다 (PR #561 Codex)
  conceptsVersion: { type: Number, default: 0 },
  // UX-7 AC52: 학습 길 "지도 따라 읽기"(?tour=1)로 들어오면 투어를 바로 연다
  autoTour: { type: Boolean, default: false },
})

// selection-changed: 지도에서 분석에 넣음 (부모가 파일 수를 다시 불러온다, WP-5 AC30)
// flows-changed: "여기서 시작"으로 흐름을 만들었다 (숨겨 둔 흐름 탭을 새로 그리게, PR #499 Codex)
// tour-done: 지도 따라 읽기를 끝까지 봤다 (UX-7 AC50)
const emit = defineEmits(['select-flow', 'selection-changed', 'flows-changed', 'tour-done'])

// AX-1 AC18: 층 지도는 이 탭을 열 때 따로 불러온다 (정적 import면 분석 상세 청크를 불러오는 화면 이동 테스트가 멈췄다)
const FullRunMap = defineAsyncComponent(() => import('@/components/analysis/map/FullRunMap.vue'))
// AX-1 AC18: 층 지도(기본) / 파일 관계 그래프. 흐름을 겹쳐 열었으면 그래프부터 보인다
// UX-7 AC38: 탭은 "코드 지도"(공부용)·"목록 보기" 둘이고, 나머지 보기는 "다른 보기 ▾" 안에 둔다
const VIEW_ITEMS = [
  { value: 'study', label: '그림', attrs: { 'data-view': 'study' } },
  { value: 'list', label: '목록', attrs: { 'data-view': 'list' } },
]
const OTHER_VIEWS = [
  { value: 'layers', label: '층별로 보기' },
  { value: 'graph', label: '폴더로 보기' },
  { value: 'table', label: '표로 보기' },
]
const otherOpen = ref(false)
const otherLabel = computed(
  () => OTHER_VIEWS.find((v) => v.value === mapMode.value)?.label ?? '다른 보기',
)
// UX-7 AC42: 좁은 화면(<640)은 목록 보기가 기본
function narrow() {
  try {
    return window.matchMedia?.('(max-width: 639px)').matches === true
  } catch {
    return false
  }
}
const MAP_VIEW_KEY = 'vibenote.mapView'
function storedTable() {
  try {
    return localStorage.getItem(MAP_VIEW_KEY) === 'table'
  } catch {
    return false // 저장소가 막힌 브라우저
  }
}
// 흐름을 겹쳐 열면 그래프, 예전 바뀐 부분 주소(?tab=changes)로 오면 비교를 받는 층 지도(AX-1 AC42, Codex #549), 아니면 저장한 보기·기본값
const mapMode = ref(
  props.flowId != null
    ? 'graph'
    : props.initialChanged
      ? 'layers'
      : storedTable()
        ? 'table'
        : props.defaultMode === 'study' && narrow()
          ? 'list'
          : props.defaultMode,
)
// 사람이 고를 때만 남긴다 (흐름을 겹쳐 그래프로 바뀐 것은 저장값을 덮지 않는다)
function chooseMode(mode) {
  mapMode.value = mode
  otherOpen.value = false
  tourIndex.value = null
  try {
    localStorage.setItem(MAP_VIEW_KEY, mode)
  } catch {
    // 저장하지 못해도 이번 방문에서는 고른 보기를 보인다
  }
}
watch(
  () => props.flowId,
  (id) => {
    // UX-7 AC41: 공부용 지도에서 고른 흐름은 그 지도에 번호 배지로 겹친다 (보기를 바꾸지 않는다)
    if (id != null && mapMode.value !== 'study') mapMode.value = 'graph'
  },
)

// WP-5 AC29 "여기서 시작": 고른 API·시나리오 흐름이 DONE이면 바로 겹치고, PENDING이면 끝나길 기다리고,
// 없거나 FAILED면 만들기를 요청한 뒤 3초마다 흐름 목록을 다시 불러 DONE이 되면 겹친다
const START_POLL_MS = 3000
const starting = ref(false)
const startMessage = ref('')
const startError = ref('')
let waitFlowId = null

function startApisFor(fileId) {
  return startApis(props.apis, reachingControllers(structure.value, fileId))
}

function showStarted(flow) {
  waitFlowId = null
  if (scenarioOf(flow) === 'FAILURE' && (flow.steps ?? []).length === 0) {
    startMessage.value = '코드에서 실패 경로를 찾지 못했어요. 실행 흐름 탭에서 요약을 볼 수 있어요.'
    return
  }
  startMessage.value = ''
  emit('select-flow', flow.id)
}

// 기다리는 흐름 하나만 본다. DONE이면 겹치고, FAILED면 사유를 보이고 멈춘다
function settleWaiting(list) {
  const flow = list.find((f) => f.id === waitFlowId)
  if (!flow) {
    waitFlowId = null
    startMessage.value = ''
    return false
  }
  if (flow.status === 'DONE') {
    showStarted(flow)
    return false
  }
  if (flow.status === 'FAILED') {
    waitFlowId = null
    startMessage.value = ''
    startError.value = flow.errorMessage ?? '실행 흐름을 만들지 못했어요.'
    return false
  }
  return true
}

const startPolling = usePolling(
  async (isCurrent) => {
    if (waitFlowId == null) return false
    try {
      const result = await fetchAnalysisFlows(props.analysisId)
      if (!isCurrent()) return false
      flows.value = result
      return settleWaiting(result)
    } catch {
      // 일시적인 조회 실패는 다음 주기에 다시 본다
      return isCurrent()
    }
  },
  { interval: START_POLL_MS },
)

async function startFlow(endpoint) {
  startError.value = ''
  startMessage.value = ''
  const existing = (flows.value ?? []).find((f) => flowKey(f) === flowKey(endpoint))
  if (existing?.status === 'DONE') {
    showStarted(existing)
    return
  }
  if (existing?.status === 'PENDING') {
    waitFlowId = existing.id
    startMessage.value = '실행 흐름을 만드는 중이에요. 다 되면 지도에 겹쳐 보여 줄게요.'
    startPolling.start({ delay: START_POLL_MS })
    return
  }
  starting.value = true
  try {
    const result = await requestAnalysisFlows(props.analysisId, [endpoint])
    flows.value = result
    emit('flows-changed')
    const created = result.find((f) => flowKey(f) === flowKey(endpoint))
    if (!created) return
    waitFlowId = created.id
    if (settleWaiting(result)) {
      startMessage.value = '실행 흐름을 만드는 중이에요. 다 되면 지도에 겹쳐 보여 줄게요.'
      startPolling.start({ delay: START_POLL_MS })
    }
  } catch (error) {
    startError.value = errorMessage(error)
  } finally {
    starting.value = false
  }
}

const flows = ref(null)
const overlaySelectId = `flow-overlay-${useId()}`
// WP-5 AC26: 같은 API의 정상·실패 경로는 따로 고른다. 실패 경로를 못 찾은 흐름(단계 없음, AC25)은 겹칠 것이 없어 뺀다
const doneFlows = computed(() =>
  (flows.value ?? []).filter(
    (f) =>
      f.status === 'DONE' &&
      Array.isArray(f.steps) &&
      !(scenarioOf(f) === 'FAILURE' && f.steps.length === 0),
  ),
)
const overlayFlow = computed(() => doneFlows.value.find((f) => f.id === props.flowId) ?? null)
// 단계 파일이 지금 단계 지도에 하나도 없으면 겹치지 않고 안내만 한다 (전부 흐려지지 않게, WP-5 리뷰)
const overlay = computed(() => {
  if (!structure.value || !view.value) return null
  const result = projectOverlay(flowOverlay(overlayFlow.value), view.value, structure.value)
  return result && result.steps.size > 0 ? result : null
})
const overlayOffMap = computed(() => overlayFlow.value != null && overlay.value == null)

// 구조·흐름은 처음·다른 탭 변경·넣기에서 겹쳐 부를 수 있어 마지막 요청의 응답만 쓴다 (PR 499 Codex)
const flowsLatest = useLatestRequest()
const structureLatest = useLatestRequest()

async function loadFlows() {
  const req = flowsLatest.begin()
  try {
    const result = await fetchAnalysisFlows(props.analysisId)
    if (req.isCurrent()) flows.value = result
  } catch {
    if (req.isCurrent()) flows.value = null // 겹치기만 숨기고 지도는 그대로 보인다
  }
}

function onFlowChange(event) {
  const id = Number(event.target.value)
  emit('select-flow', Number.isInteger(id) && id > 0 ? id : null)
}

const structure = ref(null)
const loading = ref(true)
const loadError = ref('')

async function load() {
  const req = structureLatest.begin()
  loading.value = true
  loadError.value = ''
  try {
    const result = await fetchAnalysisStructure(props.analysisId, { scope: 'all' })
    if (!req.isCurrent()) return
    structure.value = result
    // UC-4 M5: 선별 파일 대부분이 든 핵심 폴더에서 시작한다 (위치 줄로 위로 간다)
    trail.value = startTrail(result)
    methodFile.value = null
  } catch (error) {
    if (req.isCurrent()) loadError.value = errorMessage(error)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

/**
 * 들어간 폴더는 두고 구조만 다시 받는다. 실패하면 지금 지도를 그대로 둔다.
 * 처음 조회(load)가 끝나기 전에 이 요청이 그것을 대신했으면 로딩 표시도 여기서 끝낸다 (PR 499 Codex)
 */
async function reloadStructure() {
  const req = structureLatest.begin()
  try {
    const result = await fetchAnalysisStructure(props.analysisId, { scope: 'all' })
    if (!req.isCurrent()) return
    structure.value = result
    loadError.value = ''
  } catch (error) {
    // 보여 줄 지도가 아직 없으면 에러를 보이고, 있으면 그대로 둔다
    if (req.isCurrent() && structure.value == null) loadError.value = errorMessage(error)
  } finally {
    if (req.isCurrent()) loading.value = false
  }
}

onMounted(() => {
  load()
  loadFlows()
  loadConcepts()
})

function refreshKeepingPlace() {
  loadFlows()
  reloadStructure()
}
watch(() => props.dataVersion, refreshKeepingPlace)

// WP-5 AC30: 지도에서 고르지 않은 파일을 분석에 넣는다. 들어온 폴더(trail)는 그대로 두고 구조만 다시 받는다.
// 설명이 필요하면 PENDING이라 파일 탭에서 F-28b처럼 기다리는 표시를 본다
const includingId = ref(null)
const includeMessage = ref('')
const includeError = ref('')

async function includeFile(node) {
  if (includingId.value != null) return
  includingId.value = node.fileId
  includeMessage.value = ''
  includeError.value = ''
  try {
    const updated = await updateFileSelected(props.analysisId, node.fileId, true)
    emit('selection-changed', updated)
    includeMessage.value =
      updated.explainStatus === 'PENDING'
        ? `${node.name}을(를) 분석에 넣었어요. 설명은 파일 탭에서 만들어지고 있어요.`
        : `${node.name}을(를) 분석에 넣었어요.`
    await reloadStructure()
  } catch (error) {
    includeError.value = errorMessage(error)
  } finally {
    includingId.value = null
  }
}

const nodesById = computed(() => new Map((structure.value?.nodes ?? []).map((n) => [n.fileId, n])))
// UC-4 M8: 생성 코드 때문에 확인하지 못한 연결은 따로 묶는다
const unresolvedGroups = computed(() =>
  splitGenerated(structure.value?.unresolved ?? [], (id) => nodesById.value.get(id)?.path),
)
// UC-4 M9: 긴 목록은 펼쳤을 때만 그린다
const openLists = ref(new Set())
function onListToggle(name, event) {
  const next = new Set(openLists.value)
  if (event.target.open) next.add(name)
  else next.delete(name)
  openLists.value = next
}
const hasEdges = computed(() => (structure.value?.edges.length ?? 0) > 0)
const notice = computed(() => mapNotice(structure.value, { total: props.totalFiles }))
const hasApiEdges = computed(() => (structure.value?.edges ?? []).some((e) => e.type === 'HTTP'))
const hasNodes = computed(() => (structure.value?.nodes.length ?? 0) > 0)
// scope=all에는 선별 밖 파일(테스트·문서 등, 최대 400개)이 섞이므로 목록은 선별 파일만 (WP-5 리뷰)
const selectedNodes = computed(() =>
  (structure.value?.nodes ?? []).filter((n) => n.selected !== false),
)
const isolatedNodes = computed(() => {
  if (!structure.value) return []
  const linked = new Set(structure.value.edges.flatMap((e) => [e.from, e.to]))
  return selectedNodes.value.filter((n) => !linked.has(n.fileId))
})
const layerGroups = computed(() => groupByLayer(selectedNodes.value))

// WP-5 AC17 확대 단계. trail은 들어온 폴더 경로들(맨 위 = 공통 폴더는 빼고), methodFile은 메서드 단계의 파일
const trail = ref([])
const methodFile = ref(null)
const rootFolder = computed(() => commonDir((structure.value?.nodes ?? []).map((n) => n.path)))
const folder = computed(() => trail.value.at(-1) ?? rootFolder.value)
const view = computed(() => (structure.value ? zoomView(structure.value, folder.value) : null))
const crumbs = computed(() => [
  { folder: rootFolder.value, label: rootFolder.value ? `${rootFolder.value}/` : '전체' },
  ...trail.value.map((path, i) => ({
    folder: path,
    label: path.slice((i === 0 ? rootFolder.value : trail.value[i - 1]).length).replace(/^\//, ''),
  })),
])

function enter(data) {
  if (data.kind === 'folder') {
    trail.value = [...trail.value, data.folder]
    return
  }
  openPanel(data)
}

// AU-1 AC23: 파일은 지도를 바꾸지 않고 옆 패널로 연다
function openPanel(data) {
  if (methodFile.value?.fileId !== data.fileId) whyEdge.value = null
  methodFile.value = { fileId: data.fileId, name: data.name, path: data.path, role: data.role }
}

// UX-7 AC35·AC36: 선 이름표(패널이 근거 줄에서 뽑음)와 "왜 연결됐나"로 고른 선
const edgeLabels = ref({})
const whyEdge = ref(null)
function onLabels(labels) {
  edgeLabels.value = { ...edgeLabels.value, ...labels }
}
function explainEdge(edge) {
  const from = nodesById.value.get(edge.from)
  if (from) openPanel(from)
  whyEdge.value = edge
}
// StudyMap 선은 합친 선이라 원래 간선(줄 번호)을 찾아 쓴다
function explainLine(line) {
  const edge = (structure.value?.edges ?? []).find((e) => e.from === line.from && e.to === line.to)
  explainEdge(edge ?? line)
}

// UX-7 AC32: 패널의 "관련 개념"용 이 분석의 개념 연결 (실패해도 패널은 그대로)
const fileConcepts = ref([])
async function loadConcepts() {
  try {
    const result = await fetchAnalysisConcepts(props.analysisId)
    fileConcepts.value = (result?.items ?? [])
      .filter((item) => item.fileId != null && item.concept)
      .map((item) => ({ conceptId: item.concept.id, name: item.concept.name, fileId: item.fileId }))
  } catch {
    fileConcepts.value = []
  }
}

// UX-7 AC39·AC40 지도 따라 읽기: 기본 투어 또는 고른 실행 흐름 순서
const tourSource = ref('default')
const tourIndex = ref(null)
// 투어는 공부용 지도에 실제로 그린 파일(선별 파일 중 최대 15개)만 따라간다 (PR #561 Codex)
const studyVisibleIds = computed(
  () => new Set(studyLayout(structure.value).nodes.map((n) => n.fileId)),
)
const tourSteps = computed(() => {
  if (!structure.value) return []
  if (tourSource.value !== 'default') {
    const flow = doneFlows.value.find((f) => String(f.id) === tourSource.value)
    if (flow) return flowTour(flow, structure.value, studyVisibleIds.value)
  }
  return defaultTour(structure.value, studyVisibleIds.value)
})
const tourStep = computed(() =>
  tourIndex.value == null ? null : (tourSteps.value[tourIndex.value] ?? null),
)
function startTour() {
  if (tourSteps.value.length === 0) return
  tourIndex.value = 0
}
function moveTour(delta) {
  const next = (tourIndex.value ?? 0) + delta
  if (next < 0 || next >= tourSteps.value.length) return
  tourIndex.value = next
}
function endTour() {
  tourIndex.value = null
}
// UX-7 AC50: 끝까지 읽으면 부모가 학습 길에 투어 완료를 남긴다 (로그인 회원만)
function finishTourStep() {
  endTour()
  emit('tour-done')
}
watch(
  () => props.conceptsVersion,
  () => loadConcepts(),
)
// 지도와 투어 단계가 준비되면 한 번만 연다
let autoTourDone = false
watch(
  () => props.autoTour && tourSteps.value.length > 0,
  (ready) => {
    if (!ready || autoTourDone) return
    autoTourDone = true
    if (mapMode.value !== 'study') mapMode.value = 'study'
    startTour()
  },
  { immediate: true },
)
watch(tourStep, (step) => {
  const node = step ? nodesById.value.get(step.fileId) : null
  if (node) openPanel(node)
})

function flowLabel(f) {
  return `${f.method} ${f.path} (${scenarioLabel(scenarioOf(f))})`
}

// UX-7 AC41: 공부용 지도의 흐름 번호 배지 { fileId: [단계 번호] }
const studyBadges = computed(() => {
  const result = flowOverlay(overlayFlow.value)
  return result ? Object.fromEntries(result.steps) : {}
})

function up() {
  if (methodFile.value) {
    methodFile.value = null
    return
  }
  trail.value = trail.value.slice(0, -1)
}

function goTo(index) {
  methodFile.value = null
  trail.value = trail.value.slice(0, index)
}

let disposeUpKey = null
watch(
  () => props.active && mapMode.value === 'graph',
  (on) => {
    disposeUpKey?.()
    disposeUpKey = on ? useHotkeys({ '-': up }, { label: '코드 지도 한 단계 위로' }) : null
  },
  { immediate: true },
)
// watch 안에서 다시 등록한 단축키는 컴포넌트 scope 밖이라 자동으로 풀리지 않는다 (PR 501 Codex)
onBeforeUnmount(() => disposeUpKey?.())

// 접힌 목록 공통 모양 (연결 없는 파일·연결 목록·확인하지 못한 연결·레이어 묶음)
const ROWS = 'mt-2 flex flex-col gap-1 ps-4 text-sm [&_li]:wrap-anywhere'

function fileName(fileId) {
  return nodesById.value.get(fileId)?.name ?? `파일 ${fileId}`
}

function fileLink(fileId) {
  return { query: { ...keepRoomQuery(route?.query), tab: 'files', file: String(fileId) } }
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4">
    <div class="flex flex-wrap items-center gap-x-4 gap-y-2">
      <h2 class="m-0 me-auto text-lg">파일끼리 부르는 길</h2>
      <FilterTabs
        :model-value="mapMode"
        :items="VIEW_ITEMS"
        label="파일 연결 보기"
        @update:model-value="chooseMode"
      />
      <!-- UX-7 AC38: 자주 안 쓰는 보기는 한 단계 안에 -->
      <details
        class="relative text-sm"
        data-role="other-views"
        :open="otherOpen"
        @toggle="otherOpen = $event.target.open"
      >
        <summary
          class="flex min-h-11 cursor-pointer list-none items-center rounded-sm px-3 font-semibold hover:bg-code-bg [&::-webkit-details-marker]:hidden"
          :class="OTHER_VIEWS.some((v) => v.value === mapMode) ? 'text-text' : 'text-text-muted'"
        >
          {{ otherLabel }} ▾
        </summary>
        <ul
          class="absolute right-0 z-10 m-0 mt-1 flex w-44 list-none flex-col rounded-md bg-surface p-1 ps-1 shadow-2"
        >
          <li v-for="v in OTHER_VIEWS" :key="v.value">
            <button
              type="button"
              class="min-h-11 w-full rounded-sm px-3 text-left hover:bg-primary-soft"
              :class="mapMode === v.value ? 'font-bold' : ''"
              :aria-pressed="mapMode === v.value ? 'true' : 'false'"
              :data-view="v.value"
              @click="chooseMode(v.value)"
            >
              {{ v.label }}
            </button>
          </li>
        </ul>
      </details>
    </div>
    <FullRunMap
      v-if="mapMode === 'layers'"
      :analysis-id="analysisId"
      :mine="mine"
      :edges="structure?.edges ?? []"
      :initial-changed="initialChanged"
      :initial-base="initialBase"
    />
    <template v-else>
      <p v-if="loading" class="text-text-muted">구조를 불러오는 중이에요…</p>

      <div v-else-if="loadError" class="flex flex-col items-start gap-3">
        <p class="text-danger" role="alert">{{ loadError }}</p>
        <BaseButton variant="secondary" size="sm" data-action="retry-load" @click="load">
          다시 시도
        </BaseButton>
      </div>

      <CodeMapTable
        v-else-if="structure && mapMode === 'table'"
        :structure="structure"
        :base-query="keepRoomQuery(route?.query)"
      />

      <!-- AU-1 AC19 공부용 지도 + AC23 옆 패널 -->
      <template v-else-if="structure && mapMode === 'study'">
        <p
          v-if="notice.text"
          class="m-0 rounded-sm bg-bg px-3 py-2 text-sm"
          role="status"
          :data-message="`map-${notice.kind}`"
        >
          {{ notice.text }}
        </p>
        <!-- UX-7 AC39·AC40 지도 따라 읽기 · AC41 흐름 겹치기 -->
        <div class="flex flex-wrap items-center gap-2 text-sm" data-section="map-tour">
          <template v-if="tourStep == null">
            <BaseButton variant="secondary" size="sm" data-action="start-tour" @click="startTour">
              지도 따라 읽기
            </BaseButton>
            <label v-if="doneFlows.length" class="flex items-center gap-1">
              <span class="text-text-muted">순서</span>
              <select
                v-model="tourSource"
                class="min-h-11 max-w-full rounded-sm border-2 border-border-input bg-bg px-3"
                data-role="tour-source"
              >
                <option value="default">화면부터 DB까지 (기본)</option>
                <option v-for="f in doneFlows" :key="f.id" :value="String(f.id)">
                  흐름: {{ flowLabel(f) }}
                </option>
              </select>
            </label>
            <label v-if="doneFlows.length" class="flex items-center gap-1">
              <span class="text-text-muted">흐름 겹치기</span>
              <select
                :value="overlayFlow ? String(overlayFlow.id) : ''"
                class="min-h-11 max-w-full rounded-sm border-2 border-border-input bg-bg px-3"
                data-role="study-flow-overlay"
                @change="onFlowChange"
              >
                <option value="">겹치지 않음</option>
                <option v-for="f in doneFlows" :key="f.id" :value="String(f.id)">
                  {{ flowLabel(f) }}
                </option>
              </select>
            </label>
          </template>
          <div
            v-else
            class="flex w-full flex-col gap-1 rounded-md bg-primary-soft p-5"
            role="region"
            aria-label="지도 따라 읽기"
            aria-live="polite"
            data-role="tour-step"
          >
            <p class="m-0 font-bold">
              {{ tourIndex + 1 }}/{{ tourSteps.length }} · {{ tourStep.title }}
            </p>
            <p class="m-0">{{ tourStep.text }}</p>
            <div class="flex items-center gap-3">
              <button
                type="button"
                class="text-sm underline disabled:opacity-40"
                :disabled="tourIndex === 0"
                data-action="tour-prev"
                @click="moveTour(-1)"
              >
                이전
              </button>
              <BaseButton
                v-if="tourIndex < tourSteps.length - 1"
                size="sm"
                data-action="tour-next"
                @click="moveTour(1)"
              >
                다음
              </BaseButton>
              <BaseButton v-else size="sm" data-action="tour-done" @click="finishTourStep">
                다 읽었어요
              </BaseButton>
              <button
                type="button"
                class="text-sm underline"
                data-action="tour-end"
                @click="endTour"
              >
                그만 보기
              </button>
            </div>
          </div>
        </div>
        <!-- UX-17 AC30: 파일을 골라도 지도가 좁아지지 않게 설명은 지도 아래 한 칸에만 연다 -->
        <div class="flex min-w-0 flex-col gap-3">
          <StudyMap
            :structure="structure"
            :open-file-id="methodFile?.fileId ?? null"
            :edge-labels="edgeLabels"
            :step-badges="studyBadges"
            :tour-step="tourStep"
            @open="openPanel"
            @edge="explainLine"
          />
          <MapMethodPanel
            v-if="methodFile"
            wide
            :analysis-id="analysisId"
            :file="methodFile"
            :structure="structure"
            :why-edge="whyEdge"
            :concepts="fileConcepts"
            @close="methodFile = null"
            @select-file="openPanel"
            @why="explainEdge"
            @labels="onLabels"
          />
        </div>
      </template>

      <!-- UX-7 AC42 목록 보기 -->
      <div
        v-else-if="structure && mapMode === 'list'"
        class="flex min-w-0 flex-col gap-3 lg:flex-row lg:items-start"
      >
        <StudyMapList
          class="min-w-0 flex-1"
          :structure="structure"
          :edge-labels="edgeLabels"
          :open-file-id="methodFile?.fileId ?? null"
          @open="openPanel"
        />
        <MapMethodPanel
          v-if="methodFile"
          :analysis-id="analysisId"
          :file="methodFile"
          :structure="structure"
          :why-edge="whyEdge"
          :concepts="fileConcepts"
          @close="methodFile = null"
          @select-file="openPanel"
          @why="explainEdge"
          @labels="onLabels"
        />
      </div>

      <template v-else-if="structure">
        <!-- WP-5 AC17: 간선이 없어도 파일이 있으면 지도(폴더·파일·메서드 확대)를 그린다 (Codex #438 P1) -->
        <template v-if="hasNodes">
          <div
            v-if="flows"
            class="flex flex-wrap items-center gap-2 text-sm"
            data-section="flow-overlay"
          >
            <template v-if="doneFlows.length > 0">
              <label :for="overlaySelectId" class="font-semibold">흐름 겹치기</label>
              <select
                :id="overlaySelectId"
                class="min-h-11 rounded-sm border-2 border-border-input bg-bg max-w-full px-3 text-text"
                data-e2e="flow-overlay"
                :value="overlayFlow ? String(overlayFlow.id) : ''"
                @change="onFlowChange"
              >
                <option value="">겹치지 않음</option>
                <option v-for="f in doneFlows" :key="f.id" :value="String(f.id)">
                  {{ f.method }} {{ f.path }} ({{ scenarioLabel(scenarioOf(f)) }})
                </option>
              </select>
            </template>
            <p v-else class="m-0 text-text-muted" data-message="no-flows">
              흐름을 만들면 지도 위에 겹쳐 볼 수 있어요.
            </p>
            <p v-if="overlayOffMap" class="m-0 text-text-muted" data-message="flow-off-map">
              이 흐름의 파일이 지도에 없어요.
            </p>
          </div>
          <p
            v-if="startMessage"
            class="m-0 text-sm text-text-muted"
            role="status"
            data-message="start-flow"
          >
            {{ startMessage }}
          </p>
          <p v-if="startError" class="m-0 text-sm text-danger" role="alert" data-error="start-flow">
            {{ startError }}
          </p>
          <p
            v-if="includeMessage"
            class="m-0 text-sm text-text-muted"
            role="status"
            data-message="include"
          >
            {{ includeMessage }}
          </p>
          <p v-if="includeError" class="m-0 text-sm text-danger" role="alert" data-error="include">
            {{ includeError }}
          </p>
          <!-- UC-4 M4: 지도가 첫 화면에 들어오게 범례는 접고 한 줄 안내만 둔다 -->
          <p class="m-0 text-sm text-text-muted" data-role="map-hint">
            폴더를 누르면 안으로, 파일은 더블클릭하면 메서드를 봐요. 위치 줄로 위로 갈 수 있어요.
          </p>
          <MapLegend :api="hasApiEdges" />
          <BaseDisclosure label="범례 자세히" data-role="legend-toggle">
            <p class="m-0 text-sm text-text-muted" data-role="legend">
              종류: 회색 선·닫힌 화살촉 = 코드 참조 · 진한 선·열린 화살촉 + HTTP = API 호출 · 확인:
              실선 = 코드에서 확정(파일 사이 연결은 모두 확정한 것만 그려요) · 점선 테두리 =
              설명하지 않은 파일 · 폴더를 누르면 안으로, 파일은 더블클릭·+로 메서드, −로 위로
              <template v-if="overlay">
                · 굵은 선 = 흐름 (실선 ■ 코드로 확인 · 점선 □ AI 해석), 숫자 = 단계</template
              >
            </p>
          </BaseDisclosure>
          <!-- AU-1 AC22: 안내는 한 줄만 (연결 없음과 잘림이 함께 나오지 않는다) -->
          <p
            v-if="notice.text"
            class="m-0 rounded-sm bg-bg px-3 py-2 text-sm"
            role="status"
            :data-message="`map-${notice.kind}`"
          >
            {{ notice.text }}
          </p>

          <nav
            aria-label="코드 지도 위치"
            class="flex flex-wrap items-center gap-1 text-sm"
            data-role="map-trail"
          >
            <template v-for="(crumb, index) in crumbs" :key="crumb.folder">
              <ChevronRight v-if="index > 0" class="size-3 text-text-muted" aria-hidden="true" />
              <button
                type="button"
                class="rounded-sm px-1 font-mono hover:underline focus-visible:outline-2 focus-visible:outline-primary"
                :class="index === crumbs.length - 1 ? 'font-bold' : 'text-text-muted'"
                :aria-current="index === crumbs.length - 1 ? 'location' : undefined"
                :data-crumb="index"
                @click="goTo(index)"
              >
                {{ crumb.label }}
              </button>
            </template>
            <BaseButton
              v-if="trail.length > 0"
              variant="ghost"
              size="sm"
              class="ms-auto"
              data-action="zoom-up"
              @click="up"
            >
              − 위로
            </BaseButton>
          </nav>

          <div class="flex min-w-0 flex-col gap-3 lg:flex-row lg:items-start">
            <StructureGraphLoader
              class="min-w-0 flex-1"
              :structure="view"
              :overlay="overlay"
              keep-isolated
              zoomable
              @enter="enter"
              @up="up"
            >
              <template v-if="mine" #node-actions="{ node }">
                <MapNodeActions
                  v-if="node.fileId != null"
                  :node="node"
                  :apis="startApisFor(node.fileId)"
                  :busy="starting"
                  :including="includingId === node.fileId"
                  @start="startFlow"
                  @include="includeFile"
                />
              </template>
            </StructureGraphLoader>
            <MapMethodPanel
              v-if="methodFile"
              :analysis-id="analysisId"
              :file="methodFile"
              :structure="structure"
              :why-edge="whyEdge"
              :concepts="fileConcepts"
              @close="methodFile = null"
              @select-file="openPanel"
              @why="explainEdge"
              @labels="onLabels"
            />
          </div>

          <details
            v-if="hasEdges && isolatedNodes.length > 0"
            data-section="isolated"
            @toggle="onListToggle('isolated', $event)"
          >
            <summary class="cursor-pointer font-semibold">
              연결 없는 파일 {{ isolatedNodes.length }}개
            </summary>
            <ul v-if="openLists.has('isolated')" :class="ROWS">
              <li v-for="n in isolatedNodes" :key="n.fileId">{{ n.path }}</li>
            </ul>
          </details>

          <details v-if="hasEdges" data-section="edges" @toggle="onListToggle('edges', $event)">
            <summary class="cursor-pointer font-semibold">연결 목록</summary>
            <ul v-if="openLists.has('edges')" :class="ROWS">
              <li v-for="(edge, index) in structure.edges" :key="index">
                <RouterLink :to="fileLink(edge.from)">{{ fileName(edge.from) }}</RouterLink>:{{
                  edge.line
                }}
                →
                <RouterLink :to="fileLink(edge.to)">{{ fileName(edge.to) }}</RouterLink>
                ({{ edgeTypeLabel(edge.type) }})
              </li>
            </ul>
          </details>

          <!-- 간선이 없으면 설명한 파일을 레이어별 글 목록으로도 둔다 (F-21a AC15) -->
          <template v-if="!hasEdges">
            <section v-for="group in layerGroups" :key="group.layer" data-layer-group>
              <h3 class="text-base">{{ group.label }}</h3>
              <ul :class="ROWS">
                <li v-for="n in group.items" :key="n.fileId">{{ n.path }}</li>
              </ul>
            </section>
          </template>
        </template>

        <p v-else class="text-text-muted" data-message="map-no-edges">
          {{ notice.text }}
        </p>

        <details
          v-if="unresolvedGroups.others.length > 0"
          data-section="unresolved"
          @toggle="onListToggle('unresolved', $event)"
        >
          <summary class="cursor-pointer font-semibold">
            확인하지 못한 연결 {{ unresolvedGroups.others.length }}개
          </summary>
          <ul v-if="openLists.has('unresolved')" :class="ROWS">
            <li v-for="(item, index) in unresolvedGroups.others" :key="index">
              {{ fileName(item.fileId) }}:{{ item.line }} · {{ unresolvedReasonLabel(item.reason)
              }}<template v-if="item.detail">
                · <code>{{ item.detail }}</code></template
              >
            </li>
          </ul>
        </details>

        <details
          v-if="unresolvedGroups.generated.length > 0"
          data-section="unresolved-generated"
          @toggle="onListToggle('generated', $event)"
        >
          <summary class="cursor-pointer font-semibold">
            생성 코드 때문에 확인하지 못한 연결 {{ unresolvedGroups.generated.length }}개
          </summary>
          <p class="m-0 text-sm text-text-muted">
            빌드할 때 만들어지는 코드(GraphQL 타입·상수 등)는 저장소에 없어서 연결을 확인할 수
            없어요.
          </p>
          <ul v-if="openLists.has('generated')" :class="ROWS">
            <li v-for="(item, index) in unresolvedGroups.generated" :key="index">
              {{ fileName(item.fileId) }}:{{ item.line
              }}<template v-if="item.detail">
                · <code>{{ item.detail }}</code></template
              >
            </li>
          </ul>
        </details>
      </template>
    </template>
  </div>
</template>
