// 퀴즈 문항 신고 처리 (UC-2 R1 AC9~AC11, ADMIN).
import http from '@/api/http'

export const QUIZ_REPORT_PAGE_SIZE = 20

/**
 * 그 상태의 신고가 있는 문항 (문항마다 한 행, 최근 신고 순).
 * @param {{ status?: 'OPEN' | 'ACCEPTED' | 'REJECTED', page?: number, size?: number }} [query]
 * @returns {Promise<{ items: { questionId: number, analysisId: number, type: string, question: string, choices: string[], answerIndex: number, code: string | null, explanation: string | null, evidence: { path: string, quote: string } | null, reportCount: number, reasons: Record<string, number>, comments: string[], lastReportedAt: string, status: string }[], page: number, size: number, total: number }>}
 */
export function fetchQuizReports({ status = 'OPEN', page = 1, size = QUIZ_REPORT_PAGE_SIZE } = {}) {
  return http.get('/admin/quiz-reports', { params: { status, page, size } }).then((res) => res.data)
}

/** 열린 신고를 모두 인정하고 문항을 무효로 한다 (204). 404 QUIZ_002(열린 신고 없음). */
export function acceptQuizReport(questionId) {
  return http.post(`/admin/quiz-reports/${questionId}/accept`).then(() => undefined)
}

/** 열린 신고를 모두 기각한다 (204). 404 QUIZ_002. */
export function rejectQuizReport(questionId) {
  return http.post(`/admin/quiz-reports/${questionId}/reject`).then(() => undefined)
}
