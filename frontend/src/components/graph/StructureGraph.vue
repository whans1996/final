<script setup>
// SC-07 구조 탭의 인터랙티브 파일 의존 그래프 (docs/specs/U-1b-structure-graph-flow.md AC5~AC13).
// 배치는 utils/structureGraph.js(레이어 행, 위→아래). 노드를 고르면 직접 이어진 것만 진하게, 필터 줄로 레이어·연결 종류를 숨긴다.
// 휠은 페이지 스크롤에 두고 Ctrl·⌘ + 휠·핀치로만 확대한다. 끈 위치는 저장하지 않는다.
import { computed, nextTick, onScopeDispose, ref, unref, useId, watch } from 'vue'
import { MarkerType, VueFlow, useVueFlow } from '@vue-flow/core'
import { MiniMap } from '@vue-flow/minimap'
import { Background } from '@vue-flow/background'
import '@vue-flow/core/dist/style.css'
import '@vue-flow/minimap/dist/style.css'
import { Map as MapIcon, Maximize, Minus, Plus } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import StructureNode from '@/components/graph/StructureNode.vue'
import StructureNodePanel from '@/components/graph/StructureNodePanel.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { buildGraph, filterGraph, layerColorToken, neighborsOf } from '@/utils/structureGraph'
import { edgeTypeLabel } from '@/utils/structure'

const props = defineProps({
  // F-21a `GET /api/analyses/{id}/structure` 응답
  structure: { type: Object, required: true },
  // 코드를 열 수 있는 fileId 목록 (랜딩 샘플, LP-1 AC9). 패널에 그대로 넘긴다
  openableFileIds: { type: Array, default: null },
  // WP-5 AC6 흐름 겹치기 (utils/structureGraph.js flowOverlay). null이면 겹치지 않음
  overlay: { type: Object, default: null },
  // WP-5 AC17 코드 지도 확대 단계: 간선 없는 노드도 그리고(keepIsolated), 폴더 노드를 누르거나 노드를 더블클릭·+ 하면
  // enter(노드 data), - 면 up을 낸다(zoomable). 랜딩 샘플은 둘 다 끈다
  keepIsolated: { type: Boolean, default: false },
  zoomable: { type: Boolean, default: false },
  // 샘플 체험(UX-16): 고른 파일이 없으면 옆 패널(안내 한 줄뿐인 빈 상자)을 두지 않고 그래프 높이를 낮춘다
  compact: { type: Boolean, default: false },
})

const emit = defineEmits(['open-file', 'enter', 'up'])

// UC-4 M2: 미니맵 자리를 비우게 여백을 넉넉히
const FIT_PADDING = 0.25
// 전체 보기는 1배까지만 키운다. 노드가 2~3개면 최대 확대(2배)까지 커져 상자를 채웠다 (#382)
const FIT_MAX_ZOOM = 1
// UC-5 D10: 640px 미만에서 전체 맞추기를 이보다 작게 줄이지 않는다 (글자가 읽히게. 넘치면 끌어서 본다)
const NARROW_FIT_MIN_ZOOM = 0.6
// 노드가 이보다 적으면 그래프가 한눈에 보여 미니맵이 필요 없고, 오른쪽 아래 노드를 가린다 (#382)
// UC-4 M2: 노드가 적으면 미니맵이 가리기만 하므로 12개부터 작게 보인다
const MINIMAP_MIN_NODES = 12
const MINIMAP_WIDTH = 120
const MINIMAP_HEIGHT = 80
// UC-4 M1: 선·화살촉을 줄여 노드 글자를 덮지 않게. AU-1 AC21: 그래도 잘 안 보여 화살촉을 2배로
const EDGE_MARKER = 20
const MOTION_MS = 300
// StructureNode 버튼 크기 (w-[200px], 두 줄 글자 + py-1.5). 화면 밖 판정과 가운데 맞추기에 쓴다
const NODE_WIDTH = 200
const NODE_HEIGHT = 44

const flowId = `structure-graph-${useId()}`
const { fitView, zoomIn, zoomOut, setCenter, getViewport, dimensions } = useVueFlow(flowId)

