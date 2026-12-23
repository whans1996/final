// AU-1 C2 코드 지도 순수 함수: 공부용 지도 배치(AC19), 지도 안내 한 줄(AC22), 끝 쪽 이름 줄이기(AC20).
// UX-3: 선 얽힘 줄이기 — 열 안 순서를 교차가 적게 고르고(studyLayout), 선 끝을 노드 옆면에 나눠 찍고
// 여러 열을 건너거나 거꾸로 가는 선은 노드 사이 줄 틈으로 돌려 그린다(studyEdges).

/** 공부용 지도의 층 순서: 화면 → 컨트롤러 → 서비스 → 매퍼·DB → 설정 (AC19). 나머지는 그 뒤 */
export const STUDY_LAYERS = [
  'vue',
  'js',
  'controller',
  'service',
  'mapper',
  'domain',
  'config',
  'other',
]

// UX-3: 열 사이 틈 32px → 64px. 선이 모두 이 틈을 지나므로 좁으면 서로 겹쳐 얽혀 보였다
const COLUMN_WIDTH = 258
const ROW_HEIGHT = 84
export const STUDY_NODE = { width: 200, height: 58 }
const COLUMN_GAP = COLUMN_WIDTH - STUDY_NODE.width
const ROW_GAP = ROW_HEIGHT - STUDY_NODE.height

function layerRank(layer) {
  const i = STUDY_LAYERS.indexOf(layer)
  return i === -1 ? STUDY_LAYERS.length : i
}

/**
 * 선별 파일을 최대 max개(기본 15) 골라 층 순서 열로 놓는다 (AC19). 연결이 많은 파일을 먼저 고르고,
 * 열 안 순서는 선 교차가 적게 고른다(UX-3 orderRows, 처음 순서·같은 값일 때는 경로순). 고른 파일 사이 연결만 선으로 돌려준다 (같은 쌍은 하나로 묶어 수를 센다).
 * @returns {{ nodes: {fileId,name,path,layer,x,y}[], edges: {from,to,type,count}[], columns: {layer,x}[], width, height, total }}
 */
export function studyLayout(structure, { max = 15 } = {}) {
  const nodes = (structure?.nodes ?? []).filter((n) => n.selected !== false)
  const edges = structure?.edges ?? []
  const degree = new Map()
  for (const e of edges) {
    degree.set(e.from, (degree.get(e.from) ?? 0) + 1)
    degree.set(e.to, (degree.get(e.to) ?? 0) + 1)
  }
  const picked = [...nodes]
    .sort(
      (a, b) =>
        (degree.get(b.fileId) ?? 0) - (degree.get(a.fileId) ?? 0) ||
        layerRank(a.layer) - layerRank(b.layer) ||
        a.path.localeCompare(b.path),
    )
    .slice(0, max)
  const byLayer = new Map()
  for (const n of picked) {
    if (!byLayer.has(n.layer)) byLayer.set(n.layer, [])
    byLayer.get(n.layer).push(n)
  }
  const layers = [...byLayer.keys()].sort((a, b) => layerRank(a) - layerRank(b))
  const columnItems = layers.map((layer) =>
    byLayer.get(layer).sort((a, b) => a.path.localeCompare(b.path)),
  )
  orderRows(columnItems, edges)
  const out = []
  const columns = []
  let rows = 0
  columnItems.forEach((items, col) => {
    const layer = layers[col]
    columns.push({ layer, x: col * COLUMN_WIDTH })
    rows = Math.max(rows, items.length)
    items.forEach((n, row) =>
      out.push({
        fileId: n.fileId,
        name: n.name,
        path: n.path,
        role: n.role ?? null,
        summary: n.summary ?? null,
        layer,
        x: col * COLUMN_WIDTH,
        y: row * ROW_HEIGHT,
      }),
    )
  })
  const shown = new Set(out.map((n) => n.fileId))
  const pairs = new Map()
  for (const e of edges) {
    if (!shown.has(e.from) || !shown.has(e.to) || e.from === e.to) continue
    const key = `${e.from}>${e.to}`
    const prev = pairs.get(key)
    if (prev) prev.count += 1
    else pairs.set(key, { from: e.from, to: e.to, type: e.type, count: 1 })
  }
  return {
    nodes: out,
    edges: [...pairs.values()],
    columns,
    width: Math.max(1, layers.length) * COLUMN_WIDTH,
    height: Math.max(1, rows) * ROW_HEIGHT,
    total: nodes.length,
  }
}

