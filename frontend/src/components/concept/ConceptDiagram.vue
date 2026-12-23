<script setup>
// UX-7 AC68: 개념 카드 그림. 시드 `## diagram`(Mermaid 부분 문법, utils/miniDiagram.js)을 SVG로 그린다.
// 읽을 수 없으면 그림 대신 원문을 접어 둔다(설명 글은 그대로). 그림은 장식이 아니므로 role=img와 글 요약을 단다.
// UX-17 (12-23 사용자 "그림을 더 친화적으로, 설명도 깔끔하게"): 앱의 길 모양을 따른다. 칸은 테두리 없는 바탕, 화살표는 주황 길,
// 길마다 번호. flowchart는 번호 순서 설명(이렇게 읽어요)을 옆이나 아래에 붙이고, sequenceDiagram은 화살표 위에 글을 둔다.
// 카드 폭에 맞춰 가로·세로를 고르고, 설명 한 줄을 가리키면 그림의 그 길만 진하게 남는다.
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { flowRanks, parseDiagram } from '@/utils/miniDiagram'

const props = defineProps({
  source: { type: String, required: true },
  /** 그림 이름 (aria-label 앞부분) */
  title: { type: String, default: '그림' },
})

const parsed = computed(() => parseDiagram(props.source))

const BOX_W = 148
const BOX_H = 52
const PAD = 8
/** 단계 사이(길과 번호가 놓이는 곳)와 같은 단계의 칸 사이 */
const STEP_GAP = { h: 72, v: 56 }
const LANE_GAP = 22
const DOT_R = 12
// subgraph 묶음 바탕의 안쪽 여백과 이름 줄 높이 (PR #561 Codex: 묶음 이름·소속이 그림에 보여야 한다)
const GROUP_INSET = 10
const GROUP_TITLE = 22

// ── 카드 폭 ── 잴 수 없으면 데스크톱 카드 안쪽 폭으로 본다
const root = ref(null)
const room = ref(690)
let observer = null
function measure() {
  const width = root.value?.clientWidth
  if (width) room.value = width
}
onMounted(() => {
  measure()
  if (typeof ResizeObserver === 'undefined' || !root.value) return
  observer = new ResizeObserver(measure)
  observer.observe(root.value)
})
onBeforeUnmount(() => observer?.disconnect())

/** 15px 글자 폭 어림: 한글 14, 영문·숫자 8.4 */
const textWidth = (text) =>
  [...text].reduce((sum, ch) => sum + (ch.charCodeAt(0) >= 0x1100 ? 14 : 8.4), 0)

/** 글을 폭 안에서 줄로 나눈다. 낱말이 폭보다 길 때만 낱말 안에서 끊는다 */
function wrapText(text, max) {
  const lines = ['']
  for (const word of text.split(/\s+/)) {
    const joined = lines.at(-1) ? `${lines.at(-1)} ${word}` : word
    if (textWidth(joined) <= max) {
      lines[lines.length - 1] = joined
      continue
    }
    if (lines.at(-1)) lines.push('')
    for (const ch of word) {
      if (lines.at(-1) && textWidth(lines.at(-1) + ch) > max) lines.push('')
      lines[lines.length - 1] += ch
    }
  }
  return lines
}

/** 칸 안 글은 두 줄까지. 다 못 쓴 이름은 아래 설명에 그대로 있다 */
function boxLines(label) {
  const lines = wrapText(label, BOX_W - 20)
  return lines.length <= 2 ? lines : [lines[0], `${lines[1].slice(0, -1)}…`]
}

const at = (a, c, b, t) => (1 - t) ** 2 * a + 2 * (1 - t) * t * c + t ** 2 * b

