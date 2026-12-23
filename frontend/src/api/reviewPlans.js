import http from '@/api/http'

// 복습 계획 (F-15, docs/specs/F-15-review-plan.md 3절). 로그인 필요 · 본인 계획만.

/**
 * @typedef {{ id: number, planDate: string, status: 'TODO' | 'DONE', reason: 'WRONG' | 'WISH' | 'MANUAL' | 'INTERVIEW' | 'NCS', doneAt: string | null, doneVia: 'CHECK' | 'QUIZ' | null, quizRequired: boolean, concept: object, myLearning: { learnedAt: string | null, nextPlanId: number | null, nextPlanDate: string | null } }} ReviewPlanItem
 */

/**
 * 기간 안의 계획과 밀린 복습. 기간을 생략하면 오늘부터 7일. 형식 오류·31일 초과는 400 COMMON_400.
 * @param {{ from?: string, to?: string }} [period] YYYY-MM-DD, 둘 다 주거나 둘 다 생략
 * @returns {Promise<{ today: string, from: string, to: string, overdue: ReviewPlanItem[], items: ReviewPlanItem[] }>}
 */
export function fetchReviewPlans({ from, to } = {}) {
  const params = from && to ? { from, to } : undefined
  return http.get('/review-plans', { params }).then((res) => res.data)
}

/**
 * 직접 추가 (201, reason MANUAL). planDate를 생략하면 내일. 이미 있으면 409 REVIEW_PLAN_409, 비공개·없는 카드는 404 CONCEPT_404.
 * @param {{ conceptId: number, planDate?: string }} body
 * @returns {Promise<ReviewPlanItem>}
 */
export function addReviewPlan({ conceptId, planDate }) {
  const body = planDate ? { conceptId, planDate } : { conceptId }
  return http.post('/review-plans', body).then((res) => res.data)
}

/**
 * 완료(DONE)·되돌림(TODO). 남의·없는 계획은 404 REVIEW_PLAN_404, 되돌릴 때 다른 TODO가 있으면 409.
 * @param {number} id
 * @param {'TODO' | 'DONE'} status
 * @returns {Promise<ReviewPlanItem>}
 */
export function updateReviewPlanStatus(id, status) {
  return http.patch(`/review-plans/${id}`, { status }).then((res) => res.data)
}

/**
 * TODO 계획의 날짜만 바꾼다 (WP-7 AC7). 오늘~오늘+365일 밖은 400, 완료한 계획은 409 REVIEW_PLAN_002,
 * 그 카드의 그날 계획이 있으면 409 REVIEW_PLAN_409.
 * @param {number} id
 * @param {string} planDate 'yyyy-MM-dd'
 * @returns {Promise<ReviewPlanItem>}
 */
export function changePlanDate(id, planDate) {
  return http.patch(`/review-plans/${id}`, { planDate }).then((res) => res.data)
}

/**
 * 삭제 (204). 남의·없는 계획은 404 REVIEW_PLAN_404.
 * @param {number} id
 * @param {{ keepalive?: boolean }} [options] keepalive면 페이지를 닫는 중에도 요청이 끝까지 가게 fetch keepalive로 보낸다 (UC-5 U16)
 */
export function deleteReviewPlan(id, { keepalive = false } = {}) {
  const config = keepalive ? { adapter: 'fetch', fetchOptions: { keepalive: true } } : undefined
  return http.delete(`/review-plans/${id}`, config).then(() => undefined)
}

/**
 * 능력단위로 담기 (K-2b AC5, 200). 학습함이 아니고 계획이 없는 연결 카드를 내 수준 먼저 최대 5장 그 날짜(생략하면 내일)의 TODO(reason NCS)로
 * 넣는다. 날짜가 범위 밖이면 400 COMMON_400, 없는 능력단위는 404 NCS_404.
 * @param {string} code 능력단위 코드
 * @param {{ planDate?: string }} [options]
 * @returns {Promise<{ added: ReviewPlanItem[], skippedLearned: number, skippedPlanned: number, remaining: number }>}
 */
export function addNcsUnitPlans(code, { planDate } = {}) {
  const body = planDate ? { planDate } : {}
  return http
    .post(`/review-plans/ncs-units/${encodeURIComponent(code)}`, body)
    .then((res) => res.data)
}

// ── WP-7 간격 복습 (docs/specs/WP-7-learning-loop.md 3절) ──

/**
 * 고른 카드들을 한 번에 복습에 담는다 (WP-7 AC29). 1~50개, 넘거나 비면 400.
 * @param {number[]} conceptIds
 * @returns {Promise<{ results: { conceptId: number, action: 'ADDED'|'ALREADY_PLANNED'|'NOT_PUBLISHED', planDate: string|null }[] }>}
 */
export function bulkAddReviewPlans(conceptIds) {
  return http.post('/review-plans/bulk', { conceptIds }).then((res) => res.data)
}

/** @typedef {'AGAIN' | 'HARD' | 'GOOD' | 'EASY'} ReviewGrade */

/**
 * 오늘 복습 (AC9): 밀린 TODO + 오늘 TODO, 날짜·id 순. 카드는 내 수준 요약·본문, 평가별 다음 날짜(gradePreview)를 함께 준다.
 * @returns {Promise<{ today: string, total: number, items: { plan: ReviewPlanItem & { step: number }, overdue: boolean, concept: { id: number, name: string, category: string, difficulty: string, summary: string, body: string | null, exampleCode: string | null }, gradePreview: Record<ReviewGrade, string>, prerequisites: { id: number, name: string, learned: boolean }[], myQuestions: object[] }[] }>}
 */
export function fetchTodayReview() {
  return http.get('/review-plans/today').then((res) => res.data)
}

/**
 * 4버튼 평가 (AC1). 다음 회차 TODO가 생긴다. 이미 평가했으면 409 REVIEW_PLAN_002.
 * @param {number} id
 * @param {ReviewGrade} grade
 * @returns {Promise<{ plan: ReviewPlanItem, nextPlan: ReviewPlanItem }>}
 */
export function gradeReviewPlan(id, grade) {
  return http.post(`/review-plans/${id}/grade`, { grade }).then((res) => res.data)
}

/**
 * 평가 되돌리기 (AC4). 다음 회차를 이미 평가했으면 409 REVIEW_PLAN_002.
 * @param {number} id
 * @returns {Promise<{ plan: ReviewPlanItem, nextPlan: null }>}
 */
export function undoGrade(id) {
  return http.delete(`/review-plans/${id}/grade`).then((res) => res.data)
}

/**
 * 네 버튼의 다음 날짜 (AC3). 저장하지 않는다.
 * @param {number} id
 * @returns {Promise<{ planId: number, step: number, targetDate: string | null, dates: Record<ReviewGrade, string> }>}
 */
export function fetchGradePreview(id) {
  return http.get(`/review-plans/${id}/grade-preview`).then((res) => res.data)
}
