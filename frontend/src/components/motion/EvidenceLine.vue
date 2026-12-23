<script setup>
// 근거선 (NU-1b AC-B7, 시안 Q-Rules 05 연출 3). 설명 항목(from) 오른쪽 끝에서 코드 줄 범위(to) 가운데까지 모서리가 둥근 꺾인 선을
// 0.42초(--vn-dur-draw)에 그리고, 빛 점을 한 번 흘린 뒤 done을 낸다. 쓰는 쪽은 done에서 그 줄에 형광펜을 칠한다 (NU-1e 파일 탭).
// - 이 SVG는 container 안에 absolute inset-0으로 깔린다. 쓰는 쪽은 container를 relative로 두고 이 부품을 그 안에 넣는다
// - to는 요소 하나나 [첫 줄, 끝 줄] 배열이다. container 안의 스크롤(코드 상자)·크기가 바뀌면 다시 잰다(다시 그리지는 않음)
// - 좁은 화면에서 코드가 항목 아래에 오면 선이 코드를 가로지른다. 그때 선을 쓸지는 쓰는 쪽이 정한다(class로 숨겨도 done은 시간으로 온다)
// - 동작 줄이기면 선이 바로 보이고 빛 점이 없으며 done을 같은 틱에 낸다
// - 잴 수 없으면(from·to·container 중 없는 것이 있으면) 선을 그리지 않고 done도 내지 않는다. 쓰는 쪽은 그때 바로 칠한다
// 장식이라 aria-hidden이다. 항목과 코드 줄의 연결은 쓰는 쪽이 글(aria-describedby 등)로 따로 준다.
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  // 요소(HTMLElement)라 타입 검사를 하지 않는다
  from: { type: null, default: null },
  to: { type: null, default: null },
  container: { type: null, default: null },
  drawMs: { type: Number, default: 420 },
  colorClass: { type: String, default: 'text-evidence' },
})
const emit = defineEmits(['done'])

const reduced = useReducedMotion()
const geometry = ref(null)
const run = ref(0) // 바뀔 때마다 선·빛 점을 다시 만들어 애니메이션을 처음부터 돌린다
let timer = null

const GAP = 6 // 코드 줄 왼쪽에서 떨어뜨릴 거리
const BRACKET = 7
const RADIUS = 10

const n = (value) => String(Math.round(value * 10) / 10)

function rectOf(el) {
  return el?.getBoundingClientRect?.() ?? null
}

function measure() {
  const targets = (Array.isArray(props.to) ? props.to : [props.to]).filter(Boolean)
  const c = rectOf(props.container)
  const f = rectOf(props.from)
  const first = rectOf(targets[0])
  const last = rectOf(targets[targets.length - 1])
  if (!c || !f || !first || !last) {
    geometry.value = null
    return
  }
  const sx = props.container.scrollLeft || 0
  const sy = props.container.scrollTop || 0
  const x1 = f.right - c.left + sx
  const y1 = (f.top + f.bottom) / 2 - c.top + sy
  const x2 = first.left - c.left + sx - GAP
  const yt = first.top - c.top + sy + 2
  const yb = last.bottom - c.top + sy - 2
  const ym = (first.top + last.bottom) / 2 - c.top + sy
  geometry.value = { x1, y1, x2, ym, yt, yb }
}

const linePath = computed(() => {
  const g = geometry.value
  if (!g) return ''
  const { x1, y1, x2, ym } = g
  const dy = ym - y1
  const xm = x1 + (x2 - x1) / 2
  const r = Math.min(RADIUS, Math.abs(dy) / 2, Math.abs(x2 - x1) / 2)
  if (Math.abs(dy) < 1 || r <= 0) return `M${n(x1)} ${n(y1)}L${n(x2)} ${n(ym)}`
  const s = Math.sign(dy) // 위·아래
  const h = Math.sign(x2 - x1) || 1 // 오른쪽·왼쪽 (좁은 화면에서 코드가 항목 아래 왼쪽에 있을 때)
  return (
    `M${n(x1)} ${n(y1)}H${n(xm - h * r)}Q${n(xm)} ${n(y1)} ${n(xm)} ${n(y1 + s * r)}` +
    `V${n(ym - s * r)}Q${n(xm)} ${n(ym)} ${n(xm + h * r)} ${n(ym)}L${n(x2)} ${n(ym)}`
  )
})

