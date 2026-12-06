<script setup>
// 선으로 나눈 행 목록 (WP-12a AC1·AC2). 행은 RowItem. 상자·카드 대신 1px 선으로만 나눈다 (확장 계획 2부 원칙).
// 상태 우선순위 loading > error > empty, 그 밖에는 기본 슬롯. 모두 한 줄이다 (스피너·깜빡이 없음, U13 모양)
defineProps({
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  empty: { type: Boolean, default: false },
  emptyMessage: { type: String, default: '아직 내용이 없어요' },
})

const emit = defineEmits(['retry'])
</script>

<template>
  <p v-if="loading" role="status" class="m-0 py-3 text-text-muted">불러오는 중</p>
  <div v-else-if="error" role="alert" class="flex flex-wrap items-center gap-3 py-3">
    <p class="m-0 text-danger">{{ error }}</p>
    <button
      type="button"
      class="h-8 rounded-sm border border-border bg-surface px-3 text-sm font-semibold text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-text"
      @click="emit('retry')"
    >
      다시 시도
    </button>
  </div>
  <p v-else-if="empty" data-empty class="m-0 py-3 text-text-muted">{{ emptyMessage }}</p>
  <ul v-else class="m-0 list-none p-0">
    <slot />
  </ul>
</template>
