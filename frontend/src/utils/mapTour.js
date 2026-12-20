// UX-7 AC39·AC40·AC42 코드 지도 따라 읽기 투어와 목록 보기 (순수 함수).
import { layerLabel } from '@/utils/layers'
import { EDGE_TYPE_LABELS } from '@/utils/mapEdges'

// 화면 → 화면 도우미 → API 입구 → 업무 처리 → 데이터 접근 → 데이터 모양 → 설정·보안 순서
const LAYER_RANK = { vue: 0, js: 1, controller: 2, service: 3, mapper: 4, domain: 5, config: 6 }
const rank = (layer) => LAYER_RANK[layer] ?? 9
const TOUR_MAX = 6

const STEP_TEXT = {
  vue: '사용자가 보는 화면이에요. 버튼을 누르면 여기서 일이 시작돼요.',
  js: '화면을 돕는 코드예요. 서버에 요청을 보내거나 상태를 들고 있어요.',
  controller: 'API 입구예요. 브라우저의 요청을 받아 알맞은 업무 처리로 넘겨요.',
  service: '업무 처리예요. 규칙을 확인하고 필요한 데이터를 모아요.',
  mapper: '데이터 접근이에요. SQL로 DB에서 읽고 써요.',
  domain: '데이터 모양이에요. 주고받는 값이 어떤 필드를 갖는지 정해요.',
  config: '설정·보안이에요. 앱 전체 동작이나 권한 검사를 정해요.',
}

/**
 * 기본 투어 (AC39): 층 순서가 가장 앞인 파일에서 시작해, 다음 층으로 가는 선을 따라 한 칸씩 간다.
 * 다음 층으로 가는 선이 없으면 거기서 끝난다. 각 단계는 노드 하나와 들어온 선 하나를 밝힌다.
 * @param {{nodes: {fileId,name,layer}[], edges: {from,to,type}[]}} structure
 * @param {Set<number>|null} visible 지도에 보이는 파일 id (없으면 모두)
 * @returns {{fileId:number, edgeKey:string|null, title:string, text:string}[]}
 */
export function defaultTour(structure, visible = null) {
  const nodes = (structure?.nodes ?? []).filter((n) => !visible || visible.has(n.fileId))
  if (nodes.length === 0) return []
  const byId = new Map(nodes.map((n) => [n.fileId, n]))
  const out = new Map()
  for (const e of structure?.edges ?? []) {
    if (!byId.has(e.from) || !byId.has(e.to) || e.from === e.to) continue
    if (!out.has(e.from)) out.set(e.from, [])
    out.get(e.from).push(e)
  }
  // 나가는 선이 가장 긴 사슬을 만드는 시작점을 고른다 (층 순서가 앞인 파일 먼저)
  const starts = [...nodes].sort((a, b) => rank(a.layer) - rank(b.layer) || a.fileId - b.fileId)
  let best = []
  for (const start of starts) {
    const chain = walk(start, byId, out)
    if (chain.length > best.length) best = chain
    if (best.length >= TOUR_MAX) break
  }
  if (best.length === 0) best = [{ node: starts[0], edge: null }]
  return best.map(({ node, edge }) => ({
    fileId: node.fileId,
    edgeKey: edge ? `${edge.from}-${edge.to}` : null,
    title: `${layerLabel(node.layer)} · ${node.name}`,
    text:
      (edge ? `앞 파일이 ${EDGE_TYPE_LABELS[edge.type] ?? '연결'}로 이 파일을 불러요. ` : '') +
      (STEP_TEXT[node.layer] ?? '이 파일이 하는 일을 옆 패널에서 볼 수 있어요.'),
  }))
}

function walk(start, byId, out) {
  const chain = [{ node: start, edge: null }]
  const seen = new Set([start.fileId])
  let current = start
  while (chain.length < TOUR_MAX) {
    const next = (out.get(current.fileId) ?? [])
      .map((e) => ({ e, n: byId.get(e.to) }))
      .filter(({ n }) => n && !seen.has(n.fileId) && rank(n.layer) >= rank(current.layer))
      .sort((p, q) => rank(p.n.layer) - rank(q.n.layer) || p.n.fileId - q.n.fileId)[0]
    if (!next) break
    chain.push({ node: next.n, edge: next.e })
    seen.add(next.n.fileId)
    current = next.n
  }
  return chain.length > 1 ? chain : []
}

/**
 * 실행 흐름 투어 (AC40): 흐름 단계 순서대로 파일을 밝힌다. 파일이 바뀌는 단계만 선을 밝힌다.
 * @param {{steps: {no, fileId, title?, description?}[]}} flow
 */
export function flowTour(flow, structure, visible = null) {
  const byId = new Map(
    (structure?.nodes ?? [])
      .filter((n) => !visible || visible.has(n.fileId))
      .map((n) => [n.fileId, n]),
  )
  // 지도에 그린 선만 강조한다 (빠진 파일을 건너뛰면 앞뒤 파일 사이에 선이 없을 수 있다, PR #561 Codex)
  const edgeKeys = new Set((structure?.edges ?? []).map((e) => `${e.from}-${e.to}`))
  const result = []
  let previous = null
  for (const step of flow?.steps ?? []) {
    if (step.fileId == null || !byId.has(step.fileId)) continue
    const node = byId.get(step.fileId)
    const key = previous != null ? `${previous}-${step.fileId}` : null
    result.push({
      fileId: step.fileId,
      edgeKey: key && previous !== step.fileId && edgeKeys.has(key) ? key : null,
      title: `${step.no}단계 · ${node.name}`,
      text: step.title || step.description || STEP_TEXT[node.layer] || '',
    })
    previous = step.fileId
  }
  return result
}

/**
 * 목록 보기 (AC42): 층별로 파일을 묶고, 파일마다 나가는 연결을 글로 적는다.
 * @param {Record<string,string>} labels 선 이름표 { 'from-to': '호출 이름' } (알면)
 */
export function layerList(structure, labels = {}) {
  const nodes = structure?.nodes ?? []
  const byId = new Map(nodes.map((n) => [n.fileId, n]))
  const groups = new Map()
  for (const n of [...nodes].sort((a, b) => rank(a.layer) - rank(b.layer))) {
    if (!groups.has(n.layer)) groups.set(n.layer, [])
    const seen = new Set()
    const links = (structure.edges ?? [])
      .filter((e) => e.from === n.fileId && byId.has(e.to))
      .filter((e) => (seen.has(e.to) ? false : seen.add(e.to)))
      .map((e) => ({
        to: byId.get(e.to),
        type: e.type,
        text: `${n.name} → ${byId.get(e.to).name} (${labels[`${e.from}-${e.to}`] || EDGE_TYPE_LABELS[e.type] || e.type})`,
      }))
    groups.get(n.layer).push({ node: n, links })
  }
  return [...groups].map(([layer, files]) => ({ layer, label: layerLabel(layer), files }))
}