const reducedMotion = useReducedMotion()
const duration = computed(() => (reducedMotion.value ? 0 : MOTION_MS))

// 640px 이상이고 노드가 MINIMAP_MIN_NODES개 이상일 때만 미니맵 (AC9, #382)
const wideQuery = typeof window !== 'undefined' ? window.matchMedia?.('(min-width: 640px)') : null
const wide = ref(Boolean(wideQuery?.matches))
const onWideChange = (event) => {
  wide.value = event.matches
}
wideQuery?.addEventListener?.('change', onWideChange)
onScopeDispose(() => wideQuery?.removeEventListener?.('change', onWideChange))

const base = computed(() => buildGraph(props.structure, { keepIsolated: props.keepIsolated }))
const layerChips = computed(() => {
  const seen = new Map()
  for (const n of base.value.nodes) {
    if (!seen.has(n.data.layer)) {
      seen.set(n.data.layer, {
        layer: n.data.layer,
        label: n.data.layerLabel,
        token: layerColorToken(n.data.layer),
      })
    }
  }
  // base.nodes는 fileId 순이라 레이어 순서는 레이어 행의 맨 위(y)로 맞춘다
  const topOf = new Map()
  for (const n of base.value.nodes) {
    topOf.set(n.data.layer, Math.min(topOf.get(n.data.layer) ?? Infinity, n.position.y))
  }
  return [...seen.values()].sort((a, b) => topOf.get(a.layer) - topOf.get(b.layer))
})
const canMinimap = computed(() => wide.value && base.value.nodes.length >= MINIMAP_MIN_NODES)
// AU-1 AC21: 미니맵은 기본으로 접고(노드를 가리지 않게) 단추로 펼친다. 펼치면 조절 단추와 겹치지 않는 왼쪽 아래에 둔다
const minimapOpen = ref(false)
const showMinimap = computed(() => canMinimap.value && minimapOpen.value)
const hasApi = computed(() => base.value.edges.some((e) => e.kind === 'api'))

const hiddenLayers = ref(new Set())
const hiddenKinds = ref(new Set())
// AU-1 AC24: 연결 종류를 모두 끄면 "모두 보기"로 한 번에 되돌린다
const allKindsHidden = computed(
  () => hiddenKinds.value.has('code') && (!hasApi.value || hiddenKinds.value.has('api')),
)
const visible = computed(() =>
  filterGraph(base.value, { hiddenLayers: hiddenLayers.value, hiddenKinds: hiddenKinds.value }),
)

function toggled(set, value) {
  const next = new Set(set)
  if (next.has(value)) next.delete(value)
  else next.add(value)
  return next
}

function toggleLayer(layer) {
  hiddenLayers.value = toggled(hiddenLayers.value, layer)
}

function toggleKind(kind) {
  hiddenKinds.value = toggled(hiddenKinds.value, kind)
}

function resetFilters() {
  hiddenLayers.value = new Set()
  hiddenKinds.value = new Set()
}

