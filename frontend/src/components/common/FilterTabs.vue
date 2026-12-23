<script setup>
// 목록 거르기 탭 (UC-9 U7). 탭마다 패널을 두지 않고 쿼리·보기만 바꾸는 탭이라 BaseTabs(Reka: 탭마다 패널, mousedown으로 바뀜)
// 대신 쓴다. 모양은 BaseTabs와 같은 v2 글자 탭이고, 키보드도 같다: ←→로 옆 탭, Home·End로 처음·끝 탭에 포커스를 옮기며 바로 고른다
// (roving tabindex: 고른 탭만 Tab으로 들어간다). 탭 이름 칸은 #item="{ item }" 슬롯(개수 배지 등), item.attrs는 탭 버튼에 붙는다.
import { ref } from 'vue'

const props = defineProps({
  items: { type: Array, required: true }, // [{ value, label, attrs? }]
  modelValue: { type: String, required: true },
  label: { type: String, required: true }, // tablist의 aria-label
})
const emit = defineEmits(['update:modelValue'])

const buttons = ref([])

function select(value) {
  if (value !== props.modelValue) emit('update:modelValue', value)
}

function onKeydown(event, index) {
  const last = props.items.length - 1
  const next = {
    ArrowRight: index === last ? 0 : index + 1,
    ArrowLeft: index === 0 ? last : index - 1,
    Home: 0,
    End: last,
  }[event.key]
  if (next === undefined) return
  event.preventDefault()
  buttons.value[next]?.focus()
  select(props.items[next].value)
}
</script>

<template>
  <div
    class="flex w-max max-w-full gap-0.5 overflow-x-auto overflow-y-hidden rounded-full bg-field p-1 [scrollbar-width:none]"
    role="tablist"
    :aria-label="label"
  >
    <button
      v-for="(item, index) in items"
      :key="item.value"
      :ref="(el) => (buttons[index] = el)"
      type="button"
      role="tab"
      v-bind="item.attrs"
      :aria-selected="modelValue === item.value ? 'true' : 'false'"
      :tabindex="modelValue === item.value ? 0 : -1"
      class="inline-flex min-h-11 shrink-0 cursor-pointer items-center gap-1 rounded-full border-0 bg-transparent px-4 text-sm font-semibold whitespace-nowrap text-text transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-selected:bg-ink aria-selected:text-bg sm:px-5"
      @click="select(item.value)"
      @keydown="onKeydown($event, index)"
    >
      <slot name="item" :item="item">{{ item.label }}</slot>
    </button>
  </div>
</template>