const flow = computed(() => {
  const d = parsed.value
  if (d.kind !== 'flow') return null
  const ranks = flowRanks(d)
  const reverse = d.direction === 'RL' || d.direction === 'BT'
  const byRank = new Map()
  for (const n of d.nodes) {
    const r = ranks.get(n.id) ?? 0
    if (!byRank.has(r)) byRank.set(r, [])
    byRank.get(r).push(n)
  }
  const maxRank = Math.max(...byRank.keys())
  const lanes = Math.max(...[...byRank.values()].map((list) => list.length))
  const wide = {
    h: (maxRank + 1) * (BOX_W + STEP_GAP.h) - STEP_GAP.h + PAD * 2,
    v: lanes * (BOX_W + LANE_GAP) - LANE_GAP + PAD * 2,
  }
  // 그림이 정한 방향을 먼저 쓰고, 카드보다 넓으면 다른 방향으로 세운다: 옆으로 넘기지 않아도 전체가 보인다
  const wanted = d.direction === 'LR' || d.direction === 'RL' ? 'h' : 'v'
  const other = wanted === 'h' ? 'v' : 'h'
  const axis = wide[wanted] <= room.value || wide[wanted] <= wide[other] ? wanted : other
  const horizontal = axis === 'h'
  // 같은 묶음 상자가 한 단계 안에서 붙어 있게 묶음 순서로 놓는다 (묶음 없는 상자는 뒤)
  const groupOrder = new Map((d.groups ?? []).map((g, i) => [g.id, i]))
  const groupRank = (n) => (n.group != null ? (groupOrder.get(n.group) ?? 0) : groupOrder.size)
  for (const list of byRank.values()) list.sort((a, b) => groupRank(a) - groupRank(b))
  // 묶음이 있으면 이름 줄과 바탕이 들어갈 자리만큼 띄운다
  const hasGroups = (d.groups ?? []).length > 0
  const shiftX = hasGroups ? GROUP_INSET : 0
  const shiftY = hasGroups ? GROUP_INSET + GROUP_TITLE : 0
  const laneGap = hasGroups ? LANE_GAP + GROUP_INSET + (horizontal ? GROUP_TITLE : 0) : LANE_GAP
  const stepX = BOX_W + (horizontal ? STEP_GAP.h : laneGap)
  const stepY = BOX_H + (horizontal ? laneGap : STEP_GAP.v)
  const pos = new Map()
  for (const [r, list] of byRank) {
    const step = reverse ? maxRank - r : r
    list.forEach((n, i) => {
      // 단계마다 칸 수가 달라도 가운데 맞춤
      const offset = (lanes - list.length) / 2 + i
      const x = (horizontal ? step : offset) * stepX
      const y = (horizontal ? offset : step) * stepY
      pos.set(n.id, { x: x + PAD + shiftX, y: y + PAD + shiftY })
    })
  }
  const boxes = [...pos.values()]
  const inbound = new Set(d.edges.filter((e) => e.from !== e.to).map((e) => e.to))
  // 모두 이어져 도는 그림은 처음 나온 칸이 시작이다
  const starts = d.nodes.filter((n) => !inbound.has(n.id)).map((n) => n.id)
  if (starts.length === 0) starts.push(d.nodes[0].id)
  const nodes = d.nodes.map((n) => ({
    ...n,
    ...pos.get(n.id),
    lines: boxLines(n.label),
    tone: starts.includes(n.id)
      ? 'start'
      : n.shape === 'diamond' || n.shape === 'db'
        ? n.shape
        : 'box',
  }))
  // 묶음마다 속한 상자를 감싸는 바탕과 이름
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

  const dots = []
  const clear = (x, y) =>
    boxes.every(
      (b) =>
        x < b.x - DOT_R - 1 ||
        x > b.x + BOX_W + DOT_R + 1 ||
        y < b.y - DOT_R - 1 ||
        y > b.y + BOX_H + DOT_R + 1,
    ) && dots.every((q) => Math.hypot(q.x - x, q.y - y) > DOT_R * 2 + 2)
  const edges = d.edges
    .filter((e) => e.from !== e.to)
    .map((e, i) => {
      const a = pos.get(e.from)
      const b = pos.get(e.to)
      const forward = horizontal ? b.x > a.x : b.y > a.y
      const span = Math.abs((ranks.get(e.to) ?? 0) - (ranks.get(e.from) ?? 0))
      let p
      if (lanes === 1 && (!forward || span > 1)) {
        // 한 줄로 늘어선 그림에서 거꾸로 가거나 칸을 건너뛰는 길은 칸 옆(가로면 위·아래)으로 돌린다
        const out = (forward ? -1 : 1) * (28 + 22 * span)
        const [sx, sy, tx, ty] = horizontal
          ? [a, b].flatMap((q) => [q.x + BOX_W / 2, q.y + (forward ? BOX_H : 0)])
          : [a, b].flatMap((q) => [q.x + (forward ? 0 : BOX_W), q.y + BOX_H / 2])
        p = horizontal
          ? [sx, sy, (sx + tx) / 2, sy - out * 2, tx, ty]
          : [sx, sy, sx + out * 2, (sy + ty) / 2, tx, ty]
      } else if (span === 0) {
        // 같은 단계의 칸끼리는 마주 보는 옆면을 잇는다
        const down = horizontal ? b.y > a.y : b.x > a.x
        p = horizontal
          ? [a.x + BOX_W / 2, a.y + (down ? BOX_H : 0), a.x + BOX_W / 2, (a.y + b.y + BOX_H) / 2]
          : [a.x + (down ? BOX_W : 0), a.y + BOX_H / 2, (a.x + b.x + BOX_W) / 2, a.y + BOX_H / 2]
        p.push(
          horizontal ? b.x + BOX_W / 2 : b.x + (down ? 0 : BOX_W),
          horizontal ? b.y + (down ? 0 : BOX_H) : b.y + BOX_H / 2,
        )
      } else {
        const sx = horizontal ? a.x + (forward ? BOX_W : 0) : a.x + BOX_W / 2
        const sy = horizontal ? a.y + BOX_H / 2 : a.y + (forward ? BOX_H : 0)
        const tx = horizontal ? b.x + (forward ? 0 : BOX_W) : b.x + BOX_W / 2
        const ty = horizontal ? b.y + BOX_H / 2 : b.y + (forward ? 0 : BOX_H)
        // 거꾸로 가는 길은 바깥으로 휘어 앞으로 가는 길과 겹치지 않게 한다
        const bend = forward ? 0 : horizontal ? -BOX_H * 1.2 : BOX_W * 0.7
        p = [
          sx,
          sy,
          (sx + tx) / 2 + (horizontal ? 0 : bend),
          (sy + ty) / 2 + (horizontal ? bend : 0),
          tx,
          ty,
        ]
      }
      const [x1, y1, cx, cy, x2, y2] = p
      // 번호는 길 가운데에서 시작해 칸·다른 번호와 겹치지 않는 곳에 둔다
      const spots = [0.5, 0.42, 0.58, 0.34, 0.66, 0.26, 0.74, 0.18, 0.82].map((t) => ({
        x: at(x1, cx, x2, t),
        y: at(y1, cy, y2, t),
      }))
      const dot = spots.find((q) => clear(q.x, q.y)) ?? spots[0]
      dots.push(dot)
      return {
        key: `${e.from}-${e.to}-${i}`,
        no: i + 1,
        d: `M ${x1} ${y1} Q ${cx} ${cy} ${x2} ${y2}`,
        far: { x: at(x1, cx, x2, 0.5), y: at(y1, cy, y2, 0.5) },
        dot,
        style: e.style,
        arrow: e.arrow,
      }
    })
  // 바깥으로 휜 길과 번호도 그림 안에 들어오게 넓힌다
  const marks = edges.flatMap((e) => [e.dot, e.far])
  const frames = [
    ...boxes.map((b) => ({ x: b.x, y: b.y, x2: b.x + BOX_W, y2: b.y + BOX_H })),
    ...groups.map((g) => ({ x: g.x, y: g.y, x2: g.x + g.width, y2: g.y + g.height })),
    ...marks.map((m) => ({ x: m.x - DOT_R, y: m.y - DOT_R, x2: m.x + DOT_R, y2: m.y + DOT_R })),
  ]
  const left = Math.min(0, ...frames.map((f) => f.x - PAD))
  const top = Math.min(0, ...frames.map((f) => f.y - PAD))
  const right = Math.max(...frames.map((f) => f.x2 + PAD))
  const bottom = Math.max(...frames.map((f) => f.y2 + PAD))
  return { nodes, edges, left, top, width: right - left, height: bottom - top, groups }
})