// 선택 (AC6)
const selectedId = ref(null)
const highlight = computed(() =>
  selectedId.value ? neighborsOf(visible.value, selectedId.value) : null,
)
const selectedNode = computed(
  () => visible.value.nodes.find((n) => n.id === selectedId.value)?.data ?? null,
)
const counts = computed(() => {
  const id = selectedId.value
  const out = new Set()
  const inc = new Set()
  // UC-4 M3: 확대 단계의 파일은 분석 전체 연결(폴더 밖 포함)로 센다 ("0개" 오류)
  const links = selectedNode.value?.links
  if (links) {
    for (const l of links) (l.direction === 'out' ? out : inc).add(l.otherFileId)
    return { outgoing: out.size, incoming: inc.size }
  }
  for (const e of visible.value.edges) {
    if (e.source === id && e.target !== id) out.add(e.target)
    if (e.target === id && e.source !== id) inc.add(e.source)
  }
  return { outgoing: out.size, incoming: inc.size }
})
// WP-5 AC7 패널의 "■ 코드로 확인": 고른 파일과 이어진 간선 (상대 파일·종류·근거 줄). 줄은 간선을 부르는 쪽(from) 파일의 줄이다
const evidence = computed(() => {
  const id = selectedId.value
  if (!id) return []
  const links = selectedNode.value?.links
  if (links) {
    return links.map((l, index) => ({
      id: `l${index}`,
      direction: l.direction,
      otherName: l.otherName,
      typeLabel: edgeTypeLabel(l.type),
      fileId: l.fromFileId,
      line: l.line,
    }))
  }
  const byId = new Map(base.value.nodes.map((n) => [n.id, n.data]))
  return visible.value.edges
    .filter((e) => (e.source === id || e.target === id) && e.source !== e.target)
    .map((e) => {
      const other = byId.get(e.source === id ? e.target : e.source)
      return {
        id: e.id,
        direction: e.source === id ? 'out' : 'in',
        otherName: other?.name ?? '',
        typeLabel: edgeTypeLabel(e.data.type),
        fileId: byId.get(e.source)?.fileId ?? null,
        line: e.data.line ?? null,
      }
    })
})

// 끈 위치 (AC8). 끌기가 끝난 직후의 click은 선택으로 치지 않는다
const dragged = ref({})
const moved = computed(() => Object.keys(dragged.value).length > 0)
let suppressClick = false
// 처음 그릴 때만 전체 보기 (필터로 노드를 다시 켤 때도 nodesInitialized가 다시 온다)
let initialFitDone = false

watch(base, () => {
  dragged.value = {}
  initialFitDone = false
  selectedId.value = null
})
watch(visible, (graph) => {
  if (selectedId.value && !graph.nodes.some((n) => n.id === selectedId.value)) {
    selectedId.value = null
  }
})

function select(id) {
  if (suppressClick) return
  const data = base.value.nodes.find((n) => n.id === id)?.data
  if (props.zoomable && data?.kind === 'folder') {
    emit('enter', data)
    return
  }
  const picking = selectedId.value !== id
  selectedId.value = picking ? id : null
  // UX-7 AC43: 폴더로 보기에서 파일은 한 번 눌러도 옆 패널(설명·연결·코드)이 열린다 (더블클릭을 몰라도 된다)
  if (props.zoomable && picking && data?.kind === 'file') emit('enter', data)
}

// WP-5 AC17 한 단계 안으로 (폴더 → 그 안, 파일 → 메서드 목록)
function enter(id) {
  if (!props.zoomable) return
  const data = base.value.nodes.find((n) => n.id === id)?.data
  if (data) emit('enter', data)
}

function up() {
  if (props.zoomable) emit('up')
}

function clearSelection() {
  selectedId.value = null
}

function onDragStart() {
  suppressClick = true
}

function onDragStop({ nodes }) {
  const next = { ...dragged.value }
  for (const n of nodes ?? []) next[n.id] = { x: n.position.x, y: n.position.y }
  dragged.value = next
  // 끌기 뒤 따라오는 click 한 번을 흘려보낸 다음 다시 받는다
  setTimeout(() => {
    suppressClick = false
  }, 0)
}

async function resetLayout() {
  dragged.value = {}
  await nextTick()
  fitAll()
}

function fitAll() {
  fitView({
    padding: FIT_PADDING,
    maxZoom: FIT_MAX_ZOOM,
    ...(wide.value ? {} : { minZoom: NARROW_FIT_MIN_ZOOM }),
    duration: duration.value,
  })
}

function onNodesInitialized() {
  if (initialFitDone) return
  initialFitDone = true
  fitAll()
}

// 화면 밖 노드로 Tab하면 가운데로 옮긴다 (Vue Flow 1.48에는 노드 포커스 자동 이동이 없다)
function onNodeFocus(id) {
  const node = flowNodes.value.find((n) => n.id === id)
  if (!node) return
  const { x, y, zoom } = getViewport()
  const { width, height } = unref(dimensions) ?? {}
  if (!width || !height) return
  const left = node.position.x * zoom + x
  const top = node.position.y * zoom + y
  const inside =
    left >= 0 && top >= 0 && left + NODE_WIDTH * zoom <= width && top + NODE_HEIGHT * zoom <= height
  if (inside) return
  setCenter(node.position.x + NODE_WIDTH / 2, node.position.y + NODE_HEIGHT / 2, {
    zoom,
    duration: duration.value,
  })
}

