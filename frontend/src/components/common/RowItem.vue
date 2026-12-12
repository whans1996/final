<script setup>
// 선으로 나눈 행 하나 (WP-12a AC1). <li> 안에 행 요소를 그린다: to면 RouterLink, as="button"이면 버튼, 그 밖에는 as 태그(기본 div).
// 상태 (확장 계획 2부 "공통 부품 상태"): 올림 bg-primary-soft, 누름 bg-border(위치·크기 그대로), :focus-visible만 2px 잉크 테두리,
// selected는 왼쪽 3px 잉크 줄 + 굵게 + 바탕 bg-primary-soft + aria-current, disabled는 글자 40% + disabledReason 한 줄(클릭·이동 안 함). 반경·그림자 없음
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

defineOptions({ inheritAttrs: false }) // href·aria-label·data-*는 li가 아니라 행 요소에 (PR 리뷰)

const props = defineProps({
  as: { type: String, default: 'div' },
  to: { type: [String, Object], default: null },
  selected: { type: Boolean, default: false },
  disabled: { type: Boolean, default: false },
  disabledReason: { type: String, default: '' },
})

const emit = defineEmits(['click'])

const interactive = computed(() => !props.disabled && (Boolean(props.to) || props.as === 'button'))
const tag = computed(() => {
  if (props.to && !props.disabled) return RouterLink
  if (props.to) return 'div' // 막힌 링크는 이동하지 않게 링크로 그리지 않는다
  return props.as
})

const classes = computed(() => [
  'flex w-full flex-col items-stretch gap-0.5 border-l-[3px] px-3 py-3 text-start text-text no-underline',
  props.selected ? 'border-l-text bg-primary-soft font-bold' : 'border-l-transparent',
  interactive.value &&
    'cursor-pointer hover:bg-primary-soft active:bg-border focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-text',
  props.disabled && 'cursor-not-allowed',
])

function onClick(event) {
  if (props.disabled) {
    event.preventDefault()
    return
  }
  emit('click', event)
}
</script>

<template>
  <li class="border-b border-border">
    <component
      :is="tag"
      v-bind="$attrs"
      data-row
      :to="to && !disabled ? to : undefined"
      :type="tag === 'button' ? 'button' : undefined"
      :disabled="tag === 'button' && disabled ? true : undefined"
      :aria-disabled="disabled ? 'true' : undefined"
      :aria-current="selected ? 'true' : undefined"
      :class="classes"
      @click="onClick"
    >
      <span data-row-content class="min-w-0" :class="{ 'opacity-40': disabled }"><slot /></span>
      <span v-if="disabled && disabledReason" data-disabled-reason class="text-sm text-text-muted">
        {{ disabledReason }}
      </span>
    </component>
  </li>
</template>
