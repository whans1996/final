<script setup>
// UX-17 첫 화면 "지도" 역의 작은 실물 (시안 Slabs): 코드 층 네 장이 겹쳐 있고 요청(잉크 점)이 층을 뚫고 내려갔다 돌아온다.
// 누르면 층이 눕고 펴져 한 줄 지도가 된다. 마우스를 움직이면 살짝 돌아 본다. 동작 줄이기·still이면 눌렀을 때 바로 바뀐다.
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({ still: { type: Boolean, default: false } })

const NAMES = ['화면', 'API 입구', '업무 처리', '데이터 접근']
const L = [0, 1, 2, 3]
const A = [-0.62, -0.3, -0.3, -0.3]
const B = [0.62, 0.34, 0.34, 0.6]
const V = 0.62
const R = 122
const REST = 0.72

const flatness = ref(0) // 0 = 쌓인 층, 1 = 펴진 지도
const angle = ref(REST)
const travel = ref(9) // 요청 위치 0~6, 9면 쉬는 중
const frames = {}
let timer = 0

const mix = (a, b, t) => a + (b - a) * t
const ease = (x) => (x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2)
function run(target, key, to, ms, curve = ease, from = target.value) {
  cancelAnimationFrame(frames[key])
  if (props.still) {
    target.value = to
    return
  }
  const t0 = performance.now()
  const tick = (now) => {
    const q = Math.min(1, Math.max(0, (now - t0) / ms))
    target.value = mix(from, to, curve(q))
    if (q < 1) frames[key] = requestAnimationFrame(tick)
  }
  frames[key] = requestAnimationFrame(tick)
}
function send() {
  if (props.still || travel.value < 9) return
  run(travel, 'travel', 9, 3600, (x) => x, 0)
}
function flip() {
  run(flatness, 'flat', flatness.value > 0.5 ? 0 : 1, 900)
}
function tilt(event) {
  if (props.still || event.pointerType === 'touch') return
  const box = event.currentTarget.getBoundingClientRect()
  cancelAnimationFrame(frames.angle)
  angle.value = REST + ((event.clientX - box.left) / box.width - 0.5) * 0.7
}
function rest() {
  run(angle, 'angle', REST, 600)
}
onMounted(() => {
  timer = setTimeout(send, 2600)
})
onBeforeUnmount(() => {
  clearTimeout(timer)
  Object.values(frames).forEach((id) => cancelAnimationFrame(id))
})

const view = computed(() => {
  const k = flatness.value
  const p = travel.value
  const c = Math.cos(angle.value)
  const s = Math.sin(angle.value)
  const at = (l, u, v = V * (1 - k)) => [
    mix(178 + (u * c - v * s) * R, 58 + l * 121 + v * 30, k),
    mix(66 + l * 92 + (u * s + v * c) * R * 0.42, 232 + u * 158, k),
  ]
  const str = ([x, y]) => `${x.toFixed(1)} ${y.toFixed(1)}`
  const quad = (l, d = 0) =>
    'M' +
    [
      [-1, -1],
      [1, -1],
      [1, 1],
      [-1, 1],
    ]
      .map(([u, v]) => {
        const q = at(l, u, v)
        return str([q[0], q[1] + d])
      })
      .join('L') +
    'Z'
  // 요청은 위에서 아래로 갔다가 되돌아온다. 아래층부터 그려서 위층이 선을 가린다
  const q = p <= 3 ? p : p < 6 ? 6 - p : 0
  const seg = Math.min(2, Math.floor(q))
  const part = q - seg
  const on = p > 0 && p < 6.2
  const from = at(seg, A[seg])
  const to = at(seg + 1, A[seg + 1])
  const line = (set) => 'M' + L.map((l) => str(at(l, set[l]))).join('L')
  return {
    over: Math.max(0, (k - 0.7) / 0.3),
    way: line(A),
    rest: line(B),
    pins: L.map((l) => ({ a: at(l, A[l]), b: at(l, B[l]) })),
    names: NAMES.map((t, l) => ({ t, x: mix(420, 58 + l * 121, k), y: mix(74 + l * 92, 46, k) })),
    layers: [3, 2, 1, 0].map((l) => ({
      l,
      side: quad(l, 9 * (1 - k)),
      top: quad(l),
      way: l ? `M${str(at(l - 1, A[l - 1]))}L${str(at(l, A[l]))}` : '',
      rest: l ? `M${str(at(l - 1, B[l - 1]))}L${str(at(l, B[l]))}` : '',
      a: at(l, A[l]),
      b: at(l, B[l]),
      hit: on && Math.abs(q - l) < 0.16,
      dot:
        on && seg + 1 === l
          ? {
              x: mix(from[0], to[0], part),
              y: mix(from[1], to[1], part),
              o: Math.max(0, Math.min(1, part * 6, (1 - part) * 6)),
            }
          : null,
    })),
  }
})
</script>

<template>
  <button
    type="button"
    class="block size-full min-h-50 cursor-pointer touch-pan-y rounded-md text-text focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-primary"
    :aria-label="flatness > 0.5 ? '코드 층으로 쌓아 보기' : '코드 층을 지도로 펴 보기'"
    data-action="slabs-flip"
    @click="flip"
    @pointermove="tilt"
    @pointerenter="send"
    @pointerleave="rest"
  >
    <svg
      viewBox="0 0 480 430"
      preserveAspectRatio="xMinYMax meet"
      fill="none"
      stroke-linecap="round"
      stroke-linejoin="round"
      class="block size-full overflow-visible"
      aria-hidden="true"
      focusable="false"
    >
      <template v-for="s in view.layers" :key="s.l">
        <path :d="s.side" class="fill-rail stroke-rail" stroke-width="14" />
        <path v-if="s.rest" :d="s.rest" class="stroke-rail" stroke-width="7" />
        <path :d="s.top" class="fill-surface stroke-surface" stroke-width="14" />
        <template v-if="s.way">
          <path :d="s.rest" class="stroke-rail" stroke-width="7" />
          <path :d="s.way" class="stroke-way" stroke-width="10" />
        </template>
        <circle
          :cx="s.a[0]"
          :cy="s.a[1]"
          r="10"
          :class="[s.hit ? 'fill-way' : 'fill-surface', 'stroke-way']"
          stroke-width="6"
        />
        <circle :cx="s.b[0]" :cy="s.b[1]" r="7" class="fill-surface stroke-rail" stroke-width="5" />
        <circle
          v-if="s.dot"
          :cx="s.dot.x"
          :cy="s.dot.y"
          r="10"
          :opacity="s.dot.o"
          class="fill-ink stroke-surface"
          stroke-width="4"
        />
      </template>
      <g v-if="view.over > 0" :opacity="view.over">
        <path :d="view.rest" class="stroke-rail" stroke-width="7" />
        <path :d="view.way" class="stroke-way" stroke-width="10" />
        <template v-for="(p, i) in view.pins" :key="i">
          <circle
            :cx="p.a[0]"
            :cy="p.a[1]"
            r="10"
            class="fill-surface stroke-way"
            stroke-width="6"
          />
          <circle
            :cx="p.b[0]"
            :cy="p.b[1]"
            r="7"
            class="fill-surface stroke-rail"
            stroke-width="5"
          />
        </template>
      </g>
      <text
        v-for="n in view.names"
        :key="n.t"
        :x="n.x"
        :y="n.y"
        text-anchor="middle"
        class="fill-text font-sans text-[22px] font-bold"
      >
        {{ n.t }}
      </text>
    </svg>
  </button>
</template>
