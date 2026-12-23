<script setup>
// 카드 틀 (F-29a AC10). interactive는 안에 링크·버튼이 있는 카드에 쓴다 (hover·키보드 포커스 고리). UX-17: 테두리·그림자 없이 흰 판.
defineProps({
  as: { type: String, default: 'div' },
  interactive: { type: Boolean, default: false },
})
</script>

<template>
  <component
    :is="as"
    class="flex flex-col gap-3 rounded-md bg-surface p-5 sm:p-7"
    :class="
      interactive && [
        'transition-shadow hover:ring-2 hover:ring-rail',
        'focus-within:ring-2 focus-within:ring-primary focus-within:ring-offset-2 focus-within:ring-offset-bg',
      ]
    "
  >
    <header v-if="$slots.header"><slot name="header" /></header>
    <slot />
    <footer v-if="$slots.footer"><slot name="footer" /></footer>
  </component>
</template>
