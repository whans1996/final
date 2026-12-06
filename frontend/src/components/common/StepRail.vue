<script setup>
// 선로 단계 표시 (WP-12a AC3·AC4). 정거장을 선 하나로 잇고 지나온 곳 작은 ■, 지금 큰 ■, 남은 곳 □. 색이 아니라 모양으로 구분한다.
// 긴 이름은 칸 폭(max-w-full) 안에서 말줄임한다 (WP-12b 랜딩 투어 화면 점검: 버튼이 칸을 넘어 이름이 겹쳤다).
// 정거장을 누르거나 ←·→(첫·끝에서 멈춤)로 v-model을 바꾼다. 지금 정거장만 Tab으로 들어간다 (roving tabindex).
// 움직임 1 (main.css motion-rail-fill·motion-rail-pop): 지나온 선이 왼→오로 칠해지고 새 정거장이 0.75→1배로 커진다. 동작 줄이기면 없음
import { computed, nextTick, useTemplateRef } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  steps: { type: Array, required: true }, // [{ key, label }]
  label: { type: String, default: '단계' }, // 목록의 aria-label
})

const model = defineModel({ type: String, required: true })
const reduced = useReducedMotion()
const rail = useTemplateRef('rail')

const current = computed(() =>
  Math.max(
    0,
    props.steps.findIndex((s) => s.key === model.value),
  ),
)
const total = computed(() => props.steps.length)

const STATE_LABEL = { past: '지나옴', current: '지금', future: '남음' }
const stateOf = (i) => (i < current.value ? 'past' : i === current.value ? 'current' : 'future')

const SHAPE = {
  past: 'size-2 bg-text',
  current: 'size-3.5 bg-text',
  future: 'size-3 border border-text bg-surface',
}

async function go(i) {
  const next = Math.min(Math.max(i, 0), total.value - 1)
  if (next === current.value) return
  model.value = props.steps[next].key
  await nextTick()
  // v-for template ref 배열은 순서를 보장하지 않아 DOM 순서로 찾는다 (PR 리뷰)
  rail.value?.querySelectorAll('[data-station]')[next]?.focus()
}

function onKeydown(event) {
  if (event.key === 'ArrowRight') go(current.value + 1)
  else if (event.key === 'ArrowLeft') go(current.value - 1)
  else return
  event.preventDefault()
}
</script>

<template>
  <ol ref="rail" :aria-label="label" class="m-0 flex list-none items-start p-0">
    <li
      v-for="(step, i) in steps"
      :key="step.key"
      class="relative flex min-w-0 flex-1 flex-col items-center"
    >
      <!-- 앞 정거장에서 이 정거장까지의 선 (첫 정거장은 없음) -->
      <span
        v-if="i > 0"
        data-segment
        :data-filled="String(i <= current)"
        aria-hidden="true"
        class="absolute top-[11px] right-1/2 left-[-50%] h-px bg-border"
      >
        <span
          v-if="i <= current"
          data-segment-fill
          class="absolute inset-0 origin-left bg-text"
          :class="{ 'motion-rail-fill': !reduced }"
        />
      </span>
      <button
        type="button"
        data-station
        :aria-label="`단계 ${i + 1}/${total} ${step.label}(${STATE_LABEL[stateOf(i)]})`"
        :aria-current="i === current ? 'step' : undefined"
        :tabindex="i === current ? 0 : -1"
        class="relative z-10 flex max-w-full min-w-0 flex-col items-center gap-1 px-1 text-sm text-text-muted focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-text"
        :class="{ 'font-bold text-text': i === current }"
        @click="go(i)"
        @keydown="onKeydown"
      >
        <span class="flex size-6 items-center justify-center bg-surface">
          <span
            :data-shape="stateOf(i)"
            aria-hidden="true"
            :class="[SHAPE[stateOf(i)], { 'motion-rail-pop': i === current && !reduced }]"
          />
        </span>
        <span class="max-w-full truncate">{{ step.label }}</span>
      </button>
    </li>
  </ol>
</template>
