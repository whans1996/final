<script setup>
// FR-1b AC21·AC22·AC25 말풍선 하나 (모양은 docs/specs/FR-1-ui.md 5.1절).
// 대상 요소(data-coach) 옆에 뜨고 꼬리가 대상을 가리킨다: 아래 → 위 → 오른쪽 → 왼쪽 중 화면 안에 들어가는 첫 자리.
// 640px 미만은 꼬리 없는 아래 시트다. 화면 전체 덮개는 쓰지 않고 대상에 길 주황 윤곽선만 두른다 (data-coach-active).
// 뜨면 포커스가 말풍선 제목으로 오고, Esc로 닫히며(이번만), 대상에 aria-describedby로 말풍선 글을 잇는다.
// 닫힐 때 포커스가 말풍선 안에 있었으면 대상에 돌려준다 (다른 곳을 쓰던 포커스는 가져오지 않는다).
import { computed, nextTick, onBeforeUnmount, onMounted, ref, useId } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { focusSpot } from './coachMarks'

const props = defineProps({
  /** 말풍선을 붙일 요소 */
  target: { type: Object, required: true },
  coachKey: { type: String, required: true },
  title: { type: String, required: true },
  text: { type: String, required: true },
  /** 따라가는 도움말의 몇 번째 단계인가 (1부터). 0이면 화면 말풍선 */
  step: { type: Number, default: 0 },
  total: { type: Number, default: 0 },
})
const emit = defineEmits(['next', 'prev', 'close', 'stop'])

const GAP = 14 // 대상과 말풍선 사이 (꼬리 자리)
const EDGE = 12 // 화면 가장자리 여백
const TAIL_INSET = 24 // 꼬리가 말풍선 모서리에 붙지 않게

const id = useId()
const titleId = `coach-title-${id}`
const textId = `coach-text-${id}`
const box = ref(null)
const heading = ref(null)
const narrow = () => typeof window !== 'undefined' && window.innerWidth < 640
/** 640px 미만 아래 시트인가. 모양은 이 값이 정한다 (자리를 재기 전에도 떠 있는 상자 폭으로 그려야 잰 값이 맞다) */
const sheet = ref(narrow())
/** 떠 있는 상자의 자리 { side, top, left, tail }. 재기 전·시트면 null */
const pos = ref(null)
const reduced = useReducedMotion()
const guide = computed(() => props.step > 0)
const last = computed(() => props.step === props.total)
let prevDescribed = null
let observer = null

const clamp = (v, min, max) => Math.min(Math.max(v, min), Math.max(min, max))

function place() {
  if (typeof window === 'undefined' || !box.value) return
  if (narrow() !== sheet.value) {
    // 시트 ↔ 떠 있는 상자로 모양이 바뀌면 새 모양으로 그린 뒤에 잰다
    sheet.value = narrow()
    pos.value = null
    if (!sheet.value) nextTick(place)
    return
  }
  if (sheet.value) {
    pos.value = null
    return
  }
  const r = props.target.getBoundingClientRect?.()
  if (!r) return
  const w = box.value.offsetWidth
  const h = box.value.offsetHeight
  const vw = window.innerWidth
  const vh = window.innerHeight
  const fits = {
    bottom: r.bottom + GAP + h <= vh - EDGE,
    top: r.top - GAP - h >= EDGE,
    right: r.right + GAP + w <= vw - EDGE,
    left: r.left - GAP - w >= EDGE,
  }
  const side = ['bottom', 'top', 'right', 'left'].find((s) => fits[s]) ?? 'bottom'
  let top
  let left
  let tail
  if (side === 'bottom' || side === 'top') {
    const center = r.left + r.width / 2
    left = clamp(center - w / 2, EDGE, vw - EDGE - w)
    // 대상이 화면보다 크면(오늘의 길 구역) 말풍선이 화면 밖으로 나가지 않게 붙잡는다
    top = clamp(side === 'bottom' ? r.bottom + GAP : r.top - GAP - h, EDGE, vh - EDGE - h)
    tail = clamp(center - left, TAIL_INSET, w - TAIL_INSET)
  } else {
    const middle = r.top + r.height / 2
    top = clamp(middle - h / 2, EDGE, vh - EDGE - h)
    left = side === 'right' ? r.right + GAP : r.left - GAP - w
    tail = clamp(middle - top, TAIL_INSET, h - TAIL_INSET)
  }
  pos.value = { side, top, left, tail }
}

const boxStyle = computed(() =>
  pos.value ? { top: `${pos.value.top}px`, left: `${pos.value.left}px` } : undefined,
)
// 꼬리: 파란 테두리 두 변만 그린 네모를 45도 돌려 말풍선 변에 걸친다
const TAIL_SIDE = {
  bottom: '-top-[9px] border-t-2 border-l-2',
  top: '-bottom-[9px] border-r-2 border-b-2',
  right: '-left-[9px] border-b-2 border-l-2',
  left: '-right-[9px] border-t-2 border-r-2',
}
const tailStyle = computed(() => {
  if (!pos.value) return undefined
  const along = `${pos.value.tail - 8}px`
  return pos.value.side === 'bottom' || pos.value.side === 'top' ? { left: along } : { top: along }
})

function onKey(e) {
  if (e.key === 'Escape') {
    e.preventDefault()
    e.stopPropagation()
    emit('close')
  }
}

