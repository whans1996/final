// 구조 그래프 → Vue Flow 노드·간선 (docs/specs/U-1b-structure-graph-flow.md AC1~AC4). 순수 함수만 둔다.
// 간선 정리 규칙은 F-21a AC14와 같다 (mermaid 그림은 이슈 468에서 지웠다). 배치는 레이어 행(위→아래) + 무게중심 한 번(dagre·elk 없음).
import { LAYER_ORDER, layerLabel } from '@/utils/layers'

// 같은 줄 노드 간격(노드 폭 200 + 40), 한 레이어 안 줄 간격, 레이어 사이 간격, 한 줄 최대 노드 수
export const NODE_GAP = 240
export const ROW_GAP = 72
export const LAYER_GAP = 140
export const ROW_SIZE = 3

/**
 * 레이어 → 색 토큰 이름 (`var(--color-{token})`·`bg-{token}`). 모르는 레이어는 `other`.
 * v2(UV-1)는 primary·accent가 같은 잉크라 service는 회색(text-muted), 가장 덜 중요한 other는 선 색(border)으로 나눈다.
 */
export const LAYER_COLOR_TOKENS = {
  controller: 'primary',
  service: 'text-muted',
  mapper: 'warning',
  vue: 'success',
  js: 'info',
  config: 'highlight',
  domain: 'danger',
  other: 'border',
}

export function layerColorToken(layer) {
  return LAYER_COLOR_TOKENS[layer] ?? LAYER_COLOR_TOKENS.other
}

const nodeId = (fileId) => `f${fileId}`

function edgeKind(type) {
  return type === 'HTTP' ? 'api' : 'code'
}

function compareLayers(a, b) {
  const ra = LAYER_ORDER.indexOf(a)
  const rb = LAYER_ORDER.indexOf(b)
  const ka = ra === -1 ? LAYER_ORDER.length : ra
  const kb = rb === -1 ? LAYER_ORDER.length : rb
  if (ka !== kb) return ka - kb
  return a < b ? -1 : a > b ? 1 : 0
}

/**
 * AC2 레이어 행 배치. 노드가 있는 레이어만 LAYER_ORDER 순으로 위에서 아래로 놓고, 한 레이어 안은 왼쪽부터
 * ROW_SIZE개씩 줄을 채운다(넘치면 그 레이어 안 다음 줄). 순서는 첫 레이어는 fileId 순,
 * 다음 레이어는 앞의 모든 레이어에서 이어진 노드 순번 평균(무게중심) 순(같으면 fileId),
 * 앞 레이어와 이어지지 않은 노드는 맨 뒤에 fileId 순으로 둔다. 새 그래프를 돌려준다.
 */
export function layoutGraph(graph) {
  const columns = new Map()
  for (const n of graph.nodes) {
    // UC-4 M6: 폴더 노드는 안에 든 파일의 주된 레이어(layoutLayer) 줄에 놓는다
    const row = n.data.layoutLayer ?? n.data.layer
    if (!columns.has(row)) columns.set(row, [])
    columns.get(row).push(n)
  }
  const adjacent = new Map(graph.nodes.map((n) => [n.id, new Set()]))
  for (const e of graph.edges) {
    adjacent.get(e.source)?.add(e.target)
    adjacent.get(e.target)?.add(e.source)
  }

  const rankOf = new Map()
  const positions = new Map()
  const layers = [...columns.keys()].sort(compareLayers)
  let top = 0
  layers.forEach((layer, index) => {
    const byFileId = [...columns.get(layer)].sort((a, b) => a.data.fileId - b.data.fileId)
    const linked = []
    const unlinked = []
    for (const n of byFileId) {
      const rows = [...adjacent.get(n.id)]
        .filter((id) => rankOf.has(id))
        .map((id) => rankOf.get(id))
      if (rows.length === 0) unlinked.push(n)
      else linked.push({ n, center: rows.reduce((sum, r) => sum + r, 0) / rows.length })
    }
    // sort는 안정 정렬이라 무게중심이 같으면 fileId 순이 남는다
    linked.sort((a, b) => a.center - b.center)
    const ordered = index === 0 ? byFileId : [...linked.map((item) => item.n), ...unlinked]
    ordered.forEach((n, rank) =>
      positions.set(n.id, {
        x: (rank % ROW_SIZE) * NODE_GAP,
        y: top + Math.floor(rank / ROW_SIZE) * ROW_GAP,
      }),
    )
    top += Math.floor((ordered.length - 1) / ROW_SIZE) * ROW_GAP + LAYER_GAP
    // 같은 레이어의 순번은 이 레이어가 끝난 뒤에 공개한다 (같은 레이어 이웃은 무게중심에 넣지 않는다)
    ordered.forEach((n, rank) => rankOf.set(n.id, rank))
  })

  return {
    nodes: graph.nodes.map((n) => ({ ...n, position: positions.get(n.id) })),
    edges: graph.edges,
  }
}

/**
 * AC1 F-21a 응답 `{ nodes, edges }` → `{ nodes, edges }` (Vue Flow 모양, AC2 위치 포함).
 * 양 끝이 없는 간선은 버리고 같은 (from, to, type)은 처음 것만 두며, 간선이 있는 파일만 노드로 만든다.
 * WP-5 AC17: keepIsolated면 간선 없는 노드도 둔다(코드 지도 확대 단계). 폴더 노드(utils/structureZoom.js)의
 * kind·fileCount·selectedCount·folder와 선별 밖 여부(unselected), 합친 선의 count를 data에 싣는다.
 */
