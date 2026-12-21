<script setup>
// AU-1 AC19 공부용 지도: 코드 지도 탭의 첫 화면. 선별 파일 10~15개를 층 순서(화면 → 컨트롤러 → 서비스 → 매퍼·DB → 설정) 열로 놓고
// 파일 사이 연결을 선으로 그린다. 노드를 누르거나 더블클릭하면 지도는 그대로 두고 옆 패널(MapMethodPanel)을 연다 (AC23).
// 이름은 끝 쪽을 남기고(AC20) 전체 경로는 title로, 선은 2px·큰 화살촉, 같은 쌍의 연결이 여럿이면 선 위에 수를 적는다 (AC21).
// UX-3: 선 얽힘 — 경로는 studyEdges가 정하고(면 나눠 찍기·줄 틈 돌리기), 거꾸로 가는 선은 점선,
// 파일에 마우스·키보드 초점을 두거나 옆 패널에 연 파일이 있으면 그 파일의 선만 진하게 하고 나머지는 흐리게 한다.
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import MapLegend from '@/components/analysis/map/MapLegend.vue'
import { useMapHover } from '@/composables/useMapHover'
import { layerLabel } from '@/utils/layers'
import { layerColorToken } from '@/utils/structureGraph'
import { STUDY_NODE, middleEllipsis, studyEdges, studyLayout } from '@/utils/studyMap'

const props = defineProps({
  structure: { type: Object, required: true },
  // 옆 패널에 열린 파일 id
  openFileId: { type: Number, default: null },
  // UX-7 AC35: 선 이름표 { 'from-to': '호출 이름' } (고른 파일의 선에만 보인다)
  edgeLabels: { type: Object, default: () => ({}) },
  // UX-7 AC41: 흐름 겹치기 단계 배지 { fileId: [단계 번호] }
  stepBadges: { type: Object, default: () => ({}) },
  // UX-7 AC39: 지도 따라 읽기 지금 단계 { fileId, edgeKey } (없으면 null)
  tourStep: { type: Object, default: null },
})
// open: 파일을 고름 · edge: 선을 누름 (UX-7 AC36 "왜 연결됐나")
const emit = defineEmits(['open', 'edge'])

// UX-7 AC47: 처음 방문 때만 "파일을 눌러 보세요" 한 줄 (닫으면 다시 안 보임)
const TIP_KEY = 'vibenote.mapTipSeen'
function tipSeen() {
  try {
    return localStorage.getItem(TIP_KEY) === '1'
  } catch {
    return true // 저장소가 막혔으면 매번 보이지 않게
  }
}
const showTip = ref(!tipSeen())
function closeTip() {
  showTip.value = false
  try {
    localStorage.setItem(TIP_KEY, '1')
  } catch {
    // 저장하지 못해도 이번 방문에서는 닫힌다
  }
}

// UX-7 AC34: 선 종류마다 색·화살촉이 다르다 (불러 씀 회색 · HTTP 파랑 · DB 초록). 고른 파일은 굵기로 강조한다
const EDGE_KIND = {
  IMPORT: { stroke: 'stroke-night-muted', marker: 'study-arrow' },
  HTTP: { stroke: 'stroke-sky', marker: 'study-arrow-api' },
  MYBATIS: { stroke: 'stroke-mint', marker: 'study-arrow-db' },
}
const edgeKind = (line) => EDGE_KIND[line.type] ?? EDGE_KIND.IMPORT

const HEADER = 28
const layout = computed(() => studyLayout(props.structure))
const nodeById = computed(() => new Map(layout.value.nodes.map((n) => [n.fileId, n])))
const hasApi = computed(() => layout.value.edges.some((e) => e.type === 'HTTP'))
const hasDb = computed(() => layout.value.edges.some((e) => e.type === 'MYBATIS'))

// UX-7 AC29 (B8): 같은 이름 파일(api/auth.js·stores/auth.js)은 대체 글에서 폴더 한 단계로 구분한다
const dupNames = computed(() => {
  const count = new Map()
  for (const n of layout.value.nodes) count.set(n.name, (count.get(n.name) ?? 0) + 1)
  return new Set([...count].filter(([, c]) => c > 1).map(([name]) => name))
})
function altName(node) {
  if (!dupNames.value.has(node.name) || !node.path) return node.name
  const parts = node.path.split('/')
  return parts.length > 1 ? `${parts[parts.length - 2]}/${node.name}` : node.name
}

