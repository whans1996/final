import http from '@/api/http'

// 개념 카드 목록·검색 (F-09)·상세 (F-10)·리뷰 (F-11)·찜 (F-12). 각 spec 3절. 목록·상세·리뷰 목록·찜 목록은 로그인 없이 부를 수 있다.

const isEmpty = (value) => value === undefined || value === null || value === ''

/**
 * 공개 카드 목록. 빈 값(빈 문자열·null·undefined)은 쿼리에서 뺀다.
 * K-2a: ncsUnit(능력단위 코드)로 거르고, sort를 주지 않으면 BE가 로그인이면 LEVEL_FIRST·비로그인이면 POPULAR로 정렬한다.
 * WP-13a: status(내 학습 상태, NONE = 처음)·scope(ALL·MINE 내 카드)로 거른다. 로그인하면 항목마다 learningStatus·wished·hasNote를
 * 채우고 비로그인이면 셋 다 null이다 (status·scope는 BE가 무시).
 * @param {{ keyword?: string, category?: string, difficulty?: string, sort?: 'POPULAR'|'LATEST'|'LEVEL_FIRST', ncsUnit?: string, status?: 'WRONG'|'PLANNED'|'LEARNED'|'READ'|'NONE', scope?: 'ALL'|'MINE', page?: number, size?: number }} query
 * @param {{ signal?: AbortSignal }} [options] 취소용 signal (V-4)
 * @returns {Promise<{ items: { id: number, name: string, category: string, difficulty: string, summary: string, wishCount: number, avgRating: number, learningStatus: 'WRONG'|'PLANNED'|'LEARNED'|'READ'|null, wished: boolean|null, hasNote: boolean|null }[], page: number, size: number, total: number }>}
 */
export function fetchConcepts(
  { keyword, category, difficulty, sort, ncsUnit, status, scope, page, size } = {},
  { signal } = {},
) {
  const params = Object.fromEntries(
    Object.entries({
      keyword,
      category,
      difficulty,
      sort,
      ncsUnit,
      status,
      scope,
      page,
      size,
    }).filter(([, value]) => !isEmpty(value)),
  )
  return http.get('/concepts', { params, signal }).then((res) => res.data)
}

/**
 * 공개 카드 상세 (F-10). 로그인 상태면 인터셉터가 토큰을 붙여 appearances가 채워진다.
 * 없거나 비공개 카드면 404 CONCEPT_404.
 * WP-13a: learningStatus는 내 학습 상태 (처음·비로그인이면 null).
 * K-1: viewerLevel은 로그인 회원의 수준(비로그인이면 null), levels는 언제나 BEGINNER·JUNIOR·SENIOR 순 3개이고
 * 없는 summary·body는 null이다. 화면은 viewerLevel의 body가 있으면 그것을, 없으면 공통 body + 그 수준 summary를 보인다.
 * @param {number} id
 * @returns {Promise<{ id: number, name: string, category: string, difficulty: string, summary: string, body: string|null, exampleCode: string|null, referenceUrl: string|null, wishCount: number, wished: boolean, avgRating: number, appearances: { analysisId: number, analysisTitle: string, fileId: number|null, filePath: string|null, lineHint: string|null, contextNote: string|null, startLine: number|null, endLine: number|null, grade: 'CODE'|'AI' }[], related: { id: number, name: string, category: string, difficulty: string, summary: string, wishCount: number, avgRating: number }[], viewerLevel: 'BEGINNER'|'JUNIOR'|'SENIOR'|null, levels: { level: 'BEGINNER'|'JUNIOR'|'SENIOR', summary: string|null, body: string|null }[], ncsUnits: { code: string, name: string, level: number, subClass: string }[], learningStatus: 'WRONG'|'PLANNED'|'LEARNED'|'READ'|null }>}
 */
export function fetchConcept(id) {
  return http.get(`/concepts/${id}`).then((res) => res.data)
}

// ── 카드 리뷰 (F-11, spec 3절). 목록만 공개, 나머지는 로그인 필요 ──

/**
 * @typedef {{ id: number, rating: number, content: string, authorId: number|null, authorNickname: string, createdAt: string }} ConceptReview
 * @typedef {{ rating: number, content: string }} ConceptReviewBody
 * @typedef {{ review: ConceptReview, avgRating: number, reviewCount: number }} ConceptReviewSaved
 */

/**
 * 카드 리뷰 목록 (최신순).
 * @param {number} conceptId
 * @param {{ page?: number, size?: number }} query
 * @returns {Promise<{ items: ConceptReview[], page: number, size: number, total: number }>}
 */
export function fetchReviews(conceptId, { page, size } = {}) {
  const params = Object.fromEntries(
    Object.entries({ page, size }).filter(([, value]) => !isEmpty(value)),
  )
  return http.get(`/concepts/${conceptId}/reviews`, { params }).then((res) => res.data)
}

