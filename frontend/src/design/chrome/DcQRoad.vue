<script setup>
// 물음표가 서 있는 길 하나. 아직 모르는 곳은 물음표로 말려 있고, 알게 되면 곧은 길로 풀린다.
// points = [{ curled, state }] · state: 'now' 지금 · 'on' 지나옴 · 'off' 아직
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { curlAt } from './curl'
import { useCurls } from './useCurls'

const props = defineProps({
  points: { type: Array, required: true },
  label: { type: String, required: true },
  height: { type: Number, default: 56 },
  delay: { type: Number, default: 0 }, // 역마다 늦게 풀리는 시간(ms)
})

const root = ref(null)
const width = ref(0)
const { values: shown } = useCurls(() => props.points.map((p) => p.curled), {
  delay: () => props.delay,
})
let observer

onMounted(() => {
  width.value = root.value?.clientWidth ?? 0
  if (typeof ResizeObserver === 'undefined') return
  observer = new ResizeObserver(() => (width.value = root.value.clientWidth))
  observer.observe(root.value)
})
onBeforeUnmount(() => observer?.disconnect())

const drawing = computed(() => {
  const w = width.value
  const n = props.points.length
  const paths = []
  const dots = []
  const r = 8
  const y = props.height - r - 3
  if (!w || !n) return { paths, dots, y }
  const k = Math.min(0.42, (props.height - 22) / 110, (w / n - 20) / 150)
  const D = (w - r * 2) / n
  paths.push({ d: `M${r} ${y}H${w - r}`, s: '#C0CDCF', w: 3, da: '1 11' })
  dots.push({ x: r, s: '#C0CDCF', f: '#fff', r: 6 })
  props.points.forEach((point, i) => {
    const q = shown.value[i] ?? (point.curled ? 1 : 0)
    const x = r + D * (i + 1)
    const [loop, base] = curlAt(q, x, y, D, Math.max(0.12, k))
    const off = point.state === 'off' && q > 0.5
    const baseColor = off ? '#C0CDCF' : '#FF5C1A'
    const loopColor = off
      ? '#C0CDCF'
      : (point.state === 'on' && point.curled && !props.delay) || q < 0.5
        ? '#FF5C1A'
        : '#1F46F0'
    const sw = Math.max(5, Math.min(9, 20 * k))
    paths.push(
      { d: base, s: baseColor, w: sw, da: 'none' },
      { d: loop, s: loopColor, w: sw, da: 'none' },
    )
    dots.push({
      x,
      s: q < 0.5 ? '#FF5C1A' : point.state === 'now' ? '#10262E' : '#C0CDCF',
      f: q < 0.5 ? '#FF5C1A' : '#fff',
      r,
    })
  })
  return { paths, dots, y }
})
</script>

<template>
  <div
    ref="root"
    role="img"
    :aria-label="label"
    :style="{ position: 'relative', height: `${height}px`, minWidth: 0 }"
  >
    <svg
      aria-hidden="true"
      :width="width"
      :height="height"
      style="position: absolute; left: 0; top: 0; overflow: visible"
      fill="none"
      stroke-linecap="round"
      stroke-linejoin="round"
    >
      <path
        v-for="(p, i) in drawing.paths"
        :key="`p${i}`"
        :d="p.d"
        :stroke="p.s"
        :stroke-width="p.w"
        :stroke-dasharray="p.da"
      />
      <circle
        v-for="(c, i) in drawing.dots"
        :key="`c${i}`"
        :cx="c.x"
        :cy="drawing.y"
        :r="c.r"
        :fill="c.f"
        :stroke="c.s"
        stroke-width="4"
      />
    </svg>
  </div>
</template>
