// 담당 폴더 고르기용 폴더 목록 (T-1a AC14). 분석 파일 경로에서 모든 상위 폴더를 뽑아 폴더마다 아래 파일 수를 센다.
// 서버의 포함 판정(OwnershipPaths.covers)과 같이 "같거나 p/로 시작"을 포함으로 본다.

/**
 * @param {string[]} paths 파일 경로 (`a/b/C.java`)
 * @returns {{ path: string, name: string, depth: number, fileCount: number }[]} 경로 사전순 (부모가 자식 바로 앞)
 */
export function buildFolderTree(paths) {
  const counts = new Map()
  for (const file of paths) {
    const parts = file.split('/')
    for (let i = 1; i < parts.length; i++) {
      const dir = parts.slice(0, i).join('/')
      if (!dir) continue
      counts.set(dir, (counts.get(dir) ?? 0) + 1)
    }
  }
  return [...counts.keys()].sort(comparePaths).map((path) => {
    const parts = path.split('/')
    return { path, name: parts.at(-1), depth: parts.length - 1, fileCount: counts.get(path) }
  })
}

/** 조각 단위로 비교해 `a/b`가 `a-c`보다 앞에 오고 부모 바로 뒤에 자식이 온다. */
function comparePaths(a, b) {
  const pa = a.split('/')
  const pb = b.split('/')
  for (let i = 0; i < Math.min(pa.length, pb.length); i++) {
    if (pa[i] !== pb[i]) return pa[i] < pb[i] ? -1 : 1
  }
  return pa.length - pb.length
}

/** path가 고른 폴더 중 다른 하나(상위 폴더) 아래에 있으면 true. 자기 자신은 세지 않는다. */
export function isCovered(path, selected) {
  return selected.some((dir) => dir !== path && path.startsWith(`${dir}/`))
}

/** 파일 경로가 담당 폴더 안이면 true (서버 OwnershipPaths.covers와 같다). */
export function isOwnedFile(filePath, owned) {
  return owned.some((dir) => filePath === dir || filePath.startsWith(`${dir}/`))
}
