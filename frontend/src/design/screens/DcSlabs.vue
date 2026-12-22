<template>
  <div class="wc" style="display: contents">
    <button
      type="button"
      @click="d.flip($event)"
      @pointermove="d.tilt($event)"
      @pointerenter="d.send($event)"
      @pointerleave="d.rest($event)"
      :aria-label="d.aria"
      style="
        display: block;
        width: 100%;
        height: 100%;
        min-height: 200px;
        border: 0;
        background: none;
        padding: 0;
        color: #10262e;
        font-family: 'Noto Sans KR Variable', sans-serif;
        touch-action: pan-y;
      "
    >
      <svg
        aria-hidden="true"
        viewBox="0 0 480 430"
        width="100%"
        height="100%"
        preserveAspectRatio="xMinYMax meet"
        fill="none"
        stroke-linecap="round"
        stroke-linejoin="round"
        style="display: block; overflow: visible"
      >
        <template v-for="(l, lIndex) in d.layers" :key="lIndex">
          <path :d="l.side" fill="#A9BBBE" stroke="#A9BBBE" stroke-width="14"></path>
          <path :d="l.g" stroke="#C0CDCF" stroke-width="7"></path>
          <path :d="l.top" :fill="l.fill" :stroke="l.fill" stroke-width="14" :opacity="l.fo"></path>
          <path :d="l.g2" stroke="#C0CDCF" stroke-width="7"></path>
          <path :d="l.o" stroke="#FF5C1A" stroke-width="10"></path>
          <circle
            :cx="l.ax"
            :cy="l.ay"
            r="10"
            :fill="l.af"
            stroke="#FF5C1A"
            stroke-width="6"
          ></circle>
          <circle
            :cx="l.bx"
            :cy="l.by"
            r="7"
            fill="#fff"
            stroke="#C0CDCF"
            stroke-width="5"
          ></circle>
          <circle
            :cx="l.dx"
            :cy="l.dy"
            r="10"
            fill="#10262E"
            stroke="#fff"
            stroke-width="4"
            :opacity="l.dop"
          ></circle>
        </template>
        <path :d="d.allG" stroke="#C0CDCF" stroke-width="7" :opacity="d.over"></path>
        <path :d="d.allO" stroke="#FF5C1A" stroke-width="10" :opacity="d.over"></path>
        <template v-for="(n, nIndex) in d.pins" :key="nIndex">
          <circle
            :cx="n.x"
            :cy="n.y"
            :r="n.r"
            fill="#fff"
            :stroke="n.c"
            :stroke-width="n.s"
            :opacity="d.over"
          ></circle>
        </template>
        <template v-for="(n, nIndex) in d.names" :key="nIndex">
          <text
            :x="n.x"
            :y="n.y"
            text-anchor="middle"
            fill="#10262E"
            font-size="22"
            font-weight="800"
          >
            {{ n.t }}
          </text>
        </template>
      </svg>
    </button>
  </div>
</template>

<script setup>
// 랜딩의 "층에서 지도로" 그림 (시안 Slabs 그대로)
import { computed, onBeforeUnmount, onMounted, reactive } from 'vue'
import '../design.css'

const NM = ['화면', 'API 입구', '업무 처리', '데이터 접근']
const A = [-0.62, -0.3, -0.3, -0.3]
const B = [0.62, 0.34, 0.34, 0.6]
const V = 0.62
const mix = (a, b, t) => a + (b - a) * t
const ez = (x) => (x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2)
const still = () => !!window.matchMedia?.('(prefers-reduced-motion: reduce)').matches

const z = reactive({ k: 0, a: 0.72, p: 9 })
const frames = {}
let tm = 0

