// FR-1a AC8 대기 화면의 예측 질문 "API가 몇 개일까?". 서버에 저장하지 않고 이 브라우저(localStorage)에만 둔다.
// 끝난 뒤 한눈에 방이 실제 API 수와 비교한다.

const KEY = (id) => `vn.predict.apis.${id}`

export const API_GUESSES = [
  { value: 'few', label: '1~5개', min: 0, max: 5 },
  { value: 'some', label: '6~15개', min: 6, max: 15 },
  { value: 'many', label: '16개 이상', min: 16, max: Infinity },
]

export function loadPrediction(analysisId) {
  try {
    const value = globalThis.localStorage?.getItem(KEY(analysisId))
    return API_GUESSES.some((g) => g.value === value) ? value : null
  } catch {
    return null
  }
}

export function savePrediction(analysisId, value) {
  try {
    globalThis.localStorage?.setItem(KEY(analysisId), value)
  } catch {
    // 저장소를 못 쓰면 비교만 빠진다
  }
}

/**
 * 예측과 실제 API 수 비교. 예측이 없으면 null.
 * @returns {{ label: string, correct: boolean, actualGuess: string } | null}
 */
export function comparePrediction(analysisId, actualCount) {
  const value = loadPrediction(analysisId)
  if (value == null || actualCount == null) return null
  const picked = API_GUESSES.find((g) => g.value === value)
  const actual = API_GUESSES.find((g) => actualCount >= g.min && actualCount <= g.max)
  return { label: picked.label, correct: picked === actual, actualGuess: actual?.label ?? '' }
}
