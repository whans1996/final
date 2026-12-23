<script setup>
// FR-1b AC18 3질문의 선택 카드 묶음 (UX-18 시안 welcome: 눌리는 큰 칸, 고른 칸은 주황 테두리).
// 안은 라디오라 Tab으로 들어와 화살표로 옮기며 고른다. 마우스·터치로 카드를 눌러 골랐을 때만 `pick`을 내보내
// 부모가 다음 질문으로 넘긴다 (화살표로 옮길 때마다 넘어가면 키보드로는 고를 수 없다).
const props = defineProps({
  modelValue: { type: [String, Boolean], default: null },
  /** [{ value, label, hint?, icon? }] */
  options: { type: Array, required: true },
  /** 라디오 그룹 이름 */
  name: { type: String, required: true },
  /** 묶음 이름으로 읽을 요소의 id (질문 제목) */
  labelledby: { type: String, required: true },
  /** 640px 이상에서 나란히 둘 칸 수 (1~3) */
  columns: { type: Number, default: 1 },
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
    :class="{ 'sm:grid-cols-2': columns === 2, 'sm:grid-cols-3': columns === 3 }"
    @keydown="byPointer = false"
  >
    <label
      v-for="opt in options"
      :key="String(opt.value)"
      class="press relative flex min-h-18 cursor-pointer items-center gap-3 rounded-md bg-bg px-4.5 py-3.5 text-text [--edge:var(--vn-card-line)] [--line:var(--vn-card-line)] hover:bg-code-bg has-checked:bg-way-soft has-checked:[--edge:var(--vn-way)] has-checked:[--line:var(--vn-way)] has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary"
      :class="columns > 1 ? 'sm:min-h-32 sm:flex-col sm:gap-2 sm:pt-5 sm:text-center' : ''"
      :data-choice="String(opt.value)"
      @pointerdown="byPointer = true"
    >
      <!-- 라디오는 칸 전체가 대신 보인다 (고른 칸은 테두리와 바탕, 화면 낭독기는 라디오로 읽는다) -->
      <input
        type="radio"
        class="absolute size-px opacity-0"
        :name="name"
        :value="String(opt.value)"
        :checked="modelValue === opt.value"
        :disabled="disabled"
        @click="choose(opt.value)"
      />
      <component
        :is="opt.icon"
        v-if="opt.icon"
        class="size-8.5 shrink-0"
        stroke-width="2.2"
        aria-hidden="true"
      />
      <span class="flex min-w-0 flex-col gap-0.5">
        <strong class="text-base font-bold">{{ opt.label }}</strong>
        <span v-if="opt.hint" class="text-xs break-keep text-text-muted">{{ opt.hint }}</span>
      </span>
    </label>
  </div>
</template>
