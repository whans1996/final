<script setup>
// UX-7 AC68: 개념 카드 그림. 시드 `## diagram`(Mermaid 부분 문법, utils/miniDiagram.js)을 SVG로 그린다.
// flowchart는 선을 따라 단계(열·줄)로 놓은 상자와 화살표, sequenceDiagram은 참가자 세로줄과 차례 화살표다.
// 읽을 수 없으면 그림 대신 원문을 접어 둔다(설명 글은 그대로). 그림은 장식이 아니므로 role=img와 글 요약을 단다.
import { computed } from 'vue'
import { flowRanks, parseDiagram } from '@/utils/miniDiagram'

const props = defineProps({
  source: { type: String, required: true },
  /** 그림 이름 (aria-label 앞부분) */
  title: { type: String, default: '그림' },
})

const parsed = computed(() => parseDiagram(props.source))

const BOX_W = 136
const BOX_H = 44
const GAP_X = 56
const GAP_Y = 28
const PAD = 8
// subgraph 묶음 테두리 안쪽 여백과 이름 줄 높이 (PR #561 Codex: 묶음 이름·소속이 그림에 보여야 한다)
const GROUP_INSET = 10
const GROUP_TITLE = 20

/** 상자 안 글을 두 줄까지 나눈다 (한국어 한 줄 약 9자) */
function wrap(label) {
  const max = 9
  if (label.length <= max) return [label]
  const cut = label.lastIndexOf(' ', max) > 0 ? label.lastIndexOf(' ', max) : max
  const second = label.slice(cut).trim()
  return [
    label.slice(0, cut).trim(),
    second.length > max + 2 ? `${second.slice(0, max + 1)}…` : second,
  ]
}

