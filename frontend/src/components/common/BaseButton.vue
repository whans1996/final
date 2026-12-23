<script setup>
// 공통 버튼 (F-29a AC7). to를 주면 RouterLink로 그린다. loading·disabled면 click을 내보내지 않는다.
// loading은 스피너 없이 글자만 loadingLabel로 바꾼다 (WP-12a AC19): 원래 글자는 invisible로 자리를 지키고 grid 같은 칸에 겹쳐 그려
// 폭은 둘 중 긴 쪽이다 (짧은 "삭제"가 "처리 중…"으로 바뀌어도 넘치지 않음, PR 리뷰).
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps({
  variant: {
    type: String,
    default: 'primary',
    validator: (v) => ['primary', 'secondary', 'ghost', 'danger', 'danger-outline'].includes(v),
  },
  size: { type: String, default: 'md', validator: (v) => ['sm', 'md'].includes(v) },
  type: { type: String, default: 'button' },
  loading: { type: Boolean, default: false },
  loadingLabel: { type: String, default: '처리 중…' },
  disabled: { type: Boolean, default: false },
  to: { type: [String, Object], default: null },
})

const emit = defineEmits(['click'])

// UX-18: 아래가 두꺼운 눌리는 버튼(way.css .press). 주 버튼은 주황 + 잉크 글자(지금 할 일 하나), 보조는 흰 바탕 + 테두리.
// 두께 색은 --edge, 테두리 색은 --line. ghost는 누르는 두께가 없는 파란 글자다
const VARIANTS = {
  primary: 'press bg-way text-on-way hover:bg-way-pressed [--edge:var(--vn-way-edge)]',
  secondary:
    'press bg-surface text-text hover:bg-code-bg [--edge:var(--vn-edge)] [--line:var(--vn-edge)]',
  ghost: 'bg-transparent text-primary hover:bg-primary-soft',
  danger: 'press bg-danger text-on-solid hover:bg-danger/90 [--edge:var(--vn-danger-edge)]',
  // UX-1 (AU-1 AC54·AC63): 되돌릴 수 없지만 자주 누르지 않는 동작(관리자 삭제·팀 떠나기)은 빨간 글자·연한 바탕. 꽉 찬 빨강은 확인 창의 마지막 버튼에만
  'danger-outline':
    'press bg-danger-soft text-danger hover:bg-danger/20 [--edge:var(--vn-edge)] [--line:transparent]',
}

// UC-9 U8·UX-17: 누르는 높이는 어디서나 44px 이상
// UX-12: 높이는 최소값만 둔다. 고정 높이(h-12)면 긴 글(예: "퀴즈 이어서 풀기 · 긴 저장소 이름")이 두 줄이 될 때
// 글자가 버튼 밖으로 넘쳐 아래 버튼과 겹쳤다(375px 복습 빈 화면). 한 줄 버튼의 높이는 그대로다.
const SIZES = {
  sm: 'min-h-11 px-4.5 py-1.5 text-sm',
  md: 'min-h-13 px-6 py-2 text-base',
}

const classes = computed(() => [
  'inline-flex items-center justify-center gap-2 rounded-sm border-0 text-center leading-snug font-bold no-underline',
  'cursor-pointer focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary',
  'disabled:cursor-not-allowed',
  // UX-1 (AU-1 AC63): 입력 전이라 꺼진 주 버튼은 흐린 파랑 대신 회색 (눌러도 되는 버튼처럼 보였다). 처리 중(loading)은 그대로 흐리게
  props.variant === 'primary' && props.disabled && !props.loading
    ? 'disabled:bg-border disabled:text-text-muted disabled:[--edge:var(--vn-card-line)]'
    : 'disabled:opacity-50',
  VARIANTS[props.variant],
  SIZES[props.size],
])

function onClick(event) {
  if (props.disabled || props.loading) return
  emit('click', event)
}
</script>

<template>
  <!-- disabled·loading이면 to가 있어도 버튼으로 그린다 (RouterLink는 클릭을 막아도 이동한다) -->
  <RouterLink
    v-if="to && !disabled && !loading"
    :to="to"
    :class="classes"
    :data-variant="variant"
    :data-size="size"
    @click="onClick"
  >
    <slot />
  </RouterLink>
  <button
    v-else
    :type="type"
    :class="classes"
    :disabled="disabled || loading"
    :aria-busy="loading ? 'true' : undefined"
    :data-variant="variant"
    :data-size="size"
    @click="onClick"
  >
    <span class="grid">
      <span
        data-content
        class="inline-flex items-center justify-center gap-2 [grid-area:1/1]"
        :class="{ invisible: loading }"
      >
        <slot />
      </span>
      <span
        v-if="loading"
        data-loading-label
        class="flex items-center justify-center whitespace-nowrap [grid-area:1/1]"
      >
        {{ loadingLabel }}
      </span>
    </span>
  </button>
</template>
