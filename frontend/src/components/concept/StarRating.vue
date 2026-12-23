<script setup>
// 별점 (F-11). readonly면 ★/☆ 표시만, 아니면 별 버튼 5개로 1~5를 고른다 (v-model).
defineProps({
  modelValue: { type: Number, default: null },
  readonly: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue'])

const SCORES = [1, 2, 3, 4, 5]
</script>

<template>
  <span v-if="readonly" class="inline-flex text-text-muted" :aria-label="`별점 ${modelValue}점`">
    <span
      v-for="n in SCORES"
      :key="n"
      aria-hidden="true"
      :class="{ 'text-warning': n <= modelValue }"
      >{{ n <= modelValue ? '★' : '☆' }}</span
    >
  </span>
  <span v-else class="inline-flex text-text-muted" role="group" aria-label="별점 선택">
    <button
      v-for="n in SCORES"
      :key="n"
      type="button"
      class="min-h-11 min-w-11 cursor-pointer rounded-full transition-colors hover:bg-primary-soft border-0 bg-transparent p-0 text-lg leading-none focus-visible:outline-2 focus-visible:outline-primary"
      :class="{ 'text-warning': modelValue !== null && n <= modelValue }"
      :aria-label="`별점 ${n}점`"
      :aria-pressed="modelValue === n"
      :data-score="n"
      @click="emit('update:modelValue', n)"
    >
      {{ modelValue !== null && n <= modelValue ? '★' : '☆' }}
    </button>
  </span>
</template>