onMounted(async () => {
  prevDescribed = props.target.getAttribute('aria-describedby')
  props.target.setAttribute(
    'aria-describedby',
    prevDescribed ? `${prevDescribed} ${textId}` : textId,
  )
  props.target.setAttribute('data-coach-active', '')
  props.target.scrollIntoView?.({ block: 'center', behavior: reduced.value ? 'auto' : 'smooth' })
  window.addEventListener('resize', place)
  // 부드러운 스크롤이 끝날 때까지, 그리고 읽는 동안 화면을 움직여도 대상을 따라간다
  window.addEventListener('scroll', place, { capture: true, passive: true })
  // 위쪽 구역이 늦게 그려져 대상이 밀려도 따라간다
  if (typeof ResizeObserver === 'function') {
    observer = new ResizeObserver(place)
    observer.observe(document.body)
    observer.observe(props.target)
  }
  await nextTick()
  place()
  // 자리를 잡아 보이게 된 뒤에 포커스를 옮긴다 (숨긴 요소는 포커스를 받지 못한다)
  await nextTick()
  heading.value?.focus({ preventScroll: true })
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', place)
  window.removeEventListener('scroll', place, { capture: true })
  observer?.disconnect()
  const target = props.target
  if (prevDescribed) target.setAttribute('aria-describedby', prevDescribed)
  else target.removeAttribute('aria-describedby')
  target.removeAttribute('data-coach-active')
  // 말풍선을 쓰던 포커스만 대상에 돌려준다. 탭·서랍처럼 다른 곳을 쓰는 중이면 끌어오지 않는다
  if (!box.value?.contains(document.activeElement)) return
  if (!target.isConnected || typeof target.focus !== 'function') return
  focusSpot(target)
})
</script>

<template>
  <Teleport to="body">
    <div
      ref="box"
      role="dialog"
      aria-modal="false"
      :aria-labelledby="titleId"
      :aria-describedby="textId"
      class="coach-bubble fixed z-50 flex flex-col gap-2.5 border-2 border-primary bg-surface p-5 text-text dark:bg-surface-raised"
      :class="[
        sheet
          ? 'inset-x-0 bottom-0 rounded-t-md pb-[max(1rem,env(safe-area-inset-bottom))]'
          : 'w-[380px] max-w-[calc(100vw-24px)] rounded-md',
        sheet || pos ? '' : 'invisible top-0 left-0',
        reduced ? '' : 'coach-bubble-in',
      ]"
      :style="boxStyle"
      :data-coach-bubble="coachKey"
      :data-side="sheet ? 'sheet' : (pos?.side ?? 'pending')"
      @keydown="onKey"
    >
      <span
        v-if="pos"
        class="absolute size-4 rotate-45 border-primary bg-surface dark:bg-surface-raised"
        :class="TAIL_SIDE[pos.side]"
        :style="tailStyle"
        data-part="coach-tail"
        aria-hidden="true"
      />
      <div class="flex items-baseline justify-between gap-3">
        <strong
          :id="titleId"
          ref="heading"
          tabindex="-1"
          class="rounded-sm text-lg font-bold outline-none focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          >{{ title }}</strong
        >
        <span
          v-if="guide"
          class="shrink-0 font-num text-sm text-text-muted"
          data-field="coach-step"
        >
          <span class="sr-only">도움말 </span>{{ step }}/{{ total }}
        </span>
      </div>
      <p :id="textId" class="m-0 text-base">{{ text }}</p>
      <div class="mt-1 flex flex-wrap items-center gap-x-3 gap-y-2">
        <template v-if="guide">
          <BaseButton
            v-if="step > 1"
            variant="secondary"
            size="sm"
            data-action="coach-prev"
            @click="emit('prev')"
            >이전</BaseButton
          >
          <BaseButton size="sm" data-action="coach-next" @click="emit('next')">{{
            last ? '끝내기' : '다음'
          }}</BaseButton>
        </template>
        <BaseButton v-else size="sm" data-action="coach-close" @click="emit('close')">
          알겠어요
        </BaseButton>
        <button
          v-if="!last || !guide"
          type="button"
          class="ml-auto min-h-11 cursor-pointer rounded-sm border-0 bg-transparent px-2 text-base font-bold text-primary hover:underline focus-visible:outline-2 focus-visible:outline-primary"
          data-action="coach-stop"
          @click="emit('stop')"
        >
          {{ guide ? '건너뛰기' : '그만 보기' }}
        </button>
      </div>
    </div>
  </Teleport>
</template>

<!-- 토큰으로 안 되는 것만 (frontend/CLAUDE.md 예외): 말풍선 들어옴 움직임과, 다른 파일에 있는 대상 요소의 윤곽선.
     대상은 이 컴포넌트 밖의 요소라 scoped로는 닿지 않는다 -->
<style>
[data-coach-active] {
  outline: 2px solid var(--vn-way);
  outline-offset: 4px;
}
/* 모서리가 각진 자리도 둥글게 짚는다. base 층이라 원래 둥근 자리의 반경은 그대로다 */
@layer base {
  [data-coach-active] {
    border-radius: 16px;
  }
}
.coach-bubble-in {
  animation: vn-coach-in var(--vn-dur-ui) var(--vn-ease) both;
}
@keyframes vn-coach-in {
  from {
    opacity: 0;
    transform: scale(0.96);
  }
}
@media (prefers-reduced-motion: reduce) {
  .coach-bubble-in {
    animation: none;
  }
}
.vn-motion-off .coach-bubble-in {
  animation: none;
}
</style>
