<script>
// 랜딩 히어로 샘플 코드 지도 자동 투어 (WP-12b AC2~AC5, 시연 장면 1). sample.json(SD-1 사전 생성, A 파일)만 읽고 서버를 부르지 않는다.
// 단계 = concepts.items 앞 3개. 패널: ① 미니 코드 지도(샘플 파일 3개, 서로 이어진 선) ② StepRail ③ 파일 경로 + 코드 창 ④ 설명 한 줄.
// 자동 재생: 움직임 1(선로)·2(형광펜)·3(설명 교체)이 끝난 뒤 REST_MS 쉬고 다음 단계, 마지막 뒤에는 처음으로.
// 멈춤: 버튼(재생/일시정지, WCAG 2.2.2) > 마우스·포커스(벗어나면 이어 감) · 탭 숨김. 정거장·←→로 고르면 그 단계에서 멈춘다.
// 루트의 data-tour-step(1~)·data-tour-state(playing·paused)는 WP-14 시연 스크립트가 고정 시간 대신 기다리는 값이다.
import { parseLineHint } from './lineHint'
import sample from './sample.json'

/** 움직임 1·2·3이 겹쳐 끝나는 시간: 선로 0.2초, 형광펜 0.25초 + 줄마다 0.08초(6줄이면 0.65초), 설명 0.2초 */
export const MOTION_MS = 600
/** 움직임이 끝난 뒤 쉬는 시간 (확장 계획 1.4절 "단계당 약 3초") */
export const REST_MS = 2500
export const STEP_MS = MOTION_MS + REST_MS
export const WINDOW_LINES = 8

/**
 * 근거 줄을 가운데쯤 두고 앞뒤 줄을 붙인 코드 창 범위 (1부터, 양끝 포함). 근거가 max줄보다 길면 앞 max줄만.
 * @param {string[]} lines 파일 줄 (끝 빈 줄 없이)
 * @param {{ start: number, end: number }} hint
 */
export function codeWindow(lines, hint, max = WINDOW_LINES) {
  const total = lines.length
  const start = Math.min(Math.max(hint.start, 1), total)
  const end = Math.min(hint.end, start + max - 1, total)
  const extra = max - (end - start + 1)
  const to = Math.min(total, Math.max(1, start - Math.floor(extra / 2)) + max - 1)
  return { start: Math.max(1, to - max + 1), end: to }
}

const fileName = (path) => path.split('/').at(-1)
const FILES = sample.files
const fileIds = new Set(FILES.map((f) => f.id))

const STEPS = sample.concepts.items.slice(0, 3).map((item, i) => {
  const file = FILES.find((f) => f.id === item.fileId)
  const lines = file.content.replace(/\n$/, '').split('\n')
  const hint = parseLineHint(item.lineHint) ?? { start: 1, end: 1 }
  const range = codeWindow(lines, hint)
  let order = 0
  return {
    key: String(i + 1),
    label: item.concept.name,
    fileId: item.fileId,
    filePath: item.filePath,
    lineHint: item.lineHint,
    note: item.contextNote,
    lines: lines.slice(range.start - 1, range.end).map((text, j) => {
      const no = range.start + j
      const marked = no >= hint.start && no <= hint.end
      return { no, text, marked, order: marked ? order++ : 0 }
    }),
  }
})

// 미니 지도: 파일 순서대로 놓고, 바로 옆 파일과 structure.edges로 이어져 있으면 1px 선으로 잇는다 (한 덩어리로 줄바꿈).
// 지금 샘플은 7→12(MYBATIS) 하나다. 이웃하지 않는 파일 사이 선은 그리지 않는다
const EDGES = sample.structure.edges.filter(
  (e) => fileIds.has(e.from) && fileIds.has(e.to) && e.from !== e.to,
)
const EDGE_LABEL = { MYBATIS: 'MyBatis로 연결', IMPORT: 'import로 연결', API: 'API 호출로 연결' }
const CHAINS = FILES.reduce((chains, file, i) => {
  const prev = FILES[i - 1]
  const edge =
    prev &&
    EDGES.find(
      (e) => (e.from === prev.id && e.to === file.id) || (e.from === file.id && e.to === prev.id),
    )
  const node = { id: file.id, name: fileName(file.path), edge: edge ?? null }
  if (edge) chains.at(-1).push(node)
  else chains.push([node])
  return chains
}, [])
</script>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, useTemplateRef, watch } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import StepRail from '@/components/common/StepRail.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  still: { type: Boolean, default: false }, // ?motion=off (ui-check 스크린샷): 자동 재생 없이 1단계, 형광펜 칠해진 채
})

const reduced = useReducedMotion()
const panel = useTemplateRef('panel')

const index = ref(0)
const userPaused = ref(props.still)
const hovering = ref(false)
const focusWithin = ref(false)
const hidden = ref(false)
const playing = computed(
  () => !userPaused.value && !hovering.value && !focusWithin.value && !hidden.value,
)

const current = computed(() => STEPS[index.value])
const railSteps = STEPS.map(({ key, label }) => ({ key, label }))
// 정거장 누르기·←→(StepRail)로 고르면 그 단계에서 멈춘다
const stepKey = computed({
  get: () => current.value.key,
  set: (key) => {
    index.value = Math.max(
      0,
      STEPS.findIndex((s) => s.key === key),
    )
    userPaused.value = true
  },
})

