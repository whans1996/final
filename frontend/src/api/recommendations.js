import http from '@/api/http'

// 맞춤 개념 카드 추천 (F-16, docs/specs/F-16-recommendation.md 3절). 로그인 필요.

// 서버는 캐시 없는 카드의 이유를 마감(recommendation.reason-deadline 25초)까지만 기다리고, 넘으면 규칙 이유와
// aiPending: true로 먼저 답한다 (WP-4 AC1). 기본 15초(http.js)보다 길게 마감 + 여유 10초를 기다린다 (AC5).
export const RECOMMEND_TIMEOUT_MS = 35_000

/**
 * @typedef {{ wrongCount: number, inMyCode: boolean, wishedCategory: boolean, levelFit: -1 | 0 | 1 }} RecommendationSignals
 * @typedef {{ concept: object, score: number, signals: RecommendationSignals, reason: string, reasonSource: 'AI' | 'RULE' }} RecommendationItem
 */

/**
 * 점수 순 추천 카드. size(1~10)를 생략하면 서버 기본 5개. 범위 밖이면 400 COMMON_400(details.size).
 * 캐시가 없는 카드의 이유를 LLM으로 만드는 동안 응답이 늦을 수 있다.
 * @param {{ size?: number }} [options]
 * aiPending이 true면 AI 이유를 아직 만드는 중이다 (20초 뒤 한 번만 다시 부른다, WP-4 AC5).
 * @returns {Promise<{ items: RecommendationItem[], aiPending: boolean }>}
 */
export function fetchRecommendations({ size } = {}) {
  const params = size ? { size } : undefined
  return http
    .get('/recommendations', { params, timeout: RECOMMEND_TIMEOUT_MS })
    .then((res) => res.data)
}
