import http from '@/api/http'

// 학습 현황 (L-1c, docs/specs/L-1c-loop-close.md 3절). 로그인 필요.

/**
 * 내 학습 현황과 아직 풀지 않은 내 분석 퀴즈 (최신순 3개 + 전체 수).
 * @returns {Promise<{ learnedCount: number, readCount: number, wrongNoteCount: number, quizAccuracy: number|null, continueQuizzes: { analysisId: number, analysisTitle: string, quizId: number, questionCount: number, analysisCreatedAt: string }[], continueTotal: number }>}
 */
export function fetchLearningSummary() {
  return http.get('/users/me/learning-summary').then((res) => res.data)
}
