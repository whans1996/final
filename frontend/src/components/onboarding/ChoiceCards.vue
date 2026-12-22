<script setup>
// FR-1b AC18 3질문의 선택 카드 묶음 (모양은 docs/specs/FR-1-ui.md 5.2절: 파스텔 바탕 큰 카드, 고른 카드는 잉크 테두리 + 밀린 그림자).
// 안은 라디오라 Tab으로 들어와 화살표로 옮기며 고른다. 마우스·터치로 카드를 눌러 골랐을 때만 `pick`을 내보내
// 부모가 다음 질문으로 넘긴다 (화살표로 옮길 때마다 넘어가면 키보드로는 고를 수 없다).
const props = defineProps({
  modelValue: { type: [String, Boolean], default: null },
  /** [{ value, label, hint?, tone? }] tone은 파스텔 바탕 (lav·peach·mint·sky·pink·yel) */
  options: { type: Array, required: true },
  /** 라디오 그룹 이름 */
  name: { type: String, required: true },
  /** 묶음 이름으로 읽을 요소의 id (질문 제목) */
  labelledby: { type: String, required: true },
  /** 640px 이상에서 두 칸으로 */
  twoColumns: { type: Boolean, default: false },
  disabled: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue', 'pick'])

// 클래스 이름을 통째로 써야 Tailwind가 만든다
const TONES = {
  lav: 'bg-lav',
  peach: 'bg-peach',
  mint: 'bg-mint',
  sky: 'bg-sky',
  pink: 'bg-pink',
  yel: 'bg-yel',
}

let byPointer = false

function choose(value) {
  if (props.disabled) return
  emit('update:modelValue', value)
  if (byPointer) emit('pick', value)
  byPointer = false
}
</script>

<template>
  <div
    role="radiogroup"
    :aria-labelledby="labelledby"
    class="grid gap-3"
    :class="twoColumns ? 'sm:grid-cols-2' : ''"
    @keydown="byPointer = false"
  >
    <label
      v-for="opt in options"
      :key="String(opt.value)"
      class="flex min-h-24 cursor-pointer flex-col justify-center gap-1 rounded-md border-[1.5px] border-ink px-5 py-4 text-on-yel has-checked:border-2 has-checked:shadow-sticker has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
      :class="TONES[opt.tone] ?? TONES.yel"
      :data-choice="String(opt.value)"
      @pointerdown="byPointer = true"
    >
      <span class="flex items-center gap-2">
        <input
          type="radio"
          class="size-5 shrink-0 accent-on-yel"
          :name="name"
          :value="String(opt.value)"
          :checked="modelValue === opt.value"
          :disabled="disabled"
          @click="choose(opt.value)"
        />
        <strong class="text-base font-semibold">{{ opt.label }}</strong>
      </span>
      <span v-if="opt.hint" class="ps-7 text-sm">{{ opt.hint }}</span>
    </label>
  </div>
</template>
