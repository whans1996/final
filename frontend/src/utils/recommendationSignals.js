// 추천 신호(RecommendationItemResponse.signals) → 이름표. 카드와 목록이 함께 쓴다
export function signalBadges(signals) {
  const s = signals ?? {}
  const list = []
  if (s.wrongCount > 0) list.push({ key: 'wrong', label: `오답 ${s.wrongCount}회` })
  if (s.inMyCode) list.push({ key: 'code', label: '내 코드' })
  if (s.wishedCategory) list.push({ key: 'wish', label: '찜한 분야' })
  if (s.levelFit === 1) list.push({ key: 'level', label: '수준 맞음' })
  return list
}
