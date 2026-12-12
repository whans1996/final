// 오늘 AI 사용량 응답 (F-28a 3.2절, F-28b 파일 설명). 남은 횟수를 바꾸려면 usage({ analysis: 0 })처럼 넘긴다.
// resetsAt은 기본으로 다음 날 0시(UTC)라, 날짜가 지나도 테스트가 "이미 지난 값"으로 보지 않는다 (Codex P2 반영 뒤 store가 지난 값을 버린다).
// 서버처럼 같은 날에는 부를 때마다 같은 값이다 (LevelSwitcher는 resetsAt이 바뀌면 수준 목록을 다시 읽는다, WP-2 계약 점검).
// aiAvailable=false는 비상 스위치·서비스 전체 하루 상한 (WP-2 AC22).
export function usage({
  analysis = 2,
  feedback = 7,
  file = 13,
  coverLetter = 4,
  // #458 실행 흐름. 넘길 때만 항목을 넣는다 (기존 패널 테스트의 행 수를 바꾸지 않게)
  flow,
  resetsAt,
  aiAvailable = true,
} = {}) {
  return {
    date: '2026-12-04',
    resetsAt: resetsAt ?? nextDayStart(),
    aiAvailable,
    items: [
      { kind: 'ANALYSIS', limit: 5, used: 5 - analysis, remaining: analysis },
      { kind: 'INTERVIEW_FEEDBACK', limit: 10, used: 10 - feedback, remaining: feedback },
      // F-28b AC9
      { kind: 'FILE_EXPLANATION', limit: 20, used: 20 - file, remaining: file },
      // WP-9 AC8
      { kind: 'COVER_LETTER', limit: 5, used: 5 - coverLetter, remaining: coverLetter },
      ...(flow === undefined
        ? []
        : [{ kind: 'FLOW', limit: 20, used: 20 - flow, remaining: flow }]),
    ],
  }
}

function nextDayStart() {
  const day = 24 * 60 * 60 * 1000
  return new Date((Math.floor(Date.now() / day) + 1) * day).toISOString()
}
