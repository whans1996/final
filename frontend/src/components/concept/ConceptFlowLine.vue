<script setup>
// 카드 상세의 학습 흐름 한 줄 (UC-8 L4): 선수 개념 → 이 개념 → 다음 개념.
// 선수 개념은 모두 보이고 학습함은 "✓" 글자를 붙인다. 다음 개념은 이 카드를 선수로 갖는 공개 카드(이름 순 5장).
// 둘 다 없으면 그리지 않는다. 오늘 복습 카드는 기존 PrerequisiteLine(학습하지 않은 선수만)을 그대로 쓴다
import { RouterLink } from 'vue-router'

defineProps({
  /** 이 카드 이름 */
  name: { type: String, required: true },
  /** [{ id, name, learned }] */
  prerequisites: { type: Array, default: () => [] },
  /** [{ id, name, learned }] */
  nextConcepts: { type: Array, default: () => [] },
})
</script>

<template>
  <nav
    v-if="prerequisites.length || nextConcepts.length"
    aria-label="학습 흐름"
    class="flex flex-wrap items-baseline gap-x-2 gap-y-1 text-sm"
    data-role="concept-flow"
  >
    <template v-if="prerequisites.length">
      <span class="text-text-muted">먼저</span>
      <template v-for="(p, i) in prerequisites" :key="p.id">
        <span v-if="i > 0" aria-hidden="true" class="text-text-muted">·</span>
        <RouterLink :to="`/concepts/${p.id}`" data-action="prerequisite"
          >{{ p.name }}<span v-if="p.learned" class="text-text-muted"> ✓</span></RouterLink
        >
      </template>
      <span aria-hidden="true" class="text-text-muted">→</span>
    </template>
    <strong class="font-semibold" aria-current="page">{{ name }}</strong>
    <template v-if="nextConcepts.length">
      <span aria-hidden="true" class="text-text-muted">→</span>
      <span class="text-text-muted">다음</span>
      <template v-for="(n, i) in nextConcepts" :key="n.id">
        <span v-if="i > 0" aria-hidden="true" class="text-text-muted">·</span>
        <RouterLink :to="`/concepts/${n.id}`" data-action="next-concept"
          >{{ n.name }}<span v-if="n.learned" class="text-text-muted"> ✓</span></RouterLink
        >
      </template>
    </template>
  </nav>
</template>
