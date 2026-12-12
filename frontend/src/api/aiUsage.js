import http from '@/api/http'

// 오늘 AI 사용량 (F-28a, docs/specs/F-28a-ai-usage-progress.md 3.2절. FILE_EXPLANATION은 F-28b)

/**
 * 오늘(Asia/Seoul) 기능별 하루 한도·쓴 횟수·남은 횟수. 실패한 요청은 세지 않는다.
 * aiAvailable=false면 비상 스위치·서비스 전체 하루 상한으로 AI 요청을 받지 않는다 (WP-2 AC22).
 * @returns {Promise<{ date: string, resetsAt: string, aiAvailable: boolean, items: { kind: 'ANALYSIS'|'INTERVIEW_FEEDBACK'|'FILE_EXPLANATION'|'SELF_EXPLANATION'|'COVER_LETTER'|'QA'|'FLOW'|'WRONG_EXPLANATION'|'RECOMMENDATION', limit: number, used: number, remaining: number }[] }>}
 */
export function fetchAiUsage({ signal } = {}) {
  return http.get('/users/me/ai-usage', { signal }).then((res) => res.data)
}