// 포커스된 버튼을 보이려고 브라우저가 overflow: hidden 상자를 직접 스크롤하면 d3-zoom 좌표와 어긋난다. 늘 0으로 둔다
function resetScroll(event) {
  const el = event.target
  if (!(el instanceof Element)) return
  if (el.scrollTop !== 0) el.scrollTop = 0
  if (el.scrollLeft !== 0) el.scrollLeft = 0
}

// Tab 순서 = 화면 배치(AC2 위에서 아래 → 왼쪽에서 오른쪽). 끈 위치가 아니라 처음 배치로 정해 끌어도 순서가 그대로다
const orderedNodes = computed(() =>
  [...visible.value.nodes].sort(
    (a, b) => a.position.y - b.position.y || a.position.x - b.position.x,
  ),
)
const nameOf = computed(() => new Map(base.value.nodes.map((n) => [n.id, n.data.name])))

// WP-5 AC6: 겹친 흐름의 단계 번호 (node id → [no])와 그래프에 있는 선로
const overlaySteps = computed(() => {
  const map = new Map()
  for (const [fileId, nos] of props.overlay?.steps ?? []) map.set(`f${fileId}`, nos)
  return map
})
const railEdges = computed(() => {
  if (!props.overlay) return []
  const shown = new Set(visible.value.nodes.map((n) => n.id))
  return props.overlay.rails
    .filter((r) => shown.has(`f${r.from}`) && shown.has(`f${r.to}`))
    .map((r) => {
      const code = r.grade === 'CODE'
      return {
        id: `rail-${r.no}`,
        source: `f${r.from}`,
        target: `f${r.to}`,
        type: 'default',
        animated: false,
        selectable: false,
        focusable: false,
        updatable: false,
        ariaLabel: `${nameOf.value.get(`f${r.from}`)} → ${nameOf.value.get(`f${r.to}`)} (흐름 ${r.no}단계, ${code ? '코드로 확인' : 'AI 해석'})`,
        markerEnd: {
          type: MarkerType.ArrowClosed,
          color: 'var(--color-text)',
          width: 18,
          height: 18,
        },
        class: ['structure-rail', code ? 'is-code' : 'is-ai'].join(' '),
        data: { rail: true, grade: r.grade, no: r.no },
      }
    })
})

const flowNodes = computed(() =>
  orderedNodes.value.map((n) => ({
    id: n.id,
    type: 'structure',
    position: dragged.value[n.id] ?? n.position,
    connectable: false,
    selectable: false,
    focusable: false,
    data: {
      ...n.data,
      colorToken: layerColorToken(n.data.layer),
      selected: n.id === selectedId.value,
      steps: overlaySteps.value.get(n.id) ?? [],
      // 고른 파일이 있으면 그 이웃, 흐름을 겹쳤으면 흐름에 든 파일만 진하게 (흐린 노드도 누를 수 있다)
      dimmed: highlight.value
        ? !highlight.value.nodeIds.has(n.id)
        : props.overlay
          ? !overlaySteps.value.has(n.id)
          : false,
      animate: !reducedMotion.value,
      // WP-5 AC17: 확대 화면에서만 노드가 +·−를 받는다 (랜딩 샘플은 키를 막지 않는다)
      zoomable: props.zoomable,
    },
  })),
)

// UC-4 M1: 양방향 연결(A→B·B→A)은 한쪽을 꺾인 선으로 그려 겹치지 않게 한다
const reversePairs = computed(() => {
  const keys = new Set(visible.value.edges.map((e) => `${e.source}>${e.target}`))
  return new Set(
    visible.value.edges
      .filter((e) => keys.has(`${e.target}>${e.source}`) && e.source > e.target)
      .map((e) => e.id),
  )
})

