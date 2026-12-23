<script setup>
// 오늘 복습에서 내 문항 하나 풀어 보기 (WP-7 AC13, I5). 고르면 맞힘·틀림과 해설만 보이고 저장하지 않는다.
import StateIcon from '@/components/common/StateIcon.vue'
import { ref } from 'vue'
import InlineCode from '@/components/common/InlineCode.vue'

const props = defineProps({
  /** MyQuestion { id, type, question, choices, answerIndex, explanation } */
  question: { type: Object, required: true },
})

const picked = ref(null)
const correct = () => picked.value === props.question.answerIndex
</script>

<template>
  <div class="min-w-0" :data-try-question="question.id">
    <p class="m-0 font-semibold wrap-anywhere">{{ question.question }}</p>
    <div class="mt-2 flex flex-col gap-2.5">
      <button
        v-for="(choice, c) in question.choices"
        :key="c"
        type="button"
        class="press [--line:var(--vn-edge)] min-h-12 cursor-pointer rounded-sm bg-bg px-4 py-2.5 text-start text-base text-text wrap-anywhere enabled:hover:bg-code-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:cursor-default"
        :class="{ 'font-semibold': picked === c }"
        :disabled="picked !== null"
        :aria-pressed="picked === c"
        data-action="try-choice"
        @click="picked = c"
      >
        {{ choice }}
      </button>
    </div>
    <div role="status">
      <p v-if="picked !== null" class="m-0 mt-3 text-base" data-message="try-result">
        <template v-if="correct()"><StateIcon state="done" /> 맞혔어요</template>
        <template v-else
          ><StateIcon state="wrong" /> 틀렸어요 · 정답:
          {{ question.choices[question.answerIndex] }}</template
        >
        <span v-if="question.explanation" class="text-text-muted">
          · <InlineCode :text="question.explanation"
        /></span>
      </p>
    </div>
  </div>
</template>
