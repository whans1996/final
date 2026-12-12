<script setup>
// 복습 평가 4버튼 (WP-7 AC10·AC11). 버튼마다 다음 복습 날짜를 보인다. hotkeys면 1~4 키로 누른다 (label "복습 평가").
import { useHotkeys } from '@/composables/useHotkeys'
import { GRADES, monthDayLabel } from '@/utils/reviewGrade'

const props = defineProps({
  /** 평가별 다음 날짜 { AGAIN: 'YYYY-MM-DD', ... } */
  dates: { type: Object, default: () => ({}) },
  disabled: { type: Boolean, default: false },
  /** 1~4 단축키를 등록할지 (오늘 복습 화면만) */
  hotkeys: { type: Boolean, default: false },
  /** 내 말로 설명하기가 제안한 평가 (WP-7 AC32). 그 버튼만 강조하고 누르지는 않는다 */
  suggested: { type: String, default: null },
})

const emit = defineEmits(['grade'])

function press(value) {
  if (!props.disabled) emit('grade', value)
}

if (props.hotkeys) {
  // 키를 누르고 있으면 오는 자동 반복은 무시한다. 다음 카드들이 보지도 않고 같은 평가로 저장되지 않게 (Codex 리뷰)
  const onKey = (value) => (event) => {
    if (!event?.repeat) press(value)
  }
  useHotkeys(Object.fromEntries(GRADES.map((g) => [g.key, onKey(g.value)])), {
    label: '복습 평가',
  })
}
</script>

<template>
  <div role="group" aria-label="복습 평가" class="grid grid-cols-2 gap-2 sm:grid-cols-4">
    <button
      v-for="g in GRADES"
      :key="g.value"
      type="button"
      class="flex min-h-11 flex-col items-center justify-center rounded-sm border bg-surface px-2 py-1 text-sm hover:bg-bg disabled:opacity-50"
      :class="suggested === g.value ? 'border-2 border-primary' : 'border-border'"
      :disabled="disabled"
      :data-grade="g.value"
      :data-suggested="suggested === g.value || undefined"
      :aria-keyshortcuts="hotkeys ? g.key : undefined"
      @click="press(g.value)"
    >
      <span class="font-semibold text-text">
        <span v-if="hotkeys" class="mr-1 text-text-muted" aria-hidden="true">{{ g.key }}</span>{{
          g.label
        }}
      </span>
      <span v-if="suggested === g.value" class="text-xs font-semibold text-primary">제안</span>
      <span v-if="dates[g.value]" class="text-xs text-text-muted">{{
        monthDayLabel(dates[g.value])
      }}</span>
    </button>
  </div>
</template>
