<script setup>
// 만든 수준에 빠진 설명 단위(파일·흐름·개요) 안내 (WP-6 AC14). "원래 수준으로 보기"는 주소의 level만 지우고 보던 탭·파일은 그대로 둔다.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'

const route = useRoute()
const originalLink = computed(() => {
  const query = { ...route.query }
  delete query.level
  return { query }
})
</script>

<template>
  <p
    class="m-0 rounded-sm bg-surface-2 px-4 py-3 text-sm text-text-muted"
    data-message="level-missing"
  >
    이 수준 설명이 없어요 ·
    <RouterLink :to="originalLink" data-action="level-original">원래 수준으로 보기</RouterLink>
  </p>
</template>
