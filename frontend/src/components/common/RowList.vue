<script setup>
// 선으로 나눈 행 목록 (WP-12a AC1·AC2). 행은 RowItem. 상자·카드 대신 1px 선으로만 나눈다 (확장 계획 2부 원칙).
// 상태 우선순위 loading > error > empty, 그 밖에는 기본 슬롯. 모두 한 줄이다 (스피너·깜빡이 없음, U13 모양)
defineProps({
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  empty: { type: Boolean, default: false },
  emptyMessage: { type: String, default: '아직 내용이 없어요' },
  // UX-9: 화면 본문에 바로 놓인 목록은 흰 판 안에 넣어 바탕과 구분한다. 카드·패널 안 목록은 그대로(틀 없음)
  framed: { type: Boolean, default: false },
})

const FRAME = 'rounded-md bg-surface'

const emit = defineEmits(['retry'])
</script>

<template>
  <p
    v-if="loading"
    role="status"
    class="m-0 py-3 text-text-muted"
    :class="framed && [FRAME, 'px-4']"
  >
    불러오는 중
  </p>
  <div
    v-else-if="error"
    role="alert"
    class="flex flex-wrap items-center gap-3 py-3"
    :class="framed && [FRAME, 'px-4']"
  >
    <p class="m-0 text-danger">{{ error }}</p>
    <button
      type="button"
      class="press min-h-11 cursor-pointer rounded-sm border-0 bg-bg px-5 text-sm font-bold text-text [--edge:var(--vn-card-line)] [--line:var(--vn-card-line)] hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      @click="emit('retry')"
    >
      다시 시도
    </button>
  </div>
  <p
    v-else-if="empty"
    data-empty
    class="m-0 py-3 text-text-muted"
    :class="framed && [FRAME, 'px-4']"
  >
    {{ emptyMessage }}
  </p>
  <ul
    v-else
    class="m-0 list-none p-0"
    :class="framed && [FRAME, 'overflow-hidden [&>li:last-child]:border-b-0']"
    :data-framed="framed ? '' : undefined"
  >
    <slot />
  </ul>
</template>
