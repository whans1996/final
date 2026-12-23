// 담당 지도 3D 판 (NU-1g AC-T4, 시안 Q-Career-Team "팀 현황"). 이미 받은 폴더 경로를 층(레이어 라벨)에 놓기만 한다 (새 API 없음).
// 층은 위에서부터 화면 → 컨트롤러·보안 → 서비스 → 저장소·DB, 어디에도 맞지 않으면 기타. 폴더 이름 조각으로 고른다.

export const OWNERSHIP_LAYERS = ['화면 (Vue)', '컨트롤러·보안', '서비스', '저장소·DB', '기타']

const RULES = [
  [/(^|\/)(views?|components?|pages?|layouts?|frontend|assets|public|router|stores?)(\/|$)/i, 0],
  [/(^|\/)(controllers?|security|auth|filters?|config|web|api|interceptors?)(\/|$)/i, 1],
  [/(^|\/)(services?|domain|usecases?|application|batch)(\/|$)/i, 2],
  [
    /(^|\/)(mappers?|repository|repositories|dao|db|persistence|entity|entities|migration)(\/|$)/i,
    3,
  ],
]

/** 폴더 경로 → 층 이름. 뒤쪽 조각이 더 구체적이라(frontend/src/components 등) 마지막 조각부터 본다 */
export function folderLayer(path) {
  const parts = String(path ?? '')
    .split('/')
    .filter(Boolean)
  for (let i = parts.length - 1; i >= 0; i -= 1) {
    const piece = `/${parts[i]}/`
    const rule = RULES.find(([re]) => re.test(piece))
    if (rule) return OWNERSHIP_LAYERS[rule[1]]
  }
  return OWNERSHIP_LAYERS[4]
}

/** 지도 타일 글: 마지막 폴더 이름/ · 담당자 */
export function folderTileLabel(folder) {
  const parts = String(folder.path ?? '')
    .split('/')
    .filter(Boolean)
  const name = `${parts[parts.length - 1] ?? folder.path}/`
  const owners = folder.owners?.length
    ? folder.owners.map((o) => o.nickname).join('·')
    : '담당 없음'
  return `${name} · ${owners}`
}

/** 폴더 목록 → QCodeMap3D layers (폴더가 있는 층만, 층 순서대로). 같은 글 타일은 하나만 둔다 */
export function ownershipLayers(folders) {
  return OWNERSHIP_LAYERS.map((name) => ({
    name,
    files: [...new Set(folders.filter((f) => folderLayer(f.path) === name).map(folderTileLabel))],
  })).filter((layer) => layer.files.length > 0)
}
