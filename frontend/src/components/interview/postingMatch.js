// 면접 질문 중 채용 공고 키워드 쪽 질문 찾기 (UX-7 AC87). AI 없이 두 가지로 본다:
// 질문의 관련 카드가 공고 키워드 카드와 같거나, 질문 글에 키워드 말이 들어 있다(대소문자 무시)

/**
 * @param {{ question?: string, concepts?: { id: number }[] }} question 면접 질문
 * @param {{ keyword: string, conceptId: number }[]} keywords GET /api/users/me/career-readiness posting.keywords
 * @returns {string[]} 맞은 공고 키워드 (공고 순서, 중복 없음)
 */
export function postingKeywordsOf(question, keywords) {
  if (!question || !keywords?.length) return []
  const conceptIds = new Set((question.concepts ?? []).map((c) => c.id))
  const text = String(question.question ?? '').toLowerCase()
  const found = []
  for (const k of keywords) {
    const hit = conceptIds.has(k.conceptId) || (k.keyword && text.includes(k.keyword.toLowerCase()))
    if (hit && !found.includes(k.keyword)) found.push(k.keyword)
  }
  return found
}
