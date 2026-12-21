<script setup>
// UX-9 랜딩을 꿰뚫는 길 한 줄. [data-way-stop] 절마다 왼쪽·오른쪽 가장자리를 번갈아 굽이치고,
// 스크롤한 만큼 주황 발자국 길이 그려진다. 그 끝을 길잡이(WayBuddy)가 걸어가며 말풍선으로 말을 건다.
// 부모(랜딩 루트)는 relative여야 한다. 동작 줄이기·still이면 길은 다 그려진 채 길잡이는 첫 자리에 선다.
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import WayBuddy from '@/components/brand/WayBuddy.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  /** 길이 지나갈 랜딩 루트 요소 */
  container: { type: Object, default: null },
  still: { type: Boolean, default: false },
})

const LINES = [
  '같이 길 찾으러 가요!',
  '이 코드, 왜 이렇게 짰을까?',
  'Why → Way → Code!',
  '한 정거장씩 가 봐요',
  '샘플 길도 걸어 봐요',
  '막히면 도구가 있어요',
  '다른 친구들의 길이에요',
  '거의 다 왔어요!',
]
const NAMES = ['01 출발', '02 이름', '03 정거장', '04 샘플', '05 도구', '06 다른 길', '07 도착']

const reduced = useReducedMotion()
const frozen = computed(() => reduced.value || props.still)
const walk = ref(null)
const size = ref({ w: 0, h: 0 })
const d = ref('')
const len = ref(0)
const progress = ref(0)
const pos = ref({ x: 0, y: 0, dir: 1 })
const marks = ref([])

function build() {
  const root = props.container
  if (!root) return
  const w = root.offsetWidth
  const h = root.offsetHeight
  size.value = { w, h }
  const stops = [...root.querySelectorAll('[data-way-stop]')].map((el) => el.offsetTop)
  const xl = 22
  const xr = w - 22
  let x = xl
  let path = `M${x} 150`
  const pts = [[x, 150]]
  stops.forEach((t, i) => {
    const nx = i % 2 ? xl : xr
    path += ` L${x} ${t - 90} C ${x} ${t - 10}, ${nx} ${t - 60}, ${nx} ${t + 40}`
    x = nx
    pts.push([x, t + 40])
  })
  path += ` L${x} ${h - 160} C ${x} ${h - 60}, ${w / 2} ${h - 200}, ${w / 2} ${h - 120}`
  d.value = path
  marks.value = pts.slice(0, NAMES.length).map(([px, py], i) => ({
    name: NAMES[i],
    top: py + 30,
    left: px < w / 2,
  }))
  nextTick(() => {
    len.value = walk.value?.getTotalLength?.() ?? 0
    update()
  })
}

function update() {
  const root = props.container
  if (!root || !len.value || !walk.value?.getPointAtLength) return
  const r = frozen.value
    ? 0
    : Math.min(1, Math.max(0, (window.scrollY + window.innerHeight * 0.55) / root.offsetHeight))
  progress.value = r
  const l = len.value * r
  const p = walk.value.getPointAtLength(l)
  const ahead = walk.value.getPointAtLength(Math.min(len.value, l + 4))
  pos.value = { x: p.x, y: p.y, dir: ahead.x < p.x - 0.5 ? -1 : 1 }
}

const line = computed(
  () => LINES[Math.min(LINES.length - 1, Math.floor(progress.value * LINES.length))],
)
const bubbleLeft = computed(() => Math.min(size.value.w - 110, Math.max(110, pos.value.x)))

let ro = null
onMounted(() => {
  build()
  setTimeout(build, 800)
  window.addEventListener('scroll', update, { passive: true })
  window.addEventListener('resize', build)
  if (typeof ResizeObserver === 'function' && props.container) {
    ro = new ResizeObserver(build)
    ro.observe(props.container)
  }
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', update)
  window.removeEventListener('resize', build)
  ro?.disconnect()
})
</script>

<template>
  <div class="pointer-events-none absolute inset-0 z-40" aria-hidden="true" data-role="way-path">
    <svg
      :width="size.w"
      :height="size.h"
      :viewBox="`0 0 ${size.w} ${size.h}`"
      class="absolute top-0 left-0"
      focusable="false"
    >
      <defs>
        <!-- 스크롤한 만큼만 발자국 길이 보이게 하는 가림막 -->
        <mask id="way-walked" maskUnits="userSpaceOnUse">
          <path
            ref="walk"
            :d="d"
            fill="none"
            stroke="white"
            stroke-width="14"
            :stroke-dasharray="len ? `${len * (frozen ? 1 : progress)} ${len}` : undefined"
          />
        </mask>
      </defs>
      <path class="ghost" :d="d" />
      <path class="walk" :d="d" mask="url(#way-walked)" />
    </svg>
    <div
      v-for="m in marks"
      :key="m.name"
      class="mark"
      :style="{ top: `${m.top}px`, [m.left ? 'left' : 'right']: '6px' }"
    >
      {{ m.name }}
    </div>
    <div
      class="absolute"
      :style="{ left: `${pos.x}px`, top: `${pos.y}px`, transform: 'translate(-50%, -88%)' }"
    >
      <WayBuddy :size="56" :walking="!frozen" :facing="pos.dir" />
    </div>
    <div class="bubble" :style="{ left: `${bubbleLeft}px`, top: `${pos.y - 52}px` }">
      {{ line }}
    </div>
  </div>
</template>

<style scoped>
/* 페이지를 꿰뚫는 발자국 길·이름표·말풍선은 scoped (그래프·애니메이션 예외) */
.ghost {
  fill: none;
  stroke: var(--vn-text-muted);
  stroke-opacity: 0.25;
  stroke-width: 3;
  stroke-linecap: round;
  stroke-dasharray: 1 14;
}
.walk {
  fill: none;
  stroke: var(--vn-way);
  stroke-width: 5;
  stroke-linecap: round;
  stroke-dasharray: 1 14;
}
.mark {
  position: absolute;
  writing-mode: vertical-rl;
  padding: 8px 4px;
  border-radius: 999px;
  border: 2px solid var(--vn-ink);
  background: var(--vn-surface);
  color: var(--vn-text);
  font:
    13px Jua,
    'Pretendard Variable',
    sans-serif;
  letter-spacing: 0.06em;
}
.bubble {
  position: absolute;
  transform: translate(-50%, -100%);
  white-space: nowrap;
  padding: 6px 10px;
  border-radius: 14px;
  border: 2px solid var(--vn-ink);
  background: var(--vn-surface);
  color: var(--vn-text);
  font:
    14px Jua,
    'Pretendard Variable',
    sans-serif;
  box-shadow: 3px 3px 0 var(--vn-ink);
}
</style>
