<script setup>
// 형광펜 (NU-1b AC-B9). 감싼 글이 화면에 들어오면 기존 hl-sweep(WP-12a 움직임 2)으로 형광펜 바탕을 왼→오로 칠한다.
// 코드 줄이 아니라 글에 쓰므로 바탕은 highlight(다크는 어두운 노랑 바탕 + 밝은 노랑 글자(UX-1))이고 글자는 text-on-highlight다.
// 보이기 전에는 칠하지도, 글자색을 바꾸지도 않는다(다크 바탕에 검정 글자가 남지 않게). 한 번 칠하면 남는다.
// delay(ms)만큼 늦춰 칠한다. 동작 줄이기면 칠해진 채로 보인다. 형광펜은 "지금"과 근거에만 쓴다 (frontend/CLAUDE.md 금지 목록).
import { computed, ref, watch } from 'vue'
import { useInView } from '@/composables/useInView'
import { useReducedMotion } from '@/composables/useReducedMotion'

const props = defineProps({
  delay: { type: Number, default: 0 },
  threshold: { type: Number, default: 0.2 },
  as: { type: String, default: 'mark' },
})

const root = ref(null)
const { inView } = useInView(root, { threshold: props.threshold })
const reduced = useReducedMotion()

const painted = ref(false)
watch(
  [inView, reduced],
  ([visible, isReduced]) => {
    if (visible || isReduced) painted.value = true
  },
  { immediate: true },
)

const style = computed(() => {
  if (!painted.value) return undefined
  return {
    '--hl-delay': `${props.delay / 1000}s`,
    backgroundImage: 'linear-gradient(var(--color-highlight), var(--color-highlight))',
    ...(reduced.value
      ? { animation: 'none', backgroundSize: '100% 100%' }
      : // 바탕은 delay 뒤에 칠해지므로 글자색(text-on-highlight)도 그때 바꾼다 (다크 바탕에 검정 글자가 먼저 보이지 않게)
        { transition: 'color 0s var(--hl-delay)' }),
  }
})
</script>

<template>
  <component
    :is="as"
    ref="root"
    class="bg-transparent px-0.5 [box-decoration-break:clone]"
    :class="painted ? 'hl-sweep text-on-highlight' : 'text-inherit'"
    :style="style"
  >
    <slot />
  </component>
</template>