const lines = computed(() =>
  studyEdges(layout.value, { top: HEADER }).map((e) => {
    const a = nodeById.value.get(e.from)
    const b = nodeById.value.get(e.to)
    return {
      ...e,
      api: e.type === 'HTTP',
      back: e.kind === 'back',
      label: `${altName(a)} → ${altName(b)}${e.count > 1 ? ` (${e.count}개)` : ''}`,
    }
  }),
)
const hasBack = computed(() => lines.value.some((l) => l.back))
const markers = [
  { id: 'study-arrow', fill: 'fill-night-muted' },
  { id: 'study-arrow-api', fill: 'fill-sky' },
  { id: 'study-arrow-db', fill: 'fill-mint' },
]
function markerFor(line) {
  return edgeKind(line).marker
}
// UX-7 AC35: 고른(또는 투어 중인) 파일의 선에만 이름표
function labelFor(line) {
  if (lineState(line) !== 'on') return ''
  return props.edgeLabels[`${line.from}-${line.to}`] ?? ''
}

// 마우스를 올리거나 키보드로 고른 파일이 먼저, 없으면 옆 패널에 연 파일의 선을 강조한다
const hoveredId = ref(null)
const focusedId = ref(null)
// UX-7 AC48: 해설(읽는 순서)의 파일 이름에 마우스를 올려도 그 노드를 밝힌다
const { hoveredFileId: textHoverId } = useMapHover()
const focusId = computed(
  () =>
    hoveredId.value ??
    focusedId.value ??
    textHoverId.value ??
    props.tourStep?.fileId ??
    props.openFileId,
)
const focusVisible = computed(() => focusId.value != null && nodeById.value.has(focusId.value))
function lineState(line) {
  // 투어 중이면 그 단계의 선 하나만 밝힌다 (UX-7 AC39)
  if (props.tourStep?.edgeKey && hoveredId.value == null && focusedId.value == null) {
    return `${line.from}-${line.to}` === props.tourStep.edgeKey ? 'on' : 'off'
  }
  if (!focusVisible.value) return 'normal'
  return line.from === focusId.value || line.to === focusId.value ? 'on' : 'off'
}
const linked = computed(() => {
  const set = new Set()
  if (!focusVisible.value) return set
  for (const l of lines.value) {
    if (l.from === focusId.value) set.add(l.to)
    if (l.to === focusId.value) set.add(l.from)
  }
  return set
})
// 강조한 선은 흐린 선 위에 보이도록 맨 뒤에 그린다
const orderedLines = computed(() => {
  const rank = { off: 0, normal: 1, on: 2 }
  return [...lines.value].sort((p, q) => rank[lineState(p)] - rank[lineState(q)])
})
const box = computed(() => ({
  width: layout.value.width,
  height: layout.value.height + HEADER,
}))

// UX-2: 층 열이 많아 상자보다 넓으면 오른쪽 열(DB·설정)이 가려진 채 보였다 → 넘칠 때만 옆으로 밀어 보라는 안내.
// 상자 폭은 창 크기 말고도 옆 패널(MapMethodPanel)·옆 메뉴 접기·숨긴 탭 다시 보이기로 바뀌므로 ResizeObserver로 상자와 지도를 함께 본다
const scroller = ref(null)
const canvas = ref(null)
const overflowing = ref(false)
function measure() {
  const el = scroller.value
  overflowing.value = !!el && el.scrollWidth > el.clientWidth + 1
}
let observer = null
onMounted(() => {
  measure()
  if (typeof ResizeObserver === 'undefined') {
    window.addEventListener('resize', measure)
    return
  }
  observer = new ResizeObserver(() => measure())
  observer.observe(scroller.value)
  if (canvas.value) observer.observe(canvas.value)
})
onBeforeUnmount(() => {
  observer?.disconnect()
  window.removeEventListener('resize', measure)
})
// ResizeObserver가 없는 환경은 지도 크기가 바뀐 뒤 그려진 다음에 다시 잰다
watch(box, () => {
  if (!observer) nextTick(measure)
})
</script>

