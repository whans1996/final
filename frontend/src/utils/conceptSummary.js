// 수준별 카드 요약 (UX-7 AC16). BE ConceptSummaryResponse의 summaryBeginner(입문 요약, 없으면 null)를 쓴다.
// 입문(BEGINNER)이면 입문 요약, 없거나 다른 수준이면 기본 summary.

/**
 * @param {{ summary?: string, summaryBeginner?: string | null } | null} concept
 * @param {string | null | undefined} level BEGINNER·JUNIOR·SENIOR
 */
export function summaryForLevel(concept, level) {
  if (!concept) return ''
  if (level === 'BEGINNER' && concept.summaryBeginner) return concept.summaryBeginner
  return concept.summary ?? ''
}
