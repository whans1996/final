// 분석 진행 단계 (F-28a AC8, #113). 상태·진행률·개수로 7단계의 done·current·pending·failed를 만든다.
// 진행률 경계는 AnalysisPipeline의 단계 진입 값과 같다 (spec 5.3절): FETCHING 5, FILTERING 15, SELECTING 25,
// EXPLAINING 40, 개요 저장 45, 파일 설명 ~69, EXTRACTING 70, QUIZ 85.

export const ANALYSIS_STEPS = [
  { key: 'fetch', label: '받기' },
  { key: 'filter', label: '거르기' },
  { key: 'select', label: '고르기' },
  { key: 'overview', label: '개요' },
  { key: 'files', label: '파일 설명' },
  { key: 'concepts', label: '개념' },
  { key: 'quiz', label: '퀴즈' },
]

const STATUS_INDEX = { FETCHING: 0, FILTERING: 1, SELECTING: 2, EXTRACTING: 5, QUIZ: 6 }

// FAILED일 때 멈춘 단계: 진행률이 이 값 이상인 마지막 단계
const PROGRESS_FLOORS = [0, 15, 25, 40, 45, 70, 85]

function failedIndex(progress) {
  const value = Number(progress) || 0
  let index = 0
  PROGRESS_FLOORS.forEach((floor, i) => {
    if (value >= floor) index = i
  })
  return index
}

function currentIndex(status, overviewReady) {
  if (status === 'EXPLAINING') return overviewReady ? 4 : 3
  return STATUS_INDEX[status] ?? null
}

/**
 * @param {{ status: string, progress?: number, overviewReady?: boolean, selectedFileCount?: number, explainedFileCount?: number }} s
 * @returns {{ key: string, label: string, state: 'done'|'current'|'pending'|'failed' }[]}
 */
export function analysisSteps(s) {
  const status = s?.status
  let stateAt
  if (status === 'DONE') {
    stateAt = () => 'done'
  } else if (status === 'FAILED') {
    const at = failedIndex(s.progress)
    stateAt = (i) => (i < at ? 'done' : i === at ? 'failed' : 'pending')
  } else {
    const at = currentIndex(status, s?.overviewReady === true)
    stateAt = (i) => (at === null ? 'pending' : i < at ? 'done' : i === at ? 'current' : 'pending')
  }
  const selected = s?.selectedFileCount ?? 0
  return ANALYSIS_STEPS.map((step, i) => {
    const state = stateAt(i)
    const label =
      step.key === 'files' && state !== 'pending' && selected > 0
        ? `${step.label} ${s.explainedFileCount ?? 0}/${selected}`
        : step.label
    return { key: step.key, label, state }
  })
}