// UC-4 M1: 선이 노드 위로 되돌아 휘지 않게 놓인 자리를 보고 붙일 연결점을 고른다 (StructureNode의 Handle id)
// - 아래 줄로 가는 선: 아래 → 위 (기본)
// - 같은 줄: 옆 → 옆 (곧은 가로선). 양방향 쌍의 뒤쪽은 아래 → 아래 U자
// - 위 줄로 되돌아가는 선: 오른쪽 → 오른쪽 꺾인 선 (노드 옆으로 돈다)
const posOf = computed(() => new Map(visible.value.nodes.map((n) => [n.id, n.position])))
/** 같은 줄 두 노드 사이(가로 범위)에 다른 노드가 있는가 */
function between(e, from, to) {
  const left = Math.min(from.x, to.x) + NODE_WIDTH
  const right = Math.max(from.x, to.x)
  return visible.value.nodes.some((n) => {
    if (n.id === e.source || n.id === e.target) return false
    const p = dragged.value[n.id] ?? n.position
    return Math.abs(p.y - from.y) < NODE_HEIGHT && p.x < right && p.x + NODE_WIDTH > left
  })
}
function routeOf(e) {
  const from = dragged.value[e.source] ?? posOf.value.get(e.source)
  const to = dragged.value[e.target] ?? posOf.value.get(e.target)
  const reverse = reversePairs.value.has(e.id)
  if (!from || !to) return { type: reverse ? 'smoothstep' : 'default' }
  const dy = to.y - from.y
  if (Math.abs(dy) < NODE_HEIGHT / 2) {
    // 양방향 쌍의 뒤쪽이거나 사이에 다른 노드가 있으면 가로선이 겹치거나 그 노드를 뚫으므로 아래로 돈다 (Codex #497)
    if (reverse || between(e, from, to)) return { type: 'smoothstep', targetHandle: 'tb' }
    return to.x >= from.x
      ? { type: 'default', sourceHandle: 'sr', targetHandle: 'tl' }
      : { type: 'default', sourceHandle: 'sl', targetHandle: 'tr' }
  }
  if (dy < 0) return { type: 'smoothstep', sourceHandle: 'sr', targetHandle: 'tr' }
  return { type: reverse ? 'smoothstep' : 'default' }
}

const flowEdges = computed(() => [
  // UC-4 M1: 자기 자신을 가리키는 연결(루프)은 노드를 덮기만 하므로 그리지 않는다 (패널 목록에서도 뺀다)
  ...visible.value.edges
    .filter((e) => e.source !== e.target)
    .map((e) => {
      const active = highlight.value?.edgeIds.has(e.id) ?? false
      const dimmed = highlight.value ? !active : false
      const api = e.kind === 'api'
      // 이슈463: 간선 종류는 색·HTTP 라벨로, 확인 등급(코드 확정 실선 / AI 점선)은 선 모양으로만 나눈다
      const color = active
        ? 'var(--color-primary)'
        : api
          ? 'var(--color-accent)'
          : 'var(--color-text-muted)'
      // WP-5 AC17 폴더 사이 선은 합친 파일 간선 수만큼 굵게 (1개면 지금 그대로)
      const count = e.data.count ?? 1
      return {
        id: e.id,
        source: e.source,
        target: e.target,
        ...routeOf(e),
        pathOptions: { offset: 24, borderRadius: 8 },
        animated: false,
        selectable: false,
        focusable: false,
        updatable: false,
        ariaLabel: `${nameOf.value.get(e.source)} → ${nameOf.value.get(e.target)} (${api ? 'API 호출' : '코드 참조'}${count > 1 ? `, ${count}개` : ''})`,
        label: count > 1 ? `${api ? 'HTTP ' : ''}${count}` : api ? 'HTTP' : undefined,
        style: count > 1 ? { strokeWidth: Math.min(4, 1 + Math.log2(count)) } : undefined,
        labelStyle: { fill: 'var(--color-text-muted)', fontSize: '11px' },
        labelBgStyle: { fill: 'var(--color-surface)' },
        // 이슈463: API 호출은 열린 화살촉(+ HTTP 라벨)으로 코드 참조(닫힌 화살촉)와 모양으로도 나눈다 (노드를 골라 둘 다 진해져도 구분)
        markerEnd: {
          type: api ? MarkerType.Arrow : MarkerType.ArrowClosed,
          color,
          width: EDGE_MARKER,
          height: EDGE_MARKER,
        },
        class: [
          'structure-edge',
          api ? 'is-api' : 'is-code',
          active ? 'is-active' : '',
          dimmed ? 'is-dimmed' : '',
          reducedMotion.value ? '' : 'is-animated',
        ]
          .filter(Boolean)
          .join(' '),
        data: { ...e.data, kind: e.kind, dimmed },
      }
    }),
  ...railEdges.value,
])

