<script setup>
// 기술 선택 이유 (I-2 AC15): 이름, 이 코드에서의 역할, 대안 칩, 포기한 것, 근거 칩(파일 탭 그 줄로), 관련 카드 칩.
import { RouterLink } from 'vue-router'
import EvidenceLinks from '@/components/interview/EvidenceLinks.vue'

defineProps({
  choices: { type: Array, required: true },
  analysisId: { type: Number, required: true },
})
</script>

<template>
  <ol class="flex list-none flex-col gap-3 ps-0" data-section="tech-choices">
    <li
      v-for="(choice, index) in choices"
      :key="index"
      class="flex min-w-0 flex-col gap-3 rounded-md border border-border bg-surface p-4"
      :data-choice="index + 1"
    >
      <h4 class="text-base font-semibold wrap-anywhere">{{ choice.name }}</h4>
      <dl class="flex flex-col gap-2 text-sm">
        <div class="flex flex-col gap-0.5">
          <dt class="font-semibold text-text-muted">이 코드에서의 역할</dt>
          <dd class="wrap-anywhere" data-field="role">{{ choice.role }}</dd>
        </div>
        <div v-if="choice.alternatives.length" class="flex flex-col gap-1">
          <dt class="font-semibold text-text-muted">대안</dt>
          <dd class="flex flex-wrap gap-2">
            <span
              v-for="alternative in choice.alternatives"
              :key="alternative"
              class="rounded-full border border-border px-2 py-0.5 text-xs wrap-anywhere"
              data-alternative
              >{{ alternative }}</span
            >
          </dd>
        </div>
        <div class="flex flex-col gap-0.5">
          <dt class="font-semibold text-text-muted">포기한 것</dt>
          <dd class="wrap-anywhere" data-field="tradeoff">{{ choice.tradeoff }}</dd>
        </div>
      </dl>
      <EvidenceLinks :evidence="choice.evidence" :analysis-id="analysisId" />
      <div v-if="choice.concepts.length" class="flex flex-wrap items-center gap-2">
        <span class="text-sm text-text-muted">관련 카드</span>
        <RouterLink
          v-for="concept in choice.concepts"
          :key="concept.id"
          :to="{ name: 'concept-detail', params: { id: concept.id } }"
          class="rounded-full bg-primary-soft px-2 py-0.5 text-xs font-semibold text-primary no-underline"
          :data-concept="concept.id"
        >
          {{ concept.name }}
        </RouterLink>
      </div>
    </li>
  </ol>
</template>
