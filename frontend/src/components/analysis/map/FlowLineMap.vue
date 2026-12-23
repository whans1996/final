<script setup>
// UX-17 지도 방 첫 화면: 노선도 (시안 Main). 흐름 하나가 노선 하나, 지나는 파일이 역, 층이 세로 띠다.
//   잉크 = 설명할 수 있는 흐름 · 주황 = 지금 이어 갈 흐름(하나) · 회색 = 아직. 색 말고도 왼쪽 이름표의 네 칸 막대와 글자로 말한다.
// 지금 흐름에서 "왜?"를 아직 안 연 파일 앞에는 파란 물음표가 서 있다(배우기에서 "왜?"를 열면 펴진다).
// 이름표에 마우스·초점을 두면 그 노선만 진해지고 길이 한 번 다시 그려진다. 역을 누르면 그 파일을, 이름표를 누르면 배우기를 연다.
// 지도 아래에는 고른 길이 지나는 곳마다 "무엇을 하는지" 설명을 붙인다 (마우스를 올린 길 > 고른 길 > 지금 갈 길 > 첫 길).
// apiFlows를 주면 기능별 보기다: 이름표를 누르면 배우기로 가지 않고 그 API의 길을 골라 둔다.
// 좁으면(860 미만) 흐름마다 세로로 놓는다: 역 이름을 읽을 수 있게.
import { computed, ref, useTemplateRef, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowRight, Play } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import InlineCode from '@/components/common/InlineCode.vue'
import FactBadge from '@/components/analysis/room/FactBadge.vue'
import { useElementWidth } from '@/composables/useElementWidth'
import {
  FLOW_STAGES,
  continueLabel,
  flowTitle,
  stagesDone,
} from '@/components/analysis/flow/flowStages'
import { useFlowDetails } from '@/components/analysis/flow/useFlowDetails'
import { keepRoomQuery, roomLink } from '@/utils/codeLink'
import { mergeSteps, plainPath } from '@/utils/features'
import {
  COLUMNS,
  CURL_ROOM,
  NODE_H,
  baseName,
  columnOf,
  layoutLines,
  segmentCurl,
  segmentPath,
} from './lineMap'

const props = defineProps({
  analysisId: { type: Number, required: true },
  units: { type: Array, default: () => [] },
  mine: { type: Boolean, default: false },
  /** 기능별 보기: [{ unit: { id, title, method, path }, steps }] (주면 units를 쓰지 않는다) */
  apiFlows: { type: Array, default: null },
  /** 기능별 보기에서 고른 길의 id */
  picked: { type: String, default: null },
})
const emit = defineEmits(['select-file', 'replay', 'pick'])

const route = useRoute()
const { flows: unitFlows, loading } = useFlowDetails(
  () => props.analysisId,
  () => (props.apiFlows ? [] : props.units),
)
const byApi = computed(() => props.apiFlows != null)
const flows = computed(() =>
  (props.apiFlows ?? unitFlows.value).map((f) => ({ ...f, steps: mergeSteps(f.steps) })),
)
const nowId = computed(() =>
  props.mine
    ? (props.units.find((u) => u.nextStage !== 'DONE' && u.status !== 'PENDING')?.id ?? null)
    : null,
)
function stateOf(unit) {
  if (byApi.value) return unit.id === props.picked ? 'now' : 'todo'
  // 네 단계가 남은 첫 흐름이 지금 갈 길이다 (대시보드·내 프로젝트와 같은 규칙)
  if (unit.id === nowId.value) return 'now'
  return props.mine && unit.progress?.explained ? 'done' : 'todo'
}
const TONE = {
  done: { stroke: 'stroke-ink', border: 'border-ink', bar: 'bg-ink', text: '설명할 수 있어요' },
  now: { stroke: 'stroke-way', border: 'border-way', bar: 'bg-way', text: '지금 갈 길' },
  todo: { stroke: 'stroke-rail', border: 'border-rail', bar: 'bg-rail', text: '' },
}