const bracketPath = computed(() => {
  const g = geometry.value
  if (!g) return ''
  return `M${n(g.x2 + BRACKET)} ${n(g.yt)}H${n(g.x2)}V${n(g.yb)}H${n(g.x2 + BRACKET)}`
})

const lineStyle = computed(() =>
  reduced.value
    ? { strokeDasharray: 1, strokeDashoffset: 0 }
    : {
        strokeDasharray: 1,
        strokeDashoffset: 0,
        animation: `vn-draw ${props.drawMs}ms var(--vn-ease) both`,
      },
)
const glowStyle = computed(() => ({
  offsetPath: `path("${linePath.value}")`,
  offsetRotate: '0deg',
  opacity: 0,
  animation: `vn-glow-once ${Math.round(props.drawMs * 0.8)}ms var(--vn-ease) ${Math.round(props.drawMs * 0.1)}ms both`,
}))

function start() {
  clearTimeout(timer)
  measure()
  if (!geometry.value) return
  run.value += 1
  if (reduced.value) {
    emit('done')
    return
  }
  timer = setTimeout(() => emit('done'), props.drawMs)
}

// from·to의 요소가 바뀔 때만 다시 그린다. 같은 요소를 담은 새 배열(부모가 템플릿에서 [a, b]로 넘겨 다시 렌더)은 무시한다 (AC-G5)
const targetsOf = () => [props.from, ...(Array.isArray(props.to) ? props.to : [props.to])]
const sameTargets = (a, b) => a.length === b.length && a.every((el, i) => el === b[i])
watch(
  targetsOf,
  (next, previous) => {
    if (previous && sameTargets(next, previous)) return
    start()
  },
  { immediate: true },
)

// 다시 재기: 컨테이너 안 스크롤(scroll은 거품이 안 올라오므로 capture)과 크기 변화.
// 페이지 스크롤도 듣는다: container 안의 한쪽(코드 열)만 sticky면 창을 내릴 때 두 요소의 거리가 바뀐다 (NU-1e reviewer)
let resizeObserver = null
const onScroll = () => measure()
watch(
  () => props.container,
  (el, previous) => {
    previous?.removeEventListener('scroll', onScroll, true)
    resizeObserver?.disconnect()
    resizeObserver = null
    if (!el) return
    // 템플릿 ref로 container가 from·to보다 늦게 오면 그때 그린다
    if (!geometry.value) start()
    el.addEventListener('scroll', onScroll, { capture: true, passive: true })
    if (typeof window !== 'undefined' && typeof window.ResizeObserver === 'function') {
      resizeObserver = new window.ResizeObserver(() => measure())
      resizeObserver.observe(el)
    }
  },
  { immediate: true },
)

if (typeof window !== 'undefined') {
  window.addEventListener('scroll', onScroll, { capture: true, passive: true })
}

onBeforeUnmount(() => {
  clearTimeout(timer)
  if (typeof window !== 'undefined') window.removeEventListener('scroll', onScroll, true)
  props.container?.removeEventListener('scroll', onScroll, true)
  resizeObserver?.disconnect()
})
</script>

<template>
  <svg
    class="pointer-events-none absolute inset-0 size-full overflow-visible"
    :class="colorClass"
    aria-hidden="true"
    focusable="false"
  >
    <template v-if="geometry">
      <path
        :key="`line-${run}`"
        data-role="evidence-path"
        :d="linePath"
        pathLength="1"
        fill="none"
        stroke="currentColor"
        stroke-width="2.5"
        stroke-linecap="round"
        stroke-linejoin="round"
        :style="lineStyle"
      />
      <path
        :d="bracketPath"
        fill="none"
        stroke="currentColor"
        stroke-width="2.5"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
      <g v-if="!reduced" :key="`glow-${run}`" data-role="glow-dot" :style="glowStyle">
        <circle r="7" class="fill-path-glow" opacity="0.3" />
        <circle r="4" class="fill-path-glow" />
      </g>
    </template>
  </svg>
</template>
