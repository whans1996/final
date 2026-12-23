<script setup>
// 코드 상자 오른쪽에 "왜?" 단추를 근거 줄 높이에 꽂아 둔다 (UX-18 시안 read). 코드를 굴리면 줄을 따라가고, 줄이 벗어나면 상자 끝에서 멈춘다.
// 근거 줄이 없거나 코드를 못 불러왔으면 코드 상자 아래에 그대로 놓는다. 자리만 정하고 단추는 슬롯이 그린다.
import { nextTick, onBeforeUnmount, onMounted, ref, useTemplateRef, watch } from 'vue'

const props = defineProps({
  /** CodeViewer 인스턴스 (없으면 null) */
  viewer: { type: Object, default: null },
  /** `{ start, end }` 근거 줄 */
  highlight: { type: Object, default: null },
})

const EDGE = 30 // 단추가 상자 위아래로 잘리지 않을 거리
const root = useTemplateRef('root')
/** `{ at: 'line'|'above'|'below', y }`. null이면 상자 아래에 둔다 */
const target = ref(null)

function measure() {
  const outer = root.value?.parentElement
  const line = props.highlight && props.viewer?.lineEls?.(props.highlight.start)?.[0]
  if (!outer || !line) {
    target.value = null
    return
  }
  const top = outer.getBoundingClientRect().top
  const box = line.closest('[role="region"]').getBoundingClientRect()
  const rect = line.getBoundingClientRect()
  const y = rect.top + rect.height / 2
  if (y < box.top + EDGE)
    target.value = { at: rect.bottom < box.top ? 'above' : 'line', y: box.top + EDGE - top }
  else if (y > box.bottom - EDGE)
    target.value = { at: rect.top > box.bottom ? 'below' : 'line', y: box.bottom - EDGE - top }
  else target.value = { at: 'line', y: y - top }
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
  <div
    ref="root"
    class="z-1"
    :class="target ? 'absolute right-3 -translate-y-1/2' : 'm-3 self-end'"
    :style="target ? { top: `${target.y}px` } : null"
    data-part="why-pin"
    :data-points="target?.at ?? 'none'"
  >
    <slot />
  </div>
</template>
