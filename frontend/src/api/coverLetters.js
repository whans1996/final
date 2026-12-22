import http from './http'

// 자소서 검증 (WP-9, docs/specs/WP-9-interview-cover-letter.md 3절). 처리는 비동기라 PENDING이면 fetchCoverLetter로 다시 확인한다.
// 검증은 본인만 본다: 남의·없는 검증은 404 COVER_LETTER_404, 남의·없는·삭제된 분석은 404 ANALYSIS_404.

/** 자소서 길이 (앞뒤 공백을 뗀 뒤, 서버 AC6과 같다). */
export const TEXT_MIN = 50
export const TEXT_MAX = 3000
/** 나눈 문장 수 상한 (서버 AC6) */
export const MAX_SENTENCES = 40

/**
 * @typedef {{ fileId: number, path: string, startLine: number, endLine: number }} Evidence
 * @typedef {{ id: number, name: string }} ConceptRef
 * @typedef {{ no: number, text: string|null, claim: string, label: 'CONFIRMED'|'PARTIAL'|'NOT_FOUND'|'NOT_CODE', evidence: Evidence[], concepts: ConceptRef[], warning: { type: 'OUTSIDE_OWNERSHIP', paths: string[] }|null }} CoverLetterSentence
 * @typedef {{ id: number, analysisId: number, mode: 'CHECK'|'MATERIAL', status: 'PENDING'|'DONE'|'FAILED', errorMessage: string|null, originalSaved: boolean, originalText: string|null, ownedPaths: string[], sentences: CoverLetterSentence[], questions: { sentenceNo: number, question: string, intent: string }[], missingStrengths: { title: string, detail: string, evidence: Evidence[], concepts: ConceptRef[] }[], jobMatch: object|null, materials: object[], blanks: object[], star: object[], requestedAt: string, completedAt: string|null, questionStatus: 'PENDING'|'DONE'|'FAILED'|null }} CoverLetterCheck
 * @typedef {{ id: number, mode: 'CHECK'|'MATERIAL', status: 'PENDING'|'DONE'|'FAILED', sentenceCount: number, labelCounts: Record<string, number>, originalSaved: boolean, requestedAt: string }} CoverLetterSummary
 */

/**
 * 자소서 확인(CHECK)이나 쓸 거리 찾기(MATERIAL)를 요청한다. 202로 `{ id, status: 'PENDING' }`을 준다.
 * 400 COMMON_400(details.text·consent·mode), 409 COVER_LETTER_409(분석 미완료·이미 확인 중), 503 LLM_001, 429 COVER_LETTER_429.
 * @param {number} analysisId
 * @param {{ mode: 'CHECK'|'MATERIAL', text?: string, saveOriginal?: boolean, consent: boolean }} body
 * @returns {Promise<{ id: number, status: 'PENDING' }>}
 */
export function requestCoverLetter(analysisId, body) {
  return http.post(`/analyses/${analysisId}/cover-letters`, body).then((res) => res.data)
}

/**
 * 분석 하나의 내 확인 기록 (최근 요청 순, 최대 20개). 원문·주장 요약은 없다.
 * @returns {Promise<CoverLetterSummary[]>}
 */
export function fetchCoverLetters(analysisId, { signal } = {}) {
  return http.get(`/analyses/${analysisId}/cover-letters`, { signal }).then((res) => res.data)
}

/** 확인 결과 하나. @returns {Promise<CoverLetterCheck>} */
export function fetchCoverLetter(id, { signal } = {}) {
  return http.get(`/cover-letters/${id}`, { signal }).then((res) => res.data)
}

/** 확인 기록을 지운다 (204, 되돌릴 수 없음). */
export function deleteCoverLetter(id) {
  return http.delete(`/cover-letters/${id}`).then(() => undefined)
}

/** 저장한 원문만 지운다 (204). 라벨·근거·주장 요약은 남는다. */
export function deleteCoverLetterOriginal(id) {
  return http.delete(`/cover-letters/${id}/original`).then(() => undefined)
}

/**
 * DONE CHECK의 확인된·일부 문장 카드와 빠진 강점 카드를 내일부터 면접 복습에 넣는다 (WP-9 AC28).
 * 이미 복습 중인 카드는 건너뛴다. 409 COVER_LETTER_409(DONE CHECK가 아님), 404 COVER_LETTER_404.
 * @returns {Promise<{ added: number, skipped: number }>}
 */
export function addCoverLetterReview(id) {
  return http.post(`/cover-letters/${id}/review`).then((res) => res.data)
}

/**
 * 코드 근거 확인을 끝낸 자소서(CHECK·DONE)의 강조 문장에서 면접 질문 3개를 만든다 (FR-1f AC67). 202로 `{ id, questionStatus: 'PENDING' }`.
 * 끝났는지는 fetchCoverLetter의 questionStatus로 보고, 만든 질문은 fetchInterview(분석)의 questions에 coverLetterId·coverLetterSentenceNo와 함께 나온다.
 * 404 COVER_LETTER_404, 409 COVER_LETTER_409(확인이 안 끝남·코드 문장 없음·이미 만들었거나 만드는 중, 이유는 message), 503 LLM_001.
 * @param {number} id 자소서 검증 ID
 * @returns {Promise<{ id: number, questionStatus: 'PENDING' }>}
 */
export function requestCoverLetterQuestions(id) {
  return http.post(`/cover-letters/${id}/interview-questions`).then((res) => res.data)
}