/** flowchart의 길마다 한 줄 설명. 이름 붙은 길이 하나도 없으면 그림이 곧 설명이라 비운다 */
const steps = computed(() => {
  const d = parsed.value
  if (d.kind !== 'flow') return []
  const label = new Map(d.nodes.map((n) => [n.id, n.label]))
  const list = d.edges
    .filter((e) => e.from !== e.to)
    .map((e, i) => ({ no: i + 1, from: label.get(e.from), to: label.get(e.to), text: e.label }))
  const full = flow.value.nodes.every((n) => !n.lines.at(-1).endsWith('…'))
  return full && !list.some((s) => s.text) ? [] : list
})
/** 그림이 좁으면 설명을 옆에, 넓으면 아래에 */
const beside = computed(
  () => steps.value.length > 0 && flow.value != null && flow.value.width + 260 <= room.value,
)

const hovered = ref(null)
const pinned = ref(null)
const active = computed(() => hovered.value ?? pinned.value)
const dim = (no) => (active.value != null && active.value !== no ? 'opacity-25' : '')

const SEQ_HEAD = 48
const SEQ_LINE = 19
/** alt·loop 같은 문법 낱말 대신 쓰는 말 */
const BLOCK_WORDS = {
  alt: '갈림길',
  else: '아니면',
  opt: '있을 때만',
  loop: '반복',
  par: '동시에',
  and: '함께',
}

