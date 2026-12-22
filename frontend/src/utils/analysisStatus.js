// 분석 단계의 화면 라벨 (docs/specs/F-05a-analysis-request-zip.md 5.1절). 단계가 늘면 여기에 더한다.

export const STATUS_LABELS = {
  QUEUED: '대기 중',
  FETCHING: '코드 수집 중',
  FILTERING: '파일 검사 중',
  SELECTING: '중요한 파일 고르는 중',
  EXPLAINING: '설명 생성 중',
  EXTRACTING: '개념 추출 중',
  QUIZ: '퀴즈 생성 중',
  DONE: '분석 완료',
  FAILED: '분석 실패',
}

/** DONE·FAILED가 아니면 진행 중 (폴링·진행률 막대 표시 기준). */
export function isInProgress(status) {
  return status !== 'DONE' && status !== 'FAILED'
}

/** 상태 배지 색 (DONE 초록·FAILED 빨강·그 밖 파랑). 분석 상세 배지와 내 분석 목록이 함께 쓴다 (NU-1e) */
export function statusTone(status) {
  if (status === 'DONE') return 'success'
  if (status === 'FAILED') return 'danger'
  return 'primary'
}

/** 흐름을 고르는 중이거나 만드는 중인 단원이 있는가 (흐름 단원 목록 응답) */
export function isMakingFlows(list) {
  return (
    ['PENDING', 'RUNNING'].includes(list?.status) ||
    (list?.units ?? []).some((u) => u.status === 'PENDING')
  )
}

/** 끝난 분석에서도 뒤에서 바뀌는 값. 흐름이 완성되면 스택별 깊이도 달라진다 (AS-1 AC1) */
export function changingFields(detail) {
  const { fileCount, explainedFileCount, liteMode, stackDepths } = detail
  return { fileCount, explainedFileCount, liteMode, stackDepths }
}
