// WP-5 AC8 흐름 단계 근거 등급(BE grade)의 판정 이유 한 줄. 색이 아니라 ■□ 글자와 이 문구로 구분한다.
// BE는 이유를 따로 주지 않으므로 단계의 startLine·fileId와 앞 단계 파일로 다시 쓴다 (판정 규칙은 BE FlowEvidenceGrader).

/** `L40-52` (한 줄이면 `L40`). */
export function shortLines(startLine, endLine) {
  return endLine == null || endLine === startLine ? `L${startLine}` : `L${startLine}-${endLine}`
}

/**
 * @param {{ symbol?: string|null, fileId?: number|null, startLine?: number|null, endLine?: number|null, grade?: string }} step
 * @param {{ fileId?: number|null } | null} previous 앞 단계 (1단계면 null)
 * @returns {string} 등급이 없으면(예전 응답) 빈 문자열
 */
export function stepGradeReason(step, previous) {
  if (!step?.grade) return ''
  if (step.startLine == null) {
    return step.fileId == null
      ? '분석에 포함되지 않은 파일이라 코드로 확인하지 못했어요'
      : '코드에서 이 메서드를 찾지 못했어요'
  }
  const where = `${step.symbol ?? '선언'} ${shortLines(step.startLine, step.endLine)}`
  if (step.grade === 'CODE') {
    if (!previous) return `${where} · 코드에서 찾았어요`
    return previous.fileId === step.fileId
      ? `${where} · 앞 단계와 같은 파일`
      : `${where} · 앞 단계 파일과 코드로 이어짐`
  }
  return `${where} · 앞 단계와 이어진 코드를 찾지 못했어요`
}

/** 파일 탭 주소의 lines 값 (`12-30`, 한 줄이면 `12`). 줄이 없으면 null. */
export function linesQuery(startLine, endLine) {
  if (startLine == null) return null
  return endLine == null || endLine === startLine ? String(startLine) : `${startLine}-${endLine}`
}
