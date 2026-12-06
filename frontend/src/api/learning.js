import http from '@/api/http'

// 학습 현황 (L-1c, docs/specs/L-1c-loop-close.md 3절). 로그인 필요.

/**
 * 내 학습 현황과 아직 풀지 않은 내 분석 퀴즈 (최신순 3개 + 전체 수).
 * @returns {Promise<{ learnedCount: number, readCount: number, wrongNoteCount: number, quizAccuracy: number|null, continueQuizzes: { analysisId: number, analysisTitle: string, quizId: number, questionCount: number, analysisCreatedAt: string }[], continueTotal: number, onboarding: { analyzed: boolean, quizzed: boolean, reviewed: boolean } }>}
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