const groupLabel = computed(
  () =>
    `파일 의존 그래프 (노드 ${visible.value.nodes.length}개, 연결 ${visible.value.edges.length}개)`,
)

function minimapClass(node) {
  return `structure-minimap-node layer-${node.data?.colorToken ?? 'text-muted'}`
}

const chipBase =
  'inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-semibold focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary'
// AU-1 AC24: 켜짐은 실선 테두리·채움, 꺼짐은 점선 테두리·취소선이라 색이 아니어도 구분된다
function chipClass(on) {
  return [
    chipBase,
    on
      ? 'border-primary bg-primary-soft text-text'
      : 'border-dashed border-border bg-surface text-text-muted line-through',
  ]
}
// WP-5 AC22: 640px 미만에서 고른 노드 패널은 화면 아래 시트로 연다 (그래프를 밀어내지 않게). 코드 지도 탭(zoomable)만:
// 랜딩 샘플은 "이 파일 코드 보기"가 그래프 아래 코드를 바꾸므로 시트가 가리지 않게 그대로 그래프 밑에 둔다.
// 회원 하단 탭(AppBottomTabs z-30) 위에 올라와야 버튼을 누를 수 있다 (BasePopover 시트처럼 탭 위, 대화상자 z-50 아래)
const sheetClass =
  'fixed inset-x-0 bottom-0 z-40 max-h-[60vh] overflow-y-auto rounded-b-none shadow-2'
const controlClass =
  'inline-flex size-8 items-center justify-center rounded-md border border-border bg-surface text-text shadow-1 hover:bg-surface-raised focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary'
</script>

