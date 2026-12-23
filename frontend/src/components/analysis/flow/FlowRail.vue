<script setup>
// UX-17 흐름의 길: 단계마다 역 하나(층 이름 + 번호). 지나온 칸은 주황 길, 아직 안 간 칸은 점선과 회색 물음표,
// 읽었지만 "왜?"를 아직 안 연 칸은 파란 물음표로 말려 있다가 열면 펴져 앞 역과 이어진다 (시안 S-Why). FR-1d AC52 작은 지도·순서도를 이 길 하나로 합쳤다.
// 역은 눌러 그 단계로 간다. 그림(svg)은 장식이고, 상태는 버튼 이름의 글자("지금"·"왜?를 아직 안 봤어요")로 읽는다.
// drop이면 지금 역에서 아래 코드 상자 왼쪽으로 길이 내려간다 (1024 이상).
import { computed, useTemplateRef } from 'vue'
import { useCurls } from '@/composables/useCurls'
import { useElementWidth } from '@/composables/useElementWidth'
import { curlTo } from '@/components/motion/curl'

const props = defineProps({
  /** `[{ order, layer, title, puzzled }]`. puzzled = 읽었지만 "왜?"를 아직 안 열었다 */
  steps: { type: Array, required: true },
  /** 지금 단계 (0부터). 다 지나온 화면(확인·내 말로·면접)은 steps.length */
  index: { type: Number, default: 0 },
  drop: { type: Boolean, default: false },
})
const emit = defineEmits(['go'])

const LAYER = {
  vue: ['fe', '화면'],
  js: ['fe', '화면'],
  controller: ['controller', 'API 입구'],
  config: ['controller', 'API 입구'],
  service: ['service', '업무 처리'],
  mapper: ['db', '데이터 접근'],
  repository: ['db', '데이터 접근'],
  domain: ['db', '데이터 모양'],
  entity: ['db', '데이터 모양'],
}
/** 모르는 층은 업무 처리로, 층이 비면 이름을 붙이지 않는다 (거짓 위치를 보이지 않게) */
function layerOf(layer) {
  if (layer == null || layer === '') return ['', '']
  return LAYER[String(layer).toLowerCase()] ?? LAYER.service
}

const root = useTemplateRef('root')
const width = useElementWidth(root, 960)
const narrow = computed(() => width.value < 640)
const R = 18
// 좁으면 층 이름을 물음표 위 줄에 따로 둔다 (겹치지 않게)
const Y = computed(() => (narrow.value ? 78 : 58))
const HEIGHT = computed(() => Y.value + R + 6)
const DROP = 34
const gap = computed(() => {
  const n = Math.max(1, props.steps.length)
  return (width.value - (narrow.value ? R + 4 : 72)) / n
})
const xOf = (i) =>
  (i + 1) * gap.value -
  (narrow.value ? 0 : gap.value * 0.28 * (1 - i / Math.max(1, props.steps.length - 1)))
const curls = useCurls(() => props.steps.map((s, i) => (i <= props.index && !s.puzzled ? 0 : 1)))

const stations = computed(() =>
  props.steps.map((step, i) => {
    const x = xOf(i)
    const dist = i === 0 ? x : x - xOf(i - 1)
    const scale = Math.max(0.12, Math.min(0.44, (dist - 2 * R) / 150))
    const c = curls.value[i] ?? 1
    const reached = i <= props.index
    // 물음표 밑동은 역 동그라미 왼쪽 끝에서 시작한다
    const [hook, stem] = curlTo(c, x - R, Y.value, dist - (i === 0 ? R : 2 * R), scale)
    const [layer, label] = layerOf(step.layer)
    return {
      ...step,
      layer,
      label,
      x,
      from: i === 0 ? 0 : xOf(i - 1) + R,
      hook,
      stem,
      width: Math.max(4, Math.min(9, 20 * scale)),
      hookClass: !reached ? 'stroke-rail' : c > 0.5 ? 'stroke-evidence' : 'stroke-way',
      stemClass: reached ? 'stroke-way' : 'stroke-rail',
      state: i === props.index ? 'now' : reached ? 'done' : 'todo',
    }
  }),
)
const now = computed(() => stations.value[props.index] ?? null)
const dropPath = computed(() => {
  if (!props.drop || !now.value || narrow.value) return null
  const x = now.value.x
  const y0 = Y.value + R
  const y1 = y0 + 14
  const left = 28
  return x - left < 30
    ? `M${x} ${y0}V${HEIGHT.value + DROP}`
    : `M${x} ${y0}V${y1 - 8}Q${x} ${y1} ${x - 8} ${y1}H${left + 12}Q${left} ${y1} ${left} ${y1 + 12}V${HEIGHT.value + DROP}`
})
const STATE_TEXT = { now: '지금', done: '지나옴', todo: '' }
</script>

<template>
  <nav ref="root" aria-label="흐름의 길" class="relative w-full min-w-0" data-role="flow-rail">
    <svg
      :viewBox="`0 0 ${width} ${HEIGHT}`"
      :width="width"
      :height="HEIGHT"
      class="block max-w-full overflow-visible"
      fill="none"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <template v-for="s in stations" :key="s.order">
        <path
          v-if="s.state === 'todo' || s.puzzled"
          :d="`M${s.from + 8} ${Y}H${s.x - R}`"
          class="stroke-rail"
          stroke-width="3"
          stroke-dasharray="1 10"
        />
        <path :d="s.stem" :class="s.stemClass" :stroke-width="s.width" />
        <path :d="s.hook" :class="s.hookClass" :stroke-width="s.width" />
      </template>
      <path
        v-if="dropPath"
        :d="dropPath"
        class="hidden stroke-way lg:block"
        stroke-width="8"
        data-part="drop"
      />
    </svg>
    <ol class="absolute inset-0 m-0 list-none p-0">
      <li
        v-for="(s, i) in stations"
        :key="s.order"
        class="absolute"
        :style="{ left: `${s.x - R}px`, top: `${Y - R}px` }"
      >
        <button
          type="button"
          class="group relative block cursor-pointer rounded-full text-text before:absolute before:-inset-1 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          :aria-current="s.state === 'now' ? 'step' : undefined"
          :data-rail-step="s.order"
          :data-layer="s.layer || undefined"
          :data-state="s.state"
          :data-puzzled="s.puzzled ? 'true' : undefined"
          @click="emit('go', i)"
        >
          <span
            class="absolute text-sm whitespace-nowrap"
            :class="[
              s.state === 'now' ? 'font-bold' : 'text-text-muted',
              narrow ? (s.state === 'now' ? '-top-15' : 'hidden') : '-top-10',
              narrow && i > 0 && i === stations.length - 1 ? 'right-0' : 'left-0',
            ]"
            >{{ s.label }}</span
          >
          <span
            class="grid size-9 place-items-center rounded-full border-4 font-num text-base font-bold transition-[scale,background-color] duration-300"
            :class="
              s.state === 'todo'
                ? 'border-rail bg-surface text-text-muted group-hover:border-ink group-hover:text-text'
                : s.state === 'now'
                  ? 'scale-115 border-way bg-way text-on-way'
                  : 'border-way bg-way text-on-way'
            "
            >{{ s.order }}</span
          >
          <span class="sr-only"
            >{{ s.title }} {{ STATE_TEXT[s.state]
            }}{{ s.puzzled ? ' · 왜?를 아직 안 봤어요' : '' }}</span
          >
        </button>
      </li>
    </ol>
  </nav>
</template>
