<script setup>
// FR-1d AC52 스텝퍼 작은 지도 (docs/specs/FR-1-ui.md 4.8절): 층 네 줄(FE·Controller·Service·DB/Mapper)에서
// 지금 단계의 층을 길 주황(way)으로 짚는다. 옆 코드 줄 띠(trace)와 같은 색이라 눈이 둘을 잇는다.
// 단계가 바뀌면 요청 점이 다음 층으로 한 번 옮겨 간다(0.42s, --vn-dur-draw). 동작 줄이기·모션 끄기면 바로 그 자리.
// 1024 미만은 코드 위 가로 네 칸이고 요청 점 없이 칸만 짚는다. 지나온 층은 민트 점, 아직 안 간 층은 빈 점.
// 단계 layer가 비어 있으면 어느 층도 짚지 않는다(거짓 위치를 보이지 않게). 모르는 layer는 순서도처럼 업무 처리 줄.
// 그림은 aria-hidden이 아니라 목록이다: 층마다 "지금"·"지나옴"을 글자로 읽는다.
import { computed } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  /** [{ layer }] 흐름 단계 (FlowReadStep과 같은 배열) */
  steps: { type: Array, required: true },
  index: { type: Number, default: 0 },
})

const LAYERS = [
  { key: 'fe', label: 'FE', hint: '화면' },
  { key: 'controller', label: 'Controller', hint: 'API 입구' },
  { key: 'service', label: 'Service', hint: '업무 처리' },
  { key: 'db', label: 'DB·Mapper', hint: '데이터' },
]
const LAYER_OF = {
  vue: 'fe',
  js: 'fe',
  controller: 'controller',
  config: 'controller',
  mapper: 'db',
}
/** 단계 layer → 네 줄 중 번호 (모르는 layer는 업무 처리 줄) */
function rowOf(layer) {
  if (layer == null || layer === '') return -1
  const key = LAYER_OF[String(layer ?? '').toLowerCase()] ?? 'service'
  return LAYERS.findIndex((l) => l.key === key)
}

const reduced = useReducedMotion()
const current = computed(() => {
  const step = props.steps[props.index]
  return step ? rowOf(step.layer) : -1
})
const passed = computed(() => {
  const rows = new Set()
  props.steps.slice(0, Math.max(props.index, 0)).forEach((s) => rows.add(rowOf(s.layer)))
  return rows
})

function stateOf(i) {
  if (i === current.value) return 'now'
  return passed.value.has(i) ? 'passed' : 'todo'
}
const STATE_TEXT = { now: '지금', passed: '지나옴', todo: '' }

// 요청 점: 큰 화면 세로 줄에서만 지금 줄 가운데로 옮긴다 (줄 높이가 같아 25%씩)
const dotStyle = computed(() => ({
  top: `${current.value * 25 + 12.5}%`,
  transition: reduced.value ? 'none' : 'top var(--vn-dur-draw) var(--vn-ease)',
}))
</script>

<template>
  <figure class="m-0 flex min-w-0 flex-col gap-1" data-role="flow-mini-map">
    <figcaption class="text-sm font-semibold">
      작은 지도 <span class="font-normal text-text-muted">· 지금 단계가 있는 층</span>
    </figcaption>
    <div class="rounded-md border border-border bg-surface p-2">
      <div class="relative">
        <ol class="m-0 grid list-none grid-cols-4 gap-1 p-0 lg:grid-cols-1 lg:gap-0 lg:ps-6">
          <li
            v-for="(layer, i) in LAYERS"
            :key="layer.key"
            class="flex min-w-0 flex-col items-center gap-0.5 rounded-sm border-2 px-1 py-1.5 text-center lg:flex-row lg:gap-2 lg:px-2 lg:text-start"
            :class="
              stateOf(i) === 'now'
                ? 'border-way bg-primary-soft font-semibold'
                : 'border-transparent text-text-muted'
            "
            :data-mini-layer="layer.key"
            :data-state="stateOf(i)"
            :aria-current="stateOf(i) === 'now' ? 'step' : undefined"
          >
            <span
              class="inline-block size-3 shrink-0 rounded-full border-2"
              :class="{
                'border-text bg-way': stateOf(i) === 'now',
                'border-mint bg-mint': stateOf(i) === 'passed',
                'border-border bg-surface': stateOf(i) === 'todo',
              }"
              aria-hidden="true"
            />
            <span class="min-w-0 truncate font-num text-xs lg:text-sm">{{ layer.label }}</span>
            <span class="hidden text-xs text-text-muted lg:inline">{{ layer.hint }}</span>
            <span v-if="STATE_TEXT[stateOf(i)]" class="text-xs lg:ms-auto">
              {{ STATE_TEXT[stateOf(i)] }}
            </span>
          </li>
        </ol>
        <!-- 요청 점 (장식). 층 글자가 지금 위치를 이미 말한다 -->
        <span
          v-if="current >= 0"
          class="pointer-events-none absolute start-1.5 hidden size-2.5 -translate-y-1/2 rounded-full bg-way lg:block"
          :style="dotStyle"
          aria-hidden="true"
          data-role="mini-map-dot"
        />
      </div>
    </div>
  </figure>
</template>
