<script setup>
// 키캡 (WP-12a AC8). <BaseKbd :keys="['Ctrl', 'K']" />: 맥에서는 Ctrl·Mod를 ⌘로 그리고 접근 이름은 "Command K", 그 밖에서는 "Ctrl K".
// 고정폭 글꼴 1px 선 상자. 키캡 하나하나는 aria-hidden이고 sr-only 글자가 읽힌다 (이름 없는 <kbd>에는 aria-label을 달 수 없다, PR 리뷰)
import { computed } from 'vue'
import { isMac } from '@/composables/useHotkeys'

const props = defineProps({
  keys: { type: Array, required: true },
})

const MAC = {
  Ctrl: ['⌘', 'Command'],
  Mod: ['⌘', 'Command'],
  Alt: ['⌥', 'Option'],
  Shift: ['⇧', 'Shift'],
}
const OTHER = { Mod: ['Ctrl', 'Ctrl'] }

const caps = computed(() => {
  const map = isMac() ? MAC : OTHER
  return props.keys.map((key) => {
    const [shown, spoken] = map[key] ?? [key, key]
    return { shown, spoken }
  })
})
const spoken = computed(() => caps.value.map((c) => c.spoken).join(' '))
</script>

<template>
  <kbd class="inline-flex items-center gap-0.5 font-sans">
    <span class="sr-only">{{ spoken }}</span>
    <kbd
      v-for="(cap, i) in caps"
      :key="i"
      aria-hidden="true"
      class="inline-flex min-w-5 items-center justify-center rounded-sm border border-text-muted bg-surface px-1 font-mono text-xs text-text"
      >{{ cap.shown }}</kbd
    >
  </kbd>
</template>
