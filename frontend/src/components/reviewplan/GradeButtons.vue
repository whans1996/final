<script>
// UX-7 AC61: 입문 사용자의 두 버튼. 같은 평가 API 값(AGAIN·GOOD)을 쓰고 단축키는 1·2다
export const SIMPLE_GRADES = [
  { value: 'AGAIN', label: '다시 볼래요', key: '1' },
  { value: 'GOOD', label: '알겠어요', key: '2' },
]
</script>

<script setup>
// 복습 평가 4버튼 (WP-7 AC10·AC11). 버튼마다 다음 복습 날짜를 보인다. hotkeys면 1~4 키로 누른다 (label "복습 평가").
// NU-1f AC-F2: 1~4는 입력창(useHotkeys가 거른다)·버튼·링크·탭 등 누르는 요소(useHotkeys isActivatable)에 포커스가 있으면 받지 않는다. 오늘 복습은 답을 펼치거나
// 평가한 뒤 포커스를 카드 영역으로 옮기므로 키가 이어서 듣는다. 모양은 시안 Q-Learn q-grades(4칸, 키 힌트, 다음 날짜).
import { isActivatable, useHotkeys } from '@/composables/useHotkeys'
import { computed } from 'vue'
import { GRADES, monthDayLabel } from '@/utils/reviewGrade'

const props = defineProps({
  /** 평가별 다음 날짜 { AGAIN: 'YYYY-MM-DD', ... } */
  dates: { type: Object, default: () => ({}) },
  disabled: { type: Boolean, default: false },
  /** 1~4 단축키를 등록할지 (오늘 복습 화면만) */
  hotkeys: { type: Boolean, default: false },
  /** 내 말로 설명하기가 제안한 평가 (WP-7 AC32). 그 버튼만 강조하고 누르지는 않는다 */
  suggested: { type: String, default: null },
  /** 두 버튼만 보인다 (UX-7 AC61, 입문 사용자의 오늘 복습) */
  simple: { type: Boolean, default: false },
})

const grades = computed(() => (props.simple ? SIMPLE_GRADES : GRADES))
/** 두 버튼이면 제안 HARD는 "다시 볼래요", EASY는 "알겠어요"에 붙인다 */
const shownSuggested = computed(() => {
  if (!props.simple || !props.suggested) return props.suggested
  return props.suggested === 'HARD' || props.suggested === 'AGAIN' ? 'AGAIN' : 'GOOD'
})

const emit = defineEmits(['grade'])

function press(value) {
  if (!props.disabled) emit('grade', value)
}

if (props.hotkeys) {
  // 키를 누르고 있으면 오는 자동 반복은 무시한다. 다음 카드들이 보지도 않고 같은 평가로 저장되지 않게 (Codex 리뷰)
  // 키는 누를 때의 버튼 묶음으로 찾는다 (두 버튼이면 3·4는 아무것도 하지 않는다)
  const onKey = (key) => (event) => {
    if (event?.repeat) return
    if (isActivatable(event?.target)) return
    const g = grades.value.find((item) => item.key === key)
    if (g) press(g.value)
  }
  useHotkeys(Object.fromEntries(GRADES.map((g) => [g.key, onKey(g.key)])), {
    label: '복습 평가',
  })
}
</script>

<template>
  <div
    role="group"
    aria-label="복습 평가"
    class="grid grid-cols-2 gap-2.5"
    :class="simple ? '' : 'sm:grid-cols-4'"
  >
    <button
      v-for="g in grades"
      :key="g.value"
      type="button"
      class="flex min-h-16 flex-col items-center justify-center gap-0.5 rounded-sm bg-surface px-2 py-1.5 transition-colors hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:opacity-50"
      :class="
        shownSuggested === g.value ? 'border-3 border-primary' : 'border-3 border-transparent'
      "
      :disabled="disabled"
      :data-grade="g.value"
      :data-suggested="shownSuggested === g.value || undefined"
      :aria-keyshortcuts="hotkeys ? g.key : undefined"
      @click="press(g.value)"
    >
      <span class="text-base font-bold text-text">
        <span v-if="hotkeys" class="mr-1.5 font-mono text-xs text-text-muted" aria-hidden="true">{{
          g.key
        }}</span>{{ g.label }}
      </span>
      <span v-if="shownSuggested === g.value" class="text-xs font-semibold text-primary">제안</span>
      <span v-if="dates[g.value]" class="text-sm text-text-muted">{{
        monthDayLabel(dates[g.value])
      }}</span>
    </button>
  </div>
</template>