/**
 * UX-3 열 안 순서: 이웃 노드의 평균 줄 위치(barycenter)로 왼쪽→오른쪽, 오른쪽→왼쪽 번갈아 정렬하고
 * 선 교차가 가장 적었던 순서를 남긴다. 같은 열 안 선은 교차 계산에서 뺀다. columnItems를 제자리에서 바꾼다.
 */
function orderRows(columnItems, edges) {
  const col = new Map()
  columnItems.forEach((items, c) => items.forEach((n) => col.set(n.fileId, c)))
  const links = []
  const seen = new Set()
  for (const e of edges) {
    if (!col.has(e.from) || !col.has(e.to) || col.get(e.from) === col.get(e.to)) continue
    const key = e.from < e.to ? `${e.from}-${e.to}` : `${e.to}-${e.from}`
    if (seen.has(key)) continue
    seen.add(key)
    links.push([e.from, e.to])
  }
  if (links.length === 0) return
  const neighbors = new Map()
  for (const [a, b] of links) {
    if (!neighbors.has(a)) neighbors.set(a, [])
    if (!neighbors.has(b)) neighbors.set(b, [])
    neighbors.get(a).push(b)
    neighbors.get(b).push(a)
  }
  const rowOf = new Map()
  const index = () =>
    columnItems.forEach((items) => items.forEach((n, r) => rowOf.set(n.fileId, r)))
  index()
  let best = columnItems.map((items) => [...items])
  let bestCrossings = countCrossings(links, col, rowOf)
  const order = columnItems.map((_, c) => c)
  for (let sweep = 0; sweep < 8 && bestCrossings > 0; sweep++) {
    const cols = sweep % 2 === 0 ? order : [...order].reverse()
    for (const c of cols) {
      const items = columnItems[c]
      const key = new Map()
      for (const n of items) {
        let sum = 0
        let weight = 0
        for (const m of neighbors.get(n.fileId) ?? []) {
          // 가까운 열의 이웃일수록 더 끌어당긴다
          const w = 1 / Math.abs(col.get(m) - c)
          sum += w * rowOf.get(m)
          weight += w
        }
        key.set(n.fileId, weight > 0 ? sum / weight : rowOf.get(n.fileId))
      }
      items.sort(
        (a, b) =>
          key.get(a.fileId) - key.get(b.fileId) || rowOf.get(a.fileId) - rowOf.get(b.fileId),
      )
      items.forEach((n, r) => rowOf.set(n.fileId, r))
    }
    const crossings = countCrossings(links, col, rowOf)
    if (crossings < bestCrossings) {
      bestCrossings = crossings
      best = columnItems.map((items) => [...items])
    }
  }
  best.forEach((items, c) => {
    columnItems[c] = items
  })
}

/**
 * 열이 다른 두 선이 겹치는 열 구간 양 끝에서 위아래가 바뀌면 한 번 교차한 것으로 센다
 * (선을 줄 위치 사이 직선으로 본 근사).
 */
function countCrossings(links, col, rowOf) {
  const segs = links.map(([a, b]) => {
    const [p, q] = col.get(a) < col.get(b) ? [a, b] : [b, a]
    return { c1: col.get(p), r1: rowOf.get(p), c2: col.get(q), r2: rowOf.get(q) }
  })
  const at = (s, c) => s.r1 + ((s.r2 - s.r1) * (c - s.c1)) / (s.c2 - s.c1)
  let count = 0
  for (let i = 0; i < segs.length; i++) {
    for (let j = i + 1; j < segs.length; j++) {
      const s = segs[i]
      const t = segs[j]
      const lo = Math.max(s.c1, t.c1)
      const hi = Math.min(s.c2, t.c2)
      if (hi <= lo) continue
      const d1 = at(s, lo) - at(t, lo)
      const d2 = at(s, hi) - at(t, hi)
      if (d1 * d2 < 0) count += 1
    }
  }
  return count
}

