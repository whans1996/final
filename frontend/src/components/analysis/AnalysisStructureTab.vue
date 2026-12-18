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
import { computed, defineAsyncComponent, onBeforeUnmount, onMounted, ref, useId, watch } from 'vue'
import { ChevronRight } from 'lucide-vue-next'
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import FilterTabs from '@/components/common/FilterTabs.vue'
import StructureGraphLoader from '@/components/graph/StructureGraphLoader.vue'
import {
  fetchAnalysisFlows,
  fetchAnalysisStructure,
  fetchFileSymbols,
  requestAnalysisFlows,
  updateFileSelected,
} from '@/api/analyses'
import { errorMessage } from '@/api/http'
import { usePolling } from '@/composables/usePolling'
import MapNodeActions from '@/components/analysis/MapNodeActions.vue'
import CodeMapTable from '@/components/analysis/map/CodeMapTable.vue'
import { reachingControllers, startApis } from '@/utils/flowStart'
import { groupByLayer } from '@/utils/layers'
import { useHotkeys } from '@/composables/useHotkeys'
import { useLatestRequest } from '@/composables/useLatestRequest'
import { flowOverlay } from '@/utils/structureGraph'
import { commonDir, projectOverlay, startTrail, symbolLines, zoomView } from '@/utils/structureZoom'
import { splitGenerated } from '@/utils/unresolvedGroups'
import { edgeTypeLabel, unresolvedReasonLabel } from '@/utils/structure'
import { flowKey, scenarioLabel, scenarioOf } from '@/utils/flowScenario'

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
  // AX-1 AC18: 처음 보기. 'layers'(층 지도) | 'graph'(파일 관계)
  defaultMode: { type: String, default: 'layers' },
  // AX-1 AC42: 예전 "바뀐 부분" 주소(?tab=changes)로 오면 "바뀐 파일만"을 켠 채 연다
  initialChanged: { type: Boolean, default: false },
  // AX-1 AC42: 예전 바뀐 부분 주소의 기준 분석 ID
  initialBase: { type: Number, default: null },
})

// selection-changed: 지도에서 분석에 넣음 (부모가 파일 수를 다시 불러온다, WP-5 AC30)
// flows-changed: "여기서 시작"으로 흐름을 만들었다 (숨겨 둔 흐름 탭을 새로 그리게, PR #499 Codex)
const emit = defineEmits(['select-flow', 'selection-changed', 'flows-changed'])

