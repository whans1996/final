// UX-17 AC35 대시보드에서 고른 프로젝트 (회원마다, 이 브라우저). 대시보드와 따라가는 도움말이 같은 프로젝트를 쓴다.
// 고른 분석과 그때까지 있던 분석을 함께 남겨, 새 분석이 끝나거나 고른 분석이 없어지면 다시 묻는다.
const key = (userId) => `vibenote.dashboardProject.${userId ?? 0}`

/**
 * @returns {{ projectId: number, analysisId: number, seen: number, waiting: number[] } | null}
 *   seen: 고를 때 있던 가장 큰 분석 ID, waiting: 그때 끝나지 않았던 분석 ID
 */
export function readChosenProject(userId) {
  try {
    const saved = JSON.parse(localStorage.getItem(key(userId)))
    return Number.isInteger(saved?.projectId) && Array.isArray(saved.waiting) ? saved : null
  } catch {
    return null
  }
}

const isDone = (row) => row.analysisStatus === 'DONE' && row.analysisId != null

/** rows: 지금 내 프로젝트 전체(끝나지 않은 것 포함). 남긴 값을 돌려준다 */
export function writeChosenProject(userId, projectId, rows) {
  const ids = rows.map((r) => r.analysisId).filter((id) => id != null)
  const chosen = {
    projectId,
    analysisId: rows.find((r) => r.projectId === projectId)?.analysisId ?? null,
    seen: Math.max(0, ...ids),
    waiting: rows.filter((r) => !isDone(r) && r.analysisId != null).map((r) => r.analysisId),
  }
  try {
    localStorage.setItem(key(userId), JSON.stringify(chosen))
  } catch {
    // 저장소를 못 쓰면 이번 화면에서만 기억한다
  }
  return chosen
}

/** 고른 뒤 새로 끝난 분석의 ID */
export function newlyDone(chosen, rows) {
  if (!chosen) return []
  return rows
    .filter(
      (r) => isDone(r) && (r.analysisId > chosen.seen || chosen.waiting.includes(r.analysisId)),
    )
    .map((r) => r.analysisId)
}
