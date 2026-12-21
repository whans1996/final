// FR-1d AC44: 근거 줄이 없는 AI 문항은 확인 문제·퀴즈에 보이지 않는다.
// 정본은 BE다: 저장할 때 근거 없는 AI 문항을 숨김(hidden_at)으로 두어 퀴즈·제출·여정·팀 집계가 같은 문항을 본다.
// 여기서는 흐름 확인 단계가 받은 문항을 한 번 더 거른다 (돌아갈 단계 stepOrder가 없으면 뺀다).
// evidence는 보는 사람이 분석을 못 열면(팀 "퀴즈만 공유") null이라 분석 퀴즈 거르기에 쓰지 않는다 (PR 리뷰).
// - 규칙으로 만든 예측 문항(PREDICT_NEXT)은 코드 자체가 근거다
// - 응답에 근거 칸이 아예 없으면(옛 응답) 숨기지 않는다
export function isGroundedQuestion(question) {
  if (!question) return false
  if (question.type === 'PREDICT_NEXT') return true
  if (question.stepOrder != null) return true
  if (question.evidence != null) return true
  return !('evidence' in question) && !('stepOrder' in question)
}

/** 보일 문항과 숨긴 문항 수 */
export function groundedQuestions(questions) {
  const all = questions ?? []
  const shown = all.filter(isGroundedQuestion)
  return { questions: shown, hidden: all.length - shown.length }
}
