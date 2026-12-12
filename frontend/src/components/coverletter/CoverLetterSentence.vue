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

const def = computed(() => labelDef(props.sentence.label))
</script>

<template>
  <li
    class="border-b border-border border-l-[3px]"
    :class="selected ? 'border-l-text bg-primary-soft' : 'border-l-transparent'"
    :aria-current="selected ? 'true' : undefined"
    :data-sentence="sentence.no"
  >
    <button
      type="button"
      class="flex w-full items-start gap-3 px-3 py-3 text-start text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-text"
      data-action="select"
      @click="emit('select', sentence.no)"
    >
      <span class="w-6 shrink-0 font-mono text-xs text-text-muted">{{ sentence.no }}</span>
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
          class="text-xs text-text-muted"
          data-message="no-original"
          >원문 저장 안 함</span
        >
      </span>
      <EvidenceMark :kind="def.kind" :label="def.label" class="shrink-0" />
    </button>
  </li>
</template>
