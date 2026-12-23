<script setup>
// AU-1 AC19 공부용 지도: 코드 지도 탭의 첫 화면. 선별 파일 10~15개를 층 순서(화면 → 컨트롤러 → 서비스 → 매퍼·DB → 설정) 열로 놓고
// 파일 사이 연결을 선으로 그린다. 노드를 누르거나 더블클릭하면 지도는 그대로 두고 옆 패널(MapMethodPanel)을 연다 (AC23).
// 이름은 끝 쪽을 남기고(AC20) 전체 경로는 title로, 선은 2px·큰 화살촉, 같은 쌍의 연결이 여럿이면 선 위에 수를 적는다 (AC21).
// UX-3: 선 얽힘 — 경로는 studyEdges가 정하고(면 나눠 찍기·줄 틈 돌리기), 거꾸로 가는 선은 점선,
// 파일에 마우스·키보드 초점을 두거나 연 파일이 있으면 그 파일의 선만 진하게 한다.
// UX-17 AC30: 선을 한꺼번에 그리면 얽혀 읽을 수 없어 처음에는 연결이 가장 많은 파일의 선만 그린다. "모든 연결 보기"를 켜면 나머지도 보인다.
// 파일 설명(부르는 곳·불리는 곳)은 지도 아래 한 칸에 두고, 파일을 열면 부모의 패널이 그 자리를 대신한다.
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import BaseDisclosure from '@/components/common/BaseDisclosure.vue'
import MapLegend from '@/components/analysis/map/MapLegend.vue'
import { useMapHover } from '@/composables/useMapHover'
import { layerLabel } from '@/utils/layers'
import FactBadge from '@/components/analysis/room/FactBadge.vue'
import InlineCode from '@/components/common/InlineCode.vue'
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
  IMPORT: { stroke: 'stroke-border-input', marker: 'study-arrow' },
  HTTP: { stroke: 'stroke-info', marker: 'study-arrow-api' },
  MYBATIS: { stroke: 'stroke-success', marker: 'study-arrow-db' },
}
const edgeKind = (line) => EDGE_KIND[line.type] ?? EDGE_KIND.IMPORT