const box = useTemplateRef('box')
const boxWidth = useElementWidth(box, 1100)
// 큰 모니터에서는 rem이 커진다(main.css). 배치는 16px 기준으로 계산하고 rem으로 놓아 칸이 글자와 같이 커진다
const width = computed(() => {
  const root = parseFloat(getComputedStyle(document.documentElement).fontSize) || 16
  return (boxWidth.value * 16) / root
})
const rem = (v) => `${v / 16}rem`
/** StudyMemberRepository → [Study, Member, Repository]: 좁은 역에서는 낱말 사이에서만 줄을 바꾼다 */
const words = (name) => name.split(/(?<=[a-z0-9])(?=[A-Z])/)
const stacked = computed(() => width.value < 860)
const LABEL_W = 220
/** 이름표 칸에 들어가는 경로 글자 수 (고정폭 13px) */
const ROUTE_CHARS = 24
/** 긴 경로는 앞을 줄이고 뒤를 남긴다: 뒤쪽이 흐름마다 다르다 (POST …/{projectId}/authors/sync) */
function routeTail(route) {
  if (route.length <= ROUTE_CHARS) return route
  const space = route.indexOf(' ')
  const head = space > 0 ? `${route.slice(0, space)} …` : '…'
  const parts = route.slice(space + 1).split('/')
  let tail = ''
  while (parts.length && head.length + tail.length + parts.at(-1).length + 1 <= ROUTE_CHARS)
    tail = `/${parts.pop()}${tail}`
  return head + (tail || route.slice(head.length - ROUTE_CHARS))
}
const layout = computed(() =>
  layoutLines(flows.value, {
    width: width.value,
    labelWidth: LABEL_W,
    rowHeight: Math.max(
      byApi.value ? 76 : 98,
      Math.min(112, 380 / Math.max(1, flows.value.length)),
    ),
  }),
)
const active = ref(null)
watch(flows, () => (active.value = null))
const RANK = { todo: 0, done: 1, now: 2 }
const drawn = computed(() =>
  layout.value.lines
    .map((line) => {
      const state = stateOf(line.unit)
      return {
        ...line,
        state,
        tone: TONE[state],
        parts: line.segments.map((s) => {
          const curl = state === 'now' && s.puzzled ? segmentCurl(s, 1) : null
          return { d: segmentPath(s, curl ? CURL_ROOM : 0), curl, dotted: curl != null }
        }),
      }
    })
    .sort(
      (a, b) =>
        (a.unit.id === active.value) - (b.unit.id === active.value) ||
        RANK[a.state] - RANK[b.state],
    ),
)
const labels = computed(() =>
  layout.value.lines.map((line) => {
    const state = stateOf(line.unit)
    const done = stagesDone(line.unit.progress)
    return {
      ...line,
      state,
      tone: TONE[state],
      title: flowTitle(line.unit),
      route:
        line.unit.source === 'CUSTOM'
          ? line.unit.path
          : `${line.unit.method ?? ''} ${plainPath(line.unit.path ?? '')}`.trim(),
      bars: FLOW_STAGES.map((s) => ({ ...s, done: done[s.key] })),
      unknown: line.steps.filter((s) => s.puzzled).length,
      to: roomLink(props.analysisId, 'LEARN', {
        ...keepRoomQuery(route.query),
        unitId: line.unit.id,
      }),
    }
  }),
)
/** 역을 지나는 노선 가운데 가장 앞선 상태 (지금 > 끝냄 > 아직) */
const nodeState = computed(() => {
  const map = new Map()
  for (const line of layout.value.lines) {
    const state = stateOf(line.unit)
    for (const s of line.steps) {
      const old = map.get(s.fileId)
      if (!old || RANK[state] > RANK[old.state])
        map.set(s.fileId, { state, units: new Set([...(old?.units ?? []), line.unit.id]) })
      else old.units.add(line.unit.id)
    }
  }
  return map
})
const dim = (fileId) =>
  active.value != null && !nodeState.value.get(fileId)?.units.has(active.value)

/** 지도 아래 설명: 고른 길이 지나는 곳마다 층·파일·하는 일 */
const shown = computed(() => {
  const list = labels.value
  return (
    list.find((l) => l.unit.id === active.value) ??
    list.find((l) => l.state === 'now') ??
    list[0] ??
    null
  )
})
const stops = computed(() =>
  (shown.value?.steps ?? []).map((s) => ({
    ...s,
    name: baseName(s.path),
    column: COLUMNS.find((c) => c.key === columnOf(s)),
  })),
)
const lineRange = (s) => (s.startLine != null ? `${s.startLine}-${s.endLine ?? s.startLine}` : null)

