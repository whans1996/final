// UX-17 노선도 배치 (시안 Main). 흐름 = 노선, 파일 = 역, 층 = 세로 띠. 순수 계산만 한다.
import { curlTo } from '@/components/motion/curl'

export const COLUMNS = [
  { key: 'fe', label: '화면', help: '사용자가 누르는 곳' },
  { key: 'controller', label: 'API 입구', help: '요청을 처음 받는 곳' },
  { key: 'service', label: '업무 처리', help: '규칙을 확인하고 일하는 곳' },
  { key: 'data', label: '데이터 접근', help: 'DB에 넣고 꺼내는 곳' },
  { key: 'model', label: '데이터 모양', help: '저장하는 정보의 생김새' },
]
const COLUMN_OF = {
  vue: 'fe',
  js: 'fe',
  controller: 'controller',
  config: 'controller',
  mapper: 'data',
  repository: 'data',
  domain: 'model',
  entity: 'model',
}
export function columnOf(step) {
  if (step.table) return 'model'
  return COLUMN_OF[String(step.layer ?? '').toLowerCase()] ?? 'service'
}

export const baseName = (path) =>
  String(path ?? '')
    .split(/[\\/]/)
    .pop()
    .replace(/\.[^.]+$/, '')

export const NODE_H = 44
const LABEL_GAP = 16
const CURL_W = 46

/**
 * @param {{ unit: object, steps: object[] }[]} flows
 * @param {{ width: number, labelWidth: number, rowHeight: number }} size
 */
export function layoutLines(flows, { width, labelWidth, rowHeight }) {
  // 첫 역이 같은 흐름끼리 붙여 노선이 덜 엇갈리게 한다
  const firstOf = (f) => f.steps[0]?.path ?? ''
  const order = []
  for (const f of flows) {
    let at = -1
    order.forEach((o, i) => {
      if (firstOf(o) === firstOf(f)) at = i
    })
    if (at >= 0) order.splice(at + 1, 0, f)
    else order.push(f)
  }
  const top = 62
  const rowY = order.map((_, i) => top + rowHeight * (i + 0.5))

  const nodes = new Map()
  order.forEach((f, row) => {
    for (const s of f.steps) {
      const node = nodes.get(s.fileId) ?? {
        fileId: s.fileId,
        path: s.path,
        name: baseName(s.path),
        column: columnOf(s),
        rows: new Set(),
        startLine: s.startLine,
        endLine: s.endLine,
      }
      node.rows.add(row)
      nodes.set(s.fileId, node)
    }
  })
  // 한 층에 파일이 몰리면 그만큼 지도를 키운다 (역끼리 겹치지 않게)
  const most = Math.max(
    0,
    ...COLUMNS.map((c) => [...nodes.values()].filter((n) => n.column === c.key).length),
  )
  const height = Math.max(top + rowHeight * order.length, top + most * (NODE_H + 10)) + 12
  const used = COLUMNS.filter((c) => [...nodes.values()].some((n) => n.column === c.key))
  const left = labelWidth + LABEL_GAP
  const colW = (width - left) / Math.max(1, used.length)
  const nodeW = Math.min(196, colW - CURL_W - 14)
  const columns = used.map((c, i) => ({
    ...c,
    x: left + colW * i + CURL_W * 0.6,
    width: colW - CURL_W * 0.6,
    cx: left + colW * i + CURL_W * 0.6 + (colW - CURL_W * 0.6) / 2,
  }))
  for (const col of columns) {
    const list = [...nodes.values()].filter((n) => n.column === col.key)
    for (const n of list) n.y = [...n.rows].reduce((a, r) => a + rowY[r], 0) / n.rows.size
    list.sort((a, b) => a.y - b.y)
    const gap = NODE_H + 10
    for (let i = 1; i < list.length; i++) list[i].y = Math.max(list[i].y, list[i - 1].y + gap)
    // 아래로 넘친 만큼 위로 당긴다
    const over = (list.at(-1)?.y ?? 0) - (height - 12 - NODE_H / 2)
    if (over > 0) {
      list[list.length - 1].y -= over
      for (let i = list.length - 2; i >= 0; i--)
        list[i].y = Math.min(list[i].y, list[i + 1].y - gap)
    }
    for (const n of list) Object.assign(n, { x: col.cx - nodeW / 2, width: nodeW })
  }

  // 같은 역을 여러 노선이 지나면 나란히 3칸까지 벌린다
  const laneOf = (fileId, row) => {
    const rows = [...nodes.get(fileId).rows].sort((a, b) => a - b)
    const n = rows.length
    return n < 2 ? 0 : (rows.indexOf(row) - (n - 1) / 2) * Math.min(9, 26 / n)
  }
  const lines = order.map((f, row) => {
    const segments = []
    let from = { x: labelWidth, y: rowY[row] }
    let last = null
    for (const s of f.steps) {
      if (last === s.fileId) continue
      const node = nodes.get(s.fileId)
      const y = node.y + laneOf(s.fileId, row)
      const same = last != null && nodes.get(last).x >= node.x
      segments.push({ from, to: { x: node.x, y }, same, puzzled: s.puzzled === true })
      from = { x: node.x + node.width, y }
      last = s.fileId
    }
    return { ...f, row, y: rowY[row], segments }
  })
  return { columns, nodes: [...nodes.values()], lines, height }
}

const n1 = (v) => v.toFixed(1)
/** 앞 역 오른쪽 끝 → 다음 역 왼쪽 끝. 같은 층이면 왼쪽으로 돌아 들어간다 */
export function segmentPath({ from, to, same }, inset = 0) {
  const x = to.x - inset
  if (same) {
    const out = from.x + 16
    const back = to.x - 16
    const mid = (from.y + to.y) / 2
    return `M${n1(from.x)} ${n1(from.y)}C${n1(out)} ${n1(from.y)} ${n1(out)} ${n1(mid)} ${n1((from.x + to.x) / 2)} ${n1(mid)}S${n1(back)} ${n1(to.y)} ${n1(to.x)} ${n1(to.y)}`
  }
  const bend = Math.max(12, (x - from.x) / 2)
  return `M${n1(from.x)} ${n1(from.y)}C${n1(from.x + bend)} ${n1(from.y)} ${n1(x - bend)} ${n1(to.y)} ${n1(x)} ${n1(to.y)}`
}

/** 역 바로 앞 물음표 [고리, 밑동]. 자리가 좁으면 null */
export function segmentCurl(segment, c) {
  const room = segment.to.x - segment.from.x
  if (segment.same || room < CURL_W + 4) return null
  return curlTo(c, segment.to.x, segment.to.y, CURL_W, 0.29)
}
export const CURL_ROOM = CURL_W
