<script setup>
// 시안의 알약 묶음 선택
defineProps({
  options: { type: Array, required: true }, // [값, 이름]
  modelValue: { type: [String, Number], default: '' },
  label: { type: String, required: true },
  back: { type: String, default: '#fff' },
})
defineEmits(['update:modelValue'])
</script>

<template>
  <div
    role="group"
    :aria-label="label"
    :style="`display:inline-flex;gap:4px;background:${back};border-radius:26px;padding:4px;width:fit-content;max-width:100%;overflow-x:auto;flex:none`"
  >
    <button
      v-for="[value, name] in options"
      :key="value"
      type="button"
      :aria-pressed="modelValue === value"
      :style="`border:0;border-radius:22px;min-height:44px;padding:0 18px;font-weight:700;white-space:nowrap;background:${modelValue === value ? '#10262E' : 'transparent'};color:${modelValue === value ? '#fff' : '#10262E'}`"
      @click="$emit('update:modelValue', value)"
    >
      {{ name }}
    </button>
  </div>
</template>
