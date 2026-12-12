import http from '@/api/http'
import { SHARE_TOKEN_HEADER, shareTokenOf } from '@/api/shareToken'

// 수준 전환·수준별 설명 (WP-6 F3, docs/specs/WP-6-level-explain.md 3절). 비밀 링크 토큰은 http 인터셉터가 붙인다.

/**
 * 수준 3개(BEGINNER → JUNIOR → SENIOR)의 설명 상태. 원래 수준은 ORIGINAL, 작업이 없으면 NONE (AC5).
 * canRequest는 주인이고 분석이 DONE이며 오늘 분석 한도가 남았을 때만 true. 404 ANALYSIS_404.
 * @returns {Promise<{ originalLevel: string, canRequest: boolean, levels: { level: string, status: 'ORIGINAL'|'NONE'|'PENDING'|'RUNNING'|'DONE'|'FAILED'|'CANCELED', doneUnits: number, failedUnits: number, totalUnits: number, errorCode: string|null, requestedAt: string|null, finishedAt: string|null }[] }>}
 */
export function fetchLevels(id) {
  return http.get(`/analyses/${id}/levels`).then((res) => res.data)
}

/**
 * 다른 수준 설명을 요청한다 (AC2). 202로 그 수준의 작업 상태를 돌려준다. focusFileId는 지금 보는 파일(없으면 null).
 * 400 COMMON_400, 404 ANALYSIS_404, 409 ANALYSIS_014·015·016, 429 ANALYSIS_429.
 */
export function requestLevel(id, level, { focusFileId = null } = {}) {
  return http.post(`/analyses/${id}/levels/${level}`, { focusFileId }).then((res) => res.data)
}

/** 진행 중인 수준 작업을 취소한다 (AC8). 204. 409 ANALYSIS_017. */
export function cancelLevel(id, level) {
  return http.delete(`/analyses/${id}/levels/${level}`).then(() => undefined)
}

/**
 * 한 수준의 개요·파일·흐름 설명 (AC6). 그 수준에서 만든 단위만 들어 있다. level을 빼면 원래 수준.
 * 문단은 `{ text, edited, aiText, memo, myReport }` 객체다 (없으면 null, PR② I3·C5). overview.metaphor는 입문 비유(F2, 없으면 null).
 * @returns {Promise<{ level: string, status: string, overview: { summary: { text: string, edited: boolean, aiText: string|null, memo: string|null, myReport: string|null }|null, layers: object[], readingOrder: object[], metaphor: { theme: string, mappings: { layer: string, role: string }[] }|null }|null, files: { fileId: number, path: string, layer: string|null, role: string|null, summary: { text: string, edited: boolean, aiText: string|null, memo: string|null, myReport: string|null }|null, whyThisWay: { text: string, edited: boolean, aiText: string|null, memo: string|null, myReport: string|null }|null, commonMisconception: { text: string, edited: boolean, aiText: string|null, memo: string|null, myReport: string|null }|null }[], flows: { flowId: number, endpoint: string, summary: { text: string, edited: boolean, aiText: string|null, memo: string|null, myReport: string|null }|null, steps: { no: number, layer: string|null, fileId: number|null, path: string|null, symbol: string|null, title: string, description: { text: string, edited: boolean, aiText: string|null, memo: string|null, myReport: string|null }|null }[] }[] }>}
 */
export function fetchExplanations(id, level, { signal } = {}) {
  return http
    .get(`/analyses/${id}/explanations`, { params: level ? { level } : {}, signal })
    .then((res) => res.data)
}

// ── PR② I3 고치기·메모, C5 "틀렸어요" ──
// 문단 키: { level, targetType: 'OVERVIEW'|'FILE'|'FLOW', targetId, field: 'summary'|'whyThisWay'|'commonMisconception'|'steps.{i}' }

/**
 * 주인이 문단을 고치거나 메모를 단다 (AC21~AC23). text·memo가 null이면 그것을 지우고, 둘 다 null이면 행을 지운다.
 * 200으로 바뀐 문단 { text, edited, aiText, memo, myReport }. 400 COMMON_400, 404 ANALYSIS_404·ANALYSIS_018.
 */
export function saveExplanationNote(
  id,
  { level, targetType, targetId, field, text = null, memo = null },
) {
  return http
    .put(`/analyses/${id}/explanation-notes`, { level, targetType, targetId, field, text, memo })
    .then((res) => res.data)
}

/**
 * 고친 글과 메모를 모두 지운다 (AC23). 204. spec 5절 API 함수 목록에 있어 둔다.
 * 지금 화면의 "되돌리기"는 메모를 남기려고 saveExplanationNote(text: null)를 쓰고, 이 함수는 아직 부르는 곳이 없다.
 */
export function deleteExplanationNote(id, { level, targetType, targetId, field }) {
  return http
    .delete(`/analyses/${id}/explanation-notes`, {
      params: { level, targetType, targetId, field },
    })
    .then(() => undefined)
}

/**
 * "틀렸어요" 신고 (AC18). reason = CODE_MISMATCH·HARD_TO_UNDERSTAND·LEVEL_MISMATCH. 같은 문단은 이유만 바뀐다.
 * 비밀 링크로 본 로그인 회원도 신고하므로 그 분석의 토큰을 X-Share-Token 헤더로 붙인다 (인터셉터는 GET에만 붙인다).
 * 200 { reason }. 401, 400 COMMON_400, 404 ANALYSIS_404·ANALYSIS_018.
 */
export function reportExplanation(id, { level, targetType, targetId, field, reason }) {
  const token = shareTokenOf(id)
  return http
    .post(
      `/analyses/${id}/explanation-reports`,
      { level, targetType, targetId, field, reason },
      token ? { headers: { [SHARE_TOKEN_HEADER]: token } } : undefined,
    )
    .then((res) => res.data)
}
