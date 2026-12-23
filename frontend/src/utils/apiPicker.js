// UX-7 AC44 실행 흐름 탭의 API 고르기: 검색, 첫 경로 조각별 묶음, "먼저 보기 좋은 API" 추천 (순수 함수).

/** /api/ 다음 첫 경로 조각 (`/api/studies/{id}` → `studies`). 없으면 '기타' */
export function apiGroupKey(path) {
  const parts = String(path ?? '')
    .split('/')
    .filter(Boolean)
  const rest = parts[0] === 'api' ? parts.slice(1) : parts
  const first = rest.find((p) => !/^v\d+$/.test(p) && !p.startsWith('{'))
  return first ?? '기타'
}

/** 검색어(메서드·경로, 대소문자 무시)로 거른다 */
export function filterApis(apis, query) {
  const q = String(query ?? '')
    .trim()
    .toLowerCase()
  if (!q) return apis
  return apis.filter((a) => `${a.method} ${a.path}`.toLowerCase().includes(q))
}

/** 첫 경로 조각별로 묶는다 (처음 나온 순서) */
export function groupApis(apis) {
  const groups = new Map()
  for (const api of apis) {
    const key = apiGroupKey(api.path)
    if (!groups.has(key)) groups.set(key, [])
    groups.get(key).push(api)
  }
  return [...groups].map(([key, items]) => ({ key, items }))
}

/**
 * 먼저 보기 좋은 API n개: 경로 변수 없는 목록 조회(GET) → 만들기(POST) → 나머지,
 * 같으면 짧은 경로. 묶음마다 하나씩 먼저 골라 한 기능에 몰리지 않게 한다.
 */
export function recommendApis(apis, n = 3) {
  const score = (a) => {
    const variable = String(a.path).includes('{')
    if (a.method === 'GET' && !variable) return 0
    if (a.method === 'POST') return 1
    if (a.method === 'GET') return 2
    return 3
  }
  const sorted = [...apis].sort(
    (a, b) => score(a) - score(b) || String(a.path).length - String(b.path).length,
  )
  const picked = []
  const usedGroups = new Set()
  for (const api of sorted) {
    if (picked.length >= n) break
    const g = apiGroupKey(api.path)
    if (usedGroups.has(g)) continue
    usedGroups.add(g)
    picked.push(api)
  }
  for (const api of sorted) {
    if (picked.length >= n) break
    if (!picked.includes(api)) picked.push(api)
  }
  return picked
}
