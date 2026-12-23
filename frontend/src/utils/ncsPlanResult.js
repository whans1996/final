// "능력단위로 담기" 결과 문구 (K-2b AC12). 복습 계획 화면(NcsPlanAdder)과 직무 역량 지도 역 팝오버(WP-8 AC22)가 같은 문구를 쓴다.

/**
 * @param {{ added: unknown[], skippedLearned: number, skippedPlanned: number, remaining: number }} result POST /api/review-plans/ncs-units/{code} 응답
 * @returns {{ added: string, skipped: string, remaining: string }} 빈 문자열이면 그 줄을 보이지 않는다
 */
export function ncsPlanResultText(result) {
  const parts = []
  if (result.skippedLearned > 0) parts.push(`학습함 ${result.skippedLearned}장`)
  if (result.skippedPlanned > 0) parts.push(`이미 계획 ${result.skippedPlanned}장`)
  return {
    added:
      result.added.length > 0 ? `${result.added.length}장을 담았어요.` : '새로 담을 카드가 없어요.',
    skipped: parts.length > 0 ? `${parts.join('·')}은 건너뛰었어요.` : '',
    remaining:
      result.remaining > 0 ? `남은 카드 ${result.remaining}장 · 다시 누르면 이어서 담아요.` : '',
  }
}