<template>
  <div class="flex flex-col gap-3" data-role="structure-graph">
    <div class="flex flex-wrap items-center gap-2" role="group" aria-label="그래프 필터">
      <button
        v-for="chip in layerChips"
        :key="chip.layer"
        type="button"
        :class="chipClass(!hiddenLayers.has(chip.layer))"
        :aria-pressed="hiddenLayers.has(chip.layer) ? 'false' : 'true'"
        :data-layer-chip="chip.layer"
        @click="toggleLayer(chip.layer)"
      >
        <span
          class="size-2 rounded-full"
          :style="{ backgroundColor: `var(--color-${chip.token})` }"
          aria-hidden="true"
        />
        {{ chip.label }}
      </button>
      <span class="mx-1 h-4 w-px bg-border" aria-hidden="true" />
      <button
        type="button"
        :class="chipClass(!hiddenKinds.has('code'))"
        :aria-pressed="hiddenKinds.has('code') ? 'false' : 'true'"
        data-kind-toggle="code"
        @click="toggleKind('code')"
      >
        코드 참조
      </button>
      <button
        v-if="hasApi"
        type="button"
        :class="chipClass(!hiddenKinds.has('api'))"
        :aria-pressed="hiddenKinds.has('api') ? 'false' : 'true'"
        data-kind-toggle="api"
        @click="toggleKind('api')"
      >
        API 호출
      </button>
      <BaseButton
        v-if="allKindsHidden"
        variant="secondary"
        size="sm"
        data-action="show-all-kinds"
        @click="hiddenKinds = new Set()"
      >
        모두 보기
      </BaseButton>
      <BaseButton
        v-if="moved"
        variant="secondary"
        size="sm"
        class="ms-auto"
        data-action="reset-layout"
        @click="resetLayout"
      >
        배치 되돌리기
      </BaseButton>
    </div>

    <div class="flex flex-col gap-3 lg:flex-row">
      <!-- UC-4 M11: 640px 미만은 화면 높이의 60%(최소 320px), 그 이상은 560px -->
      <div
        class="structure-graph-box relative h-[60vh] min-h-80 min-w-0 overflow-hidden rounded-md border border-border bg-bg lg:flex-1"
        :class="compact ? 'sm:h-[420px]' : 'sm:h-[560px]'"
        role="group"
        :aria-label="groupLabel"
        data-role="graph-box"
        @keydown.esc="clearSelection"
        @scroll.capture="resetScroll"
      >
        <VueFlow
          :id="flowId"
          :nodes="flowNodes"
          :edges="flowEdges"
          :min-zoom="0.2"
          :max-zoom="2"
          :zoom-on-scroll="false"
          :zoom-on-pinch="true"
          :zoom-on-double-click="false"
          :pan-on-scroll="false"
          :pan-on-drag="true"
          :pan-activation-key-code="null"
          :zoom-activation-key-code="['Meta', 'Control']"
          :nodes-draggable="true"
          :nodes-connectable="false"
          :elements-selectable="false"
          :nodes-focusable="false"
          :edges-focusable="false"
          :delete-key-code="null"
          :selection-key-code="null"
          :multi-selection-key-code="null"
          :disable-keyboard-a11y="true"
          @pane-click="clearSelection"
          @node-drag-start="onDragStart"
          @node-drag-stop="onDragStop"
          @nodes-initialized="onNodesInitialized"
        >
          <template #node-structure="nodeProps">
            <StructureNode
              :id="nodeProps.id"
              :data="nodeProps.data"
              @select="select"
              @focus="onNodeFocus"
              @enter="enter"
              @up="up"
            />
          </template>
          <Background variant="dots" :gap="20" :size="1" />
          <MiniMap
            v-if="showMinimap"
            position="bottom-left"
            pannable
            zoomable
            aria-label="미니맵"
            :node-class-name="minimapClass"
            :width="MINIMAP_WIDTH"
            :height="MINIMAP_HEIGHT"
          />
        </VueFlow>

        <div class="absolute right-2 bottom-2 z-10 flex flex-col gap-1" data-role="controls">
          <button
            type="button"
            :class="controlClass"
            aria-label="확대"
            title="확대"
            data-action="zoom-in"
            @click="zoomIn({ duration })"
          >
            <Plus class="size-4" aria-hidden="true" />
          </button>
          <button
            type="button"
            :class="controlClass"
            aria-label="축소"
            title="축소"
            data-action="zoom-out"
            @click="zoomOut({ duration })"
          >
            <Minus class="size-4" aria-hidden="true" />
          </button>
          <button
            type="button"
            :class="controlClass"
            aria-label="전체 보기"
            title="전체 보기"
            data-action="fit-view"
            @click="fitAll"
          >
            <Maximize class="size-4" aria-hidden="true" />
          </button>
          <button
            v-if="canMinimap"
            type="button"
            :class="controlClass"
            :aria-label="minimapOpen ? '미니맵 접기' : '미니맵 펼치기'"
            :title="minimapOpen ? '미니맵 접기' : '미니맵 펼치기'"
            :aria-pressed="minimapOpen ? 'true' : 'false'"
            data-action="toggle-minimap"
            @click="minimapOpen = !minimapOpen"
          >
            <MapIcon class="size-4" aria-hidden="true" />
          </button>
        </div>

        <div
          v-if="visible.edges.length === 0 && base.edges.length > 0"
          class="absolute inset-x-0 top-4 z-10 mx-auto flex w-fit flex-col items-center gap-2 rounded-md border border-border bg-surface px-4 py-3 text-sm shadow-2"
          data-message="filter-empty"
        >
          <p class="m-0">선택한 조건에 맞는 연결이 없어요.</p>
          <BaseButton
            variant="secondary"
            size="sm"
            data-action="reset-filters"
            @click="resetFilters"
          >
            필터 초기화
          </BaseButton>
        </div>
      </div>

      <StructureNodePanel
        v-if="!compact || selectedNode"
        class="lg:w-72 lg:shrink-0"
        :class="selectedNode && !wide && zoomable ? sheetClass : ''"
        :node="selectedNode"
        :zoomable="zoomable"
        :outgoing="counts.outgoing"
        :incoming="counts.incoming"
        :evidence="evidence"
        :openable-file-ids="openableFileIds"
        @clear="clearSelection"
        @open-file="emit('open-file', $event)"
        @enter="emit('enter', $event)"
      >
        <!-- WP-5 AC29·AC31: 화면(코드 지도 탭)이 준 노드 동작을 패널에 넘긴다 -->
        <template v-if="$slots['node-actions']" #actions="slotProps">
          <slot name="node-actions" v-bind="slotProps" />
        </template>
      </StructureNodePanel>
    </div>
  </div>
