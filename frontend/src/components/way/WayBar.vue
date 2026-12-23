<script setup>
// 위쪽 진행 길 (UX-18): 지나온 만큼 아스팔트가 깔리고 캐릭터가 그 끝에 선다. 값이 늘면 캐릭터가 걸어간다.
import { computed, onBeforeUnmount, ref, useTemplateRef, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import WayBuddy from './WayBuddy.vue'

const props = defineProps({
  value: { type: Number, required: true },
  max: { type: Number, default: 1 },
  /** 읽어 줄 이름 (예: "로그인 흐름 진행") */
  label: { type: String, default: '진행' },
  /** 값을 읽는 글 (예: "5개 가운데 2개") */
  valueText: { type: String, default: null },
  /** 캐릭터 키. 0이면 길만 */
  buddy: { type: Number, default: 46 },
  still: { type: Boolean, default: false },
})
const target = computed(() => Math.max(0, Math.min(1, props.max > 0 ? props.value / props.max : 0)))
const shown = ref(target.value)
const buddyRef = useTemplateRef('man')
const box = useTemplateRef('box')
const reduced = useReducedMotion()
let alive = true
onBeforeUnmount(() => (alive = false))
// 걷는 중에 값이 또 바뀌면 앞 걷기는 더 쓰지 않는다 (자리가 튀지 않게)
let walkNo = 0
watch(target, async (to, from) => {
  const no = ++walkNo
  const start = shown.value
  if (reduced.value || !buddyRef.value || to < from) {
    buddyRef.value?.halt?.()
    shown.value = to
    return
  }
  const px = (to - start) * (box.value?.clientWidth || 600)
  await buddyRef.value.walk(
    (k) => {
      if (alive && no === walkNo) shown.value = start + (to - start) * k
    },
    Math.min(1800, 500 + px * 4),
    (px * 270) / props.buddy,
  )
  if (alive && no === walkNo) shown.value = target.value
})
defineExpose({ right: () => buddyRef.value?.right(), wrong: () => buddyRef.value?.wrong() })
</script>

<template>
  <div
    ref="box"
    class="relative h-5 min-w-0 flex-1 rounded-full bg-(--road-next) shadow-[inset_0_0_0_2px_var(--road-next-edge)]"
    :class="buddy ? 'mt-3.5' : ''"
    role="progressbar"
    :aria-label="label"
    aria-valuemin="0"
    :aria-valuemax="max"
    :aria-valuenow="value"
    :aria-valuetext="valueText"
    data-way="bar"
  >
    <span
      class="absolute inset-y-0 left-0 overflow-hidden rounded-full bg-(--road)"
      :style="{ width: `${shown * 100}%`, minWidth: shown > 0 ? '20px' : 0 }"
    >
      <span
        class="absolute inset-x-2.5 top-1/2 h-1.5 -translate-y-1/2 bg-[linear-gradient(90deg,var(--road-line)_55%,transparent_0)] bg-size-[22px_6px]"
      />
    </span>
    <span
      v-if="buddy"
      class="absolute bottom-1 -translate-x-1/2"
      :style="{ left: `clamp(14px, ${shown * 100}%, calc(100% - 14px))` }"
    >
      <WayBuddy ref="man" :size="buddy" :still="still" />
    </span>
  </div>
</template>
