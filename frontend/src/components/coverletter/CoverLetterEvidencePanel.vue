<script setup>
// 고른 문장의 근거 패널 (WP-9 AC25). 근거 칩(분석 파일 탭으로)·관련 카드·이 문장에서 나올 면접 질문, 과장 경고(L3).
// 원문이 없어도 주장 요약(claim)으로 어떤 문장인지 보인다.
import { RouterLink } from 'vue-router'
import { labelDef, warningText } from '@/utils/coverLetterLabels'
import EvidenceLinks from '@/components/interview/EvidenceLinks.vue'
import EvidenceMark from '@/components/common/EvidenceMark.vue'

defineProps({
  sentence: { type: Object, required: true },
  questions: { type: Array, default: () => [] },
  analysisId: { type: Number, required: true },
})
</script>

<template>
  <section
    class="flex flex-col gap-4 rounded-md bg-surface p-5 sm:p-7"
    aria-live="polite"
    data-section="evidence-panel"
  >
    <h3 class="m-0 flex flex-wrap items-baseline gap-2 text-lg leading-snug font-bold">
      <span class="font-num text-sm font-normal text-text-muted">{{ sentence.no }}번 문장</span>
      <span class="min-w-0 wrap-anywhere">{{ sentence.claim }}</span>
    </h3>
    <EvidenceMark
      class="self-start"
      :kind="labelDef(sentence.label).kind"
      :label="labelDef(sentence.label).label"
    />

    <p v-if="sentence.warning" class="m-0 text-sm text-warning wrap-anywhere" data-warning>
      {{ warningText(sentence.warning) }}
    </p>

    <EvidenceLinks
      v-if="sentence.evidence.length"
      :evidence="sentence.evidence"
      :analysis-id="analysisId"
      panel
    />
    <p v-else class="m-0 text-sm text-text-muted" data-message="no-evidence">
      {{
        sentence.label === 'NOT_CODE'
          ? '코드로 확인할 수 없는 문장이에요.'
          : '이 문장을 받쳐 주는 코드를 찾지 못했어요.'
      }}
    </p>

    <div v-if="sentence.concepts.length" class="flex flex-wrap items-center gap-2">
      <span class="text-sm text-text-muted">관련 카드</span>
      <RouterLink
        v-for="concept in sentence.concepts"
        :key="concept.id"
        :to="{ name: 'concept-detail', params: { id: concept.id } }"
        class="inline-flex min-h-11 items-center rounded-full bg-primary-soft px-4 text-sm font-semibold text-primary no-underline transition-colors hover:bg-primary hover:text-on-solid focus-visible:outline-2 focus-visible:outline-primary"
        :data-concept="concept.id"
        >{{ concept.name }}</RouterLink
      >
    </div>

    <div v-if="questions.length" class="flex flex-col gap-1">
      <span class="text-sm text-text-muted">이 문장에서 나올 질문</span>
      <ul class="m-0 flex list-none flex-col gap-1 p-0">
        <li
          v-for="(q, index) in questions"
          :key="index"
          class="wrap-anywhere"
          data-sentence-question
        >
          {{ q.question }}
        </li>
      </ul>
    </div>
  </section>
</template>
