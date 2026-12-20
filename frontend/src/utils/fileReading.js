// UX-7 AC55·AC56 파일 탭 읽기 도우미.
// nextReadingFileId: 해설 끝 "다음 읽을 파일 →"의 대상 (개요 읽는 순서의 다음, 없으면 같은 층 목록의 다음).
// explainGate: AI 해설 전에 고른 "먼저 내 말로 써 보기(self) / 바로 보기(show)"를 분석마다 기억한다.

/**
 * @param {number|null} currentId 지금 파일
 * @param {{ fileId?: number|null }[]} readingOrder 개요 읽는 순서
 * @param {{ id: number, layer?: string }[]} files 화면 목록 순서의 파일들 (층 묶음 순)
 * @returns {number|null}
 */
export function nextReadingFileId(currentId, readingOrder, files) {
  if (currentId == null) return null
  const list = Array.isArray(files) ? files : []
  const known = new Set(list.map((f) => f.id))
  const order = (Array.isArray(readingOrder) ? readingOrder : [])
    .map((item) => item?.fileId)
    .filter((id) => id != null)
  const at = order.indexOf(currentId)
  if (at !== -1) {
    // 목록을 아직 못 불러왔으면 읽는 순서를 그대로 믿는다
    const next = order
      .slice(at + 1)
      .find((id) => id !== currentId && (!list.length || known.has(id)))
    if (next != null) return next
  }
  const index = list.findIndex((f) => f.id === currentId)
  if (index === -1) return null
  const layer = list[index].layer
  return list.slice(index + 1).find((f) => f.layer === layer)?.id ?? null
}

const GATE_KEY = (analysisId) => `vibenote.explainGate.${analysisId}`
const GATE_VALUES = ['self', 'show']

/** 기억해 둔 선택 ('self'|'show'|null) */
export function readExplainGate(analysisId) {
  if (analysisId == null) return null
  try {
    const value = window.localStorage.getItem(GATE_KEY(analysisId))
    return GATE_VALUES.includes(value) ? value : null
  } catch {
    return null
  }
}

/** 선택을 기억한다 (저장소를 못 쓰면 이번 화면에서만) */
export function saveExplainGate(analysisId, choice) {
  if (analysisId == null || !GATE_VALUES.includes(choice)) return
  try {
    window.localStorage.setItem(GATE_KEY(analysisId), choice)
  } catch {
    // 사생활 보호 모드 등: 기억하지 못해도 화면은 그대로 쓴다
  }
}
