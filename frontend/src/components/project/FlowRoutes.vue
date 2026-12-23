<script setup>
// UX-18: 줄 앞의 표지판이 상태를 함께 보인다 (설명할 수 있으면 !, 아니면 ?).
// UX-17 "흐름 길" 표 (시안 `.rt`, Projects·Project 보드): 흐름마다 한 줄. 왼쪽 이름, 가운데 지나는 파일의 길, 오른쪽 지금 상태.
// 길 색: 진한 회색 = 설명할 수 있는 흐름 (어두운 화면에서도 아직 안 간 길과 갈린다), 주황 = 지금 이어 갈 흐름 하나, 회색 = 아직. 상태는 늘 글자로도 쓴다.
// 흐름 목록에는 지나는 파일이 없어 보이는 줄(limit)만 하나씩 더 부른다. 못 불러오면 길 없이 이름만, 흐름이 없으면 아무것도 그리지 않는다
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { fetchFlowUnit, fetchFlowUnits } from '@/api/analyses'
import WaySign from '@/components/way/WaySign.vue'
import { continueLabel, flowTitle } from '@/components/analysis/flow/flowStages'
import { roomLink } from '@/utils/codeLink'
import { layerLabel } from '@/utils/layers'

const props = defineProps({
  analysisId: { type: Number, required: true },
  limit: { type: Number, default: 4 },
})
const emit = defineEmits(['loaded'])

const MAX_NODES = 4
const units = ref([])
const nodes = ref({})

function toNodes(steps) {
  const seen = new Set()
  const list = []
  for (const step of steps ?? []) {
    if (!step?.path || seen.has(step.path)) continue
    seen.add(step.path)
    list.push({
      layer: layerLabel(step.layer),
      // 좁은 칸에서는 낱말 사이(AuthController → Auth·Controller)에서 줄이 바뀐다
      name: step.path
        .split('/')
        .pop()
        .replace(/\.[^.]+$/, '')
        .replace(/([a-z\d])([A-Z])/g, '$1\u200b$2'),
      path: step.path,
    })
  }
  return list.slice(0, MAX_NODES)
}

// 대시보드(journey.next)·지도와 같은 규칙: 네 단계를 다 끝내지 않은 첫 흐름
const nowOf = (list) => list.find((u) => u.nextStage !== 'DONE' && u.status !== 'PENDING')
// 앞의 limit개만 보인다. 지금 흐름이 그 뒤에 있으면 마지막 줄을 그 흐름으로 바꿔, 지금 갈 길이 늘 보이게 한다
function shown(all) {
  const list = all.slice(0, props.limit)
  const now = nowOf(all)
  return now && !list.includes(now) ? [...list.slice(0, -1), now] : list
}

let run = 0
watch(
  () => props.analysisId,
  async (id) => {
    const mine = ++run
    units.value = []
    nodes.value = {}
    try {
      const data = await fetchFlowUnits(id)
      if (mine !== run) return
      units.value = shown(data?.units ?? [])
      emit('loaded', data?.summary ?? null)
      const details = await Promise.all(
        units.value.map((u) => fetchFlowUnit(id, u.id).catch(() => null)),
      )
      if (mine !== run) return
      nodes.value = Object.fromEntries(
        units.value.map((u, i) => [u.id, toNodes(details[i]?.steps)]),
      )
    } catch {
      // 흐름은 덧붙이는 정보다. 실패해도 목록은 그대로 둔다
    }
  },
  { immediate: true },
)

const nowId = computed(() => nowOf(units.value)?.id ?? null)
const TONE = {
  done: { line: 'bg-text-muted', dot: 'border-text-muted' },
  now: { line: 'bg-way', dot: 'border-way' },
  todo: { line: 'bg-rail', dot: 'border-rail' },
}
const rows = computed(() =>
  units.value.map((unit) => {
    const state = unit.id === nowId.value ? 'now' : unit.progress?.explained ? 'done' : 'todo'
    return {
      unit,
      state,
      title: flowTitle(unit),
      label: state === 'done' ? '설명할 수 있어요' : continueLabel(unit),
      nodes: nodes.value[unit.id] ?? [],
      ...TONE[state],
    }
  }),
)
// 모든 줄이 같은 층을 지나면 층 이름은 위에 한 번만 쓴다 (시안 .rth)
const header = computed(() => {
  const lists = rows.value.map((r) => r.nodes.map((n) => n.layer).join('|'))
  return lists.length && lists[0] && lists.every((l) => l === lists[0]) ? rows.value[0].nodes : null
})
const GRID =
  'min-[760px]:grid-cols-[minmax(190px,1.2fr)_minmax(0,2.4fr)_8.5rem] min-[760px]:gap-x-5'
</script>

<template>
  <div v-if="rows.length" data-role="flow-routes">
    <p
      v-if="header"
      class="m-0 hidden pb-1.5 text-sm text-text-muted min-[760px]:grid"
      :class="GRID"
      aria-hidden="true"
    >
      <span class="col-start-2 flex">
        <span v-for="node in header" :key="node.path" class="flex-1 text-center">{{
          node.layer
        }}</span>
      </span>
    </p>
    <ul class="m-0 list-none p-0">
      <li
        v-for="row in rows"
        :key="row.unit.id"
        class="border-t-2 border-border"
        :class="{ 'max-[759px]:border-t-0': row === rows[0] && !header }"
      >
        <RouterLink
          :to="roomLink(analysisId, 'LEARN', { unitId: row.unit.id })"
          class="group grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-3 gap-y-3 py-3.5 text-text no-underline focus-visible:outline-2 focus-visible:outline-primary min-[760px]:min-h-19 min-[760px]:py-2.5"
          :class="GRID"
          :data-flow-route="row.unit.id"
          :data-state="row.state"
        >
          <span class="flex min-w-0 items-center gap-3">
            <WaySign :known="row.unit.progress?.explained === true" :size="36" />
            <span class="flex min-w-0 flex-col">
              <strong
                class="line-clamp-2 text-base leading-snug font-bold tracking-[-0.02em] group-hover:underline group-hover:underline-offset-4"
                >{{ row.title }}</strong
              >
              <span v-if="row.unit.oneLine" class="line-clamp-1 text-sm text-text-muted">{{
                row.unit.oneLine
              }}</span>
            </span>
          </span>
          <span
            v-if="row.nodes.length"
            class="relative col-span-2 row-start-2 flex min-[760px]:col-span-1 min-[760px]:col-start-2 min-[760px]:row-start-1"
          >
            <span
              v-if="row.nodes.length > 1"
              aria-hidden="true"
              class="absolute top-2 h-2"
              :class="row.line"
              :style="{
                left: `${50 / row.nodes.length}%`,
                right: `${50 / row.nodes.length}%`,
              }"
            />
            <span
              v-for="node in row.nodes"
              :key="node.path"
              class="relative flex min-w-0 flex-1 flex-col items-center gap-1 px-1 text-center text-xs"
            >
              <span
                aria-hidden="true"
                class="size-6 rounded-full border-[6px] bg-surface"
                :class="row.dot"
              />
              <span v-if="!header" class="text-text-muted">{{ node.layer }}</span>
              <span
                class="line-clamp-2 font-mono leading-snug max-sm:font-sans wrap-anywhere"
                :title="node.path"
                >{{ node.name }}</span
              >
            </span>
          </span>
          <strong
            class="col-start-2 row-start-1 text-end text-sm font-bold min-[760px]:col-start-3"
            >{{ row.label }}</strong
          >
        </RouterLink>
      </li>
    </ul>
  </div>
</template>
