// FR-1d AC44: 근거 줄이 없는 AI 문항은 확인 문제·퀴즈에 보이지 않는다 (흐름 확인·분석 퀴즈 둘 다).
// - 분석 퀴즈 문항: 근거 코드 위치(evidence, BE가 그 분석 파일에서 찾은 것)가 있어야 한다
// - 흐름 확인 문항: 틀리면 돌아갈 단계(stepOrder)가 있어야 한다. 규칙으로 만든 예측 문항(PREDICT_NEXT)은 코드 자체가 근거다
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
