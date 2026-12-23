<script setup>
// FR-1b AC18 3질문의 선택 카드 묶음 (UX-17: 흰 카드, 고른 카드는 잉크로 채운다).
// 안은 라디오라 Tab으로 들어와 화살표로 옮기며 고른다. 마우스·터치로 카드를 눌러 골랐을 때만 `pick`을 내보내
// 부모가 다음 질문으로 넘긴다 (화살표로 옮길 때마다 넘어가면 키보드로는 고를 수 없다).
const props = defineProps({
  modelValue: { type: [String, Boolean], default: null },
  /** [{ value, label, hint? }] */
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
      class="flex min-h-22 cursor-pointer flex-col justify-center gap-1 rounded-[22px] bg-field px-5 py-4 text-text ring-inset transition-colors duration-200 hover:ring-3 hover:ring-rail has-checked:bg-ink has-checked:text-bg has-checked:ring-0 has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
      :data-choice="String(opt.value)"
      @pointerdown="byPointer = true"
    >
      <span class="flex items-center gap-2">
        <input
          type="radio"
          class="size-5 shrink-0 accent-primary"
          :name="name"
          :value="String(opt.value)"
          :checked="modelValue === opt.value"
          :disabled="disabled"
          @click="choose(opt.value)"
        />
        <strong class="text-lg font-bold">{{ opt.label }}</strong>
      </span>
      <span v-if="opt.hint" class="ps-7 text-sm break-keep opacity-80">{{ opt.hint }}</span>
    </label>
  </div>
</template>
