// FR-1f AC68 자소서 질문의 답이 자소서 문장과 같은 이야기인지 (answer.rubric.consistency).
// 자소서 질문이 아니거나 판정이 없으면 null이라 아무것도 보이지 않는다. LLM 판정이라 근거 기호(EvidenceMark ■ "코드로 확인")를
// 쓰지 않고 상태 아이콘(StateIcon)과 글자로 말한다 (FR-1f 리뷰).

export const CONSISTENCY = Object.freeze({
  SAME: { state: 'done', label: '자소서와 같은 이야기' },
  PARTIAL: { state: 'partial', label: '자소서와 일부만 같은 이야기' },
  DIFFERENT: { state: 'wrong', label: '자소서와 다른 이야기' },
})

/** @returns {{ state: 'done'|'partial'|'wrong', label: string } | null} */
export function consistencyDef(value) {
  return CONSISTENCY[value] ?? null
}
