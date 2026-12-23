<script setup>
// 로딩·에러·빈 상태를 한곳에서 그린다 (F-29a AC9). 우선순위 loading > error > empty, 그 밖에는 기본 슬롯.
// error는 사용자에게 보일 문구(errorMessage(e))를 준다.
import EmptyState from './EmptyState.vue'

defineProps({
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  empty: { type: Boolean, default: false },
  emptyMessage: { type: String, default: '아직 내용이 없어요.' },
})

const emit = defineEmits(['retry'])
</script>

<template>
  <template v-if="loading">
    <slot name="skeleton">
      <!-- 스피너·깜빡이 없이 한 줄 (WP-12a AC19) -->
      <p role="status" class="py-8 text-center text-text-muted">불러오는 중…</p>
    </slot>
  </template>
  <div
    v-else-if="error"
    role="alert"
    class="mt-6 flex flex-col items-center gap-3 rounded-md bg-danger-soft px-4 py-6 text-center text-danger"
  >
    <p>{{ error }}</p>
    <button
      type="button"
      class="press min-h-11 cursor-pointer rounded-sm border-0 bg-bg px-5 text-sm font-bold text-text [--edge:var(--vn-card-line)] [--line:var(--vn-card-line)] hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      @click="emit('retry')"
    >
      다시 시도
    </button>
  </div>
  <EmptyState v-else-if="empty" :message="emptyMessage">
    <template v-if="$slots['empty-action']" #action>
      <slot name="empty-action" />
    </template>
  </EmptyState>
  <slot v-else />
</template>
