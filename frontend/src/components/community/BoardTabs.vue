<script setup>
// SC-14 게시판 거르기 (F-17 AC13). 전체('') + 게시판 3종을 칩 필터로 그린다 (UX-1, AU-1 AC54).
// 예전에는 글자 탭(BaseTabs)이라 묶음 탭 줄(글·공개 분석·소식·챌린지) 아래에 탭 줄이 두 겹이었다. 게시판은 목록을 거르는 값이라
// 켜짐·꺼짐 버튼(aria-pressed) 묶음으로 두고, 누르면 change로 게시판 값('' = 전체)을 내보내 목록 쿼리(?boardType=)를 바꾼다.
// 글 목록은 기본 슬롯으로 받아 칩 줄 아래에 둔다.
import { BOARD_TYPES } from './boardTypes'

const props = defineProps({
  modelValue: { type: String, default: '' },
})

const emit = defineEmits(['change'])

const chips = [{ value: '', label: '전체' }, ...BOARD_TYPES].map(({ value, label }) => ({
  value,
  label,
  board: value || 'ALL',
}))

function pick(value) {
  if (value !== props.modelValue) emit('change', value)
}
</script>

<template>
  <div>
    <div role="group" aria-label="게시판" class="mt-2 mb-4 flex flex-wrap gap-2">
      <button
        v-for="chip in chips"
        :key="chip.board"
        type="button"
        :data-board="chip.board"
        :aria-pressed="modelValue === chip.value ? 'true' : 'false'"
        class="inline-flex h-9 items-center rounded-full border-[1.5px] px-4 text-sm font-semibold focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
        :class="
          modelValue === chip.value
            ? 'border-text bg-text text-bg'
            : 'border-border-input bg-surface text-text-muted hover:bg-primary-soft hover:text-text'
        "
        @click="pick(chip.value)"
      >
        {{ chip.label }}
      </button>
    </div>
    <slot />
  </div>
</template>
