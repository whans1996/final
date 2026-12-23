import { keepRoomQuery } from '@/utils/codeLink'

/**
 * "다음 할 일" 주소. 이 분석 안을 가리키면 유지 쿼리(서랍·대화·수준)를 합친다. 목적지의 tab·stage 등이 이긴다 (PR #584 Codex)
 */
export function nextActionTo(to, analysisId, routeQuery) {
  const keep = keepRoomQuery(routeQuery)
  if (!to || !Object.keys(keep).length) return to
  const prefix = `/analyses/${analysisId}`
  const inside = (path) => path === prefix || path?.startsWith(`${prefix}/`)
  if (typeof to === 'string') {
    const url = new URL(to, 'http://local')
    if (!inside(url.pathname)) return to
    const query = { ...keep, ...Object.fromEntries(url.searchParams) }
    return url.hash ? { path: url.pathname, query, hash: url.hash } : { path: url.pathname, query }
  }
  if (!inside(to.path)) return to
  return { ...to, query: { ...keep, ...to.query } }
}
