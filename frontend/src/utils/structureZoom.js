// WP-5 AC17·AC18 코드 지도 확대 단계 (docs/specs/WP-5-code-map.md 2.2절). 순수 함수만 둔다.
// 구조 응답(scope=all)을 "지금 폴더"의 자식(하위 폴더·바로 아래 파일)으로 묶고, 파일 간선을 자식 사이 선(개수 합)으로 합친다.
// 결과는 구조 응답과 같은 모양이라 StructureGraph에 그대로 넘긴다. 폴더 노드는 음수 fileId(경로순)와 kind: 'folder'를 갖는다.

/** 파일 경로들의 공통 폴더. 없으면 ''. */
export function commonDir(paths) {
  if (paths.length === 0) return ''
  let parts = dirParts(paths[0])
  for (const path of paths.slice(1)) {
    const other = dirParts(path)
    let i = 0
    while (i < parts.length && i < other.length && parts[i] === other[i]) i++
    parts = parts.slice(0, i)
    if (parts.length === 0) break
  }
  return parts.join('/')
}

function dirParts(path) {
  return path.split('/').slice(0, -1)
}

function under(path, folder) {
  return folder === '' || path.startsWith(`${folder}/`)
}

function relative(path, folder) {
  return folder === '' ? path : path.slice(folder.length + 1)
}

/**
 * 지금 폴더의 지도. 하위 폴더는 그 아래 파일들의 공통 폴더까지 줄인다(한 갈래 폴더를 여러 번 누르지 않게).
 * @param {{ nodes: object[], edges: object[] }} structure 구조 응답
 * @param {string} folder 지금 폴더 ('' = 저장소 맨 위)
 * @returns {{ nodes: object[], edges: object[], folder: string }}
 */
export function zoomView(structure, folder) {
  const files = (structure?.nodes ?? []).filter((n) => under(n.path, folder))
  const groups = new Map()
  const direct = []
  for (const file of files) {
    const rel = relative(file.path, folder)
    const slash = rel.indexOf('/')
    if (slash < 0) {
      direct.push(file)
      continue
    }
    const key = rel.slice(0, slash)
    if (!groups.has(key)) groups.set(key, [])
    groups.get(key).push(file)
  }

  const childOf = new Map()
  const folderNodes = [...groups.keys()].sort().map((key, index) => {
    const members = groups.get(key)
    const path = commonDir(members.map((m) => m.path))
    const name = relative(path, folder)
    const id = -(index + 1)
    for (const m of members) childOf.set(m.fileId, id)
    return {
      fileId: id,
      path,
      name,
      layer: 'folder',
      layerLabel: '폴더',
      // UC-4 M6: 배치는 안에 든 파일의 주된 레이어를 따른다 (색·필터는 폴더 그대로)
      layoutLayer: mainLayer(members),
      role: null,
      summary: null,
      selected: true,
      kind: 'folder',
      folder: path,
      fileCount: members.length,
      selectedCount: members.filter((m) => m.selected !== false).length,
    }
  })
  const fileNodes = direct
    .slice()
    .sort((a, b) => a.fileId - b.fileId)
    .map((file) => {
      childOf.set(file.fileId, file.fileId)
      return { ...file, kind: 'file', links: linksOf(file.fileId, structure, folder) }
    })

  const merged = new Map()
  for (const e of structure?.edges ?? []) {
    const from = childOf.get(e.from)
    const to = childOf.get(e.to)
    if (from == null || to == null || from === to) continue
    const key = `${from}:${to}:${e.type}`
    const seen = merged.get(key)
    if (seen) {
      seen.count += 1
      seen.line = null
    } else {
      merged.set(key, {
        from,
        to,
        type: e.type,
        // 줄은 보낸 파일의 줄이다. 보낸 쪽이 폴더로 묶였으면 그 줄을 열 파일이 없어 비운다 (Codex #438: file=-1 링크)
        line: from === e.from ? (e.line ?? null) : null,
        count: 1,
        grade: e.grade ?? 'CODE',
      })
    }
  }

  return { nodes: [...folderNodes, ...fileNodes], edges: [...merged.values()], folder }
}

/**
 * 흐름 겹치기(utils/structureGraph.js flowOverlay)를 지금 단계의 칸(폴더·파일)으로 옮긴다. structure는 경로를 찾는 전체 구조 응답. 같은 칸 안의 선로는 뺀다.
 * @returns {{ steps: Map<number, number[]>, rails: object[] } | null}
 */