<template>
  <section class="flex min-w-0 flex-col gap-2" data-view-panel="study" aria-label="공부용 지도">
    <p class="m-0 text-sm text-text-muted" data-role="study-hint">
      AI가 설명한 핵심 파일 {{ layout.nodes.length }}개를 왼쪽 화면부터 오른쪽 DB·설정 순서로
      놓았어요. 파일을 누르면 그 파일의 연결만 진하게 보이고 옆에 메서드와 코드가 열려요 (마우스를
      올려도 연결이 보여요).
      <template v-if="layout.total > layout.nodes.length">
        (설명한 파일 {{ layout.total }}개 중 연결이 많은 {{ layout.nodes.length }}개)</template
      >
    </p>
    <p
      v-if="showTip"
      class="m-0 flex items-center gap-2 rounded-sm bg-highlight px-3 py-2 text-sm text-on-highlight"
      role="status"
      data-role="map-tip"
    >
      <span class="flex-1"
        >처음이면 <b>파일 상자 하나를 눌러 보세요.</b> 그 파일이 하는 일과 연결이 옆에 열려요.</span
      >
      <button
        type="button"
        class="rounded-sm px-2 py-1 text-sm underline"
        data-action="close-map-tip"
        @click="closeTip"
      >
        알겠어요
      </button>
    </p>
    <MapLegend :api="hasApi" :db="hasDb" :back="hasBack" />
    <p v-if="overflowing" class="m-0 text-sm text-text-muted" data-role="study-scroll-hint">
      열이 많아 오른쪽이 가려져 있어요. 지도를 옆으로 밀면 나머지 층이 보여요 →
    </p>
    <div
      ref="scroller"
      class="study-night overflow-x-auto rounded-md border border-night-line bg-night p-4"
      data-role="study-box"
    >
      <div
        ref="canvas"
        class="relative"
        :style="{ width: `${box.width}px`, height: `${box.height}px` }"
      >
        <svg
          class="pointer-events-none absolute inset-0"
          :width="box.width"
          :height="box.height"
          aria-hidden="true"
        >
          <defs>
            <marker
              v-for="m in markers"
              :id="m.id"
              :key="m.id"
              viewBox="0 0 10 10"
              refX="9"
              refY="5"
              markerUnits="userSpaceOnUse"
              markerWidth="11"
              markerHeight="11"
              orient="auto-start-reverse"
            >
              <path d="M0,0 L10,5 L0,10 z" :class="m.fill" />
            </marker>
          </defs>
          <g
            v-for="line in orderedLines"
            :key="`${line.from}-${line.to}`"
            data-study-edge
            :data-key="`${line.from}-${line.to}`"
            :data-kind="line.kind"
            :data-state="lineState(line)"
            :class="lineState(line) === 'off' ? 'opacity-20' : ''"
          >
            <path
              :d="line.d"
              fill="none"
              :stroke-width="lineState(line) === 'on' ? 4 : 1.5"
              :stroke-dasharray="lineState(line) === 'on' ? '1 9' : line.back ? '6 4' : null"
              stroke-linecap="round"
              :class="lineState(line) === 'on' ? 'way-on stroke-way' : edgeKind(line).stroke"
              :data-type="line.type"
              :marker-end="`url(#${markerFor(line)})`"
            />
            <!-- UX-7 AC36: 선을 누르면 "왜 연결됐나" (얇은 선을 누르기 쉽게 넓은 투명 선을 겹친다) -->
            <path
              :d="line.d"
              fill="none"
              stroke="transparent"
              stroke-width="14"
              class="pointer-events-auto cursor-pointer"
              data-action="edge-why"
              @click="emit('edge', line)"
            >
              <title>{{ line.label }} — 왜 연결됐는지 보기</title>
            </path>
            <text
              v-if="labelFor(line)"
              :x="line.labelX"
              :y="line.labelY + 12"
              text-anchor="middle"
              class="fill-night-text text-xs font-semibold"
              paint-order="stroke"
              stroke="var(--color-night)"
              stroke-width="4"
              data-role="edge-label"
            >
              {{ labelFor(line) }}
            </text>
            <text
              v-if="line.count > 1"
              :x="line.labelX"
              :y="line.labelY - 4"
              text-anchor="middle"
              class="fill-night-text text-xs font-semibold"
            >
              {{ line.count }}
            </text>
          </g>
        </svg>
        <p
          v-for="col in layout.columns"
          :key="col.layer"
          class="absolute top-0 m-0 font-cute text-xs tracking-[0.04em] text-night-muted"
          :style="{ left: `${col.x}px` }"
          data-study-column
        >
          {{ layerLabel(col.layer) }}
        </p>
        <button
          v-for="n in layout.nodes"
          :key="n.fileId"
          type="button"
          class="absolute flex items-center gap-2 overflow-hidden rounded-full border px-3 text-left transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-yel"
          :class="[
            openFileId === n.fileId || tourStep?.fileId === n.fileId
              ? 'border-2 border-ink bg-yel text-on-yel shadow-sticker'
              : focusVisible && (focusId === n.fileId || linked.has(n.fileId))
                ? 'border-way bg-night-2 text-night-text'
                : 'border-night-line bg-night-2 text-night-text hover:border-night-muted',
            focusVisible && focusId !== n.fileId && !linked.has(n.fileId) ? 'opacity-40' : '',
          ]"
          :style="{
            left: `${n.x}px`,
            top: `${n.y + HEADER}px`,
            width: `${STUDY_NODE.width}px`,
            height: `${STUDY_NODE.height}px`,
          }"
          :title="n.path"
          :aria-label="`${n.path} (${layerLabel(n.layer)}) 메서드와 코드 보기`"
          :aria-pressed="openFileId === n.fileId ? 'true' : 'false'"
          :data-study-node="n.fileId"
          @click="emit('open', n)"
          @dblclick="emit('open', n)"
          @mouseenter="hoveredId = n.fileId"
          @mouseleave="hoveredId = null"
          @focus="focusedId = n.fileId"
          @blur="focusedId = null"
        >
          <span
            class="h-8 w-1 shrink-0 rounded-full"
            :style="{ backgroundColor: `var(--color-${layerColorToken(n.layer)})` }"
            aria-hidden="true"
          />
          <span
            v-if="stepBadges[n.fileId]?.length"
            class="absolute -top-2 -right-2 rounded-full border-2 border-ink bg-way px-1.5 font-cute text-xs text-on-yel"
            :data-step-badge="n.fileId"
            :aria-label="`흐름 ${stepBadges[n.fileId].join('·')}단계`"
            >{{ stepBadges[n.fileId].join('·') }}</span
          >
          <span class="flex min-w-0 flex-col">
            <!-- UX-2: 글자 폭이 상자(188px)보다 길면 옆 화살표 위로 넘쳤다 → 상자 안에서 자른다 -->
            <span class="truncate text-sm font-semibold" data-field="node-name">{{
              middleEllipsis(n.name, 22)
            }}</span>
            <span class="truncate text-xs opacity-70" data-field="node-dir">{{
              middleEllipsis(n.path.split('/').slice(0, -1).join('/'), 24)
            }}</span>
          </span>
        </button>
      </div>
      <span class="sr-only">
        <template v-for="line in lines" :key="`sr-${line.from}-${line.to}`"
          >{{ line.label }}.
        </template>
      </span>
    </div>
  </section>
</template>

<style scoped>
/* UX-9 밤 지도: 점 모눈 바탕과 고른 파일의 연결을 흐르는 주황 발자국 길 (토큰 클래스로 못 그리는 배경·애니메이션) */
.study-night {
  background-image: radial-gradient(var(--vn-night-line) 1px, transparent 1px);
  background-size: 24px 24px;
}
.way-on {
  animation: vn-way-run 1s linear infinite;
}
@keyframes vn-way-run {
  to {
    stroke-dashoffset: -20;
  }
}
@media (prefers-reduced-motion: reduce) {
  .way-on {
    animation: none;
  }
}
</style>
