<script setup>
// 펼침 (WP-12a AC11, Reka Collapsible). 버튼을 누르면 바로 아래에 내용이 펼쳐진다 (페이지 이동·덮개 없음).
// 버튼은 aria-expanded(Reka)와 ▸/▾ 모양으로 상태를 알린다. v-model:open
import { CollapsibleContent, CollapsibleRoot, CollapsibleTrigger } from 'reka-ui'

defineProps({
  label: { type: String, required: true },
})

const open = defineModel('open', { type: Boolean, default: false })
</script>

<template>
  <CollapsibleRoot v-model:open="open" class="flex flex-col">
    <CollapsibleTrigger
      class="inline-flex items-center gap-1.5 self-start py-1 text-sm font-semibold text-text hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-text"
    >
      <span data-caret aria-hidden="true" class="font-mono">{{ open ? '▾' : '▸' }}</span>
      {{ label }}
    </CollapsibleTrigger>
    <CollapsibleContent class="pt-2 ps-5">
      <slot />
    </CollapsibleContent>
  </CollapsibleRoot>
</template>
