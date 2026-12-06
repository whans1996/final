// 간격 복습 4버튼 (WP-7 AC1·AC3·AC10). 순서가 단축키 1~4다.
export const GRADES = [
  { value: 'AGAIN', label: '다시', key: '1' },
  { value: 'HARD', label: '어려움', key: '2' },
  { value: 'GOOD', label: '알았음', key: '3' },
  { value: 'EASY', label: '쉬움', key: '4' },
]

/** '2026-12-21' → '12월 21일' (날짜만, 시간대 영향 없이) */
export function monthDayLabel(date) {
  if (!date) return ''
  const [, m, d] = date.split('-').map(Number)
  return `${m}월 ${d}일`
}
