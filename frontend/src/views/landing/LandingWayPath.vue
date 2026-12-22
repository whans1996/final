<script setup>
// UX-16 (시안 landing-mockup-final): 화면 오른쪽에 고정된 직선 길과 세로 이름표. 캐릭터·말풍선은 없다.
// 정거장은 페이지 맨 위(출발) + 랜딩 루트의 [data-way-stop] 절 순서다. 스크롤한 만큼 길이 칠해지고 지난 이름표가 노랗다.
// 동작 줄이기·still이면 칠하지 않고 첫 정거장만 켠다. 1099px 이하는 숨긴다.
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  /** 정거장 절이 들어 있는 랜딩 루트 요소 */
  container: { type: Object, default: null },
  still: { type: Boolean, default: false },
})

const NAMES = ['출발', '이름', '정거장', '도구', '다른 길', '도착']

const reduced = useReducedMotion()
const frozen = computed(() => reduced.value || props.still)
const progress = ref(0)
const count = ref(1)

const stops = computed(() =>
  NAMES.slice(0, count.value).map((name, i) => ({
    name: `${String(i + 1).padStart(2, '0')} ${name}`,
    at: count.value > 1 ? i / (count.value - 1) : 0,
  })),
)
const here = computed(() => Math.floor(progress.value * (count.value - 1) + 0.001))

function sections() {
  return [...(props.container?.querySelectorAll('[data-way-stop]') ?? [])]
}

function update() {
  const els = sections()
  count.value = els.length + 1
  if (frozen.value || !els.length) {
    progress.value = 0
    return
  }
  const y = window.scrollY
  const max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight)
  if (y >= max - 2) {
    progress.value = 1
    return
  }
  // 절 윗변이 화면 45% 지점에 오면 그 정거장에 닿는다
  const at = [
    0,
    ...els.map((el) =>
      Math.min(max, Math.max(0, el.getBoundingClientRect().top + y - window.innerHeight * 0.45)),
    ),
  ]
  let i = 0
  while (i < at.length - 1 && y >= at[i + 1] - 1) i++
  const part = i === at.length - 1 ? 0 : (y - at[i]) / Math.max(1, at[i + 1] - at[i])
  progress.value = Math.min(1, (i + Math.max(0, part)) / Math.max(1, at.length - 1))
}

let ro = null
onMounted(() => {
  update()
  nextTick(update)
  window.addEventListener('scroll', update, { passive: true })
  window.addEventListener('resize', update)
  if (typeof ResizeObserver === 'function' && props.container) {
    ro = new ResizeObserver(update)
    ro.observe(props.container)
  }
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', update)
  window.removeEventListener('resize', update)
  ro?.disconnect()
})
</script>

<template>
  <div class="rail" aria-hidden="true" data-role="way-path">
    <div class="track">
      <svg class="road" focusable="false">
        <line class="ghost" x1="73" y1="0" x2="73" y2="100%" />
        <line class="walk" x1="73" y1="0" x2="73" :y2="`${progress * 100}%`" />
      </svg>
      <div
        v-for="(s, i) in stops"
        :key="s.name"
        class="stop"
        :class="{ done: i <= here }"
        :style="{ top: `${s.at * 100}%` }"
        data-rail-stop
      >
        {{ s.name }}
      </div>
    </div>
  </div>
</template>

<style scoped>
/* 오른쪽 직선 길은 scoped (그래프·애니메이션 예외) */
.rail {
  position: fixed;
  top: 92px;
  right: 0;
  bottom: 20px;
  width: 96px;
  z-index: 40;
  pointer-events: none;
  color: var(--vn-text);
  font-family: Jua, 'Pretendard Variable', sans-serif;
}
.track {
  position: absolute;
  inset: 40px 0 44px 0;
}
.road {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  overflow: visible;
}
.ghost,
.walk {
  fill: none;
  stroke-width: 8;
  stroke-dasharray: 8 8;
}
.ghost {
  stroke: var(--vn-border);
}
.walk {
  stroke: var(--vn-way);
}
.stop {
  position: absolute;
  left: 73px;
  transform: translate(-50%, -50%);
  writing-mode: vertical-rl;
  text-orientation: upright;
  white-space: nowrap;
  padding: 8px 3px;
  font-size: 12px;
  border: 2px solid var(--vn-line);
  background: var(--vn-surface);
  box-shadow: 3px 3px 0 var(--vn-shadow-ink);
}
.stop.done {
  background: var(--vn-yel);
  color: var(--vn-on-yel);
}
@media (max-width: 1099px) {
  .rail {
    display: none;
  }
}
</style>
