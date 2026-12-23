// WP-1 AC19 (P11·R3) 비밀 링크 토큰 보관. 토큰은 링크 조각(#)에서 읽어 이 탭의 sessionStorage에만 두고,
// 그 분석의 공개 GET(/api/analyses/{id}…)에만 X-Share-Token 헤더로 붙인다. 토큰을 주소·쿼리에 넣는 호출은 만들지 않는다
// (Caddy·BE 접근 로그와 Referer에 남지 않게).

export const SHARE_TOKEN_HEADER = 'X-Share-Token'

const STORAGE_KEY = 'vibenote.shareTokens'
const PENDING_KEY = 'vibenote.shareToken.pending'

// /analyses/42, /analyses/42/files, /analyses/42/files/7 … (http의 baseURL '/api' 뒤 경로)
const ANALYSIS_PATH = /^\/analyses\/(\d+)(?:\/|$|\?)/

function readMap() {
  try {
    return JSON.parse(sessionStorage.getItem(STORAGE_KEY) ?? '{}') ?? {}
  } catch {
    return {}
  }
}

/** 분석 id의 토큰을 이 탭에 둔다 (SharedLinkView가 current로 id를 받은 뒤). */
export function saveShareToken(analysisId, token) {
  const map = readMap()
  map[String(analysisId)] = token
  sessionStorage.setItem(STORAGE_KEY, JSON.stringify(map))
}

/** 분석 id의 토큰. 없으면 null. */
export function shareTokenOf(analysisId) {
  return readMap()[String(analysisId)] ?? null
}

/** 링크를 연 직후 분석 id를 받기 전의 토큰 (주소에서 조각을 지운 뒤 새로고침해도 이어서 확인한다). */
export function savePendingShareToken(token) {
  sessionStorage.setItem(PENDING_KEY, token)
}

export function pendingShareToken() {
  return sessionStorage.getItem(PENDING_KEY)
}

export function clearPendingShareToken() {
  sessionStorage.removeItem(PENDING_KEY)
}

/** http 요청 설정에 붙일 토큰. 그 분석의 GET에만 주고 나머지는 null이다. */
export function shareTokenFor(config) {
  if ((config.method ?? 'get').toLowerCase() !== 'get') return null
  const match = ANALYSIS_PATH.exec(config.url ?? '')
  return match ? shareTokenOf(match[1]) : null
}
