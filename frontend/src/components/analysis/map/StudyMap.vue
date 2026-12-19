<script setup>
// AU-1 AC19 공부용 지도: 코드 지도 탭의 첫 화면. 선별 파일 10~15개를 층 순서(화면 → 컨트롤러 → 서비스 → 매퍼·DB → 설정) 열로 놓고
// 파일 사이 연결을 선으로 그린다. 노드를 누르거나 더블클릭하면 지도는 그대로 두고 옆 패널(MapMethodPanel)을 연다 (AC23).
// 이름은 끝 쪽을 남기고(AC20) 전체 경로는 title로, 선은 2px·큰 화살촉, 같은 쌍의 연결이 여럿이면 선 위에 수를 적는다 (AC21).
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import MapLegend from '@/components/analysis/map/MapLegend.vue'
import { layerLabel } from '@/utils/layers'
import { layerColorToken } from '@/utils/structureGraph'
import { STUDY_NODE, middleEllipsis, studyLayout } from '@/utils/studyMap'

const props = defineProps({
  structure: { type: Object, required: true },
  // 옆 패널에 열린 파일 id
  openFileId: { type: Number, default: null },
})
const emit = defineEmits(['open'])

const HEADER = 28
const layout = computed(() => studyLayout(props.structure))
const nodeById = computed(() => new Map(layout.value.nodes.map((n) => [n.fileId, n])))
const hasApi = computed(() => layout.value.edges.some((e) => e.type === 'HTTP'))

// 왼쪽 열 → 오른쪽 열은 노드 오른쪽 가운데에서 왼쪽 가운데로, 같은 열이나 거꾸로 가면 아래에서 위로 휜다
const lines = computed(() =>
  layout.value.edges.map((e) => {
    const a = nodeById.value.get(e.from)
    const b = nodeById.value.get(e.to)
    const forward = b.x > a.x
    const x1 = forward ? a.x + STUDY_NODE.width : a.x + STUDY_NODE.width / 2
    const y1 = HEADER + (forward ? a.y + STUDY_NODE.height / 2 : a.y + STUDY_NODE.height)
    const x2 = forward ? b.x : b.x + STUDY_NODE.width / 2
    const y2 = HEADER + (forward ? b.y + STUDY_NODE.height / 2 : b.y)
    const mx = (x1 + x2) / 2
    const d = forward
      ? `M${x1},${y1} C${mx},${y1} ${mx},${y2} ${x2},${y2}`
      : `M${x1},${y1} C${x1 + 60},${(y1 + y2) / 2} ${x2 + 60},${(y1 + y2) / 2} ${x2},${y2}`
    return {
      ...e,
      d,
      api: e.type === 'HTTP',
      labelX: mx,
      labelY: (y1 + y2) / 2,
      label: `${a.name} → ${b.name}${e.count > 1 ? ` (${e.count}개)` : ''}`,
    }
  }),
)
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
      놓았어요. 파일을 누르면 옆에 메서드와 코드가 열려요.
      <template v-if="layout.total > layout.nodes.length">
        (설명한 파일 {{ layout.total }}개 중 연결이 많은 {{ layout.nodes.length }}개)</template
      >
    </p>
    <MapLegend :api="hasApi" />
    <p v-if="overflowing" class="m-0 text-sm text-text-muted" data-role="study-scroll-hint">
      열이 많아 오른쪽이 가려져 있어요. 지도를 옆으로 밀면 나머지 층이 보여요 →
    </p>
    <div
      ref="scroller"
      class="overflow-x-auto rounded-md border border-border bg-bg p-3"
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
              id="study-arrow"
              viewBox="0 0 10 10"
              refX="9"
              refY="5"
              markerWidth="10"
              markerHeight="10"
              orient="auto-start-reverse"
            >
              <path d="M0,0 L10,5 L0,10 z" class="fill-text-muted" />
            </marker>
          </defs>
          <g v-for="line in lines" :key="`${line.from}-${line.to}`" data-study-edge>
            <path
              :d="line.d"
              fill="none"
              stroke-width="2"
              :class="line.api ? 'stroke-accent' : 'stroke-text-muted'"
              marker-end="url(#study-arrow)"
            />
            <text
              v-if="line.count > 1"
              :x="line.labelX"
              :y="line.labelY - 4"
              text-anchor="middle"
              class="fill-text text-xs font-semibold"
            >
              {{ line.count }}
            </text>
          </g>
        </svg>
        <p
          v-for="col in layout.columns"
          :key="col.layer"
          class="absolute top-0 m-0 text-xs font-semibold text-text-muted"
          :style="{ left: `${col.x}px` }"
          data-study-column
        >
          {{ layerLabel(col.layer) }}
        </p>
        <button
          v-for="n in layout.nodes"
          :key="n.fileId"
          type="button"
          class="absolute flex items-center gap-2 overflow-hidden rounded-md border bg-surface px-2 text-left shadow-1 hover:bg-surface-raised focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :class="openFileId === n.fileId ? 'border-primary' : 'border-border'"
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
        >
          <span
            class="h-8 w-1 shrink-0 rounded-full"
            :style="{ backgroundColor: `var(--color-${layerColorToken(n.layer)})` }"
            aria-hidden="true"
          />
          <span class="flex min-w-0 flex-col">
            <!-- UX-2: 글자 폭이 상자(188px)보다 길면 옆 화살표 위로 넘쳤다 → 상자 안에서 자른다 -->
            <span class="truncate text-sm font-semibold" data-field="node-name">{{
              middleEllipsis(n.name, 22)
            }}</span>
            <span class="truncate text-xs text-text-muted" data-field="node-dir">{{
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
