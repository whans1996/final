<script setup>
// 헤더의 찾기 단추 (WP-12b AC9, UX-17). 명령창을 연다: 화면 이동과 카드·글·내 분석 검색을 한곳에서 한다
import { Search } from 'lucide-vue-next'
import { openPalette } from '@/composables/useShellDialogs'
</script>

<template>
  <button
    type="button"
    data-action="open-palette"
    aria-haspopup="dialog"
    aria-label="찾기 (Ctrl K)"
    title="찾기 (Ctrl K)"
    class="grid size-11 shrink-0 place-items-center rounded-full bg-field text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
    @click="openPalette"
  >
    <Search class="size-5" :stroke-width="2.4" aria-hidden="true" />
  </button>
</template>