// AX-1 AC18: 층 지도는 이 탭을 열 때 따로 불러온다 (정적 import면 분석 상세 청크를 불러오는 화면 이동 테스트가 멈췄다)
const FullRunMap = defineAsyncComponent(() => import('@/components/analysis/map/FullRunMap.vue'))
// AX-1 AC18: 층 지도(기본) / 파일 관계 그래프. 흐름을 겹쳐 열었으면 그래프부터 보인다
const VIEW_ITEMS = [
  { value: 'layers', label: '층 지도', attrs: { 'data-view': 'layers' } },
  { value: 'graph', label: '파일 관계', attrs: { 'data-view': 'graph' } },
  { value: 'table', label: '표로 보기', attrs: { 'data-view': 'table' } },
]
const MAP_VIEW_KEY = 'vibenote.mapView'
function storedTable() {
  try {
    return localStorage.getItem(MAP_VIEW_KEY) === 'table'
  } catch {
    return false // 저장소가 막힌 브라우저
  }
}
const mapMode = ref(props.flowId != null ? 'graph' : storedTable() ? 'table' : props.defaultMode)
// 사람이 고를 때만 남긴다 (흐름을 겹쳐 그래프로 바뀐 것은 저장값을 덮지 않는다)
function chooseMode(mode) {
  mapMode.value = mode
  try {
    localStorage.setItem(MAP_VIEW_KEY, mode)
  } catch {
    // 저장하지 못해도 이번 방문에서는 고른 보기를 보인다
  }
}
watch(
  () => props.flowId,
  (id) => {
    if (id != null) mapMode.value = 'graph'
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
  methodFile.value = { fileId: data.fileId, name: data.name, path: data.path }
  loadSymbols()
}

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

const symbols = ref(null)
const symbolsLoading = ref(false)
const symbolsError = ref('')
const symbolsLatest = useLatestRequest()

async function loadSymbols() {
  const file = methodFile.value
  if (!file) return
  const request = symbolsLatest.begin()
  symbols.value = null
  symbolsLoading.value = true
  symbolsError.value = ''
  try {
    const result = await fetchFileSymbols(props.analysisId, file.fileId)
    if (request.isCurrent()) symbols.value = result.symbols
  } catch (error) {
    if (request.isCurrent()) symbolsError.value = errorMessage(error)
  } finally {
    if (request.isCurrent()) symbolsLoading.value = false
  }
}

function symbolLink(symbol) {
  return {
    query: { tab: 'files', file: String(methodFile.value.fileId), lines: symbolLines(symbol) },
  }
}

const KIND_LABELS = { METHOD: '메서드', CONSTRUCTOR: '생성자', FUNCTION: '함수' }

// 접힌 목록 공통 모양 (연결 없는 파일·연결 목록·확인하지 못한 연결·레이어 묶음)
const ROWS = 'mt-2 flex flex-col gap-1 ps-4 text-sm [&_li]:wrap-anywhere'

function fileName(fileId) {
  return nodesById.value.get(fileId)?.name ?? `파일 ${fileId}`
}

function fileLink(fileId) {
  return { query: { tab: 'files', file: String(fileId) } }
}
</script>

<template>
  <div class="flex min-w-0 flex-col gap-4">
    <FilterTabs
      :model-value="mapMode"
      :items="VIEW_ITEMS"
      label="코드 지도 보기"
      @update:model-value="chooseMode"
    />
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

      <CodeMapTable v-else-if="structure && mapMode === 'table'" :structure="structure" />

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
                class="rounded-sm border border-border bg-surface px-2 py-1 text-text"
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
          <BaseDisclosure label="범례 보기" data-role="legend-toggle">
            <p class="m-0 text-sm text-text-muted" data-role="legend">
              종류: 회색 선·닫힌 화살촉 = 코드 참조 · 진한 선·열린 화살촉 + HTTP = API 호출 · 확인:
              실선 = 코드에서 확정(파일 사이 연결은 모두 확정한 것만 그려요) · 점선 테두리 =
              설명하지 않은 파일 · 폴더를 누르면 안으로, 파일은 더블클릭·+로 메서드, −로 위로
              <template v-if="overlay">
                · 굵은 선 = 흐름 (실선 ■ 코드로 확인 · 점선 □ AI 해석), 숫자 = 단계</template
              >
            </p>
          </BaseDisclosure>
          <p v-if="!hasEdges" class="text-text-muted" data-message="no-edges">
            파일 사이 연결을 찾지 못했어요.
          </p>
          <p
            v-if="structure.edgesTruncated"
            class="rounded-sm bg-bg px-3 py-2 text-sm"
            role="status"
            data-message="edges-truncated"
          >
            연결이 많아 일부만 보여 줘요.
          </p>
          <p
            v-if="structure.nodesTruncated"
            class="rounded-sm bg-bg px-3 py-2 text-sm"
            role="status"
            data-message="nodes-truncated"
          >
            파일이 많아 {{ structure.nodes.length }}개만 보여요.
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
                :class="
                  index === crumbs.length - 1 && !methodFile ? 'font-bold' : 'text-text-muted'
                "
                :aria-current="index === crumbs.length - 1 && !methodFile ? 'location' : undefined"
                :data-crumb="index"
                @click="goTo(index)"
              >
                {{ crumb.label }}
              </button>
            </template>
            <template v-if="methodFile">
              <ChevronRight class="size-3 text-text-muted" aria-hidden="true" />
              <span class="px-1 font-mono font-bold" aria-current="location">{{
                methodFile.name
              }}</span>
            </template>
            <BaseButton
              v-if="trail.length > 0 || methodFile"
              variant="ghost"
              size="sm"
              class="ms-auto"
              data-action="zoom-up"
              @click="up"
            >
              − 위로
            </BaseButton>
          </nav>

          <section v-if="methodFile" class="flex flex-col gap-2" data-section="methods">
            <h3 class="text-base">{{ methodFile.name }} 메서드</h3>
            <p v-if="symbolsLoading" class="text-text-muted">불러오는 중</p>
            <div v-else-if="symbolsError" class="flex flex-col items-start gap-2">
              <p class="text-danger" role="alert">{{ symbolsError }}</p>
              <BaseButton
                variant="secondary"
                size="sm"
                data-action="retry-symbols"
                @click="loadSymbols"
              >
                다시 시도
              </BaseButton>
            </div>
            <p
              v-else-if="symbols && symbols.length === 0"
              class="text-text-muted"
              data-message="no-symbols"
            >
              이 파일에서 메서드를 찾지 못했어요.
              <RouterLink :to="fileLink(methodFile.fileId)">코드 보기</RouterLink>
            </p>
            <ul v-else-if="symbols" class="m-0 flex list-none flex-col ps-0">
              <li
                v-for="symbol in symbols"
                :key="`${symbol.name}-${symbol.startLine}`"
                class="border-b border-border py-1 last:border-b-0"
              >
                <RouterLink :to="symbolLink(symbol)" class="font-mono" data-action="open-symbol">
                  {{ symbol.name }}
                </RouterLink>
                <span class="text-sm text-text-muted">
                  · {{ KIND_LABELS[symbol.kind] ?? symbol.kind }} · L{{ symbolLines(symbol) }}</span
                >
              </li>
            </ul>
          </section>
          <StructureGraphLoader
            v-else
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

        <p v-else class="text-text-muted" data-message="no-edges">
          파일 사이 연결을 찾지 못했어요.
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
