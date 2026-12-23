import http from '@/api/http'

/**
 * 관리자 설명 신고·수준 지표 (WP-6 F4 AC25). days는 7·30·90 (서버는 1~90).
 * @returns {Promise<{ days: number, levels: { level: string, explanationSets: number, reports: { CODE_MISMATCH: number, HARD_TO_UNDERSTAND: number, LEVEL_MISMATCH: number }, levelMismatchRate: number }[], switches: { from: string, to: string, count: number }[] }>}
 */
export function fetchExplanationReportStats(days, { signal } = {}) {
  return http
    .get('/admin/explanation-reports/stats', { params: { days }, signal })
    .then((res) => res.data)
}
