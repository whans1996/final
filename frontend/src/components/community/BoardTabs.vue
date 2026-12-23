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
  <div class="flex min-w-0 flex-col gap-4 sm:gap-5">
    <div class="flex flex-wrap items-center gap-3">
      <div
        role="group"
        aria-label="게시판"
        class="flex w-max max-w-full gap-0.5 overflow-x-auto rounded-full bg-field p-1 [scrollbar-width:none]"
      >
        <button
          v-for="chip in chips"
          :key="chip.board"
          type="button"
          :data-board="chip.board"
          :aria-pressed="modelValue === chip.value ? 'true' : 'false'"
          class="min-h-11 shrink-0 cursor-pointer rounded-full border-0 px-4 text-sm font-semibold transition-colors focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary sm:px-5"
          :class="
            modelValue === chip.value
              ? 'bg-ink text-bg'
              : 'bg-transparent text-text hover:bg-primary-soft'
          "
          @click="pick(chip.value)"
        >
          {{ chip.label }}
        </button>
      </div>
      <!-- 같은 줄에 찾기 칸과 글쓰기 (UX-17 시안 Explore) -->
      <slot name="controls" />
    </div>
    <slot />
  </div>
</template>
