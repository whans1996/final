<script setup>
// 한 문항씩 풀 때의 갈림길 답 (UX-18 AC14, 시안 check·quiz): 고르면 캐릭터가 그 길로 걸어간다. 채점하면 맞은 길·내가 고른 길이 색과 글자로 남는다.
// 고르기는 라디오 그대로라 키보드(화살표)로도 고른다. OX는 두 칸을 한 줄에 둔다.
import { nextTick, onMounted, ref, useTemplateRef } from 'vue'
import InlineCode from '@/components/common/InlineCode.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'

const props = defineProps({
  name: { type: String, required: true },
  /** [{ index: 저장된 위치, text }] 화면 순서 */
  choices: { type: Array, required: true },
  modelValue: { type: Number, default: null },
  /** 채점 결과 { selectedIndex, answerIndex, correct }. 없으면 고르는 중 */
  result: { type: Object, default: null },
  /** 답이 코드 조각 (빈칸 채우기) */
  raw: { type: Boolean, default: false },
  ox: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue'])

const SIZE = 52
const root = useTemplateRef('root')
const buddy = useTemplateRef('buddy')
/** 캐릭터 발이 선 높이 (px). 아직 안 골랐으면 첫 갈래 위 */
const y = ref(null)
let walkNo = 0

function spotOf(index) {
  const el = root.value?.querySelector(`[data-choice="${index}"]`)
  return el ? el.offsetTop + el.offsetHeight / 2 + 8 : null
}
async function walkTo(index) {
  const to = spotOf(index)
  if (to == null || !buddy.value) return
  const from = y.value ?? to
  const no = ++walkNo
  const far = Math.abs(to - from)
  if (far < 2) {
    y.value = to
    return
  }
  await buddy.value.walk(
    (k) => {
      if (no === walkNo) y.value = from + (to - from) * k
    },
    Math.min(900, 280 + far * 2),
    (far * 270) / SIZE,
  )
  if (no === walkNo) y.value = to
}
onMounted(async () => {
  await nextTick()
  const start = spotOf(props.modelValue ?? props.choices[0]?.index)
  y.value = start == null || props.modelValue != null ? start : Math.max(SIZE - 14, start - 34)
})
function choose(index) {
  emit('update:modelValue', index)
  if (!props.ox) walkTo(index)
}

function mark(index) {
  if (!props.result) return undefined
  if (index === props.result.answerIndex) return 'good'
  return index === props.result.selectedIndex ? 'bad' : 'other'
}
const ROW =
  'flex min-h-14 min-w-0 items-center gap-3 rounded-sm px-4 py-3 text-sm font-semibold break-words'
</script>

<template>
  <div ref="root" class="relative min-w-0" :class="{ 'pt-5': !ox }">
    <div
      :class="ox ? 'grid grid-cols-2 gap-3.5' : 'way-fork'"
      :data-ox="ox ? '' : undefined"
      data-role="fork"
    >
      <component
        :is="result ? 'div' : 'label'"
        v-for="(choice, i) in choices"
        :key="choice.index"
        :class="[
          ROW,
          result
            ? 'border-2 border-border bg-bg data-[mark=bad]:border-danger data-[mark=bad]:bg-danger-soft data-[mark=good]:border-success data-[mark=good]:bg-success-soft data-[mark=other]:text-text-muted'
            : 'press cursor-pointer bg-surface [--line:var(--vn-edge)] hover:bg-field has-checked:bg-primary-soft has-checked:[--edge:var(--vn-primary)] has-checked:[--line:var(--vn-primary)] has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary',
        ]"
        :data-choice="choice.index"
        :data-mark="mark(choice.index)"
        :data-picked="result && choice.index === result.selectedIndex ? 'true' : undefined"
        :data-answer="result && choice.index === result.answerIndex ? '' : undefined"
        :data-selected="result && choice.index === result.selectedIndex ? '' : undefined"
      >
        <input
          v-if="!result"
          type="radio"
          class="peer sr-only"
          :name="name"
          :value="choice.index"
          :checked="modelValue === choice.index"
          @change="choose(choice.index)"
        />
        <span
          class="grid size-8 shrink-0 place-items-center rounded-full border-2 border-border-input font-num text-xs font-bold peer-checked:border-primary peer-checked:text-primary"
          aria-hidden="true"
          >{{ i + 1 }}</span
        >
        <span class="min-w-0 wrap-anywhere" data-part="choice-text"
          ><InlineCode :raw="raw" :text="choice.text"
        /></span>
        <span v-if="result" class="ms-auto flex shrink-0 gap-2 text-xs font-bold">
          <span v-if="choice.index === result.answerIndex" class="text-success">정답</span>
          <span
            v-if="choice.index === result.selectedIndex"
            :class="result.correct ? 'text-success' : 'text-danger'"
            >내 답</span
          >
        </span>
      </component>
    </div>
    <span
      v-if="!result && !ox"
      class="pointer-events-none absolute left-0 z-2 -translate-y-full max-sm:-left-2"
      :style="{ top: `${y ?? SIZE}px` }"
      data-role="fork-buddy"
    >
      <WayBuddy ref="buddy" :size="SIZE" />
    </span>
  </div>
</template>
