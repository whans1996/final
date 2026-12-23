<script setup>
// 정류장이 있는 큰 길 (UX-18). 넓으면 가로, 600px 미만이면 세로로 선다. 양 끝은 화면 밖으로 이어진다
// (셸의 main이 넘친 부분을 자른다). 지나온 길은 아스팔트, 남은 길은 옅은 회색이고 캐릭터가 지금 정류장에 선다.
// 정류장 이름은 HTML 목록이라 읽히고 줄이 바뀐다. `at`이 바뀌면 캐릭터가 걸어간다. 큰 길에만 밤 가로등·별이 있다.
import {
  computed,
  onBeforeUnmount,
  onMounted,
  ref,
  shallowRef,
  useId,
  useTemplateRef,
  watch,
} from 'vue'
import { RouterLink } from 'vue-router'
import { useReducedMotion } from '@/composables/useReducedMotion'
import WayBuddy from './WayBuddy.vue'
import WaySign from './WaySign.vue'
import { VERTICAL_UNDER, roadLayout } from './road'

const props = defineProps({
  /** `[{ key?, label, note?, to?, known?, state?, broken? }]` broken이면 그 자리의 길이 끊겨 있다. known이 없으면 done보다 앞이면 알게 된 곳이다. state는 읽어 줄 글 */
  stops: { type: Array, required: true },
  /** 캐릭터가 선 정류장 순서 (없으면 -1) */
  at: { type: Number, default: 0 },
  /** 지나온 정류장 수 */
  done: { type: Number, default: null },
  /** 길 전체를 진하게 (다 걸음) */
  complete: { type: Boolean, default: false },
  /** 길 끝의 도착 문 이름 */
  goal: { type: String, default: null },
  buddy: { type: Number, default: 118 },
  mood: { type: String, default: 'idle' },
  pose: { type: String, default: 'q' },
  label: { type: String, default: '길' },
})
const id = useId()
const root = useTemplateRef('root')
const man = useTemplateRef('man')
const reduced = useReducedMotion()
const width = ref(960)
let observer = null
onMounted(() => {
  const read = () => {
    const w = root.value?.clientWidth
    if (w) width.value = w
  }
  read()
  if (typeof ResizeObserver !== 'undefined') {
    observer = new ResizeObserver(read)
    observer.observe(root.value)
  }
})
onBeforeUnmount(() => {
  observer?.disconnect()
  observer = null
  alive = false
})
let alive = true

/** 세로 길에서는 앞 정류장 이름을 가리지 않게 캐릭터를 줄인다 */
const buddySize = computed(() =>
  width.value < VERTICAL_UNDER ? Math.min(props.buddy, 92) : props.buddy,
)
const geo = computed(() =>
  roadLayout({
    count: props.stops.length,
    width: width.value,
    goal: Boolean(props.goal),
    buddy: buddySize.value,
  }),
)
const stopAt = computed(() => Math.max(0, Math.min(props.stops.length - 1, props.at)))
const doneCount = computed(() => props.done ?? stopAt.value)
/** 캐릭터가 선 자리까지의 길이. 걷는 동안만 walking이 값을 갖는다 */
const walking = shallowRef(null)
const standing = computed(() => geo.value.stopLength[stopAt.value] ?? 0)
const here = computed(() => walking.value ?? standing.value)
const manPos = computed(() => geo.value.at(here.value))
const pastLength = computed(() => (props.complete ? geo.value.total : here.value))

let walkNo = 0
watch(stopAt, async (to, from) => {
  const no = ++walkNo
  const g = geo.value
  const a = walking.value ?? g.stopLength[from]
  const b = g.stopLength[to]
  if (reduced.value || !man.value || a == null || b == null || b <= a) {
    man.value?.halt?.()
    walking.value = null
    return
  }
  walking.value = a
  await man.value.walk(
    (k) => {
      if (alive && no === walkNo) walking.value = a + (b - a) * k
    },
    Math.min(2600, 700 + (b - a) * 5),
    ((b - a) * 270) / buddySize.value,
  )
  if (alive && no === walkNo) walking.value = null
})

