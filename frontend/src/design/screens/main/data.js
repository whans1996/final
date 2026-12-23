// 지도·배우기 화면(시안 12-23 Main)이 그리는 모양으로 분석 결과를 바꾼다.
// 열: 0 화면, 1 API 입구, 2 업무 처리, 3 데이터 접근, 4 데이터 모양

export const LAYER_NAMES = ['화면', 'API 입구', '업무 처리', '데이터 접근', '데이터 모양']
const GROUP_COLUMN = { SCREEN: 0, API: 1, SERVICE: 2, DATA: 3 }

export function columnOf(layer, path = '') {
  const value = String(layer ?? '').toLowerCase()
  if (['vue', 'js'].includes(value)) return 0
  if (value === 'controller') return 1
  if (value === 'service') return 2
  if (value === 'mapper') return /repository|mapper|dao/i.test(path) ? 3 : 2
  if (value === 'domain') return 4
  // 다른 서버 파일의 함수 (AS-1 AC6): 확장자가 .ts여도 화면이 아니다
  if (value === 'server') return 2
  if (/\.(vue|jsx?|tsx?)$/.test(path)) return 0
  if (/controller/i.test(path)) return 1
  if (/service/i.test(path)) return 2
  if (/repository|mapper|dao/i.test(path)) return 3
  if (/entity|domain|model/i.test(path)) return 4
  return 2
}

export const baseName = (path) =>
  String(path ?? '')
    .split('/')
    .pop() ?? ''
const stem = (path) => baseName(path).replace(/\.[^.]+$/, '')
export const nodeId = (fileId) => `f${fileId}`

/** 흐름 단원 + 지도 모듈 → 지도에 그릴 점·흐름·선 */
export function buildMap(units, details, map) {
  const nodes = {}
  const flows = []
  const flowFiles = new Set()
  for (const unit of units) {
    const detail = details[unit.id]
    const steps = detail?.steps ?? []
    const ids = []
    for (const step of steps) {
      const id = nodeId(step.fileId)
      flowFiles.add(id)
      if (!nodes[id]) {
        nodes[id] = [
          stem(step.path),
          columnOf(step.layer, step.path),
          0,
          step.sentence,
          step.fileId,
        ]
      }
      ids.push(id)
    }
    flows.push({
      key: unit.id,
      title: unit.title,
      sub: [unit.method, unit.path].filter(Boolean).join(' '),
      ids,
    })
  }
  // 흐름에 없는 파일도 열마다 몇 개 더 둔다 (시안의 회색 점)
  const count = () =>
    Object.values(nodes).reduce((acc, n) => ((acc[n[1]] = (acc[n[1]] ?? 0) + 1), acc), {})
  const extras = []
  for (const layer of map?.layers ?? []) {
    const group = GROUP_COLUMN[layer.group]
    if (group == null) continue
    for (const file of layer.modules.flatMap((m) => m.files ?? [])) {
      if (/(Request|Response|Dto|Exception)\.\w+$/i.test(file.path)) continue
      const column =
        group === 3 ? (/(Repository|Mapper|Dao)\.\w+$/i.test(file.path) ? 3 : 4) : group
      extras.push({ file, column })
    }
  }
  // 화면 열은 View 파일을 먼저
  const rank = (path) => (/View\.vue$|\/views\//.test(path) ? 0 : 1)
  extras.sort((a, b) => rank(a.file.path) - rank(b.file.path))
  for (const { file, column } of extras) {
    const id = nodeId(file.fileId)
    if (nodes[id] || (count()[column] ?? 0) >= 5) continue
    nodes[id] = [stem(file.path), column, 0, file.role || file.path, file.fileId]
  }
  for (const column of [0, 1, 2, 3, 4]) {
    const list = Object.values(nodes).filter((n) => n[1] === column)
    list.forEach((n, i) => (n[2] = list.length === 1 ? 0.4 : 0.08 + (0.84 * i) / (list.length - 1)))
  }
  const placed = flows.map((f, i) => [
    f.title,
    f.sub,
    f.ids,
    flows.length === 1 ? 0.45 : 0.1 + (0.72 * i) / (flows.length - 1),
    i % 2 ? 7 : -7,
    f.key,
  ])
  const links = []
  const data = Object.keys(nodes).filter((id) => nodes[id][1] === 4)
  for (const id of Object.keys(nodes).filter((key) => nodes[key][1] === 3)) {
    const name = nodes[id][0].replace(/(Repository|Mapper|Dao)$/i, '')
    const found = data.find((other) => nodes[other][0] === name)
    if (found) links.push([id, found])
  }
  const fileCount = (group) =>
    map?.layers?.find((l) => l.group === group)?.fileCount ??
    Object.values(nodes).filter((n) => n[1] === GROUP_COLUMN[group]).length
  return { nodes, flows: placed, links, flowFiles, screens: fileCount('SCREEN') }
}

/** 파일 내용에서 단계의 줄과 앞뒤 몇 줄 */
export function codeLines(content, start, end) {
  const lines = String(content ?? '').split('\n')
  const from = Math.max(1, (start ?? 1) - 2)
  const to = Math.min(lines.length, Math.min((end ?? start ?? 1) + 2, from + 17))
  const out = []
  for (let n = from; n <= to; n++) out.push([n, lines[n - 1].replace(/\t/g, '    ')])
  return out
}

export function cardFor(step, concepts) {
  const found =
    concepts.find(
      (c) =>
        c.fileId === step?.fileId && c.startLine >= step.startLine && c.startLine <= step.endLine,
    ) ??
    concepts.find((c) => c.fileId === step?.fileId) ??
    concepts[0]
  if (!found) return null
  const concept = found.concept
  return {
    id: concept.id,
    n: concept.name,
    c: concept.category,
    s: [concept.summaryBeginner || concept.summary, concept.summary, concept.summary],
    x: found.contextNote ?? '',
  }
}

/** 흐름 단원 상세 + 파일 내용 → 단계 */
export function buildSteps(detail, files, concepts) {
  return (detail?.steps ?? []).map((step) => {
    const file = files[step.fileId]
    const column = columnOf(step.layer, step.path)
    const sentence = (step.sentence ?? '').replaceAll('`', '')
    return {
      id: nodeId(step.fileId),
      l: step.layer === 'server' ? '서버 함수' : LAYER_NAMES[column],
      table: step.table ?? null,
      f: baseName(step.path),
      fileId: step.fileId,
      order: step.order,
      a: step.startLine,
      z: step.endLine ?? step.startLine,
      say: [sentence, sentence, sentence],
      why: (step.why ?? '').replaceAll('`', ''),
      grounded: step.grounded,
      card: cardFor(step, concepts),
      c: file ? codeLines(file.content, step.startLine, step.endLine) : [[step.startLine, '']],
    }
  })
}

export function stageOf(progress) {
  return {
    r: !!progress?.read,
    c: !!progress?.checked,
    o: !!progress?.explained,
    t: (progress?.interviewAnswered ?? 0) > 0,
  }
}

/** 확인 문제 (정답은 제출한 뒤에 온다) */
export function buildQuestions(detail) {
  return (detail?.checks?.questions ?? []).map((q) => {
    const next = q.type === 'PREDICT_NEXT'
    return {
      id: q.id,
      at: Math.max(0, (q.stepOrder ?? 1) - 1),
      q: q.question,
      map: next ? 1 : 0,
      o: next
        ? q.choices.map((c) => {
            const [file, method] = String(c).split(' · ')
            return [stem(file), method ?? '', '']
          })
        : q.choices,
    }
  })
}
