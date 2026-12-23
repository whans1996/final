<script setup>
// 자소서 문장 한 줄 (WP-9 AC25). 라벨 기호(EvidenceMark)와 원문(text), 원문이 없으면 AI가 줄인 주장(claim)과 "원문 저장 안 함".
// 과장 경고(L3)가 있으면 글에 점선 밑줄. 누르면 부모가 근거 패널을 이 문장으로 바꾼다.
import { computed } from 'vue'
import { labelDef } from '@/utils/coverLetterLabels'
import EvidenceMark from '@/components/common/EvidenceMark.vue'

const props = defineProps({
  sentence: { type: Object, required: true },
  selected: { type: Boolean, default: false },
})

const emit = defineEmits(['select'])

/** UX-18: 줄 바탕으로도 가른다 (무엇인지는 오른쪽 글자가 말한다) */
const TONES = {
  CONFIRMED: 'bg-success-soft',
  PARTIAL: 'bg-way-soft/50',
  NOT_FOUND: 'bg-danger-soft',
  NOT_CODE: 'bg-code-bg',
}
const def = computed(() => labelDef(props.sentence.label))
</script>

<template>
  <li
    class="overflow-hidden rounded-sm border-2 transition-colors"
    :class="[
      TONES[sentence.label] ?? 'bg-code-bg',
      selected ? 'border-text' : 'border-transparent',
    ]"
    :aria-current="selected ? 'true' : undefined"
    :data-sentence="sentence.no"
  >
    <button
      type="button"
      class="flex w-full items-start gap-3 rounded-sm px-4 py-4 text-start text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary max-sm:flex-wrap"
      data-action="select"
      @click="emit('select', sentence.no)"
    >
      <span class="w-5 shrink-0 font-num text-sm leading-7 text-text-muted">{{ sentence.no }}</span>
      <span class="flex min-w-0 flex-1 flex-col gap-1">
        <span
          class="wrap-anywhere"
          :class="{
            'underline decoration-dashed decoration-1 underline-offset-4': sentence.warning,
            'font-semibold': selected,
          }"
          :data-warned="sentence.warning ? '' : undefined"
        >
          {{ sentence.text ?? sentence.claim }}
        </span>
        <span
          v-if="sentence.text == null"
          class="text-sm text-text-muted"
          data-message="no-original"
          >원문 저장 안 함</span
        >
      </span>
      <EvidenceMark :kind="def.kind" :label="def.label" class="shrink-0" />
    </button>
  </li>
</template>