/**
 * 이 카드에 내가 쓴 리뷰. 없으면(204) null.
 * @param {number} conceptId
 * @returns {Promise<ConceptReview|null>}
 */
export function fetchMyReview(conceptId) {
  return http
    .get(`/concepts/${conceptId}/reviews/me`)
    .then((res) => (res.status === 204 || !res.data ? null : res.data))
}

/**
 * 리뷰 작성. 400 COMMON_400(details), 409 CONCEPT_409.
 * @param {number} conceptId
 * @param {ConceptReviewBody} body
 * @returns {Promise<ConceptReviewSaved>}
 */
export function createReview(conceptId, { rating, content }) {
  return http.post(`/concepts/${conceptId}/reviews`, { rating, content }).then((res) => res.data)
}

/**
 * 내 리뷰 수정. 404 CONCEPT_001(내 리뷰 없음).
 * @param {number} conceptId
 * @param {ConceptReviewBody} body
 * @returns {Promise<ConceptReviewSaved>}
 */
export function updateReview(conceptId, { rating, content }) {
  return http.put(`/concepts/${conceptId}/reviews/me`, { rating, content }).then((res) => res.data)
}

/**
 * 내 리뷰 삭제. 다시 계산한 평점을 돌려준다.
 * @param {number} conceptId
 * @returns {Promise<{ avgRating: number, reviewCount: number }>}
 */
export function deleteReview(conceptId) {
  return http.delete(`/concepts/${conceptId}/reviews/me`).then((res) => res.data)
}

// ── 카드 찜 (F-12, spec 3절). 찜·해제는 로그인 필요, 회원의 찜 목록은 공개 ──

/**
 * @typedef {{ wished: boolean, wishCount: number, reviewPlanDate: string|null }} ConceptWishResult
 */

/**
 * 카드 찜 (멱등). 새로 복습 계획이 생겼으면 reviewPlanDate에 날짜. 404 CONCEPT_404.
 * @param {number} conceptId
 * @returns {Promise<ConceptWishResult>}
 */
export function wishConcept(conceptId) {
  return http.post(`/concepts/${conceptId}/wish`).then((res) => res.data)
}

/**
 * 카드 찜 해제 (멱등). 바뀐 찜 수를 돌려준다.
 * @param {number} conceptId
 * @returns {Promise<ConceptWishResult>}
 */
export function unwishConcept(conceptId) {
  return http.delete(`/concepts/${conceptId}/wish`).then((res) => res.data)
}

/**
 * 회원이 찜한 공개 카드 (찜한 시각 최신순). 404 USER_404.
 * @param {number} userId
 * @param {{ page?: number, size?: number }} query
 * @returns {Promise<{ items: { id: number, name: string, category: string, difficulty: string, summary: string, wishCount: number, avgRating: number }[], page: number, size: number, total: number }>}
 */
export function fetchUserWishes(userId, { page, size } = {}) {
  const params = Object.fromEntries(
    Object.entries({ page, size }).filter(([, value]) => !isEmpty(value)),
  )
  return http.get(`/users/${userId}/wishes`, { params }).then((res) => res.data)
}

// ── 카드 확인 문항 (WP-13a G6, spec 3절). 공개 ──

/**
 * 카드 요약으로 만든 4지선다. 정답은 conceptId가 묻는 카드와 같은 보기다. 보기 text의 카드 이름은 ○○로 가려 온다.
 * 없거나 비공개 카드면 404 CONCEPT_404.
 * @param {number} id
 * @returns {Promise<{ conceptId: number, question: string, choices: { conceptId: number, name: string, text: string }[] }>}
 */
export function fetchConceptCheck(id) {
  return http.get(`/concepts/${id}/check`).then((res) => res.data)
}

// ── 카드 내 메모 (WP-13a I8, spec 3절). 로그인 필요, 본인 메모만 ──

/**
 * 내 메모. 없으면 { content: null, updatedAt: null }.
 * @param {number} id
 * @returns {Promise<{ content: string|null, updatedAt: string|null }>}
 */
export function fetchConceptNote(id) {
  return http.get(`/concepts/${id}/note`).then((res) => res.data)
}

/**
 * 메모 저장 (없으면 만들고 있으면 바꿈). 400 COMMON_400(details.content), 404 CONCEPT_404.
 * @param {number} id
 * @param {string} content 앞뒤 공백을 뺀 1~2,000자
 * @returns {Promise<{ content: string, updatedAt: string }>}
 */
export function saveConceptNote(id, content) {
  return http.put(`/concepts/${id}/note`, { content }).then((res) => res.data)
}

/**
 * 메모 삭제 (없어도 204).
 * @param {number} id
 * @returns {Promise<void>}
 */