function run(key, to, ms, e = ez, from = z[key]) {
  cancelAnimationFrame(frames[key])
  if (still()) return (z[key] = to)
  const t0 = performance.now()
  const f = (n) => {
    const q = Math.min(1, Math.max(0, (n - t0) / ms))
    z[key] = mix(from, to, e(q))
    if (q < 1) frames[key] = requestAnimationFrame(f)
  }
  frames[key] = requestAnimationFrame(f)
}
function send() {
  if (still() || z.p < 9) return
  run('p', 9, 3600, (x) => x, 0)
}
const flip = () => run('k', z.k > 0.5 ? 0 : 1, 900)
function tilt(e) {
  const b = e.currentTarget.getBoundingClientRect()
  cancelAnimationFrame(frames.a)
  if (!still()) z.a = 0.72 + ((e.clientX - b.left) / b.width - 0.5) * 0.7
}
const rest = () => run('a', 0.72, 600)
onMounted(() => (tm = setTimeout(send, 2600)))
onBeforeUnmount(() => {
  clearTimeout(tm)
  Object.values(frames).forEach((id) => cancelAnimationFrame(id))
})

const d = computed(() => {
  const { k, a, p } = z
  const R = 122
  const c = Math.cos(a)
  const s = Math.sin(a)
  const iso = (l, u, v) => [178 + (u * c - v * s) * R, 66 + l * 92 + (u * s + v * c) * R * 0.42]
  const flat = (l, u, v) => [58 + l * 121 + v * 30, 232 + u * 158]
  const at = (l, u, v = V * (1 - k)) => {
    const i = iso(l, u, v)
    const f = flat(l, u, v)
    return [mix(i[0], f[0], k), mix(i[1], f[1], k)]
  }
  const S = (q) => q.map((n) => n.toFixed(1)).join(' ')
  const quad = (l, dy = 0) =>
    'M' +
    [
      [-1, -1],
      [1, -1],
      [1, 1],
      [-1, 1],
    ]
      .map(([u, v]) => {
        const q = at(l, u, v)
        return S([q[0], q[1] + dy])
      })
      .join('L') +
    'Z'
  // 요청은 위에서 아래로 갔다가 되돌아온다. 아래층부터 그려서 위층이 선을 가린다
  const q = p <= 3 ? p : p < 6 ? 6 - p : 0
  const seg = Math.min(2, Math.floor(q))
  const fr = q - seg
  const on = p > 0 && p < 6.2
  const d0 = at(seg, A[seg])
  const d1 = at(seg + 1, A[seg + 1])
  const layers = [3, 2, 1, 0].map((l) => {
    const x = at(l, A[l])
    const y = at(l, B[l])
    const pv = l > 0 ? at(l - 1, A[l - 1]) : null
    const pb = l > 0 ? at(l - 1, B[l - 1]) : null
    const here = on && seg + 1 === l
    return {
      side: quad(l, 9 * (1 - k)),
      top: quad(l),
      fill: k > 0.5 ? '#DFE8E7' : '#FFFFFF',
      fo: 1,
      o: pv ? `M${S(pv)}L${S(x)}` : 'M0 0',
      g: 'M0 0',
      g2: pb ? `M${S(pb)}L${S(y)}` : 'M0 0',
      ax: x[0],
      ay: x[1],
      bx: y[0],
      by: y[1],
      af: on && Math.abs(q - l) < 0.16 ? '#FF5C1A' : '#FFFFFF',
      dx: here ? mix(d0[0], d1[0], fr) : 0,
      dy: here ? mix(d0[1], d1[1], fr) : 0,
      dop: here ? Math.max(0, Math.min(1, fr * 6, (1 - fr) * 6)) : 0,
    }
  })
  const Ls = [0, 1, 2, 3]
  const full = (Q) => 'M' + Ls.map((l) => S(at(l, Q[l]))).join('L')
  return {
    over: Math.max(0, (k - 0.7) / 0.3),
    allO: full(A),
    allG: full(B),
    pins: [
      [A, 10, '#FF5C1A', 6],
      [B, 7, '#C0CDCF', 5],
    ].flatMap(([Q, r, col, w]) =>
      Ls.map((l) => {
        const q = at(l, Q[l])
        return { x: q[0], y: q[1], r, c: col, s: w }
      }),
    ),
    layers,
    names: NM.map((t, l) => ({ t, x: mix(420, 58 + l * 121, k), y: mix(74 + l * 92, 46, k) })),
    flip,
    tilt,
    rest,
    send,
    aria: k > 0.5 ? '계층으로 쌓아 보기' : '지도로 펴 보기',
  }
})
</script>
