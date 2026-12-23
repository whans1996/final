// WP-13a G4 학습 상태 이름·배지 tone 한 곳 (spec 2절 표). 평가 말("모름"·"실패")을 쓰지 않는다.
// 칩 순서는 BE 우선순위와 같고, 끝의 NONE(처음)은 배지가 없는 카드를 거르는 필터 값이다.
export const LEARNING_STATUSES = [
  { value: 'WRONG', label: '오답 있음', tone: 'danger' },
  { value: 'PLANNED', label: '복습 예정', tone: 'warning' },
  { value: 'LEARNED', label: '학습함', tone: 'success' },
  { value: 'READ', label: '읽음', tone: 'info' },
]

export const STATUS_FILTERS = [
  { value: '', label: '전체' },
  ...LEARNING_STATUSES.map(({ value, label }) => ({ value, label })),
  { value: 'NONE', label: '처음' },
]

/** 상태 값 → { value, label, tone }. null·모르는 값이면 null (배지 없음). */
export function learningStatusOf(value) {
  return LEARNING_STATUSES.find((s) => s.value === value) ?? null
}
