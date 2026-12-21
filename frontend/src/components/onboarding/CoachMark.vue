<script setup>
// FR-1b AC21·AC22·AC25 말풍선 하나. 대상 요소(data-coach) 옆에 뜨고, 640px 미만에서는 아래에 붙는다.
// 뜨면 포커스가 말풍선으로 오고 Esc로 닫히며, 대상에 aria-describedby로 말풍선 글을 잇는다. 닫히면 포커스를 대상에 돌려준다.
import { computed, nextTick, onBeforeUnmount, onMounted, ref, useId } from 'vue'
import BaseButton from '@/components/common/BaseButton.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  /** 말풍선을 붙일 요소 */
  target: { type: Object, required: true },
  coachKey: { type: String, required: true },
  title: { type: String, required: true },
  text: { type: String, required: true },
  /** 핵심 4개 차례 중 몇 번째 (1부터). 0이면 화면 말풍선 */
  step: { type: Number, default: 0 },
  total: { type: Number, default: 0 },
})
const emit = defineEmits(['next', 'go', 'close', 'stop'])

const id = useId()
const titleId = `coach-title-${id}`
const textId = `coach-text-${id}`
const box = ref(null)
const pos = ref(null)
const reduced = useReducedMotion()
const core = computed(() => props.step > 0)
let prevDescribed = null

function place() {
  if (typeof window === 'undefined' || window.innerWidth < 640) {
    pos.value = null
    return
  }
  const r = props.target.getBoundingClientRect?.()
  if (!r) return
  const below = r.bottom + 12
  const top = below + 180 > window.innerHeight ? Math.max(12, r.top - 12 - 180) : below
  const left = Math.min(Math.max(12, r.left), Math.max(12, window.innerWidth - 12 - 360))
  pos.value = { top: `${top}px`, left: `${left}px` }
}

function onKey(e) {
  if (e.key === 'Escape') {
    e.preventDefault()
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
  place()
  window.addEventListener('resize', place)
  await nextTick()
  box.value?.focus()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', place)
  if (prevDescribed) props.target.setAttribute('aria-describedby', prevDescribed)
  else props.target.removeAttribute('aria-describedby')
  props.target.removeAttribute('data-coach-active')
  if (props.target.isConnected && typeof props.target.focus === 'function') props.target.focus()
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
      tabindex="-1"
      class="fixed z-50 flex flex-col gap-2 rounded-md border border-border bg-surface p-4 text-text shadow-2 focus-visible:outline-3 focus-visible:outline-primary sm:w-[360px] dark:bg-surface-raised"
      :class="pos ? '' : 'inset-x-3 bottom-3'"
      :style="pos ?? undefined"
      :data-coach-bubble="coachKey"
      @keydown="onKey"
    >
      <p v-if="core" class="m-0 text-xs text-text-muted" data-field="coach-step">
        처음 둘러보기 {{ step }}/{{ total }}
      </p>
      <strong :id="titleId" class="text-base">{{ title }}</strong>
      <p :id="textId" class="m-0 text-sm leading-normal">{{ text }}</p>
      <div class="mt-1 flex flex-wrap items-center gap-2">
        <template v-if="core">
          <BaseButton size="sm" data-action="coach-go" @click="emit('go')">바로 해 보기</BaseButton>
          <BaseButton size="sm" variant="secondary" data-action="coach-next" @click="emit('next')">
            다음
          </BaseButton>
        </template>
        <BaseButton v-else size="sm" data-action="coach-close" @click="emit('close')">
          알겠어요
        </BaseButton>
        <button
          type="button"
          class="ml-auto cursor-pointer border-0 bg-transparent p-1 text-sm text-text-muted underline"
          data-action="coach-stop"
          @click="emit('stop')"
        >
          그만 보기
        </button>
      </div>
    </div>
  </Teleport>
</template>
