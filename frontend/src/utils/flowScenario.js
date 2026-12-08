// WP-5 AC23 실행 흐름 시나리오: NORMAL(정상 경로, 예전 흐름은 값이 없어 이것)·FAILURE(실패 경로).
// 같은 API의 정상·실패 경로 흐름은 따로 있을 수 있으므로 흐름 하나는 "메서드 경로 시나리오"로 가른다.

export const SCENARIOS = ['NORMAL', 'FAILURE']

export const SCENARIO_LABELS = { NORMAL: '정상', FAILURE: '실패 경로' }

/** 흐름·요청 항목의 시나리오. 값이 없거나 모르면 NORMAL. */
export function scenarioOf(item) {
  return item?.scenario === 'FAILURE' ? 'FAILURE' : 'NORMAL'
}

export function scenarioLabel(scenario) {
  return SCENARIO_LABELS[scenario] ?? SCENARIO_LABELS.NORMAL
}

/** API 하나 (`POST /api/todos`). */
export function apiKey(item) {
  return `${item.method} ${item.path}`
}

/** 흐름 하나 (`POST /api/todos FAILURE`). */
export function flowKey(item) {
  return `${apiKey(item)} ${scenarioOf(item)}`
}