const explained = computed(() => props.units.filter((u) => u.progress?.explained).length)
const next = computed(() => labels.value.find((l) => l.unit.id === nowId.value) ?? null)
</script>

<template>
  <section
    v-if="flows.length || loading"
    class="flex min-w-0 flex-col gap-4"
    aria-label="흐름 노선도"
    data-section="flow-line-map"
  >
    <div ref="box" class="min-w-0">
      <p v-if="loading && !flows.length" class="m-0 py-20 text-center text-text-muted">
        지도를 그리는 중…
      </p>
      <!-- 넓은 화면: 노선도 -->
      <div v-else-if="!stacked" class="relative" :style="{ height: rem(layout.height) }">
        <div
          v-for="col in layout.columns"
          :key="col.key"
          class="absolute inset-y-0 flex flex-col items-center rounded-md bg-text/5 px-2 pt-2.5 text-center"
          :style="{ left: rem(col.x), width: rem(col.width) }"
        >
          <strong class="text-sm">{{ col.label }}</strong>
          <span class="text-xs text-text-muted">{{ col.help }}</span>
        </div>
        <svg
          class="absolute inset-0 overflow-visible"
          :viewBox="`0 0 ${width} ${layout.height}`"
          :style="{ width: rem(width), height: rem(layout.height) }"
          fill="none"
          stroke-linecap="round"
          stroke-linejoin="round"
          aria-hidden="true"
          focusable="false"
        >
          <g
            v-for="line in drawn"
            :key="line.unit.id"
            :class="[line.tone.stroke, 'transition-opacity duration-200']"
            :opacity="active != null && active !== line.unit.id ? 0.25 : 1"
            stroke-width="8"
          >
            <template v-for="(p, i) in line.parts" :key="i">
              <path
                v-if="p.dotted"
                :d="p.d"
                class="stroke-rail"
                stroke-width="3"
                stroke-dasharray="1 10"
              />
              <path
                v-else
                :key="`${i}-${active === line.unit.id}`"
                :d="p.d"
                :pathLength="1"
                :class="{ 'line-run': active === line.unit.id }"
                :style="active === line.unit.id ? { animationDelay: `${i * 0.16}s` } : undefined"
              />
              <template v-if="p.curl">
                <path :d="p.curl[1]" stroke-width="6.5" />
                <path :d="p.curl[0]" class="stroke-evidence" stroke-width="6.5" />
              </template>
            </template>
          </g>
        </svg>
        <button
          v-for="n in layout.nodes"
          :key="n.fileId"
          type="button"
          class="absolute flex cursor-pointer items-center justify-center rounded-full border-[3px] bg-surface px-2 text-sm leading-tight font-bold text-text transition-opacity duration-200 hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :class="[
            TONE[nodeState.get(n.fileId)?.state ?? 'todo'].border,
            dim(n.fileId) ? 'opacity-35' : '',
          ]"
          :style="{
            left: rem(n.x),
            top: rem(n.y - NODE_H / 2),
            width: rem(n.width),
            height: rem(NODE_H),
          }"
          :title="n.path"
          :aria-label="`${n.path} 코드 보기`"
          :data-line-node="n.fileId"
          @click="emit('select-file', n.fileId, lineRange(n))"
        >
          <span class="line-clamp-2" :class="{ 'text-xs': n.name.length * 8.4 > n.width - 22 }"
            ><template v-for="(w, i) in words(n.name)" :key="i"
              ><wbr v-if="i" />{{ w }}</template
            ></span
          >
        </button>
        <component
          :is="byApi ? 'button' : RouterLink"
          v-for="l in labels"
          :key="l.unit.id"
          v-bind="byApi ? { type: 'button', 'aria-pressed': l.state === 'now' } : { to: l.to }"
          class="absolute left-0 flex -translate-y-1/2 cursor-pointer flex-col gap-0.5 rounded-sm px-3 py-2.5 text-left text-text no-underline transition-opacity duration-200 hover:bg-surface focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :class="[
            l.state === 'now' ? 'bg-surface' : 'bg-bg',
            active != null && active !== l.unit.id ? 'opacity-45' : '',
          ]"
          :style="{ top: rem(l.y), width: rem(LABEL_W) }"
          :data-line-flow="l.unit.id"
          :data-state="l.state"
          @mouseenter="active = l.unit.id"
          @mouseleave="active = null"
          @focus="active = l.unit.id"
          @blur="active = null"
          @click="byApi && emit('pick', l.unit.id)"
        >
          <strong class="truncate text-lg leading-snug" :title="l.title">{{ l.title }}</strong>
          <span class="truncate font-mono text-xs text-text-muted" :title="l.route"
            ><span aria-hidden="true">{{ routeTail(l.route) }}</span
            ><span class="sr-only">{{ l.route }}</span></span
          >
          <span v-if="!byApi" class="mt-1 flex items-center gap-1">
            <span
              v-for="b in l.bars"
              :key="b.key"
              class="h-1.5 w-5 rounded-full"
              :class="b.done ? (l.tone.bar === 'bg-rail' ? 'bg-ink' : l.tone.bar) : 'bg-rail'"
              aria-hidden="true"
            />
            <span class="sr-only"
              >{{ l.tone.text }}
              {{ l.bars.map((b) => `${b.label} ${b.done ? '끝남' : '남음'}`).join(', ') }}</span
            >
            <span
              v-if="mine && l.unknown"
              class="ms-auto font-num text-sm font-bold text-primary"
              :title="`왜?를 아직 안 본 파일 ${l.unknown}개`"
              ><span aria-hidden="true">왜? {{ l.unknown }}</span
              ><span class="sr-only">왜?를 아직 안 본 파일 {{ l.unknown }}개</span></span
            >
          </span>
        </component>
      </div>

      <!-- 좁은 화면: 흐름마다 세로 길 -->
      <ul v-else class="m-0 flex list-none flex-col gap-3 p-0">
        <li
          v-for="l in labels"
          :key="l.unit.id"
          class="rounded-md bg-surface p-5"
          :data-line-flow="l.unit.id"
        >
          <component
            :is="byApi ? 'button' : RouterLink"
            v-bind="
              byApi
                ? { type: 'button', 'aria-expanded': l === shown ? 'true' : 'false' }
                : { to: l.to }
            "
            class="flex min-h-11 w-full cursor-pointer items-start justify-between text-left gap-3 text-text no-underline"
            @click="byApi && emit('pick', l.unit.id)"
          >
            <span class="flex min-w-0 flex-col gap-0.5">
              <strong class="text-lg leading-snug wrap-anywhere">{{ l.title }}</strong>
              <span class="font-mono text-xs wrap-anywhere text-text-muted">{{ l.route }}</span>
            </span>
            <span v-if="mine && !byApi" class="shrink-0 text-sm font-bold">{{
              l.state === 'done'
                ? l.tone.text
                : l.unknown
                  ? `왜? ${l.unknown}개 남음`
                  : continueLabel(l.unit)
            }}</span>
            <span v-if="byApi && l !== shown" class="shrink-0 text-sm font-bold text-primary"
              >설명 보기</span
            >
          </component>
          <ol class="m-0 mt-3 list-none p-0">
            <li v-for="(s, i) in l.steps" :key="s.order" class="relative flex items-center gap-3">
              <span
                v-if="i < l.steps.length - 1"
                class="absolute top-1/2 left-2.25 h-full w-1.5"
                :class="l.tone.bar"
                aria-hidden="true"
              />
              <span
                class="relative size-6 shrink-0 rounded-full border-[5px] bg-surface"
                :class="l.tone.border"
                aria-hidden="true"
              />
              <button
                type="button"
                class="flex min-h-11 min-w-0 cursor-pointer flex-wrap items-center gap-x-2 py-1.5 text-left font-semibold text-text hover:underline"
                :data-line-node="s.fileId"
                @click="emit('select-file', s.fileId, lineRange(s))"
              >
                <span class="wrap-anywhere">{{ baseName(s.path) }}</span>
                <span class="shrink-0 text-xs font-normal text-text-muted">{{
                  COLUMNS.find((c) => c.key === columnOf(s))?.label
                }}</span>
                <span
                  v-if="l === shown && s.sentence"
                  class="w-full text-sm font-normal text-text-muted"
                  data-field="line-sentence"
                  ><InlineCode :text="s.sentence"
                /></span>
              </button>
            </li>
          </ol>
        </li>
      </ul>
    </div>

    <!-- 다음 할 일. 설명을 가리지 않게 지도와 설명 사이에 둔다 -->
    <div
      v-if="!byApi"
      class="flex flex-wrap items-center gap-3 rounded-md bg-surface py-2.5 ps-5 pe-3"
      data-role="line-bar"
    >
      <p v-if="mine" class="m-0 flex items-end gap-2.5" data-field="line-progress">
        <span class="font-num text-2xl leading-none">{{ explained }}/{{ units.length }}</span>
        <span class="pb-0.5 font-bold">설명할 수 있는 흐름</span>
      </p>
      <div class="ms-auto flex flex-wrap items-center gap-2.5">
        <button
          type="button"
          class="inline-flex min-h-13 cursor-pointer items-center gap-2 rounded-full bg-ink px-6 font-bold text-bg hover:bg-ink/85 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          data-action="line-replay"
          @click="emit('replay')"
        >
          <Play class="size-4 fill-current" aria-hidden="true" /> 실행 흐름 보기
        </button>
        <BaseButton v-if="next" :to="next.to" data-action="line-continue">
          <span class="inline-flex min-w-0 gap-1.5"
            ><span class="max-w-56 truncate">{{ next.title }}</span
            >{{ continueLabel(next.unit) }}</span
          >
          <ArrowRight class="size-5 shrink-0" aria-hidden="true" />
        </BaseButton>
      </div>
    </div>

    <!-- 고른 길 설명: 어디를 지나며 무엇을 하는지 -->
    <section
      v-if="shown && !stacked"
      class="flex min-w-0 flex-col gap-3 rounded-md bg-surface px-6 py-5"
      :aria-label="`${shown.title} 길 설명`"
      data-section="line-steps"
    >
      <h3 class="m-0 flex flex-wrap items-center gap-x-3 gap-y-1 text-lg">
        {{ shown.title }}
        <span class="font-mono text-xs font-normal text-text-muted">{{ shown.route }}</span>
        <FactBadge v-if="stops.some((s) => s.sentence)" kind="ai" />
      </h3>
      <ol
        class="m-0 grid list-none gap-x-5 gap-y-3 p-0"
        :style="{ gridTemplateColumns: `repeat(${Math.min(5, stops.length)}, minmax(0, 1fr))` }"
      >
        <li v-for="(s, i) in stops" :key="s.order" class="flex min-w-0 flex-col gap-1">
          <span class="flex items-center gap-2 text-xs text-text-muted">
            <span
              class="grid size-6 shrink-0 place-items-center rounded-full bg-way font-num text-xs font-bold text-on-way"
              >{{ i + 1 }}</span
            >
            <span
              ><b class="text-text">{{ s.column?.label }}</b> · {{ s.column?.help }}</span
            >
          </span>
          <button
            type="button"
            class="cursor-pointer self-start text-left font-semibold wrap-anywhere text-text hover:underline focus-visible:outline-2 focus-visible:outline-primary"
            :data-step-file="s.fileId"
            @click="emit('select-file', s.fileId, lineRange(s))"
          >
            {{ s.name
            }}<span v-if="s.symbol" class="font-mono text-sm font-normal text-primary"
              ><wbr />.{{ s.symbol }}()</span
            >
          </button>
          <p v-if="s.sentence" class="m-0 text-sm text-text-muted">
            <InlineCode :text="s.sentence" />
          </p>
        </li>
      </ol>
    </section>
  </section>
</template>

<style scoped>
/* 고른 노선이 앞 역부터 차례로 한 번 다시 그려진다 (반복 없음, 동작 줄이기면 그대로) */
.line-run {
  stroke-dasharray: 1;
  animation: vn-draw 0.42s cubic-bezier(0.4, 0, 0.2, 1) both;
}
@media (prefers-reduced-motion: reduce) {
  .line-run {
    animation: none;
  }
}
</style>