const sequence = computed(() => {
  const d = parsed.value
  if (d.kind !== 'sequence') return null
  const col = new Map(d.participants.map((p, i) => [p.id, i]))
  const heads = d.participants.map((p) => textWidth(p.label) + 28)
  // 참가자 사이 폭: 화살표 글이 한 줄에 들어갈 만큼, 카드 폭을 넘지 않게
  const need = d.items
    .filter((i) => i.type === 'message' && i.from !== i.to)
    .map((m) => (textWidth(m.text) + 44) / Math.abs(col.get(m.from) - col.get(m.to)))
  const cap = Math.max(130, Math.floor((room.value - PAD * 2) / d.participants.length))
  const gap = Math.min(cap, Math.max(130, ...heads, ...need))
  const cx = (id) => PAD + col.get(id) * gap + gap / 2
  const edge = PAD + d.participants.length * gap
  let y = PAD + SEQ_HEAD + 14
  let no = 0
  const rows = []
  for (const item of d.items) {
    if (item.type === 'end') continue
    if (item.type === 'message') {
      const x1 = cx(item.from)
      const x2 = cx(item.to)
      const self = x1 === x2
      const lines = wrapText(
        item.text,
        self ? Math.max(90, edge - x1 - 52) : Math.abs(x2 - x1) - 40,
      )
      no += 1
      y += (self ? 0 : lines.length * SEQ_LINE) + 10
      rows.push({ ...item, no, y, x1, x2, self, lines })
      y += self ? Math.max(34, lines.length * SEQ_LINE + 14) : 20
    } else if (item.type === 'note') {
      const xs = item.over.map(cx)
      const half = Math.min(gap / 2 - 6, 90)
      const x1 = Math.min(...xs) - half
      const x2 = Math.max(...xs) + half
      const lines = wrapText(item.text, x2 - x1 - 20)
      const height = lines.length * SEQ_LINE + 14
      rows.push({ ...item, y: y + 6, x1, x2, lines, height })
      y += height + 16
    } else {
      const text = [BLOCK_WORDS[item.keyword] ?? item.keyword, item.label]
        .filter(Boolean)
        .join(': ')
      rows.push({ ...item, y: y + 20, text, width: textWidth(text) + 24 })
      y += 40
    }
  }
  return {
    // 첫 번호를 보내는 참가자가 시작이다
    participants: d.participants.map((p) => ({
      ...p,
      x: cx(p.id),
      width: gap - 12,
      start: p.id === rows.find((r) => r.no === 1)?.from,
    })),
    rows,
    width: edge + PAD,
    height: y + PAD,
    replies: rows.some((r) => r.dashed),
  }
})

