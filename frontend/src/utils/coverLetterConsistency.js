// FR-1f AC68 자소서 질문의 답이 자소서 문장과 같은 이야기인지 (answer.rubric.consistency).
// 자소서 질문이 아니거나 판정이 없으면 null이라 아무것도 보이지 않는다. 색이 아니라 기호와 글자로 말한다 (EvidenceMark kind).

export const CONSISTENCY = Object.freeze({
  SAME: { kind: 'code', label: '자소서와 같은 이야기' },
  PARTIAL: { kind: 'partial', label: '자소서와 일부만 같은 이야기' },
  DIFFERENT: { kind: 'ai', label: '자소서와 다른 이야기' },
})

/** @returns {{ kind: string, label: string } | null} */
export function consistencyDef(value) {
  return CONSISTENCY[value] ?? null
}
