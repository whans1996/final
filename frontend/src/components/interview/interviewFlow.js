// 면접 흐름 (AU-1 AC42·AC44·AC45). 질문 유형 라벨, 답의 3요소, 리허설에서 다음 꼬리 질문 고르기.

/** 질문 유형 라벨 (AC42). 옛 질문은 서버가 범주로 매핑한 type을 준다. type이 없으면 범주로 매핑한다. */
const TYPE_LABELS = {
  DESIGN: '설계 이유',
  TROUBLESHOOT: '문제 해결',
  FUNDAMENTAL: '기초 개념',
  IMPROVEMENT: '개선',
}

const CATEGORY_TYPES = {
  STRUCTURE: 'DESIGN',
  TECH_CHOICE: 'DESIGN',
  FLOW: 'FUNDAMENTAL',
  NOT_MINE: 'FUNDAMENTAL',
  LIMITATION: 'IMPROVEMENT',
}

export function questionType(question) {
  return question?.type ?? CATEGORY_TYPES[question?.category] ?? 'FUNDAMENTAL'
}

export function typeLabel(question) {
  return TYPE_LABELS[questionType(question)]
}

/** 답에 들어갈 3요소 (AC44) — 순서대로 보인다. */
export const ELEMENTS = [
  { key: 'evidence', label: '근거', hint: '내 코드에서 무엇을 왜' },
  { key: 'alternative', label: '대안 비교', hint: '다른 방법과 비교' },
  { key: 'result', label: '결과·검증', hint: '결과 또는 확인한 방법' },
]

/** 빠진 요소를 파고드는 꼬리 질문 방향 */
const ELEMENT_INTENTS = { evidence: 'WHY', alternative: 'ALTERNATIVE', result: 'VERIFY' }

/** 3요소 중 들어간 수. 3요소가 없는 피드백(옛 답)은 null. */
export function elementsMet(feedback) {
  const elements = feedback?.elements
  if (!elements) return null
  return ELEMENTS.filter((e) => elements[e.key]).length
}

/** 저장 꼬리 질문 한 묶음의 상한 (대표 질문 + 꼬리 최대 3개, AC45) */
export const MAX_FOLLOW_UPS = 3

/**
 * 리허설에서 다음 꼬리 질문 (AC45). 이미 물은 것(asked: 'feedback' 또는 저장 꼬리 번호)은 빼고 3개까지.
 * 1) 대표 질문 피드백의 꼬리 질문(followUp)이 있으면 그것 (원래 답 id로 답한다)
 * 2) 저장한 꼬리 질문 중 빠진 요소를 파고드는 것 (근거 → 왜, 대안 → 대안, 결과 → 검증)
 * 3) 남은 저장 꼬리 질문 (저장 순서 = 왜 → 대안 → 검증 → 한계·원리)
 * @param {{ followUps?: { question: string, intent: string, keyPoints: string[] }[] }} question
 * @param {object|null} feedback 대표 질문 답의 피드백 (DONE일 때)
 * @param {(string|number)[]} asked
 * @returns {{ kind: 'feedback', question: string } | { kind: 'stored', no: number, question: string, keyPoints: string[] } | null}
 */
export function nextFollowUp(question, feedback, asked = []) {
  if (asked.length >= MAX_FOLLOW_UPS) return null
  if (feedback?.followUp && !asked.includes('feedback')) {
    return { kind: 'feedback', question: feedback.followUp }
  }
  const stored = (question?.followUps ?? [])
    .map((f, i) => ({ ...f, no: i + 1 }))
    .filter((f) => !asked.includes(f.no))
  if (!stored.length) return null
  const missing = ELEMENTS.filter((e) => feedback?.elements && !feedback.elements[e.key]).map(
    (e) => ELEMENT_INTENTS[e.key],
  )
  const pick = stored.find((f) => missing.includes(f.intent)) ?? stored[0]
  return { kind: 'stored', no: pick.no, question: pick.question, keyPoints: pick.keyPoints ?? [] }
}

/** 대표 질문에 한 답인가 (피드백 꼬리 답·저장 꼬리 답이 아님) */
export function isOriginalAnswer(answer) {
  return answer?.followUpOf == null && answer?.followUpNo == null
}