export function projectOverlay(overlay, view, structure) {
  if (!overlay) return null
  const childOf = new Map()
  for (const n of view.nodes) {
    if (n.kind === 'file') childOf.set(n.fileId, n.fileId)
  }
  // 폴더 칸은 경로로 찾는다 (뷰가 폴더 아래 파일 목록을 들고 있지 않다)
  const folders = view.nodes.filter((n) => n.kind === 'folder')
  const cellOf = (fileId, path) =>
    childOf.get(fileId) ??
    folders.find((f) => path != null && path.startsWith(`${f.folder}/`))?.fileId
  const pathOf = new Map((structure?.nodes ?? []).map((n) => [n.fileId, n.path]))

  const steps = new Map()
  for (const [fileId, nos] of overlay.steps) {
    const cell = cellOf(fileId, pathOf.get(fileId))
    if (cell == null) continue
    const merged = new Set([...(steps.get(cell) ?? []), ...nos])
    steps.set(
      cell,
      [...merged].sort((a, b) => a - b),
    )
  }
  const rails = []
  for (const rail of overlay.rails) {
    const from = cellOf(rail.from, pathOf.get(rail.from))
    const to = cellOf(rail.to, pathOf.get(rail.to))
    if (from == null || to == null || from === to) continue
    rails.push({ ...rail, from, to })
  }
  return { steps, rails }
}

/** 메서드 줄 범위 → `?lines=` 값 (한 줄이면 `18`, 아니면 `40-52`, AC10과 같은 형식). */
export function symbolLines({ startLine, endLine }) {
  return startLine === endLine ? String(startLine) : `${startLine}-${endLine}`
}

/** 파일들 중 가장 많은 레이어 (같으면 이름순 앞). 없으면 null */
function mainLayer(files) {
  const counts = new Map()
  for (const f of files) counts.set(f.layer, (counts.get(f.layer) ?? 0) + 1)
  let best = null
  for (const [layer, n] of [...counts].sort((a, b) => (a[0] < b[0] ? -1 : 1))) {
    if (best == null || n > counts.get(best)) best = layer
  }
  return best
}

/**
 * UC-4 M3: 파일 하나의 연결을 분석 전체에서 모은다 (지금 폴더 밖 파일 포함). 옆 패널의 "쓰는·쓰이는 파일" 수와 "코드로 확인" 목록이 쓴다.
 * 줄은 부르는 쪽(from) 파일의 줄이다. 폴더 밖 파일은 이름 뒤에 폴더를 붙인다.
 * @returns {{ direction: 'out'|'in', otherFileId: number, otherName: string, type: string, fromFileId: number, line: number|null }[]}
 */
export function linksOf(fileId, structure, folder = '') {
  const byId = new Map((structure?.nodes ?? []).map((n) => [n.fileId, n]))
  const seen = new Set()
  const links = []
  for (const e of structure?.edges ?? []) {
    if (e.from === e.to || (e.from !== fileId && e.to !== fileId)) continue
    const out = e.from === fileId
    const other = byId.get(out ? e.to : e.from)
    if (!other) continue
    const key = `${e.from}:${e.to}:${e.type}`
    if (seen.has(key)) continue
    seen.add(key)
    const dir = other.path.split('/').slice(0, -1)
    const outside = !under(other.path, folder)
    links.push({
      direction: out ? 'out' : 'in',
      otherFileId: other.fileId,
      otherName:
        outside && dir.length > 0 ? `${other.name} · ${dir.slice(-2).join('/')}` : other.name,
      type: e.type,
      fromFileId: e.from,
      line: e.line ?? null,
    })
  }
  return links
}

/**
 * UC-4 M5: 처음 열 폴더들 (trail). 선별 파일의 4분의 3 넘게 든 하위 폴더가 있으면 그 폴더로 들어가기를 되풀이한다.
 * 여러 폴더에 고르게 퍼졌으면 빈 배열(맨 위)이다.
 * @returns {string[]}
 */
export function startTrail(structure) {
  const all = structure?.nodes ?? []
  const files = all.filter((n) => n.selected !== false)
  let folder = commonDir(all.map((n) => n.path))
  const trail = []
  for (let depth = 0; depth < 20; depth++) {
    const inside = files.filter((f) => under(f.path, folder))
    const groups = new Map()
    for (const f of inside) {
      const rel = relative(f.path, folder)
      const slash = rel.indexOf('/')
      if (slash < 0) continue
      const key = rel.slice(0, slash)
      if (!groups.has(key)) groups.set(key, [])
      groups.get(key).push(f)
    }
    // 4분의 3 넘게 든 폴더만 (풀스택처럼 BE·FE로 나뉜 저장소는 맨 위에 두어 HTTP 연결을 가리지 않는다)
    const major = [...groups].find(([, g]) => g.length * 4 > inside.length * 3 && g.length > 1)
    if (!major) break
    // 폴더 노드와 같은 이름이 되게 선별 밖 파일까지 넣어 공통 폴더를 줄인다 (zoomView와 같음)
    const prefix = folder === '' ? major[0] : `${folder}/${major[0]}`
    folder = commonDir(all.filter((n) => under(n.path, prefix)).map((n) => n.path))
    trail.push(folder)
  }
  return trail
}