const signs = computed(() =>
  geo.value.stops.map(([x, y], i) => {
    const here = i === stopAt.value && props.at >= 0
    if (!geo.value.vertical) {
      const sx = x + (here ? buddySize.value * 0.46 + 14 : 0)
      return { x: sx, base: y - 23, y: y - 66 }
    }
    const side = i % 2 ? 1 : -1
    return { x: x + side * (here ? buddySize.value * 0.36 + 34 : 56), base: y + 18, y: y - 22 }
  }),
)
const known = (stop, i) => stop.known ?? (props.complete || i < doneCount.value)
/** 정류장 이름 자리 */
function labelStyle(i) {
  const g = geo.value
  const [x, y] = g.stops[i]
  if (g.vertical) {
    const right = i % 2 === 0
    const gap = i === stopAt.value && props.at >= 0 ? buddySize.value * 0.36 + 10 : 32
    return right
      ? { left: `${x + gap}px`, right: '0', top: `${y}px`, transform: 'translateY(-50%)' }
      : {
          left: '0',
          right: `${g.width - x + gap}px`,
          top: `${y}px`,
          transform: 'translateY(-50%)',
          textAlign: 'right',
          alignItems: 'flex-end',
        }
  }
  const n = g.stops.length
  const gap = n > 1 ? g.stops[1][0] - g.stops[0][0] : g.width
  const w = Math.max(96, Math.min(gap - 10, 230))
  return {
    left: `${Math.max(0, Math.min(g.width - w, x - w / 2))}px`,
    top: `${y + 34}px`,
    width: `${w}px`,
    textAlign: 'center',
    alignItems: 'center',
  }
}
/** 가로 길은 이름 줄이 길 아래에 있어 상자를 그만큼 늘린다 */
const boxHeight = computed(() => geo.value.height + (geo.value.vertical ? 0 : 74))
const lamps = computed(() => {
  const g = geo.value
  if (g.vertical) return []
  const out = []
  for (let i = 0; i < g.stops.length - 1; i += 2) {
    const l = (g.stopLength[i] + g.stopLength[i + 1]) / 2
    const [x, y] = g.at(l)
    out.push([x + (i === stopAt.value ? 34 : -20), y - 20])
  }
  return out
})
const stars = computed(() => {
  const w = geo.value.width
  return Array.from({ length: Math.max(5, Math.round(w / 90)) }, (_, i) => [
    ((i * 97) % 100) * (w / 100),
    8 + ((i * 37) % 46),
    i % 3 === 0,
  ])
})
defineExpose({
  right: () => man.value?.right(),
  wrong: () => man.value?.wrong(),
  finish: (o) => man.value?.done(o),
})
</script>