export function deleteConceptNote(id) {
  return http.delete(`/concepts/${id}/note`).then(() => undefined)
}

// ── 내 문항 (WP-7 AC13, I5). 본인만 보고 고친다. 공개 카드가 아니면 404 CONCEPT_404, 남의 문항은 404 QUIZ_404 ──

/**
 * @typedef {{ id: number, type: 'OX'|'MCQ', question: string, choices: string[], answerIndex: number, explanation: string|null }} MyQuestion
 * @typedef {{ type: 'OX'|'MCQ', question: string, choices: string[], answerIndex: number, explanation: string|null }} MyQuestionBody
 */

/**
 * 그 카드의 내 문항 (만든 순).
 * @param {number} id 카드 id
 * @returns {Promise<{ items: MyQuestion[] }>}
 */
export function fetchMyQuestions(id) {
  return http.get(`/concepts/${id}/my-questions`).then((res) => res.data)
}

/**
 * 만들기 (201). OX 선지 2·MCQ 선지 4, 질문 5~300자는 400 COMMON_400(details), 카드마다 20개 넘으면 409 CONCEPT_005.
 * @param {number} id 카드 id
 * @param {MyQuestionBody} body
 * @returns {Promise<MyQuestion>}
 */
export function createMyQuestion(id, body) {
  return http.post(`/concepts/${id}/my-questions`, body).then((res) => res.data)
}

/**
 * 고치기.
 * @param {number} id 카드 id
 * @param {number} questionId
 * @param {MyQuestionBody} body
 * @returns {Promise<MyQuestion>}
 */
export function updateMyQuestion(id, questionId, body) {
  return http.put(`/concepts/${id}/my-questions/${questionId}`, body).then((res) => res.data)
}

/**
 * 지우기 (204).
 * @param {number} id 카드 id
 * @param {number} questionId
 * @returns {Promise<void>}
 */
export function deleteMyQuestion(id, questionId) {
  return http.delete(`/concepts/${id}/my-questions/${questionId}`).then(() => undefined)
}

// ── 내 말로 설명하기 (WP-7 AC32·AC33, G10) ──

/**
 * 카드를 내 말로 설명한 글을 보내 피드백을 요청한다 (202, 하루 20회 CONCEPT_004, 글 30~1000자 COMMON_400).
 * @returns {Promise<{ id: number, status: 'PENDING' }>}
 */
export function requestSelfExplanation(id, text) {
  return http.post(`/concepts/${id}/self-explanations`, { text }).then((res) => res.data)
}

/**
 * 내 설명 하나 (본인만). PENDING이면 2초마다 다시 부른다.
 * @returns {Promise<{ id: number, conceptId: number, status: 'PENDING'|'DONE'|'FAILED', text: string,
 *   result: { covered: string[], missing: string[], incorrect: string[], suggestedGrade: 'AGAIN'|'HARD'|'GOOD'|'EASY', feedback: string } | null,
 *   errorCode: string | null, requestedAt: string }>}
 */
export function fetchSelfExplanation(explanationId) {
  return http.get(`/self-explanations/${explanationId}`).then((res) => res.data)
}

/** 그 카드의 내 설명 (지운 것 빼고 최근 순 5개) → { items } */
export function fetchMySelfExplanations(id) {
  return http.get(`/concepts/${id}/self-explanations`).then((res) => res.data)
}

/** 내 설명 지우기 (글·결과를 지운다. 오늘 사용 횟수는 그대로) */
export function deleteSelfExplanation(explanationId) {
  return http.delete(`/self-explanations/${explanationId}`).then(() => undefined)
}

// ── 개념 카드 트랙 (UX-7 AC74). 로그인 없이 부를 수 있고, 로그인하면 내 진행(readCount·read)이 채워진다 ──

/**
 * 트랙 목록 (정해진 순서). readCount는 트랙 카드 중 한 번이라도 읽은 수 (비로그인 0).
 * @returns {Promise<{ key: string, name: string, description: string, cardCount: number, readCount: number }[]>}
 */
export function fetchConceptTracks() {
  return http.get('/concept-tracks').then((res) => res.data)
}

/**
 * 트랙 상세. 카드는 읽는 순서이고 nextConceptId는 아직 읽지 않은 첫 카드(모두 읽었으면 null). 없는 key면 404 CONCEPT_007.
 * @param {string} key
 * @returns {Promise<{ key: string, name: string, description: string, cardCount: number, readCount: number, nextConceptId: number|null, cards: { id: number, name: string, category: string, difficulty: 'BEGINNER'|'JUNIOR'|'SENIOR', summaryBeginner: string, read: boolean }[] }>}
 */
export function fetchConceptTrack(key) {
  return http.get(`/concept-tracks/${encodeURIComponent(key)}`).then((res) => res.data)
}