// 동작 줄이기·still이면 형광펜은 움직임 없이 칠한 바탕, 설명은 전환 없이 바뀐다 (자동 재생은 동작 줄이기여도 단계를 넘긴다)
const motionOn = computed(() => !reduced.value && !props.still)

let timer = null
let mounted = false
function schedule() {
  clearTimeout(timer)
  timer = null
  if (!mounted || !playing.value) return
  timer = setTimeout(() => {
    index.value = (index.value + 1) % STEPS.length
  }, STEP_MS)
}
watch([playing, index], schedule)

// "재생"은 마우스·포커스가 패널 안에 있어도 바로 이어 간다 (다시 들어오면 그때 잠시 멈춤)
function toggle() {
  if (userPaused.value) {
    userPaused.value = false
    hovering.value = false
    focusWithin.value = false
  } else {
    userPaused.value = true
  }
}

function onFocusOut(event) {
  focusWithin.value = Boolean(event.relatedTarget && panel.value?.contains(event.relatedTarget))
}

const onVisibility = () => {
  hidden.value = document.visibilityState === 'hidden'
}

onMounted(() => {
  mounted = true
  onVisibility()
  document.addEventListener('visibilitychange', onVisibility)
  schedule()
})
onBeforeUnmount(() => {
  mounted = false
  clearTimeout(timer)
  timer = null
  document.removeEventListener('visibilitychange', onVisibility)
})
</script>

<template>
  <div
    ref="panel"
    role="region"
    aria-label="샘플 코드 지도 둘러보기"
    :data-tour-step="index + 1"
    :data-tour-state="playing ? 'playing' : 'paused'"
    class="flex min-w-0 flex-col gap-4 rounded-sm border border-border bg-surface p-4 sm:p-5"
    @mouseenter="hovering = true"
    @mouseleave="hovering = false"
    @focusin="focusWithin = true"
    @focusout="onFocusOut"
  >
    <div class="flex items-center justify-between gap-3">
      <p class="m-0 min-w-0 truncate text-sm text-text-muted">
        샘플 <span class="font-mono">{{ sample.projectName }}</span>
      </p>
      <BaseButton
        variant="secondary"
        size="sm"
        class="shrink-0 whitespace-nowrap"
        data-action="tour-toggle"
        @click="toggle"
      >
        {{ userPaused ? '재생' : '일시정지' }}
      </BaseButton>
    </div>

    <!-- ① 미니 코드 지도 -->
    <ul
      aria-label="코드 지도"
      class="m-0 flex list-none flex-wrap items-center gap-x-3 gap-y-2 p-0"
    >
      <li v-for="chain in CHAINS" :key="chain[0].id" class="flex min-w-0 items-center">
        <template v-for="node in chain" :key="node.id">
          <template v-if="node.edge">
            <span
              :data-map-edge="`${node.edge.from}-${node.edge.to}`"
              aria-hidden="true"
              class="h-px w-6 shrink-0 bg-text-muted"
            />
            <span class="sr-only">{{ EDGE_LABEL[node.edge.type] ?? '연결' }}</span>
          </template>
          <span
            :data-map-node="node.id"
            :data-current="String(node.id === current.fileId)"
            class="min-w-0 truncate rounded-sm border px-2 py-1 font-mono text-xs"
            :class="
              node.id === current.fileId
                ? 'border-text bg-text text-on-solid'
                : 'border-border text-text-muted'
            "
          >
            {{ node.name }}<span v-if="node.id === current.fileId" class="sr-only"> (지금)</span>
          </span>
        </template>
      </li>
    </ul>

    <!-- ② 선로 -->
    <StepRail v-model="stepKey" :steps="railSteps" label="둘러보기 단계" />

    <!-- ③ 파일 경로 + 코드 창 -->
    <div class="flex min-w-0 flex-col gap-2">
      <p data-role="tour-path" class="m-0 font-mono text-xs break-all text-text-muted">
        {{ current.filePath }} · {{ current.lineHint }}
      </p>
      <ol
        :key="current.key"
        aria-label="코드"
        class="m-0 list-none overflow-x-auto rounded-sm border border-border bg-code-bg p-0 py-2 font-mono text-xs leading-relaxed text-code-text"
      >
        <li
          v-for="line in current.lines"
          :key="line.no"
          :data-line="line.no"
          class="flex w-max min-w-full gap-3 px-3 whitespace-pre"
          :class="line.marked && (motionOn ? 'hl-sweep' : 'bg-highlight-line')"
          :style="line.marked && motionOn ? { '--hl-delay': `${line.order * 0.08}s` } : undefined"
        >
          <span data-line-no aria-hidden="true" class="w-6 shrink-0 text-end text-text-muted">{{
            line.no
          }}</span>
          <span>{{ line.text || ' ' }}</span>
        </li>
      </ol>
    </div>

    <!-- ④ 설명 한 줄 (움직임 3: 자리 그대로 opacity 0→1). 자동 재생 중에는 읽어 주지 않는다 -->
    <div :aria-live="playing ? 'off' : 'polite'">
      <Transition
        mode="out-in"
        :css="motionOn"
        enter-from-class="opacity-0"
        enter-active-class="transition-opacity duration-200"
      >
        <p
          :key="current.key"
          data-role="tour-note"
          :data-motion="motionOn ? 'on' : 'off'"
          class="m-0 text-sm leading-relaxed break-keep"
        >
          <strong class="font-semibold">{{ current.label }}</strong>
          <span class="text-text-muted"> — {{ current.note }}</span>
        </p>
      </Transition>
    </div>
  </div>
</template>
