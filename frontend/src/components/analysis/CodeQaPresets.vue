<script setup>
// "AI에게 묻기" 추천 질문 (WP-11 AC31, UX-17 AC36). 누르면 입력칸만 채운다(보내지 않음). 빈 화면과 대화 끝의 접힌 자리에서 함께 쓴다
defineProps({
  /** [{ key, text }] */
  items: { type: Array, required: true },
})
const emit = defineEmits(['pick'])
</script>

<template>
  <ul class="m-0 flex list-none flex-col gap-2 ps-0" aria-label="추천 질문">
    <li v-for="item in items" :key="item.key">
      <button
        type="button"
        class="min-h-12 w-full cursor-pointer rounded-sm border-2 border-border bg-bg px-4 py-2 text-start text-sm font-semibold text-text hover:bg-field focus-visible:outline-2 focus-visible:outline-primary"
        :data-preset="item.key"
        @click="emit('pick', item)"
      >
        {{ item.text }}
      </button>
    </li>
  </ul>
</template>
