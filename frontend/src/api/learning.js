import http from '@/api/http'

// 학습 현황 (L-1c, docs/specs/L-1c-loop-close.md 3절). 로그인 필요.

/**
 * 내 학습 현황과 아직 풀지 않은 내 분석 퀴즈 (최신순 3개 + 전체 수).
 * @returns {Promise<{ learnedCount: number, readCount: number, wrongNoteCount: number, quizAccuracy: number|null, continueQuizzes: { analysisId: number, analysisTitle: string, quizId: number, questionCount: number, analysisCreatedAt: string }[], continueTotal: number, onboarding: { analyzed: boolean, quizzed: boolean, reviewed: boolean, flowRead: boolean, flowExplained: boolean, reviewDone: boolean }, todayReviewCount: number, dailyGoal: number, todayCount: number, streak: number, milestone: number|null, targetDate: string|null, plansBeforeTarget: number|null, nextConcept: object|null, nextReview: { date: string, count: number }|null, explainableFlows: { explained: number, goal: number }, quizAccuracy14d: number|null, reviewRetention14d: number|null, freezesLeft: number }>}
 */
export function fetchLearningSummary() {
  return http.get('/users/me/learning-summary').then((res) => res.data)
}

/**
 * 내가 만난 NCS 능력단위마다 학습 진척 (K-2b AC1, docs/specs/K-2b-ncs-learning.md 3절). 진척 낮은 순.
 * @returns {Promise<{ code: string, name: string, level: number, subClass: string, conceptCount: number, learnedCount: number, readCount: number, wrongNoteCount: number, progress: number }[]>}
 */
export function fetchNcsProgress() {
  return http.get('/users/me/ncs-progress').then((res) => res.data)
}

/**
 * 학습 달력 한 달과 연속 학습 (WP-7 AC23·AC24). month 'yyyy-MM'을 빼면 이번 달. 가입한 달 전·이번 달 뒤는 400 COMMON_400.
 * days는 그달의 가입일~오늘만 온다 (status: MET 목표 채움·FREEZE 쉬는 날·READ 미달이지만 읽음·NONE).
 * @returns {Promise<{ month: string, dailyGoal: number, todayCount: number, streak: number, freezesLeft: number, milestone: number|null, hasPrevious: boolean, days: { date: string, count: number, status: 'MET'|'FREEZE'|'READ'|'NONE' }[] }>}
 */
export function fetchLearningCalendar(month) {
  return http
    .get('/users/me/learning-calendar', { params: month ? { month } : {} })
    .then((res) => res.data)
}

/** AU-1 AC50 최근 weeks주(기본 12) 히트맵: { from, to, days: [{ date, quiz, review }] } (기록 없는 날은 없다) */
export function fetchLearningHeatmap(weeks) {
  return http
    .get('/users/me/learning-heatmap', { params: weeks ? { weeks } : {} })
    .then((res) => res.data)
}
