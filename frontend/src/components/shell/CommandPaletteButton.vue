<script setup>
// 헤더의 명령창 버튼 (WP-12b AC9). 640px 이상에서만 보이고, 키캡(⌘K / Ctrl K)으로 단축키를 알린다
import { Search } from 'lucide-vue-next'
import BaseKbd from '@/components/common/BaseKbd.vue'
import { openPalette } from '@/composables/useShellDialogs'
</script>

<template>
  <button
    type="button"
    data-action="open-palette"
    aria-haspopup="dialog"
    class="hidden h-9 shrink-0 items-center gap-2 rounded-sm border border-border bg-surface px-2.5 text-sm text-text-muted hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-text sm:inline-flex"
    @click="openPalette"
  >
    <Search class="size-4" aria-hidden="true" />
    <span>이동</span>
    <BaseKbd :keys="['Mod', 'K']" />
  </button>
</template>
