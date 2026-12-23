<script setup>
// 예상 면접 질문 (WP-9 AC26, L2). 질문마다 나온 문장 번호 링크가 있고, 누르면 그 문장을 고른다 (근거 패널이 바뀐다).
defineProps({
  questions: { type: Array, required: true },
})

const emit = defineEmits(['goto'])
</script>

<template>
  <section class="flex flex-col gap-2 rounded-md bg-surface p-5 sm:p-7" data-section="questions">
    <h3 class="m-0 text-lg font-bold">예상 면접 질문</h3>
    <ol class="m-0 flex list-none flex-col p-0">
      <li
        v-for="(q, index) in questions"
        :key="index"
        class="flex flex-col gap-1 border-b border-border py-4 last:border-b-0 last:pb-0"
        data-question
      >
        <button
          type="button"
          class="min-h-11 self-start text-sm text-text-muted underline underline-offset-4 hover:text-text"
          data-action="goto-sentence"
          @click="emit('goto', q.sentenceNo)"
        >
          {{ q.sentenceNo }}번 문장
        </button>
        <span class="font-semibold wrap-anywhere">{{ q.question }}</span>
        <span class="text-sm text-text-muted wrap-anywhere">묻는 이유: {{ q.intent }}</span>
      </li>
    </ol>
  </section>
</template>
