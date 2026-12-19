// 헤더 검색 대상 (F-29b AC9). 지금 keyword 검색 API가 있는 목록 화면만 둔다.
// 챌린지·팀은 keyword API가 생기면 여기에 한 줄을 더한다. filters의 'category'는 개념 카드 카테고리 선택을 켠다.
// auth: true인 대상은 회원에게만 보인다 (searchTargetsFor, WP-11 U6 AC5).
export const SEARCH_TARGETS = [
  { key: 'concepts', label: '개념 카드', to: '/concepts', filters: ['category'] }, // GET /api/concepts
  { key: 'posts', label: '커뮤니티', to: '/community' }, // GET /api/posts
  { key: 'analyses', label: '내 프로젝트', to: '/analyses', auth: true }, // GET /api/analyses (WP-11 U6)
]

/** 로그인 여부에 맞는 검색 대상. 비회원에게는 auth 대상(내 분석)을 숨긴다 */
export function searchTargetsFor(isLoggedIn) {
  return SEARCH_TARGETS.filter((t) => isLoggedIn || !t.auth)
}

/**
 * 자기 검색 칸이 있는 목록 화면 (UX-1, AU-1 AC52). 회원·비회원 셸 모두 이 화면에서는 헤더 검색을 숨겨 검색 칸이 두 개 보이지 않게 한다.
 * 목록 경로와 정확히 같을 때만이다 (상세 /concepts/1에는 헤더 검색이 있다)
 */
export const OWN_SEARCH_PATHS = ['/concepts', '/community']

export function hasOwnSearch(path) {
  return OWN_SEARCH_PATHS.includes(path)
}

/** 목록 검색 API(GET /api/concepts·/api/posts keyword)가 받는 검색어 최대 길이 */
export const KEYWORD_MAX = 50

/** 검색 대상·검색어·필터로 이동할 위치를 만든다. 검색어가 비면(공백만이면) null. 검색어는 KEYWORD_MAX자까지 */
export function searchLocation(targetKey, keyword, filters = {}) {
  const target = SEARCH_TARGETS.find((t) => t.key === targetKey) ?? SEARCH_TARGETS[0]
  const text = String(keyword ?? '')
    .trim()
    .slice(0, KEYWORD_MAX)
    .trim()
  if (!text) return null
  const query = { keyword: text }
  for (const name of target.filters ?? []) {
    if (filters[name]) query[name] = filters[name]
  }
  return { path: target.to, query }
}
