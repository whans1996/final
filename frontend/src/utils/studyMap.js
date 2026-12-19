// AU-1 C2 코드 지도 순수 함수: 공부용 지도 배치(AC19), 지도 안내 한 줄(AC22), 끝 쪽 이름 줄이기(AC20).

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

const COLUMN_WIDTH = 220
const ROW_HEIGHT = 76
export const STUDY_NODE = { width: 188, height: 52 }

function layerRank(layer) {
  const i = STUDY_LAYERS.indexOf(layer)
  return i === -1 ? STUDY_LAYERS.length : i
}

/**
 * 선별 파일을 최대 max개(기본 15) 골라 층 순서 열로 놓는다 (AC19). 연결이 많은 파일을 먼저 고르고,
 * 열 안에서는 경로순이다. 고른 파일 사이 연결만 선으로 돌려준다 (같은 쌍은 하나로 묶어 수를 센다).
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
  const out = []
  const columns = []
  let rows = 0
  layers.forEach((layer, col) => {
    const items = byLayer.get(layer).sort((a, b) => a.path.localeCompare(b.path))
    columns.push({ layer, x: col * COLUMN_WIDTH })
    rows = Math.max(rows, items.length)
    items.forEach((n, row) =>
      out.push({
        fileId: n.fileId,
        name: n.name,
        path: n.path,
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
