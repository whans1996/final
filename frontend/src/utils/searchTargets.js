// 명령창 검색 대상 (F-29b AC9, UX-17). 지금 검색 API가 있는 목록 화면만 둔다.
// 챌린지·팀·개발 뉴스는 검색 API가 생기면 여기에 한 줄을 더한다. filters의 'category'는 개념 카드 카테고리 선택을 켠다.
// param·max는 검색어 쿼리 이름과 한도(없으면 keyword·50자), query는 늘 붙는 쿼리(소식의 "사람 찾기" 탭)다 (UX-17 AC37).
// auth: true인 대상은 회원에게만 보인다 (searchTargetsFor, WP-11 U6 AC5).
export const SEARCH_TARGETS = [
  { key: 'concepts', label: '개념 카드', to: '/concepts', filters: ['category'] }, // GET /api/concepts
  { key: 'posts', label: '커뮤니티', to: '/community' }, // GET /api/posts
  { key: 'analyses', label: '내 프로젝트', to: '/analyses', auth: true }, // GET /api/analyses (WP-11 U6)
  { key: 'showcase', label: '공개 분석', to: '/showcase' }, // GET /api/public-analyses
  {
    key: 'people',
    label: '사람 찾기',
    to: '/feed',
    query: { tab: 'people' },
    param: 'q',
    max: 30,
    auth: true,
  }, // GET /api/users/search
]

/** 로그인 여부에 맞는 검색 대상. 비회원에게는 auth 대상(내 분석)을 숨긴다 */
export function searchTargetsFor(isLoggedIn) {
  return SEARCH_TARGETS.filter((t) => isLoggedIn || !t.auth)
}

/** 목록 검색 API(GET /api/concepts·/api/posts keyword)가 받는 검색어 최대 길이 */
export const KEYWORD_MAX = 50

/** 그 대상의 검색 API가 받는 길이까지 자른 검색어 */
export function clipKeyword(target, keyword) {
  return String(keyword ?? '')
    .trim()
    .slice(0, target.max ?? KEYWORD_MAX)
    .trim()
}

/** 검색 대상·검색어·필터로 이동할 위치를 만든다. 검색어가 비면(공백만이면) null. 검색어는 대상의 한도까지 */
export function searchLocation(targetKey, keyword, filters = {}) {
  const target = SEARCH_TARGETS.find((t) => t.key === targetKey) ?? SEARCH_TARGETS[0]
  const text = clipKeyword(target, keyword)
  if (!text) return null
  const query = { ...target.query, [target.param ?? 'keyword']: text }
  for (const name of target.filters ?? []) {
    if (filters[name]) query[name] = filters[name]
  }
  return { path: target.to, query }
}