const flow = computed(() => {
  const d = parsed.value
  if (d.kind !== 'flow') return null
  const ranks = flowRanks(d)
  const horizontal = d.direction === 'LR' || d.direction === 'RL'
  const reverse = d.direction === 'RL' || d.direction === 'BT'
  const byRank = new Map()
  for (const n of d.nodes) {
    const r = ranks.get(n.id) ?? 0
    if (!byRank.has(r)) byRank.set(r, [])
    byRank.get(r).push(n)
  }
  const maxRank = Math.max(...byRank.keys())
  const lanes = Math.max(...[...byRank.values()].map((list) => list.length))
  // 같은 묶음 상자가 한 단계 안에서 붙어 있게 묶음 순서로 놓는다 (묶음 없는 상자는 뒤)
  const groupOrder = new Map((d.groups ?? []).map((g, i) => [g.id, i]))
  const groupRank = (n) => (n.group != null ? (groupOrder.get(n.group) ?? 0) : groupOrder.size)
  for (const list of byRank.values()) list.sort((a, b) => groupRank(a) - groupRank(b))
  // 묶음이 있으면 이름 줄과 테두리가 들어갈 자리만큼 전체를 민다
  const hasGroups = (d.groups ?? []).length > 0
  const shiftX = hasGroups ? GROUP_INSET : 0
  const shiftY = hasGroups ? GROUP_INSET + GROUP_TITLE : 0
  const pos = new Map()
  for (const [r, list] of byRank) {
    const step = reverse ? maxRank - r : r
    list.forEach((n, i) => {
      // 단계마다 칸 수가 달라도 가운데 맞춤
      const offset = (lanes - list.length) / 2 + i
      const x = horizontal ? step * (BOX_W + GAP_X) : offset * (BOX_W + GAP_X)
      const y = horizontal ? offset * (BOX_H + GAP_Y) : step * (BOX_H + GAP_Y * 1.6)
      pos.set(n.id, { x: x + PAD + shiftX, y: y + PAD + shiftY })
    })
  }
  const width =
    (horizontal
      ? (maxRank + 1) * (BOX_W + GAP_X) - GAP_X + PAD * 2
      : lanes * (BOX_W + GAP_X) - GAP_X + PAD * 2) +
    shiftX * 2
  const height =
    (horizontal
      ? lanes * (BOX_H + GAP_Y) - GAP_Y + PAD * 2
      : (maxRank + 1) * (BOX_H + GAP_Y * 1.6) - GAP_Y * 1.6 + PAD * 2) +
    shiftY +
    GROUP_INSET * (hasGroups ? 1 : 0)
  // 묶음마다 속한 상자를 감싸는 테두리와 이름
  const groups = (d.groups ?? [])
    .map((g) => {
      const members = d.nodes.filter((n) => n.group === g.id).map((n) => pos.get(n.id))
      if (members.length === 0) return null
      const x = Math.min(...members.map((m) => m.x)) - GROUP_INSET
      const y = Math.min(...members.map((m) => m.y)) - GROUP_INSET - GROUP_TITLE
      const x2 = Math.max(...members.map((m) => m.x)) + BOX_W + GROUP_INSET
      const y2 = Math.max(...members.map((m) => m.y)) + BOX_H + GROUP_INSET
      return { id: g.id, label: g.label, x, y, width: x2 - x, height: y2 - y }
    })
    .filter(Boolean)
  const nodes = d.nodes.map((n) => ({ ...n, ...pos.get(n.id), lines: wrap(n.label) }))
  const edges = d.edges
    .filter((e) => e.from !== e.to)
    .map((e, i) => {
      const a = pos.get(e.from)
      const b = pos.get(e.to)
      const forward = horizontal ? b.x > a.x : b.y > a.y
      let x1, y1, x2, y2
      if (horizontal) {
        x1 = forward ? a.x + BOX_W : a.x
        x2 = forward ? b.x : b.x + BOX_W
        y1 = a.y + BOX_H / 2
        y2 = b.y + BOX_H / 2
      } else {
        y1 = forward ? a.y + BOX_H : a.y
        y2 = forward ? b.y : b.y + BOX_H
        x1 = a.x + BOX_W / 2
        x2 = b.x + BOX_W / 2
      }
      const back = !forward
      // 거꾸로 가는 선은 바깥으로 휘어 상자를 가로지르지 않게 한다
      const bend = back ? (horizontal ? -(BOX_H + GAP_Y) / 1.5 : BOX_W / 1.4) : 0
      const mx = (x1 + x2) / 2 + (horizontal ? 0 : bend)
      const my = (y1 + y2) / 2 + (horizontal ? bend : 0)
      return {
        key: `${e.from}-${e.to}-${i}`,
        d: `M ${x1} ${y1} Q ${mx} ${my} ${x2} ${y2}`,
        label: e.label,
        lx: (x1 + 2 * mx + x2) / 4,
        ly: (y1 + 2 * my + y2) / 4,
        style: e.style,
        arrow: e.arrow,
      }
    })
  return { nodes, edges, width, height, groups }
})

const SEQ_COL = 150
const SEQ_ROW = 40
const SEQ_HEAD = 44

const sequence = computed(() => {
  const d = parsed.value
  if (d.kind !== 'sequence') return null
  const col = new Map(d.participants.map((p, i) => [p.id, i]))
  const cx = (id) => PAD + col.get(id) * SEQ_COL + SEQ_COL / 2
  let y = SEQ_HEAD + PAD + 16
  const rows = []
  for (const item of d.items) {
    if (item.type === 'end') continue
    if (item.type === 'message') {
      const x1 = cx(item.from)
      const x2 = cx(item.to)
      rows.push({ ...item, y, x1, x2, self: x1 === x2 })
    } else if (item.type === 'note') {
      const xs = item.over.map(cx)
      rows.push({ ...item, y, x1: Math.min(...xs) - 60, x2: Math.max(...xs) + 60 })
    } else {
      rows.push({ ...item, y })
    }
    y += SEQ_ROW
  }
  return {
    participants: d.participants.map((p) => ({ ...p, x: cx(p.id) })),
    rows,
    width: d.participants.length * SEQ_COL + PAD * 2,
    height: y + PAD,
  }
})

