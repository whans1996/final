<script setup>
// UX-17 지금 역에서 내려온 길이 코드의 근거 줄에서 끝난다 (12-23 사용자 "화살표가 실제로 어디 코드를 가리키는지"). 1024 이상에서만 그린다.
// 줄이 보이면 그 줄로 꺾어 화살촉을 대고, 스크롤해 아래로 벗어나면 아래를 가리키고, 위로 벗어나면 코드 위 끝에서 멈춘다.
// 근거 줄이 없거나 코드를 아직 못 불러왔으면 파일 이름을 가리킨다. 장식이라 읽어 주지 않는다 (줄은 파일:줄 글자와 칠한 줄이 말한다).
import { nextTick, onBeforeUnmount, onMounted, ref, useTemplateRef, watch } from 'vue'

const props = defineProps({
  /** CodeViewer 인스턴스 (없으면 null) */
  viewer: { type: Object, default: null },
  /** `{ start, end }` 근거 줄 */
  highlight: { type: Object, default: null },
})

const X = 28 // FlowRail의 내려오는 길과 같은 자리
const TIP = 45 // 코드 상자의 왼쪽 끝(48px) 바로 앞
const root = useTemplateRef('root')
const target = ref(null)

function measure() {
  const outer = root.value?.parentElement
  if (!outer) return
  const top = outer.getBoundingClientRect().top
  const line = props.highlight && props.viewer?.lineEls?.(props.highlight.start)?.[0]
  if (!line) {
    const name = outer.querySelector('[data-action="step-file"]')?.getBoundingClientRect()
    target.value = name ? { at: 'name', y: name.top - top + name.height / 2 } : null
    return
  }
  const box = line.closest('[role="region"]').getBoundingClientRect()
  const rect = line.getBoundingClientRect()
  // 긴 줄은 여러 줄로 접힌다. 첫 글줄의 가운데를 가리킨다
  const y =
    rect.top + Math.min(rect.height, parseFloat(getComputedStyle(line).lineHeight) || 22) / 2
  if (y < box.top + 4) target.value = { at: 'above', y: box.top - top }
  else if (y > box.bottom - 4) target.value = { at: 'below', y: box.bottom - top - 16 }
  else target.value = { at: 'line', y: y - top }
}

function path({ at, y }) {
  if (at === 'above') return `M${X} 0V${y}`
  if (at === 'below') return `M${X} 0V${y}M${X - 8} ${y - 8}L${X} ${y}L${X + 8} ${y - 8}`
  return `M${X} 0V${y - 10}Q${X} ${y} ${X + 10} ${y}H${TIP}M${TIP - 7} ${y - 7}L${TIP} ${y}L${TIP - 7} ${y + 7}`
}

let observer = null
let box = null
function follow() {
  const next = props.viewer?.$el ?? null
  if (next !== box) {
    box?.removeEventListener('scroll', measure)
    if (box) observer?.unobserve(box)
    box = next
    box?.addEventListener('scroll', measure, { passive: true })
    if (box) observer?.observe(box)
  }
  measure()
}
onMounted(() => {
  if (typeof ResizeObserver !== 'undefined') {
    observer = new ResizeObserver(measure)
    observer.observe(root.value.parentElement)
  }
  follow()
  // 글꼴이 늦게 오면 줄 높이가 바뀐다
  document.fonts?.ready?.then(measure)
})
watch(
  () => [props.viewer, props.highlight?.start, props.highlight?.end],
  () => nextTick(follow),
  { flush: 'post' },
)
onBeforeUnmount(() => {
  observer?.disconnect()
  box?.removeEventListener('scroll', measure)
})
</script>

<template>
  <svg
    ref="root"
    class="pointer-events-none absolute inset-y-0 left-0 z-10 hidden h-full w-12 lg:block"
    fill="none"
    stroke-width="7"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
    focusable="false"
    data-part="code-pointer"
    :data-points="target?.at"
  >
    <path v-if="target" :d="path(target)" class="stroke-way" />
  </svg>
</template>
