<script setup>
// UX-7 AC45·AC46 실행 흐름 순서도: 레인(브라우저 · API 입구 · 업무 처리 · 데이터 접근 · DB) 사이를
// 단계 번호가 붙은 화살표로 잇고, 마지막에 브라우저로 돌아가는 응답 점선을 그린다. 지금 단계는 파란 굵은 선.
// 단계 줄을 누르거나 Enter·Space로 고르면 그 단계로 간다(go). 읽기는 옆 단계 칩·설명이 맡고, 그림은 같은 내용을 aria-label로 요약한다.
import { computed } from 'vue'

const props = defineProps({
  steps: { type: Array, required: true },
  index: { type: Number, default: 0 },
  /** FR-1d AC42: 지금 단계 노드를 요청 따라가기 색(way)으로. 옆 코드 줄 띠와 같은 색이라 눈이 둘을 잇는다 */
  trace: { type: Boolean, default: false },
})
const emit = defineEmits(['go'])

const LANES = [
  { key: 'browser', label: '브라우저' },
  { key: 'api', label: 'API 입구' },
  { key: 'logic', label: '업무 처리' },
  { key: 'data', label: '데이터 접근' },
  { key: 'db', label: 'DB' },
]
const LANE_OF = {
  vue: 'browser',
  js: 'browser',
  controller: 'api',
  config: 'api',
  service: 'logic',
  domain: 'logic',
  mapper: 'data',
}
const LANE_W = 120
const ROW_H = 30
const TOP = 34

const laneIndex = (layer) => LANES.findIndex((l) => l.key === (LANE_OF[layer] ?? 'logic'))
const laneX = (i) => i * LANE_W + LANE_W / 2

const rows = computed(() => {
  let previous = null
  return props.steps.map((step, i) => {
    const lane = laneIndex(step.layer)
    const from = previous ?? (lane === 0 ? 0 : 0)
    previous = lane
    return {
      i,
      no: step.no,
      title: step.title ?? '',
      from,
      to: lane,
      y: TOP + i * ROW_H + ROW_H / 2,
      // 데이터 접근 단계는 DB까지 다녀오는 짧은 화살표를 함께 그린다
      db: lane === 3,
    }
  })
})
const last = computed(() => rows.value.at(-1) ?? null)
const height = computed(() => TOP + (props.steps.length + 1) * ROW_H + 8)
const width = LANES.length * LANE_W
const summary = computed(
  () =>
    '실행 흐름 순서도: ' +
    rows.value.map((r) => `${r.no}단계 ${LANES[r.to].label}`).join(', ') +
    (last.value ? ', 그다음 브라우저로 응답' : ''),
)

function arrowPath(row) {
  const x1 = laneX(row.from)
  const x2 = laneX(row.to)
  if (x1 === x2) return `M${x1 + 6},${row.y - 8} h22 v16 h-22`
  const dir = x2 > x1 ? -1 : 1
  return `M${x1},${row.y} L${x2 + dir * 8},${row.y}`
}
</script>

<template>
  <figure class="m-0 flex min-w-0 flex-col gap-1" data-role="flow-sequence">
    <figcaption class="text-sm font-semibold">
      순서도 <span class="font-normal text-text-muted">· 줄을 누르면 그 단계로 가요</span>
    </figcaption>
    <div class="overflow-x-auto rounded-md border border-border bg-bg p-2">
      <svg :width="width" :height="height" role="img" :aria-label="summary">
        <defs>
          <marker
            id="seq-arrow"
            viewBox="0 0 10 10"
            refX="9"
            refY="5"
            markerWidth="7"
            markerHeight="7"
            orient="auto-start-reverse"
          >
            <path d="M0,0 L10,5 L0,10 z" class="fill-text-muted" />
          </marker>
          <marker
            id="seq-arrow-on"
            viewBox="0 0 10 10"
            refX="9"
            refY="5"
            markerWidth="7"
            markerHeight="7"
            orient="auto-start-reverse"
          >
            <path d="M0,0 L10,5 L0,10 z" class="fill-primary" />
          </marker>
        </defs>
        <g v-for="(lane, li) in LANES" :key="lane.key" :data-lane="lane.key">
          <text :x="laneX(li)" y="16" text-anchor="middle" class="fill-text text-xs font-semibold">
            {{ lane.label }}
          </text>
          <line
            :x1="laneX(li)"
            :x2="laneX(li)"
            :y1="TOP - 8"
            :y2="height - 4"
            class="stroke-border"
            stroke-dasharray="4 4"
          />
        </g>
        <g
          v-for="row in rows"
          :key="row.i"
          class="cursor-pointer focus-visible:outline-2 focus-visible:outline-primary"
          role="button"
          tabindex="0"
          :aria-label="`${row.no}단계 ${row.title}로 가기`"
          :aria-current="row.i === index ? 'step' : undefined"
          :data-seq-step="row.i"
          @click="emit('go', row.i)"
          @keydown.enter.prevent="emit('go', row.i)"
          @keydown.space.prevent="emit('go', row.i)"
        >
          <rect
            x="0"
            :y="row.y - ROW_H / 2"
            :width="width"
            :height="ROW_H"
            :class="row.i === index ? 'fill-primary-soft' : 'fill-transparent'"
          />
          <path
            :d="arrowPath(row)"
            fill="none"
            :stroke-width="row.i === index ? 3 : 1.5"
            :class="row.i === index ? 'stroke-primary' : 'stroke-text-muted'"
            :marker-end="`url(#${row.i === index ? 'seq-arrow-on' : 'seq-arrow'})`"
          />
          <path
            v-if="row.db"
            :d="`M${laneX(3)},${row.y + 4} L${laneX(4) - 8},${row.y + 4}`"
            fill="none"
            stroke-width="1.5"
            :class="row.i === index ? 'stroke-success' : 'stroke-text-muted'"
            stroke-dasharray="3 3"
            marker-end="url(#seq-arrow)"
          />
          <circle
            :cx="laneX(row.to)"
            :cy="row.y"
            r="9"
            :stroke-width="trace && row.i === index ? 3 : undefined"
            :class="
              row.i !== index
                ? 'fill-surface stroke-border'
                : trace
                  ? 'fill-primary stroke-way'
                  : 'fill-primary'
            "
            :data-trace="trace && row.i === index ? 'node' : undefined"
          />
          <text
            :x="laneX(row.to)"
            :y="row.y + 4"
            text-anchor="middle"
            class="font-num text-xs font-bold"
            :class="row.i === index ? 'fill-on-solid' : 'fill-text'"
          >
            {{ row.no }}
          </text>
        </g>
        <g v-if="last && last.to !== 0" data-role="seq-response">
          <path
            :d="`M${laneX(last.to)},${last.y + ROW_H} L${laneX(0) + 8},${last.y + ROW_H}`"
            fill="none"
            stroke-width="1.5"
            class="stroke-text-muted"
            stroke-dasharray="6 4"
            marker-end="url(#seq-arrow)"
          />
          <text
            :x="(laneX(last.to) + laneX(0)) / 2"
            :y="last.y + ROW_H - 5"
            text-anchor="middle"
            class="fill-text-muted text-xs"
          >
            응답
          </text>
        </g>
      </svg>
    </div>
  </figure>
</template>
