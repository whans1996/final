// 내 코드 줄로 가는 주소·표시 이름 (NU-3 AC4·AC5·AC6). 개념 등장 위치(ConceptAppearances)·퀴즈 근거(EvidenceLink)·
// 오늘 복습 "내 코드에서 보기"가 같은 규칙을 쓴다: 분석 결과 파일 탭 `?tab=files&file=<fileId>&lines=a-b` (줄 값은 flowEvidence linesQuery).
import { linesQuery } from '@/utils/flowEvidence'

/**
 * 분석 파일 탭의 그 줄 주소. 줄이 없으면 파일까지만, 분석·파일이 없으면 null.
 * @param {number|null} analysisId
 * @param {{ fileId?: number|null, startLine?: number|null, endLine?: number|null } | null} location
 */
export function fileLinesTarget(analysisId, location) {
  if (analysisId == null || location?.fileId == null) return null
  const base = `/analyses/${analysisId}?tab=files&file=${location.fileId}`
  const lines = linesQuery(location.startLine, location.endLine)
  return lines ? `${base}&lines=${lines}` : base
}

/** `JwtProvider.java:24–40` (한 줄이면 `:24`, 줄이 없으면 파일 이름만). 전체 경로는 쓰는 쪽이 title로 둔다 */
export function fileLinesLabel(path, startLine, endLine) {
  const name = (path ?? '').split('/').filter(Boolean).pop() ?? ''
  if (startLine == null) return name
  const lines =
    endLine == null || endLine === startLine ? `${startLine}` : `${startLine}–${endLine}`
  return name ? `${name}:${lines}` : `${lines}줄`
}
