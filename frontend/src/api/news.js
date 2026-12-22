import http from './http'

// 개발 뉴스 (FR-1f AC75·AC76, docs/specs/FR-1-flow-redesign.md 3절). 회원만 본다 (401 AUTH_401).
// 제목·원문 링크·발췌(200자)만 주고 본문은 없다. 출처는 Hacker News와 기업 기술블로그 RSS다 (data/datasets.json DS-12·DS-13).

/**
 * @typedef {{ id: number, name: string, mine: boolean, analysisId: number|null }} NewsConcept
 * @typedef {{ id: number, source: string, title: string, url: string, excerpt: string|null, publishedAt: string|null, concepts: NewsConcept[], related: boolean }} NewsItem
 */

/**
 * 뉴스 목록. 내 분석 개념과 겹치는 글(related)이 먼저이고 그 안에서는 최신순이다.
 * limit은 1~50(기본 20), 밖이면 400 COMMON_400(details.limit).
 * @param {{ limit?: number, signal?: AbortSignal }} [options]
 * @returns {Promise<NewsItem[]>}
 */
export function fetchNews({ limit, signal } = {}) {
  const params = limit != null ? { limit } : undefined
  return http.get('/news', { params, signal }).then((res) => res.data)
}