/**
 * UX-3 선 경로. 앞으로 가는 선은 왼쪽 노드 오른쪽 면 → 오른쪽 노드 왼쪽 면, 거꾸로 가는 선(back)은 그 반대 면끼리,
 * 같은 열 안 선(same)은 오른쪽 면끼리 열 틈으로 휜다. 한 면에 선이 여럿이면 상대 노드의 높이 순으로 면을 나눠 찍어
 * 한 점에 몰리지 않게 한다. 두 열 이상 건너는 선은 노드 뒤로 지나가지 않게 노드 줄 사이 틈으로 돌린다.
 * @param {ReturnType<typeof studyLayout>} layout
 * @param {{ top?: number }} [options] top = 열 이름 줄 높이 (노드 y에 더한다)
 * @returns {{ from,to,type,count, kind: 'forward'|'back'|'same', d: string, labelX: number, labelY: number }[]}
 */
export function studyEdges(layout, { top = 0 } = {}) {
  const byId = new Map(layout.nodes.map((n) => [n.fileId, n]))
  const colOf = (n) => Math.round(n.x / COLUMN_WIDTH)
  const rows = Math.max(1, Math.round(layout.height / ROW_HEIGHT))
  const center = (n) => top + n.y + STUDY_NODE.height / 2
  // 줄 틈 하나를 여러 선이 함께 쓰면 조금씩 위아래로 비켜 그린다. 맨 위 틈(열 이름 줄과 겹침)은 쓰지 않는다
  const laneUse = new Map()
  const gapY = (y1, y2) => {
    const mid = (y1 + y2) / 2 - top
    const k = Math.round((mid - STUDY_NODE.height - ROW_GAP / 2) / ROW_HEIGHT)
    const kk = Math.min(rows - 1, Math.max(0, k))
    const used = laneUse.get(kk) ?? 0
    laneUse.set(kk, used + 1)
    const offsets = [0, -6, 6, -10, 10]
    return top + kk * ROW_HEIGHT + STUDY_NODE.height + ROW_GAP / 2 + offsets[used % offsets.length]
  }
  const sides = new Map()
  const port = (node, side, sortY, sortX, ref, end) => {
    const key = `${node.fileId}:${side}`
    if (!sides.has(key)) sides.set(key, { node, list: [] })
    sides.get(key).list.push({ sortY, sortX, ref, end })
  }
  const edges = layout.edges.map((e) => {
    const a = byId.get(e.from)
    const b = byId.get(e.to)
    const span = colOf(b) - colOf(a)
    const kind = span > 0 ? 'forward' : span < 0 ? 'back' : 'same'
    const out = { ...e, kind, a, b, span: Math.abs(span) }
    // 두 열 이상 건너는 선은 줄 틈 높이(gy)로 꺾이므로, 면 위 순서도 상대 노드가 아니라 gy로 고른다
    if (kind !== 'same' && out.span > 1) out.gy = gapY(center(a), center(b))
    const fromSide = kind === 'back' ? 'left' : 'right'
    const toSide = kind === 'forward' ? 'left' : 'right'
    port(a, fromSide, out.gy ?? center(b), b.x, out, 'y1')
    port(b, toSide, out.gy ?? center(a), a.x, out, 'y2')
    return out
  })
  // 면마다 위로 가는 선부터 위쪽 점을 준다
  for (const { node, list } of sides.values()) {
    list.sort((p, q) => p.sortY - q.sortY || p.sortX - q.sortX)
    const step = STUDY_NODE.height / (list.length + 1)
    list.forEach((p, i) => {
      p.ref[p.end] = top + node.y + step * (i + 1)
    })
  }
  return edges.map((e) => {
    const { a, b, kind, y1, y2 } = e
    let d
    let labelX
    let labelY
    if (kind === 'same') {
      const x = a.x + STUDY_NODE.width
      const rowsApart = Math.abs(b.y - a.y) / ROW_HEIGHT
      const bulge = x + Math.min(COLUMN_GAP - 12, 14 + 8 * rowsApart)
      d = `M${x},${y1} C${bulge},${y1} ${bulge},${y2} ${x},${y2}`
      labelX = bulge
      labelY = (y1 + y2) / 2
    } else {
      const x1 = kind === 'forward' ? a.x + STUDY_NODE.width : a.x
      const x2 = kind === 'forward' ? b.x : b.x + STUDY_NODE.width
      const dir = kind === 'forward' ? 1 : -1
      if (e.span === 1) {
        const mx = (x1 + x2) / 2
        d = `M${x1},${y1} C${mx},${y1} ${mx},${y2} ${x2},${y2}`
        labelX = mx
        labelY = (y1 + y2) / 2
      } else {
        // 출발 열 바로 옆 틈에서 줄 틈 높이로 꺾어 가로로 지나고, 도착 열 바로 옆 틈에서 다시 꺾는다.
        // 세로 구간은 틈의 1/4 지점이라 한 열만 건너는 곡선의 가운데(틈 1/2)와 겹치지 않는다
        const gy = e.gy
        const ax = x1 + dir * (COLUMN_GAP / 4)
        const bx = x2 - dir * (COLUMN_GAP / 4)
        const r = 10
        d = [
          `M${x1},${y1}`,
          `C${ax},${y1} ${ax},${y1} ${ax},${y1 + Math.sign(gy - y1) * Math.min(r, Math.abs(gy - y1))}`,
          `L${ax},${gy - Math.sign(gy - y1) * Math.min(r, Math.abs(gy - y1))}`,
          `Q${ax},${gy} ${ax + dir * r},${gy}`,
          `L${bx - dir * r},${gy}`,
          `Q${bx},${gy} ${bx},${gy + Math.sign(y2 - gy) * Math.min(r, Math.abs(y2 - gy))}`,
          `L${bx},${y2 - Math.sign(y2 - gy) * Math.min(r, Math.abs(y2 - gy))}`,
          `C${bx},${y2} ${bx},${y2} ${x2},${y2}`,
        ].join(' ')
        labelX = (ax + bx) / 2
        labelY = gy
      }
    }
    return {
      from: e.from,
      to: e.to,
      type: e.type,
      count: e.count,
      kind,
      d,
      labelX,
      labelY,
    }
  })
}