const guide = computed(() => {
  if (sequence.value)
    return sequence.value.replies
      ? '위에서 아래로 읽어요. 실선은 부르기, 점선은 돌려주기예요.'
      : '위에서 아래로 번호 순서대로 읽어요.'
  return steps.value.length ? '' : '주황 칸에서 시작해 번호 순서대로 따라가요.'
})
/** 칸 색의 뜻: 그림에 있는 것만 */
const legend = computed(() => {
  const tones = new Set(flow.value?.nodes.map((n) => n.tone))
  return [
    { tone: 'start', text: '시작', swatch: 'bg-way' },
    { tone: 'diamond', text: '갈림길', swatch: 'bg-primary-soft' },
    { tone: 'db', text: '저장소', swatch: 'bg-success-soft' },
  ].filter((l) => tones.has(l.tone))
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

/** 칸이 조금 좁으면 그림을 80%까지 줄여 맞추고, 그보다 좁으면 가로로 넘긴다 */
const fit = (width) => ({ maxWidth: `${width}px`, minWidth: `${Math.round(width * 0.8)}px` })

/** 80%로 줄여도 카드보다 넓으면 옆으로 더 있다고 알린다 */
const overflows = computed(() => (flow.value ?? sequence.value)?.width * 0.8 > room.value + 1)

const NODE_FILL = {
  start: 'fill-way',
  box: 'fill-[var(--vn-field)]',
  diamond: 'fill-primary-soft',
  db: 'fill-success-soft',
}
</script>

<template>
  <figure ref="root" class="m-0 min-w-0" data-role="concept-diagram">
    <details v-if="parsed.error" data-role="diagram-fallback">
      <summary class="cursor-pointer text-sm text-text-muted">그림 원문 보기</summary>
      <pre class="mt-2 overflow-x-auto rounded-sm bg-code-bg p-3 text-sm text-code-text">{{
        source
      }}</pre>
    </details>

    <div v-else class="flex min-w-0 flex-col gap-5">
      <div
        v-if="guide || legend.length > 1 || overflows"
        class="flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-text-muted"
      >
        <p v-if="guide" class="m-0" data-role="diagram-guide">{{ guide }}</p>
        <p v-if="overflows" class="m-0 font-semibold" data-role="diagram-scroll-hint">
          그림을 옆으로 밀면 더 보여요.
        </p>
        <ul
          v-if="legend.length > 1"
          class="m-0 flex list-none flex-wrap gap-x-4 gap-y-1 p-0"
          data-role="diagram-legend"
        >
          <li v-for="l in legend" :key="l.tone" class="flex items-center gap-1.5">
            <span class="size-3.5 rounded-full" :class="l.swatch" aria-hidden="true" />{{ l.text }}
          </li>
        </ul>
      </div>

      <div
        class="flex min-w-0 gap-6"
        :class="beside ? 'flex-row items-start' : 'flex-col'"
        data-role="diagram-body"
        :data-beside="beside"
      >
        <div
          class="min-w-0 overflow-x-auto"
          :class="beside ? 'shrink-0' : ''"
          tabindex="0"
          role="group"
          :aria-label="`${title} (가로로 넘겨 보기)`"
        >
          <svg
            v-if="flow"
            role="img"
            :aria-label="`${title}: ${description}`"
            :viewBox="`${flow.left} ${flow.top} ${flow.width} ${flow.height}`"
            :width="flow.width"
            :style="fit(flow.width)"
            class="block h-auto w-full font-sans"
            :class="beside ? '' : 'mx-auto'"
            data-kind="flow"
          >
            <defs>
              <marker
                id="concept-diagram-arrow"
                viewBox="0 0 10 10"
                refX="8"
                refY="5"
                markerWidth="13"
                markerHeight="13"
                markerUnits="userSpaceOnUse"
                orient="auto-start-reverse"
              >
                <path d="M 0 0 L 10 5 L 0 10 z" class="fill-way" />
              </marker>
            </defs>
            <g v-for="g in flow.groups" :key="g.id" :data-diagram-group="g.id">
              <rect
                :x="g.x"
                :y="g.y"
                :width="g.width"
                :height="g.height"
                rx="20"
                class="fill-way-soft"
                fill-opacity="0.45"
              />
              <text
                :x="g.x + 14"
                :y="g.y + GROUP_TITLE - 3"
                class="fill-text text-[14px] font-semibold"
              >
                {{ g.label }}
              </text>
            </g>
            <path
              v-for="e in flow.edges"
              :key="e.key"
              :d="e.d"
              fill="none"
              class="stroke-way transition-opacity"
              :class="dim(e.no)"
              :stroke-width="e.style === 'thick' ? 6 : 4"
              stroke-linecap="round"
              :stroke-dasharray="e.style === 'dotted' ? '1 9' : undefined"
              :marker-end="e.arrow ? 'url(#concept-diagram-arrow)' : undefined"
              data-diagram-edge
            />
            <g v-for="n in flow.nodes" :key="n.id" :data-diagram-node="n.id" :data-tone="n.tone">
              <rect
                :x="n.x"
                :y="n.y"
                :width="BOX_W"
                :height="BOX_H"
                rx="16"
                :class="NODE_FILL[n.tone]"
              />
              <text
                v-for="(line, i) in n.lines"
                :key="i"
                :x="n.x + BOX_W / 2"
                :y="n.y + BOX_H / 2 + (i - (n.lines.length - 1) / 2) * 18 + 5"
                text-anchor="middle"
                class="text-[15px] font-semibold"
                :class="n.tone === 'start' ? 'fill-on-way' : 'fill-text'"
              >
                {{ line }}
              </text>
            </g>
            <g
              v-for="e in flow.edges"
              :key="`no-${e.key}`"
              class="transition-opacity"
              :class="dim(e.no)"
              data-diagram-no
              @mouseenter="hovered = e.no"
              @mouseleave="hovered = null"
            >
              <circle :cx="e.dot.x" :cy="e.dot.y" :r="DOT_R" class="fill-way" />
              <text
                :x="e.dot.x"
                :y="e.dot.y + 4.5"
                text-anchor="middle"
                class="fill-on-way font-num text-[13px] font-bold"
              >
                {{ e.no }}
              </text>
            </g>
          </svg>

          <svg
            v-else-if="sequence"
            role="img"
            :aria-label="`${title}: ${description}`"
            :viewBox="`0 0 ${sequence.width} ${sequence.height}`"
            :width="sequence.width"
            :style="fit(sequence.width)"
            class="mx-auto block h-auto w-full font-sans"
            data-kind="sequence"
          >
            <defs>
              <marker
                id="concept-diagram-seq-arrow"
                viewBox="0 0 10 10"
                refX="8"
                refY="5"
                markerWidth="13"
                markerHeight="13"
                markerUnits="userSpaceOnUse"
                orient="auto-start-reverse"
              >
                <path d="M 0 0 L 10 5 L 0 10 z" class="fill-way" />
              </marker>
            </defs>
            <g v-for="p in sequence.participants" :key="p.id" :data-diagram-participant="p.id">
              <line
                :x1="p.x"
                :x2="p.x"
                :y1="PAD + SEQ_HEAD"
                :y2="sequence.height - PAD"
                class="stroke-rail"
                stroke-width="4"
                stroke-linecap="round"
                stroke-dasharray="0.1 10"
              />
              <rect
                :x="p.x - p.width / 2"
                :y="PAD"
                :width="p.width"
                :height="SEQ_HEAD - 6"
                rx="16"
                :class="p.start ? 'fill-way' : 'fill-[var(--vn-field)]'"
              />
              <text
                :x="p.x"
                :y="PAD + (SEQ_HEAD - 6) / 2 + 5"
                text-anchor="middle"
                class="text-[15px] font-bold"
                :class="p.start ? 'fill-on-way' : 'fill-text'"
              >
                {{ p.label }}
              </text>
            </g>
            <g v-for="(row, i) in sequence.rows" :key="i" :data-diagram-row="row.type">
              <template v-if="row.type === 'message'">
                <path
                  :d="
                    row.self
                      ? `M ${row.x1} ${row.y} h 34 v 20 h -30`
                      : `M ${row.x1} ${row.y} H ${row.x2}`
                  "
                  fill="none"
                  class="stroke-way"
                  stroke-width="3.5"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                  :stroke-dasharray="row.dashed ? '1 8' : undefined"
                  marker-end="url(#concept-diagram-seq-arrow)"
                />
                <circle :cx="row.x1" :cy="row.y" :r="DOT_R" class="fill-way" />
                <text
                  :x="row.x1"
                  :y="row.y + 4.5"
                  text-anchor="middle"
                  class="fill-on-way font-num text-[13px] font-bold"
                  data-part="no"
                >
                  {{ row.no }}
                </text>
                <text
                  v-for="(line, j) in row.lines"
                  :key="j"
                  :x="row.self ? row.x1 + 44 : (row.x1 + row.x2) / 2"
                  :y="
                    row.self
                      ? row.y + 5 + j * SEQ_LINE
                      : row.y - 9 - (row.lines.length - 1 - j) * SEQ_LINE
                  "
                  :text-anchor="row.self ? 'start' : 'middle'"
                  class="fill-text text-[15px]"
                  paint-order="stroke"
                  stroke="var(--color-surface)"
                  stroke-width="5"
                  data-part="text"
                >
                  {{ line }}
                </text>
              </template>
              <template v-else-if="row.type === 'note'">
                <rect
                  :x="row.x1"
                  :y="row.y"
                  :width="row.x2 - row.x1"
                  :height="row.height"
                  rx="14"
                  class="fill-primary-soft"
                />
                <text
                  v-for="(line, j) in row.lines"
                  :key="j"
                  :x="(row.x1 + row.x2) / 2"
                  :y="row.y + 21 + j * SEQ_LINE"
                  text-anchor="middle"
                  class="fill-text text-[14px] font-semibold"
                >
                  {{ line }}
                </text>
              </template>
              <template v-else>
                <line
                  :x1="PAD"
                  :x2="sequence.width - PAD"
                  :y1="row.y - 5"
                  :y2="row.y - 5"
                  class="stroke-rail"
                  stroke-width="1.5"
                />
                <rect
                  :x="PAD"
                  :y="row.y - 18"
                  :width="row.width"
                  height="26"
                  rx="13"
                  class="fill-[var(--vn-field)]"
                />
                <text :x="PAD + 12" :y="row.y" class="fill-text text-[14px] font-semibold">
                  {{ row.text }}
                </text>
              </template>
            </g>
          </svg>
        </div>

        <!-- 그림의 번호와 같은 번호로 한 줄씩. 가리키거나 누르면 그 길만 진하게 남는다 -->
        <figcaption v-if="steps.length" class="min-w-0 flex-1" data-role="diagram-steps">
          <h3 class="m-0 mb-1 px-2 text-base">이렇게 읽어요</h3>
          <ol class="m-0 list-none p-0" :class="beside ? '' : 'grid gap-x-6 sm:grid-cols-2'">
            <li v-for="s in steps" :key="s.no">
              <button
                type="button"
                class="flex min-h-11 w-full cursor-pointer items-start gap-3 rounded-sm bg-transparent px-2 py-2 text-left text-text hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-primary aria-pressed:bg-code-bg"
                :aria-pressed="pinned === s.no"
                :data-diagram-step="s.no"
                @click="pinned = pinned === s.no ? null : s.no"
                @mouseenter="hovered = s.no"
                @mouseleave="hovered = null"
                @focus="hovered = s.no"
                @blur="hovered = null"
              >
                <span
                  class="grid size-6 shrink-0 place-items-center rounded-full bg-way font-num text-xs font-bold text-on-way"
                  >{{ s.no }}</span
                >
                <span class="flex min-w-0 flex-col wrap-anywhere">
                  <strong v-if="s.text" class="font-bold">{{ s.text }}</strong>
                  <span :class="s.text ? 'text-sm text-text-muted' : 'font-semibold'"
                    >{{ s.from }} <span aria-hidden="true">→</span><span class="sr-only">다음</span>
                    {{ s.to }}</span
                  >
                </span>
              </button>
            </li>
          </ol>
        </figcaption>
      </div>
    </div>
  </figure>
</template>
