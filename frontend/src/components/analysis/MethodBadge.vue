<script setup>
// HTTP 메서드 배지. 개요 탭 API 목록과 실행 흐름 탭이 같은 색을 쓴다 (F-06, F-07).
// 메서드 색을 채운 바탕에 on-solid 글자로 그린다 (BaseBadge의 soft 톤보다 눈에 잘 띄게 하던 원래 모양 유지).
import { computed } from 'vue'

const props = defineProps({
  method: { type: String, required: true },
})

const METHOD_TONES = {
  GET: 'bg-info',
  POST: 'bg-success',
  PUT: 'bg-warning',
  PATCH: 'bg-warning',
  DELETE: 'bg-danger',
}

const toneClass = computed(() => METHOD_TONES[props.method] ?? 'bg-text-muted')
</script>

<template>
  <span
    class="inline-block min-w-[4.2em] whitespace-nowrap rounded-[8px] px-2 text-center text-sm font-bold text-on-solid"
    :class="toneClass"
    :data-method="method"
    >{{ method }}</span
  >
</template>
