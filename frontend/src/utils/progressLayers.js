// 분석 진행 층 지도의 층 어림 (AU-1 AC57). 경로 단서만 쓴다 (서버 레이어 판정과 달리 진행 중에는 경로만 온다).
/** 층 지도 층 (위 → 아래) */
export const PROGRESS_LAYERS = ['화면·설정', '컨트롤러', '서비스', '저장소·DB']
/** 경로로 층을 어림한다 (선별 레이어와 같은 단서: controller·service·mapper·repository 등) */
export function guessLayer(path) {
  const p = String(path ?? '').toLowerCase()
  if (/(^|\/)(controllers?|routes?|handlers?)(\/|$)|controller\.|router\./.test(p)) return 1
  if (/(^|\/)services?(\/|$)|service(impl)?\.|usecase/.test(p)) return 2
  if (
    /(^|\/)(mappers?|repositor(y|ies)|dao|domain|entit(y|ies)|models?|dto)(\/|$)|mapper\.|repository\.|\.sql$/.test(
      p,
    )
  )
    return 3
  return 0
}

export function baseName(path) {
  const parts = String(path).split('/')
  return parts[parts.length - 1] || path
}
