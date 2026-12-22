<script setup>
// 고르기 상자: 브라우저 기본 select 대신 화살표를 글 옆에 두고, 목록은 상자 아래에 펼친다.
import { computed } from 'vue'
import {
  SelectContent,
  SelectItem,
  SelectItemText,
  SelectPortal,
  SelectRoot,
  SelectTrigger,
  SelectViewport,
} from 'reka-ui'

// id·style은 누르는 상자에 붙인다 (label for와 화면별 바탕색)
defineOptions({ inheritAttrs: false })

const props = defineProps({
  modelValue: { type: [String, Number], default: '' },
  options: { type: Array, required: true }, // [{ value, label }]
  placeholder: { type: String, default: '고르기' },
  disabled: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue'])

// reka는 빈 문자열 값을 받지 않아 목록 순번으로 주고받는다
const index = computed({
  get() {
    const found = props.options.findIndex((o) => o.value === props.modelValue)
    return found < 0 ? undefined : String(found)
  },
  set(i) {
    emit('update:modelValue', props.options[Number(i)].value)
  },
})
const current = computed(() => props.options[Number(index.value)]?.label ?? props.placeholder)
</script>

<template>
  <SelectRoot v-model="index" :disabled="disabled">
    <SelectTrigger v-bind="$attrs" class="sel dc-sel">
      <span class="dc-sel-text">{{ current }}</span>
      <svg
        aria-hidden="true"
        width="18"
        height="18"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="3"
        stroke-linecap="round"
        stroke-linejoin="round"
      >
        <path d="M6 9l6 6 6-6" />
      </svg>
    </SelectTrigger>
    <SelectPortal>
      <SelectContent class="wc dc-pop" position="popper" :side-offset="8">
        <SelectViewport>
          <SelectItem
            v-for="(o, i) in options"
            :key="o.value"
            :value="String(i)"
            :data-option-value="o.value"
            class="dc-opt"
          >
            <SelectItemText>{{ o.label }}</SelectItemText>
          </SelectItem>
        </SelectViewport>
      </SelectContent>
    </SelectPortal>
  </SelectRoot>
</template>
