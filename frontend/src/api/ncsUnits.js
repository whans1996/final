import http from '@/api/http'

// NCS 능력단위 (K-2a AC5·AC6, spec 3절). 로그인 없이 부를 수 있다. 출처: 한국산업인력공단 NCS, 공공데이터포털 (DS-10).

/**
 * @typedef {{ code: string, name: string, level: number, subClass: string, conceptCount: number }} NcsUnitSummary
 */

/**
 * 능력단위 목록 (코드 순 = 세분류별로 모인다). subClass가 비면 전체.
 * @param {{ subClass?: string }} [query]
 * @returns {Promise<NcsUnitSummary[]>}
 */
export function fetchNcsUnits({ subClass } = {}) {
  const params = subClass ? { subClass } : {}
  return http.get('/ncs-units', { params }).then((res) => res.data)
}

/**
 * 능력단위 상세. 없는 코드면 404 NCS_404.
 * @param {string} code
 * @returns {Promise<NcsUnitSummary & { definition: string|null, largeClass: string, middleClass: string, smallClass: string, source: object }>}
 */
export function fetchNcsUnit(code) {
  return http.get(`/ncs-units/${encodeURIComponent(code)}`).then((res) => res.data)
}
