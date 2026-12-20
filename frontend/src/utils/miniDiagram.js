// UX-7 AC67·AC68·AC70: 개념 카드 그림. Mermaid 문법 중 일부(flowchart·graph·sequenceDiagram)만 읽어 앱이 직접 그린다.
// 라이브러리를 더하지 않으려고(레인 npm install 금지, 번들 크기) 카드에 필요한 만큼만 지원한다. 순수 함수라
// 시드 검사(scripts/lib/seed/format.mjs)도 같은 파서로 카드 그림을 검사한다.
//
// flowchart LR|RL|TD|TB|BT (graph도 같다)
//   노드: id, id[글], id(글), id((글)), id{글}, id[(글)]  · 글은 "따옴표"로 감쌀 수 있다
//   선: A --> B, A -->|글| B, A -- 글 --> B, A -.-> B, A -.->|글| B, A ==> B, A --- B  · 한 줄에 A --> B --> C
//   subgraph 제목 … end (묶음), %% 주석, classDef·class·style·linkStyle 줄은 무시
// sequenceDiagram
//   participant A as 이름, actor A as 이름, A->>B: 글, A-->>B: 글, A->B: 글, A-->B: 글, A-xB: 글, A-)B: 글
//   Note over A,B: 글 / Note right of A: 글 / Note left of A: 글, alt·else·opt·loop·par·and·critical·break 글 … end (구간 이름)
//   autonumber·activate·deactivate, %% 주석은 무시

export const DIAGRAM_KINDS = ['flowchart', 'graph', 'sequenceDiagram']

const DIRECTIONS = ['LR', 'RL', 'TD', 'TB', 'BT']
const IGNORED = /^(classDef|class|style|linkStyle|click)\b/
const ID = '[A-Za-z_][\\w-]*'
// 노드 하나: id + 선택 모양. 모양 안의 글은 닫는 괄호를 포함하지 않는다
const NODE_RE = new RegExp(
  `^(${ID})\\s*(\\[\\((.+?)\\)\\]|\\(\\((.+?)\\)\\)|\\[(.+?)\\]|\\((.+?)\\)|\\{(.+?)\\})?`,
)
// 선: -->, -.->, ==>, ---, -- 글 -->, 뒤에 |글| 선택
const EDGE_RE = /^\s*(-->|-\.->|==>|---|--\s+([^-|>][^>]*?)\s+-->)\s*(?:\|([^|]*)\|)?\s*/

function unquote(text) {
  const t = text.trim()
  return t.length >= 2 && t.startsWith('"') && t.endsWith('"') ? t.slice(1, -1) : t
}

function readNode(rest) {
  const m = NODE_RE.exec(rest)
  if (!m) return null
  const [whole, id, , cyl, circle, box, round, diamond] = m
  let shape = null
  let label = null
  if (cyl != null) [shape, label] = ['db', cyl]
  else if (circle != null) [shape, label] = ['circle', circle]
  else if (box != null) [shape, label] = ['box', box]
  else if (round != null) [shape, label] = ['round', round]
  else if (diamond != null) [shape, label] = ['diamond', diamond]
  return { id, shape, label: label == null ? null : unquote(label), rest: rest.slice(whole.length) }
}

function parseFlow(lines, header) {
  const direction = header[1] ?? 'TD'
  if (!DIRECTIONS.includes(direction)) {
    return { error: `방향 "${direction}"은 지원하지 않아요 (${DIRECTIONS.join('·')})` }
  }
  const nodes = new Map()
  const edges = []
  const groups = []
  let group = null
  const touch = (n) => {
    const known = nodes.get(n.id)
    if (!known) {
      nodes.set(n.id, {
        id: n.id,
        label: n.label ?? n.id,
        shape: n.shape ?? 'box',
        group: group?.id ?? null,
      })
    } else if (n.label != null) {
      known.label = n.label
      known.shape = n.shape ?? known.shape
    }
  }
  for (const { text, no } of lines) {
    if (IGNORED.test(text)) continue
    const sub = /^subgraph\s+(.+)$/.exec(text)
    if (sub) {
      if (group) return { error: `${no}번 줄: subgraph 안에 subgraph는 지원하지 않아요` }
      const raw = sub[1].trim()
      const titled = /^(\S+)\s*\[(.+)\]$/.exec(raw)
      group = titled
        ? { id: titled[1], label: unquote(titled[2]) }
        : { id: `g${groups.length + 1}`, label: unquote(raw) }
      groups.push(group)
      continue
    }
    if (text === 'end') {
      if (!group) return { error: `${no}번 줄: 짝이 없는 end` }
      group = null
      continue
    }
    let node = readNode(text)
    if (!node) return { error: `${no}번 줄을 읽을 수 없어요: ${text}` }
    touch(node)
    let rest = node.rest
    while (rest.trim()) {
      const e = EDGE_RE.exec(rest)
      if (!e) return { error: `${no}번 줄을 읽을 수 없어요: ${text}` }
      const arrow = e[1]
      const label = e[3] ?? e[2] ?? null
      const next = readNode(rest.slice(e[0].length))
      if (!next) return { error: `${no}번 줄의 선 끝을 읽을 수 없어요: ${text}` }
      touch(next)
      edges.push({
        from: node.id,
        to: next.id,
        label: label ? unquote(label) : null,
        style: arrow === '-.->' ? 'dotted' : arrow === '==>' ? 'thick' : 'solid',
        arrow: arrow !== '---',
      })
      node = next
      rest = next.rest
    }
  }
  if (group) return { error: `subgraph "${group.label}"에 end가 없어요` }
  if (nodes.size === 0) return { error: '그림에 노드가 없어요' }
  return { kind: 'flow', direction, nodes: [...nodes.values()], edges, groups }
}

