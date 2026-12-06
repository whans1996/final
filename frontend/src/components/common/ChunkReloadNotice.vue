<script setup>
// 새 버전 조각을 거듭 못 받았을 때의 한 줄 안내 (WP-12b AC16, router/navigation.js). App.vue가 셸 밖에 한 번 마운트한다
import { chunkReloadFailed } from '@/router/navigation'

defineProps({
  reload: { type: Function, default: () => window.location.reload() },
})
</script>

<template>
  <div
    v-if="chunkReloadFailed"
    role="alert"
    class="fixed inset-x-0 bottom-0 z-50 flex flex-wrap items-center justify-center gap-3 border-t border-border bg-surface px-4 py-3"
  >
    <p class="m-0 text-sm text-text">새 버전을 불러오지 못했어요. 새로고침해 주세요</p>
    <button
      type="button"
      class="h-8 rounded-sm border border-border bg-surface px-3 text-sm font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
      @click="reload()"
    >
      새로고침
    </button>
  </div>
</template>
