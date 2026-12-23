<script setup>
// 자소서에 없는 강점 (WP-9 AC26, L4). 코드 근거가 있는 것만 최대 3개 온다. 자소서 문장을 대신 써 주지 않고 소재만 보인다.
import { RouterLink } from 'vue-router'
import EvidenceLinks from '@/components/interview/EvidenceLinks.vue'

defineProps({
  strengths: { type: Array, required: true },
  analysisId: { type: Number, required: true },
})
</script>

<template>
  <section class="flex flex-col gap-2 rounded-md bg-surface p-5 sm:p-7" data-section="strengths">
    <h3 class="m-0 text-lg font-bold">자소서에 없는 강점</h3>
    <p v-if="strengths.length === 0" class="m-0 text-text-muted" data-message="no-strengths">
      코드에서 자소서에 없는 강점을 찾지 못했어요.
    </p>
    <ul v-else class="m-0 flex list-none flex-col p-0">
      <li
        v-for="(s, index) in strengths"
        :key="index"
        class="flex flex-col gap-2 border-b border-border py-4 last:border-b-0 last:pb-0"
        data-strength
      >
        <span class="font-semibold wrap-anywhere">{{ s.title }}</span>
        <span class="text-sm wrap-anywhere">{{ s.detail }}</span>
        <EvidenceLinks :evidence="s.evidence" :analysis-id="analysisId" short />
        <div v-if="s.concepts.length" class="flex flex-wrap items-center gap-2">
          <span class="text-sm text-text-muted">관련 카드</span>
          <RouterLink
            v-for="concept in s.concepts"
            :key="concept.id"
            :to="{ name: 'concept-detail', params: { id: concept.id } }"
            class="inline-flex min-h-11 items-center rounded-full bg-primary-soft px-4 text-sm font-semibold text-primary no-underline transition-colors hover:bg-primary hover:text-on-solid focus-visible:outline-2 focus-visible:outline-primary"
            :data-concept="concept.id"
            >{{ concept.name }}</RouterLink
          >
        </div>
      </li>
    </ul>
  </section>
</template>