const MESSAGE_RE = /^(\S+?)\s*(-->>|->>|-->|->|--x|-x|--\)|-\))\s*(\S+?)\s*:\s*(.*)$/
const BLOCK_RE = /^(alt|else|opt|loop|par|and|critical|break)\b\s*(.*)$/

function parseSequence(lines) {
  const participants = new Map()
  const items = []
  let depth = 0
  const add = (id, label) => {
    if (!participants.has(id)) participants.set(id, { id, label: label ?? id })
    else if (label) participants.get(id).label = label
  }
  for (const { text, no } of lines) {
    if (/^(autonumber|activate|deactivate)\b/.test(text)) continue
    const p = /^(participant|actor)\s+(\S+)(?:\s+as\s+(.+))?$/.exec(text)
    if (p) {
      add(p[2], p[3] ? unquote(p[3]) : null)
      continue
    }
    const note = /^Note\s+(over|right of|left of)\s+([^:]+):\s*(.*)$/i.exec(text)
    if (note) {
      const over = note[2].split(',').map((s) => s.trim())
      over.forEach((id) => add(id))
      items.push({ type: 'note', over, text: note[3] })
      continue
    }
    const block = BLOCK_RE.exec(text)
    if (block) {
      if (!['else', 'and'].includes(block[1])) depth++
      items.push({ type: 'block', keyword: block[1], label: block[2] })
      continue
    }
    if (text === 'end') {
      if (depth === 0) return { error: `${no}번 줄: 짝이 없는 end` }
      depth--
      items.push({ type: 'end' })
      continue
    }
    const m = MESSAGE_RE.exec(text)
    if (!m) return { error: `${no}번 줄을 읽을 수 없어요: ${text}` }
    add(m[1])
    add(m[3])
    items.push({
      type: 'message',
      from: m[1],
      to: m[3],
      text: m[4],
      dashed: m[2].startsWith('--'),
    })
  }
  if (depth > 0) return { error: 'alt·loop 같은 구간에 end가 없어요' }
  if (!items.some((i) => i.type === 'message')) return { error: '그림에 메시지가 없어요' }
  return { kind: 'sequence', participants: [...participants.values()], items }
}

/**
 * Mermaid 부분 문법을 읽는다.
 * @returns {{kind:'flow', direction, nodes, edges, groups} | {kind:'sequence', participants, items} | {error:string}}
 */
export function parseDiagram(source) {
  const lines = String(source ?? '')
    .replace(/\r\n?/g, '\n')
    .split('\n')
    .map((raw, i) => ({ text: raw.replace(/%%.*$/, '').trim(), no: i + 1 }))
    .filter((l) => l.text)
  if (lines.length === 0) return { error: '그림이 비어 있어요' }
  const header = lines[0].text.split(/\s+/)
  const body = lines.slice(1)
  if (header[0] === 'flowchart' || header[0] === 'graph') return parseFlow(body, header)
  if (header[0] === 'sequenceDiagram') return parseSequence(body)
  return {
    error: `첫 줄 "${lines[0].text}"는 지원하는 그림 종류가 아니에요 (${DIAGRAM_KINDS.join('·')})`,
  }
}

/**
 * flow 그림의 노드 단계(rank): 들어오는 선이 없는 노드가 0, 선을 따라 1씩 늘린다 (돌아가는 선은 무시).
 * @returns {Map<string, number>}
 */
export function flowRanks(diagram) {
  const ids = diagram.nodes.map((n) => n.id)
  const out = new Map(ids.map((id) => [id, []]))
  const indeg = new Map(ids.map((id) => [id, 0]))
  for (const e of diagram.edges) {
    if (e.from === e.to) continue
    out.get(e.from).push(e.to)
    indeg.set(e.to, indeg.get(e.to) + 1)
  }
  const rank = new Map()
  const visiting = new Set()
  // 깊이 우선으로 가장 긴 경로를 잰다. 방문 중인 노드로 돌아가는 선(순환)은 건너뛴다
  const visit = (id, r) => {
    if (visiting.has(id)) return
    if ((rank.get(id) ?? -1) >= r) return
    rank.set(id, r)
    visiting.add(id)
    for (const next of out.get(id)) visit(next, r + 1)
    visiting.delete(id)
  }
  const roots = ids.filter((id) => indeg.get(id) === 0)
  for (const id of roots.length ? roots : ids.slice(0, 1)) visit(id, 0)
  for (const id of ids) if (!rank.has(id)) visit(id, 0)
  return rank
}