// 층 이름 한 줄 + 하는 일 두 줄. 글자는 지도와 함께 줄지 않으므로 fit으로 나눠 둔다 (AC33)
const HEADER_PX = 88
// 배치는 16px 기준 숫자이고 rem으로 놓는다: 큰 모니터에서 글자(rem)만 커져 상자 밖으로 잘리지 않게 (UX-17)
const fit = ref(1)
const rem = (v) => `${(v * fit.value) / 16}rem`
const header = computed(() => HEADER_PX / fit.value)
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
  studyEdges(layout.value, { top: header.value }).map((e) => {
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
  { id: 'study-arrow', fill: 'fill-border-input' },
  { id: 'study-arrow-api', fill: 'fill-info' },
  { id: 'study-arrow-db', fill: 'fill-success' },
  { id: 'study-arrow-way', fill: 'fill-way' },
]
function markerFor(line) {
  return lineState(line) === 'on' ? 'study-arrow-way' : edgeKind(line).marker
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
/** 모든 선을 함께 그릴지. 꺼져 있으면 고른 파일의 선만 그린다 */
const showAll = ref(false)
/** 연결이 가장 많은 파일: 아무것도 고르지 않았을 때 보여 줄 파일 */
const hubId = computed(() => {
  const count = new Map()
  for (const e of layout.value.edges)
    for (const id of [e.from, e.to]) count.set(id, (count.get(id) ?? 0) + 1)
  return (
    [...layout.value.nodes].sort(
      (a, b) => (count.get(b.fileId) ?? 0) - (count.get(a.fileId) ?? 0),
    )[0]?.fileId ?? null
  )
})
/** 지금 선을 그리는 파일. 모든 선을 볼 때는 고른 파일이 있을 때만 */
const litId = computed(() =>
  focusVisible.value ? focusId.value : showAll.value ? null : hubId.value,
)
function lineState(line) {
  // 투어 중이면 그 단계의 선 하나만 밝힌다 (UX-7 AC39)
  if (props.tourStep?.edgeKey && hoveredId.value == null && focusedId.value == null) {
    return `${line.from}-${line.to}` === props.tourStep.edgeKey ? 'on' : 'off'
  }
  if (litId.value == null) return 'normal'
  return line.from === litId.value || line.to === litId.value ? 'on' : 'off'
}
const linked = computed(() => {
  const set = new Set()
  if (litId.value == null) return set
  for (const l of lines.value) {
    if (l.from === litId.value) set.add(l.to)
    if (l.to === litId.value) set.add(l.from)
  }
  return set
})
// 강조한 선은 흐린 선 위에 보이도록 맨 뒤에 그린다
const orderedLines = computed(() => {
  const rank = { off: 0, normal: 1, on: 2 }
  return lines.value
    .filter((l) => showAll.value || lineState(l) !== 'off')
    .sort((p, q) => rank[lineState(p)] - rank[lineState(q)])
})
// 층마다 하는 일 한 줄 (열 머리)
const LAYER_HELP = {
  vue: '사용자가 보는 곳',
  js: '화면을 돕는 함수',
  controller: '요청을 처음 받는 곳',
  service: '규칙을 확인하고 일하는 곳',
  mapper: 'DB에 넣고 꺼내는 곳',
  domain: '정보의 생김새',
  config: '앱 전체 규칙',
}
/** 확장자를 떼어 이름이 잘리지 않게 한다. 이름이 같은 파일은 폴더를 붙인다 (api/auth · stores/auth) */
const shortName = (n) => altName(n).replace(/\.(java|kt|jsx?|tsx?|vue|py|xml)$/i, '')
/** 지도 아래 설명: 올리거나 고른 파일, 없으면 연결이 가장 많은 파일 */
const told = computed(() => {
  const picked = focusVisible.value ? nodeById.value.get(focusId.value) : null
  const node = picked ?? nodeById.value.get(hubId.value)
  if (!node) return null
  const files = (ids) => [...new Set(ids)].map((id) => nodeById.value.get(id))
  const text = (node.summary ?? '').split(/\n|(?<=[.!?。])\s+/)[0].trim()
  return {
    node,
    picked: picked != null,
    text,
    uses: files(lines.value.filter((l) => l.from === node.fileId).map((l) => l.to)),
    usedBy: files(lines.value.filter((l) => l.to === node.fileId).map((l) => l.from)),
  }
})
const box = computed(() => ({
  width: layout.value.width,
  height: layout.value.height + header.value,
}))

// UX-2: 층 열이 많아 상자보다 넓으면 오른쪽 열(DB·설정)이 가려진 채 보였다 → 넘칠 때만 옆으로 밀어 보라는 안내.
// 상자 폭은 창 크기 말고도 옆 패널(MapMethodPanel)·옆 메뉴 접기·숨긴 탭 다시 보이기로 바뀌므로 ResizeObserver로 상자와 지도를 함께 본다
const scroller = ref(null)
const canvas = ref(null)
const overflowing = ref(false)
/** 조금 넘치면 상자·간격을 줄여 한눈에 넣는다. 글자 크기는 그대로라 이보다 더 줄이지는 않는다 */
const MIN_FIT = 0.82
function measure() {
  const el = scroller.value
  if (!el) return
  const style = getComputedStyle(el)
  const room =
    el.clientWidth - (parseFloat(style.paddingLeft) || 0) - (parseFloat(style.paddingRight) || 0)
  const root = parseFloat(getComputedStyle(document.documentElement).fontSize) || 16
  const need = (box.value.width * root) / 16
  fit.value = room > 0 ? Math.min(1, Math.max(MIN_FIT, Math.floor((room / need) * 100) / 100)) : 1
  nextTick(() => {
    overflowing.value = el.scrollWidth > el.clientWidth + 1
  })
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
    <div class="flex flex-wrap items-center justify-between gap-x-4 gap-y-2">
      <p class="m-0 text-sm text-text-muted" data-role="study-hint">
        파일을 누르면 그 파일이 부르는 길만 보여요.
        <template v-if="layout.total > layout.nodes.length">
          설명한 파일 {{ layout.total }}개 중 연결이 많은 {{ layout.nodes.length }}개예요.</template
        >
      </p>
      <button
        type="button"
        class="min-h-11 cursor-pointer rounded-sm border-2 border-border bg-bg px-4 text-sm font-semibold text-text hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
        :aria-pressed="showAll ? 'true' : 'false'"
        data-action="toggle-all-lines"
        @click="showAll = !showAll"
      >
        {{ showAll ? '고른 파일의 길만 보기' : '모든 연결 보기' }}
      </button>
    </div>
    <p
      v-if="showTip"
      class="m-0 flex items-center gap-2 rounded-sm bg-surface px-4 py-1.5 text-sm"
      role="status"
      data-role="map-tip"
    >
      <span class="flex-1"
        >처음이면 <b>파일 상자 하나를 눌러 보세요.</b> 그 파일이 하는 일과 연결이 옆에 열려요.</span
      >
      <button
        type="button"
        class="min-h-11 shrink-0 px-2 text-sm font-semibold text-primary underline-offset-4 hover:underline"
        data-action="close-map-tip"
        @click="closeTip"
      >
        알겠어요
      </button>
    </p>
    <p v-if="overflowing" class="m-0 text-sm text-text-muted" data-role="study-scroll-hint">
      열이 많아 오른쪽이 가려져 있어요. 지도를 옆으로 밀면 나머지 층이 보여요 →
    </p>
    <div ref="scroller" class="overflow-x-auto rounded-md bg-surface-2 p-5" data-role="study-box">
      <div
        ref="canvas"
        class="relative isolate mx-auto"
        :style="{ width: rem(box.width), height: rem(box.height) }"
      >
        <svg
          class="pointer-events-none absolute inset-0"
          :viewBox="`0 0 ${box.width} ${box.height}`"
          :style="{ width: rem(box.width), height: rem(box.height) }"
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
              font-size="12.5"
              class="fill-text font-semibold"
              paint-order="stroke"
              stroke="var(--color-bg)"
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
              font-size="12.5"
              class="fill-text font-semibold"
            >
              {{ line.count }}
            </text>
          </g>
        </svg>
        <p
          v-for="col in layout.columns"
          :key="col.layer"
          class="pointer-events-none absolute inset-y-0 -z-10 m-0 flex flex-col items-center rounded-sm bg-bg pt-2 text-center"
          :style="{ left: rem(col.x - 10), width: rem(STUDY_NODE.width + 20) }"
          data-study-column
        >
          <strong class="text-sm">{{ layerLabel(col.layer) }}</strong>
          <span class="px-2 text-xs leading-snug text-text-muted">{{ LAYER_HELP[col.layer] }}</span>
        </p>
        <button
          v-for="n in layout.nodes"
          :key="n.fileId"
          type="button"
          class="absolute flex items-center gap-2 overflow-hidden rounded-[10px] border-2 px-3 text-left transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :class="[
            openFileId === n.fileId || tourStep?.fileId === n.fileId
              ? 'border-way bg-way text-on-way'
              : litId === n.fileId || linked.has(n.fileId)
                ? 'border-way bg-surface-raised text-text'
                : 'border-border bg-surface-raised text-text hover:border-way',
            focusVisible && focusId !== n.fileId && !linked.has(n.fileId) ? 'opacity-40' : '',
          ]"
          :style="{
            left: rem(n.x),
            top: rem(n.y + header),
            width: rem(STUDY_NODE.width),
            height: rem(STUDY_NODE.height),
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
            v-if="stepBadges[n.fileId]?.length"
            class="absolute -top-2 -right-2 rounded-full bg-way px-1.5 font-bold text-xs text-on-way"
            :data-step-badge="n.fileId"
            :aria-label="`흐름 ${stepBadges[n.fileId].join('·')}단계`"
            >{{ stepBadges[n.fileId].join('·') }}</span
          >
          <span class="flex min-w-0 flex-col leading-tight">
            <!-- UX-2: 글자 폭이 상자(188px)보다 길면 옆 화살표 위로 넘쳤다 → 상자 안에서 자른다 -->
            <span class="truncate text-sm leading-tight font-semibold" data-field="node-name">{{
              middleEllipsis(shortName(n), 22)
            }}</span>
            <span
              class="line-clamp-1 text-xs leading-tight wrap-anywhere opacity-75"
              data-field="node-dir"
              >{{ n.role || middleEllipsis(n.path.split('/').slice(0, -1).join('/'), 24) }}</span
            >
          </span>
        </button>
      </div>
      <span class="sr-only">
        <template v-for="line in lines" :key="`sr-${line.from}-${line.to}`"
          >{{ line.label }}.
        </template>
      </span>
    </div>
    <!-- 파일 설명: 지도를 보는 자리에서 바로 읽는다 (자세한 코드는 눌러서 옆 패널) -->
    <div
      v-if="told && openFileId == null"
      class="flex min-w-0 flex-col gap-3 py-2"
      data-section="study-told"
      :data-told="told.node.fileId"
    >
      <p class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1">
        <strong class="text-lg wrap-anywhere">{{ altName(told.node) }}</strong>
        <span class="text-sm text-text-muted"
          >{{ layerLabel(told.node.layer)
          }}{{ told.picked ? '' : ' · 연결이 가장 많은 파일' }}</span
        >
        <FactBadge v-if="told.node.role || told.text" kind="ai" />
      </p>
      <p v-if="told.node.role" class="m-0 font-semibold">
        <InlineCode :text="told.node.role" />
      </p>
      <p v-if="told.text && told.text !== told.node.role" class="m-0 text-text-muted">
        <InlineCode :text="told.text" />
      </p>
      <dl class="m-0 grid gap-x-8 gap-y-3 text-sm sm:grid-cols-2">
        <div
          v-for="side in [
            { key: 'used-by', label: '이 파일을 부르는 곳', files: told.usedBy },
            { key: 'uses', label: '이 파일이 부르는 곳', files: told.uses },
          ].filter((s) => s.files.length)"
          :key="side.key"
          class="flex min-w-0 flex-col gap-2"
          :data-told-side="side.key"
        >
          <dt class="font-semibold">{{ side.label }}</dt>
          <dd class="m-0 flex flex-wrap gap-2">
            <button
              v-for="f in side.files"
              :key="f.fileId"
              type="button"
              class="min-h-11 max-w-full cursor-pointer truncate rounded-sm border-2 border-border bg-bg px-4 text-sm text-text hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
              :title="f.path"
              @click="emit('open', f)"
            >
              {{ altName(f) }}
            </button>
          </dd>
        </div>
      </dl>
    </div>
    <BaseDisclosure v-if="showAll" label="선 색 뜻 보기" data-role="legend-fold">
      <MapLegend :api="hasApi" :db="hasDb" :back="hasBack" />
    </BaseDisclosure>
  </section>
</template>

<style scoped>
/* 고른 파일의 연결을 흐르는 주황 발자국 길 (토큰 클래스로 못 그리는 애니메이션) */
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