<template>
  <div
    ref="root"
    class="relative w-full"
    :style="{ height: `${boxHeight}px` }"
    data-way="road"
    :data-vertical="geo.vertical ? 'true' : 'false'"
    :data-at="at"
  >
    <svg
      class="absolute inset-x-0 top-0 block overflow-visible"
      :width="geo.width"
      :height="geo.height"
      :viewBox="`0 0 ${geo.width} ${geo.height}`"
      aria-hidden="true"
    >
      <defs>
        <mask
          :id="`past${id}`"
          maskUnits="userSpaceOnUse"
          x="-800"
          y="-200"
          :width="geo.width + 1600"
          :height="geo.height + 400"
        >
          <path
            :d="geo.d"
            fill="none"
            class="stroke-(--buddy-white)"
            stroke-width="66"
            :stroke-dasharray="`${pastLength} ${geo.total + 10}`"
          />
        </mask>
      </defs>
      <g class="way-night">
        <template v-for="([x, y, big], i) in stars" :key="i">
          <path
            v-if="big"
            :d="`M${x} ${y - 6}q1 5 6 6q-5 1-6 6q-1-5-6-6q5-1 6-6z`"
            class="fill-(--lamp-light)"
          />
          <circle v-else :cx="x" :cy="y" r="1.7" class="fill-(--lamp-light) opacity-75" />
        </template>
        <g
          v-for="([x, y], i) in lamps"
          :key="`l${i}`"
          :transform="`translate(${x} ${y}) scale(.8)`"
        >
          <path d="M20-92L-22 6H78L38-92z" class="fill-(--lamp-light) opacity-15" />
          <path
            d="M0 4V-84Q0-102 18-102"
            fill="none"
            class="stroke-(--lamp)"
            stroke-width="6"
            stroke-linecap="round"
          />
          <path d="M14-104h30a4 4 0 0 1 4 4v7H10v-7a4 4 0 0 1 4-4z" class="fill-(--lamp)" />
          <rect x="15" y="-93" width="28" height="7" rx="3.500" class="fill-(--lamp-light)" />
        </g>
      </g>
      <template v-if="!geo.vertical">
        <path
          v-for="(s, i) in signs"
          :key="i"
          :d="`M${s.x} ${s.base}V${s.y}`"
          class="stroke-(--road-post)"
          stroke-width="6"
          stroke-linecap="round"
        />
      </template>
      <g fill="none" stroke-linejoin="round">
        <path :d="geo.d" class="stroke-(--road-next-edge)" stroke-width="44" />
        <path :d="geo.d" class="stroke-(--road-next)" stroke-width="38" />
        <path
          :d="geo.d"
          class="stroke-(--road-next-line)"
          stroke-width="4.5"
          :stroke-dasharray="geo.dash.array"
          :stroke-dashoffset="geo.dash.offset"
        />
        <g :mask="`url(#past${id})`">
          <path
            :d="geo.d"
            class="stroke-(--road-dark)"
            stroke-width="44"
            transform="translate(0 6)"
          />
          <path :d="geo.d" class="stroke-(--road)" stroke-width="44" />
          <path :d="geo.d" class="stroke-(--road-edge)" stroke-width="37" />
          <path :d="geo.d" class="stroke-(--road)" stroke-width="33" />
          <path
            :d="geo.d"
            class="stroke-(--road-line)"
            stroke-width="7"
            :stroke-dasharray="geo.dash.array"
            :stroke-dashoffset="geo.dash.offset"
          />
        </g>
      </g>
      <template v-if="geo.vertical">
        <path
          v-for="(s, i) in signs"
          :key="i"
          :d="`M${s.x} ${s.base}V${s.y}`"
          class="stroke-(--road-post)"
          stroke-width="6"
          stroke-linecap="round"
        />
      </template>
      <!-- 끊어진 곳: 바탕색으로 길을 자르고 양쪽 끝에 빨간 막음줄을 세운다 (퀴즈에서 틀린 문항) -->
      <template v-for="(s, i) in stops" :key="`b${i}`">
        <g
          v-if="s.broken"
          :transform="`translate(${geo.stops[i][0]} ${geo.stops[i][1]})${geo.vertical ? ' rotate(90)' : ''}`"
          data-way="gap"
        >
          <rect x="-14" y="-28" width="28" height="62" class="fill-bg" />
          <path
            d="M-15-24v50M15-24v50"
            class="stroke-danger"
            stroke-width="5"
            stroke-linecap="round"
          />
        </g>
      </template>
      <g v-if="geo.end" :transform="`translate(${geo.end[0]} ${geo.end[1] - 20})`">
        <path
          d="M-46 8v-86a46 46 0 0 1 92 0v86"
          fill="none"
          class="stroke-(--sign-know-dark)"
          stroke-width="16"
        />
        <path
          d="M-46 4v-86a46 46 0 0 1 92 0v86"
          fill="none"
          class="stroke-(--sign-know)"
          stroke-width="16"
        />
      </g>
    </svg>
    <span
      v-for="(s, i) in signs"
      :key="i"
      class="absolute -translate-x-1/2 -translate-y-1/2"
      :style="{ left: `${s.x}px`, top: `${s.y}px` }"
    >
      <WaySign :known="known(stops[i], i)" :size="44" />
    </span>
    <span
      v-if="geo.end"
      class="absolute -translate-x-1/2 text-center text-sm font-bold whitespace-nowrap"
      :style="{ left: `${geo.end[0]}px`, top: `${geo.end[1] + 32}px` }"
      data-role="road-goal"
      >{{ goal }}</span
    >
    <span
      v-if="at >= 0 && stops.length"
      class="pointer-events-none absolute z-1"
      :style="{
        left: `${manPos[0]}px`,
        top: `${manPos[1]}px`,
        transform: 'translate(-50%, calc(-96.3% + 4px))',
      }"
    >
      <WayBuddy ref="man" :size="buddySize" :mood="mood" :pose="pose" />
    </span>
    <ol class="m-0 list-none p-0" :aria-label="label">
      <li
        v-for="(stop, i) in stops"
        :key="stop.key ?? i"
        class="absolute flex flex-col gap-0.5"
        :style="labelStyle(i)"
        :aria-current="i === at ? 'step' : undefined"
        data-role="road-stop"
        :data-known="known(stop, i) ? 'true' : 'false'"
      >
        <component
          :is="stop.to ? RouterLink : 'span'"
          :to="stop.to"
          class="line-clamp-2 text-base leading-snug font-bold text-text"
          :class="
            stop.to
              ? 'rounded-sm no-underline underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary'
              : ''
          "
          >{{ stop.label }}</component
        >
        <span v-if="stop.note" class="line-clamp-2 text-xs text-text-muted">{{ stop.note }}</span>
        <span class="sr-only">{{ stop.state ?? (known(stop, i) ? '지나온 곳' : '남은 곳') }}</span>
      </li>
    </ol>
  </div>
</template>
