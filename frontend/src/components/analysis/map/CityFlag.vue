<script setup>
// 파일을 다 읽은 건물에 서는 깃발 (UX-18 AC11). 뜻은 건물 이름(aria-label)과 "다 읽음" 글자가 말하므로 장식이다.
defineProps({ height: { type: String, default: '2.75rem' } })
</script>

<template>
  <svg
    class="way-pop block w-auto shrink-0"
    :style="{ height }"
    viewBox="0 0 36 44"
    aria-hidden="true"
    data-way="flag"
  >
    <path d="M5 3v39" class="stroke-(--road)" stroke-width="4" stroke-linecap="round" />
    <path d="M7 4h27l-6 10 6 10H7z" class="fill-(--flag)" />
    <path
      d="M17.500 8v7.500"
      class="stroke-(--buddy-white)"
      stroke-width="3.600"
      stroke-linecap="round"
    />
    <circle cx="17.500" cy="20" r="2" class="fill-(--buddy-white)" />
  </svg>
</template>