export function buildGraph({ nodes = [], edges = [] } = {}, { keepIsolated = false } = {}) {
  const files = new Map(nodes.map((n) => [n.fileId, n]))
  const kept = new Map()
  for (const e of edges) {
    if (!files.has(e.from) || !files.has(e.to)) continue
    const id = `e${e.from}-${e.to}-${e.type}`
    if (kept.has(id)) continue
    kept.set(id, {
      id,
      source: nodeId(e.from),
      target: nodeId(e.to),
      kind: edgeKind(e.type),
      data: { type: e.type, line: e.line, count: e.count ?? 1 },
    })
  }
  const linked = new Set([...kept.values()].flatMap((e) => [e.source, e.target]))
  const graphNodes = [...files.values()]
    .filter((n) => keepIsolated || linked.has(nodeId(n.fileId)))
    .sort((a, b) => a.fileId - b.fileId)
    .map((n) => ({
      id: nodeId(n.fileId),
      data: {
        fileId: n.fileId,
        name: n.name,
        path: n.path,
        layer: n.layer,
        layerLabel: n.layerLabel ?? layerLabel(n.layer),
        role: n.role ?? null,
        // WP-5 AC4·AC7: 파일 설명 요약 (없으면 null, 랜딩 sample.json에는 없다)
        summary: n.summary ?? null,
        // WP-5 AC15·AC17: 선별 밖 파일·폴더 노드 (data.selected는 그래프에서 고른 노드 표시라 이름을 달리 한다)
        unselected: n.selected === false,
        kind: n.kind ?? 'file',
        folder: n.folder ?? null,
        fileCount: n.fileCount ?? null,
        selectedCount: n.selectedCount ?? null,
        // UC-4 M6 배치용 레이어(폴더), M3 분석 전체 연결(확대 단계의 파일)
        layoutLayer: n.layoutLayer ?? null,
        links: n.links ?? null,
      },
    }))
  return layoutGraph({ nodes: graphNodes, edges: [...kept.values()] })
}

/** AC3 그 노드와, 간선 하나로 이어진 노드(들어오는·나가는 쪽 모두)와 그 간선들. 없는 id면 빈 집합. */
export function neighborsOf(graph, id) {
  const nodeIds = new Set()
  const edgeIds = new Set()
  if (!graph.nodes.some((n) => n.id === id)) return { nodeIds, edgeIds }
  nodeIds.add(id)
  for (const e of graph.edges) {
    if (e.source !== id && e.target !== id) continue
    edgeIds.add(e.id)
    nodeIds.add(e.source)
    nodeIds.add(e.target)
  }
  return { nodeIds, edgeIds }
}

/**
 * AC4 숨긴 레이어의 노드와 그 노드에 닿은 간선, 숨긴 종류(`code`·`api`)의 간선을 뺀다.
 * 남은 노드는 위치를 그대로 둔다(필터를 바꿀 때 노드가 뛰지 않게). 원래 그래프는 바꾸지 않는다.
 */
export function filterGraph(graph, { hiddenLayers = [], hiddenKinds = [] } = {}) {
  const layers = new Set(hiddenLayers)
  const kinds = new Set(hiddenKinds)
  const nodes = graph.nodes.filter((n) => !layers.has(n.data.layer))
  const visible = new Set(nodes.map((n) => n.id))
  const edges = graph.edges.filter(
    (e) => !kinds.has(e.kind) && visible.has(e.source) && visible.has(e.target),
  )
  return { nodes, edges }
}

/**
 * WP-5 AC6 흐름 겹치기. 흐름 단계(fileId 있는 것)를 파일별 단계 번호와, 이어진 두 단계 사이 선로로 바꾼다.
 * 선로 등급은 뒤 단계의 grade(앞 단계와 이어졌는지까지 본 판정, BE AC2)를 따른다. 같은 파일에 머무는 단계는 선로가 없다.
 * 그래프에 없는 파일(연결 없는 파일)은 그리는 쪽이 건너뛴다.
 * @param {{ steps?: Array<{ no: number, fileId: number|null, grade?: string }> } | null} flow
 * @returns {{ steps: Map<number, number[]>, rails: Array<{ from: number, to: number, grade: 'CODE'|'AI', no: number }> } | null}
 */
export function flowOverlay(flow) {
  if (!flow || !Array.isArray(flow.steps)) return null
  const steps = new Map()
  const rails = []
  let previous = null
  for (const step of flow.steps) {
    if (step.fileId == null) {
      previous = null
      continue
    }
    if (!steps.has(step.fileId)) steps.set(step.fileId, [])
    steps.get(step.fileId).push(step.no)
    if (previous != null && previous !== step.fileId) {
      rails.push({
        from: previous,
        to: step.fileId,
        grade: step.grade === 'CODE' ? 'CODE' : 'AI',
        no: step.no,
      })
    }
    previous = step.fileId
  }
  return { steps, rails }
}

/** WP-5 AC7 설명 요약의 앞 n문장 (마침표·물음표·느낌표·줄바꿈 기준). 없으면 빈 문자열. */
export function firstSentences(text, n = 3) {
  if (typeof text !== 'string') return ''
  const parts = text.trim().match(/[^.!?\n]+(?:[.!?]+|\n|$)/g) ?? []
  return parts
    .map((p) => p.trim())
    .filter(Boolean)
    .slice(0, n)
    .join(' ')
}
