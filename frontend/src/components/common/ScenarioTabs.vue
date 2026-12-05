<script setup>
// 시나리오 목록 (WP-12a AC5). 세로 listbox: ↑↓·Home·End는 포커스만 옮기고 Enter·Space·클릭으로 고른다.
// 지금 것은 왼쪽 3px 잉크 세로줄 + 굵게 + 바탕 bg-primary-soft + aria-selected (확장 계획 2부 "선택·지금"). meta(예: "파일 4")는 고정폭 흐린 글자. 지금 것만 Tab으로 들어간다
import { computed, useTemplateRef } from 'vue'

const props = defineProps({
  items: { type: Array, required: true }, // [{ value, label, meta? }]
  label: { type: String, default: '시나리오' },
})

const model = defineModel({ type: String, required: true })
const list = useTemplateRef('list')
const selectedIndex = computed(() => props.items.findIndex((it) => it.value === model.value))

function focusAt(i) {
  const last = props.items.length - 1
  // v-for template ref 배열은 순서를 보장하지 않아 DOM 순서로 찾는다 (PR 리뷰)
  list.value?.querySelectorAll('[role="option"]')[Math.min(Math.max(i, 0), last)]?.focus()
}

function onKeydown(event, i) {
  const keys = {
    ArrowDown: () => focusAt(i + 1),
    ArrowUp: () => focusAt(i - 1),
    Home: () => focusAt(0),
    End: () => focusAt(props.items.length - 1),
    Enter: () => (model.value = props.items[i].value),
    ' ': () => (model.value = props.items[i].value),
  }
  if (!keys[event.key]) return
  event.preventDefault()
  keys[event.key]()
}
</script>

<template>
  <ul
    ref="list"
    role="listbox"
    aria-orientation="vertical"
    :aria-label="label"
    class="m-0 flex list-none flex-col p-0"
  >
    <li
      v-for="(item, i) in items"
      :key="item.value"
      role="option"
      :aria-selected="String(item.value === model)"
      :tabindex="i === (selectedIndex < 0 ? 0 : selectedIndex) ? 0 : -1"
      class="flex cursor-pointer items-baseline justify-between gap-3 border-l-[3px] px-3 py-2 text-text hover:bg-primary-soft active:bg-border focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-text"
      :class="
        item.value === model ? 'border-l-text bg-primary-soft font-bold' : 'border-l-transparent'
      "
      @click="model = item.value"
      @keydown="onKeydown($event, i)"
    >
      <span class="min-w-0 truncate">{{ item.label }}</span>
      <span
        v-if="item.meta"
        data-meta
        class="shrink-0 font-mono text-xs font-normal text-text-muted"
        >{{ item.meta }}</span
      >
    </li>
  </ul>
</template>
