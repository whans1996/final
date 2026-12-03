// 오늘 AI 사용량 응답 (F-28a 3.2절). 남은 횟수를 바꾸려면 usage({ analysis: 0 })처럼 넘긴다.
export function usage({ analysis = 2, feedback = 7 } = {}) {
  return {
    date: '2026-12-04',
    resetsAt: '2026-12-05T00:00:00+09:00',
    items: [
      { kind: 'ANALYSIS', limit: 5, used: 5 - analysis, remaining: analysis },
      { kind: 'INTERVIEW_FEEDBACK', limit: 10, used: 10 - feedback, remaining: feedback },
    ],
  }
}
