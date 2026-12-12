// WP-5 AC29 코드 지도 "여기서 시작": 고른 파일에서 시작하는 실행 흐름의 API 후보를 찾는다.
// 구조 간선은 from이 to를 쓴다는 뜻이라, 간선을 거꾸로(to → from) 따라가면 이 파일을 쓰는 쪽(요청이 들어오는 쪽)으로 간다.

const MAX_DEPTH = 6

/**
 * 이 파일에 닿는 controller 파일 id. 이 파일이 controller면 그 파일 하나, 아니면 간선을 거꾸로 최대 6단계 따라가
 * 만나는 controller들을 가까운 순으로 준다 (controller 너머로는 더 가지 않는다).
 * @param {{ nodes: { fileId: number, layer: string }[], edges: { from: number, to: number }[] }|null} structure
 * @param {number} fileId
 * @returns {number[]}
 */
export function reachingControllers(structure, fileId, maxDepth = MAX_DEPTH) {
  if (!structure) return []
  const layers = new Map(structure.nodes.map((n) => [n.fileId, n.layer]))
  if (!layers.has(fileId)) return []
  if (layers.get(fileId) === 'controller') return [fileId]
  const users = new Map()
  for (const { from, to } of structure.edges) {
    if (!users.has(to)) users.set(to, [])
    users.get(to).push(from)
  }
  const found = []
  const seen = new Set([fileId])
  let frontier = [fileId]
  for (let depth = 0; depth < maxDepth && frontier.length > 0; depth++) {
    const next = []
    for (const id of frontier) {
      for (const from of users.get(id) ?? []) {
        if (seen.has(from)) continue
        seen.add(from)
        if (layers.get(from) === 'controller') found.push(from)
        else next.push(from)
      }
    }
    frontier = next
  }
  return found
}

/**
 * 개요 apis 중 그 controller 파일들의 API (controller 순서, 같은 파일 안은 apis 순서).
 * @param {{ method: string, path: string, fileId: number }[]} apis
 * @param {number[]} controllerIds
 */
export function startApis(apis, controllerIds) {
  return controllerIds.flatMap((id) => apis.filter((api) => api.fileId === id))
}
