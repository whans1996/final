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
  <ol class="flex list-none flex-col divide-y divide-text/15 ps-0" data-section="tech-choices">
    <li
      v-for="(choice, index) in choices"
      :key="index"
      class="grid min-w-0 grid-cols-1 gap-x-7 gap-y-3 py-5 last:pb-0 lg:grid-cols-[minmax(0,2fr)_minmax(0,6fr)_minmax(0,3fr)]"
      :data-choice="index + 1"
    >
      <h4 class="text-lg leading-snug font-bold wrap-anywhere">{{ choice.name }}</h4>
      <dl
        class="grid grid-cols-1 gap-x-7 gap-y-3 sm:grid-cols-[minmax(0,3fr)_minmax(0,2fr)_minmax(0,3fr)]"
      >
        <div class="flex flex-col gap-0.5">
          <dt class="text-sm text-text-muted">이 코드에서의 역할</dt>
          <dd class="wrap-anywhere" data-field="role">{{ choice.role }}</dd>
        </div>
        <div v-if="choice.alternatives.length" class="flex flex-col gap-0.5">
          <dt class="text-sm text-text-muted">대안</dt>
          <dd class="flex flex-col">
            <span
              v-for="alternative in choice.alternatives"
              :key="alternative"
              class="wrap-anywhere"
              data-alternative
              >{{ alternative }}</span
            >
          </dd>
        </div>
        <div class="flex flex-col gap-0.5 sm:col-start-3">
          <dt class="text-sm text-text-muted">포기한 것</dt>
          <dd class="wrap-anywhere" data-field="tradeoff">{{ choice.tradeoff }}</dd>
        </div>
      </dl>
      <div class="flex min-w-0 flex-col gap-3">
        <EvidenceLinks :evidence="choice.evidence" :analysis-id="analysisId" short />
        <div v-if="choice.concepts.length" class="flex flex-wrap items-center gap-2">
          <span class="text-sm text-text-muted">관련 카드</span>
          <RouterLink
            v-for="concept in choice.concepts"
            :key="concept.id"
            :to="{ name: 'concept-detail', params: { id: concept.id } }"
            class="inline-flex min-h-11 items-center rounded-full bg-primary-soft px-4 text-sm font-semibold text-primary no-underline transition-colors hover:bg-primary hover:text-on-solid focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            :data-concept="concept.id"
          >
            {{ concept.name }}
          </RouterLink>
        </div>
      </div>
    </li>
  </ol>
</template>