</template>

<style scoped>
/* Vue Flow 기본 CSS를 토큰 색으로 덮는다 (frontend/CLAUDE.md 예외: 토큰으로 안 되는 그래프 라이브러리 스타일) */
.structure-graph-box :deep(.vue-flow__node-structure) {
  padding: 0;
  border: 0;
  background: transparent;
}

.structure-graph-box :deep(.structure-edge .vue-flow__edge-path) {
  stroke: var(--color-text-muted);
  /* AU-1 AC21: 라이트·다크 모두 배경과 3:1 이상인 text-muted, 2px */
  stroke-width: 2;
}

/* 이슈463: 코드로 확정한 HTTP 간선은 실선 + 강조색 (점선은 AI 해석 선로에만 쓴다) */
.structure-graph-box :deep(.structure-edge.is-api .vue-flow__edge-path) {
  stroke: var(--color-accent);
}

.structure-graph-box :deep(.structure-edge.is-active .vue-flow__edge-path) {
  stroke: var(--color-primary);
  stroke-width: 3;
}

.structure-graph-box :deep(.structure-edge.is-dimmed) {
  opacity: 0.4;
}

.structure-graph-box :deep(.structure-edge.is-animated) {
  transition: opacity 300ms ease;
}

/* WP-5 AC6 흐름 선로: 진한 잉크 선. 코드로 확인(CODE)은 실선, AI 해석은 점선 (색이 아니라 선 모양으로 구분) */
.structure-graph-box :deep(.structure-rail .vue-flow__edge-path) {
  stroke: var(--color-text);
  stroke-width: 4;
}

.structure-graph-box :deep(.structure-rail.is-ai .vue-flow__edge-path) {
  stroke-dasharray: 8 6;
}

.structure-graph-box :deep(.vue-flow__background circle) {
  fill: var(--color-border);
}

.structure-graph-box :deep(.vue-flow__edge-text) {
  fill: var(--color-text-muted);
}

.structure-graph-box :deep(.vue-flow__minimap) {
  background: var(--color-surface-raised);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md, 0.5rem);
}

.structure-graph-box :deep(.vue-flow__minimap-mask) {
  fill: var(--color-bg);
  fill-opacity: 0.6;
}

.structure-graph-box :deep(.structure-minimap-node) {
  fill: var(--color-text-muted);
}
.structure-graph-box :deep(.structure-minimap-node.layer-primary) {
  fill: var(--color-primary);
}
.structure-graph-box :deep(.structure-minimap-node.layer-border) {
  fill: var(--color-border);
}
.structure-graph-box :deep(.structure-minimap-node.layer-warning) {
  fill: var(--color-warning);
}
.structure-graph-box :deep(.structure-minimap-node.layer-success) {
  fill: var(--color-success);
}
.structure-graph-box :deep(.structure-minimap-node.layer-info) {
  fill: var(--color-info);
}
.structure-graph-box :deep(.structure-minimap-node.layer-highlight) {
  fill: var(--color-highlight);
}
.structure-graph-box :deep(.structure-minimap-node.layer-danger) {
  fill: var(--color-danger);
}
</style>