/**
 * 지도 안내 한 줄 (AC22). 서로 모순되는 줄(연결 없음 + 연결이 많아 잘림)이 함께 나오지 않게 하나만 고른다.
 * @param {object|null} structure 구조 응답
 * @param {{ total?: number|null }} [options] total = 인덱스 파일 수 (잘렸을 때 "N개 중")
 * @returns {{ kind: 'no-edges'|'truncated'|'', text: string }}
 */
export function mapNotice(structure, { total = null } = {}) {
  if (!structure) return { kind: '', text: '' }
  const nodes = structure.nodes?.length ?? 0
  const edges = structure.edges?.length ?? 0
  const unresolved = structure.unresolved?.length ?? 0
  if (edges === 0) {
    let reason
    if (nodes <= 1) reason = '파일이 하나뿐이에요'
    else if (unresolved > 0) reason = `확인하지 못한 연결 ${unresolved}개는 아래 목록에 있어요`
    else reason = '파일끼리 import·호출하는 코드가 없어요'
    return { kind: 'no-edges', text: `연결을 찾지 못했어요 (${reason})` }
  }
  if (structure.nodesTruncated) {
    const all = Number.isFinite(total) && total > nodes ? total : null
    return {
      kind: 'truncated',
      text: all ? `파일 ${all}개 중 ${nodes}개만 보여요` : `파일이 많아 ${nodes}개만 보여요`,
    }
  }
  if (structure.edgesTruncated) {
    return { kind: 'truncated', text: `연결이 많아 ${edges}개만 보여요` }
  }
  return { kind: '', text: '' }
}

/**
 * 긴 경로·이름은 앞을 줄이고 끝 쪽 이름을 남긴다 (AC20). 예: `…/sample-web`.
 * 경로면 끝 폴더·파일 이름 단위로, 한 덩어리가 max보다 길면 그 끝 max-1자를 남긴다.
 */
export function middleEllipsis(text, max = 24) {
  const value = String(text ?? '')
  if (value.length <= max) return value
  const parts = value.split('/').filter(Boolean)
  let tail = parts.pop() ?? value
  if (tail.length + 2 > max) return `…${tail.slice(-(max - 1))}`
  while (parts.length > 0 && parts.at(-1).length + tail.length + 3 <= max) {
    tail = `${parts.pop()}/${tail}`
  }
  return `…/${tail}`
}