/** 화면 읽기 프로그램용 글: 선·메시지를 차례로 */
const description = computed(() => {
  const d = parsed.value
  if (d.error) return ''
  if (d.kind === 'flow') {
    const label = new Map(d.nodes.map((n) => [n.id, n.label]))
    const lines = d.edges.map(
      (e) => `${label.get(e.from)} → ${label.get(e.to)}${e.label ? ` (${e.label})` : ''}`,
    )
    // 묶음 소속도 읽어 준다 (예: "스레드 A: 스택, PC 레지스터")
    for (const g of d.groups ?? []) {
      const members = d.nodes.filter((n) => n.group === g.id).map((n) => n.label)
      if (members.length > 0) lines.push(`${g.label}: ${members.join(', ')}`)
    }
    return lines.join('. ')
  }
  const label = new Map(d.participants.map((p) => [p.id, p.label]))
  return d.items
    .filter((i) => i.type === 'message')
    .map((m, i) => `${i + 1}. ${label.get(m.from)} → ${label.get(m.to)}: ${m.text}`)
    .join(' ')
})

const SHAPE_RX = { box: 6, round: 18, circle: 22, diamond: 2, db: 10 }
</script>

<template>
  <figure class="m-0 min-w-0" data-role="concept-diagram">
    <details v-if="parsed.error" data-role="diagram-fallback">
      <summary class="cursor-pointer text-sm text-text-muted">그림 원문 보기</summary>
      <pre class="mt-2 overflow-x-auto rounded-sm bg-code-bg p-3 text-sm text-code-text">{{
        source
      }}</pre>
    </details>

    <div v-else class="overflow-x-auto" tabindex="0" :aria-label="`${title} (가로로 넘겨 보기)`">
      <svg
        v-if="flow"
        role="img"
        :aria-label="`${title}: ${description}`"
        :viewBox="`0 0 ${flow.width} ${flow.height}`"
        :width="flow.width"
        :height="flow.height"
        class="block max-w-none font-sans"
        data-kind="flow"
      >
        <defs>
          <marker
            id="concept-diagram-arrow"
            viewBox="0 0 10 10"
            refX="9"
            refY="5"
            markerWidth="7"
            markerHeight="7"
            orient="auto-start-reverse"
          >
            <path d="M 0 0 L 10 5 L 0 10 z" class="fill-text-muted" />
          </marker>
        </defs>
        <g v-for="g in flow.groups" :key="g.id" :data-diagram-group="g.id">
          <rect
            :x="g.x"
            :y="g.y"
            :width="g.width"
            :height="g.height"
            rx="10"
            fill="none"
            class="stroke-border-input"
            stroke-width="1.5"
            stroke-dasharray="6 4"
          />
          <text
            :x="g.x + 10"
            :y="g.y + GROUP_TITLE - 4"
            class="fill-text-muted text-[12px] font-semibold"
          >
            {{ g.label }}
          </text>
        </g>
        <g v-for="e in flow.edges" :key="e.key" data-diagram-edge>
          <path
            :d="e.d"
            fill="none"
            class="stroke-text-muted"
            :stroke-width="e.style === 'thick' ? 2.5 : 1.5"
            :stroke-dasharray="e.style === 'dotted' ? '5 4' : undefined"
            :marker-end="e.arrow ? 'url(#concept-diagram-arrow)' : undefined"
          />
          <text
            v-if="e.label"
            :x="e.lx"
            :y="e.ly - 4"
            text-anchor="middle"
            class="fill-text text-[12px]"
            paint-order="stroke"
            stroke="var(--color-surface)"
            stroke-width="4"
          >
            {{ e.label }}
          </text>
        </g>
        <g v-for="n in flow.nodes" :key="n.id" :data-diagram-node="n.id">
          <rect
            :x="n.x"
            :y="n.y"
            :width="BOX_W"
            :height="BOX_H"
            :rx="SHAPE_RX[n.shape] ?? 6"
            class="fill-surface stroke-border-input"
            :class="{ 'stroke-primary': n.shape === 'diamond', 'stroke-success': n.shape === 'db' }"
            stroke-width="1.5"
            :stroke-dasharray="n.shape === 'diamond' ? '4 3' : undefined"
          />
          <text
            v-for="(line, i) in n.lines"
            :key="i"
            :x="n.x + BOX_W / 2"
            :y="n.y + BOX_H / 2 + (i - (n.lines.length - 1) / 2) * 15 + 4"
            text-anchor="middle"
            class="fill-text text-[13px]"
          >
            {{ line }}
          </text>
        </g>
      </svg>

      <svg
        v-else-if="sequence"
        role="img"
        :aria-label="`${title}: ${description}`"
        :viewBox="`0 0 ${sequence.width} ${sequence.height}`"
        :width="sequence.width"
        :height="sequence.height"
        class="block max-w-none font-sans"
        data-kind="sequence"
      >
        <defs>
          <marker
            id="concept-diagram-seq-arrow"
            viewBox="0 0 10 10"
            refX="9"
            refY="5"
            markerWidth="7"
            markerHeight="7"
            orient="auto-start-reverse"
          >
            <path d="M 0 0 L 10 5 L 0 10 z" class="fill-text" />
          </marker>
        </defs>
        <g v-for="p in sequence.participants" :key="p.id" :data-diagram-participant="p.id">
          <line
            :x1="p.x"
            :x2="p.x"
            :y1="PAD + SEQ_HEAD"
            :y2="sequence.height - PAD"
            class="stroke-border-input"
            stroke-dasharray="4 4"
          />
          <rect
            :x="p.x - SEQ_COL / 2 + 8"
            :y="PAD"
            :width="SEQ_COL - 16"
            :height="SEQ_HEAD - 8"
            rx="6"
            class="fill-surface stroke-border-input"
            stroke-width="1.5"
          />
          <text
            :x="p.x"
            :y="PAD + (SEQ_HEAD - 8) / 2 + 5"
            text-anchor="middle"
            class="fill-text text-[13px] font-semibold"
          >
            {{ p.label }}
          </text>
        </g>
        <g v-for="(row, i) in sequence.rows" :key="i" :data-diagram-row="row.type">
          <template v-if="row.type === 'message'">
            <path
              v-if="row.self"
              :d="`M ${row.x1} ${row.y} h 28 v 14 h -28`"
              fill="none"
              class="stroke-text"
              stroke-width="1.5"
              marker-end="url(#concept-diagram-seq-arrow)"
            />
            <line
              v-else
              :x1="row.x1"
              :x2="row.x2"
              :y1="row.y"
              :y2="row.y"
              class="stroke-text"
              stroke-width="1.5"
              :stroke-dasharray="row.dashed ? '5 4' : undefined"
              marker-end="url(#concept-diagram-seq-arrow)"
            />
            <text
              :x="row.self ? row.x1 + 34 : (row.x1 + row.x2) / 2"
              :y="row.y - 6"
              :text-anchor="row.self ? 'start' : 'middle'"
              class="fill-text text-[12px]"
            >
              {{ i + 1 }}. {{ row.text }}
            </text>
          </template>
          <template v-else-if="row.type === 'note'">
            <rect
              :x="row.x1"
              :y="row.y - 14"
              :width="row.x2 - row.x1"
              height="24"
              rx="4"
              class="fill-highlight stroke-border"
            />
            <text
              :x="(row.x1 + row.x2) / 2"
              :y="row.y + 2"
              text-anchor="middle"
              class="fill-on-highlight text-[12px]"
            >
              {{ row.text }}
            </text>
          </template>
          <text v-else :x="PAD" :y="row.y + 2" class="fill-text-muted text-[12px] font-semibold">
            [{{ row.keyword }}] {{ row.label }}
          </text>
        </g>
      </svg>
    </div>
  </figure>
</template>
