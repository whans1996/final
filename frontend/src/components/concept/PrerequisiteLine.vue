<script setup>
// 선수 개념 줄 (WP-7 AC12, G9). 학습함이 아닌 선수 개념이 있을 때만 "먼저 보면 좋은 카드"와 그 카드 링크를 보인다.
// 카드 상세(SC-10)와 오늘 복습 카드가 같이 쓴다.
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps({
  /** [{ id, name, learned }] */
  prerequisites: { type: Array, default: () => [] },
})

const unlearned = computed(() => props.prerequisites.filter((p) => !p.learned))
</script>

<template>
  <p v-if="unlearned.length" class="m-0 flex flex-wrap gap-x-2 text-sm" data-role="prerequisites">
    <span class="text-text-muted">먼저 보면 좋은 카드</span>
    <template v-for="(p, i) in unlearned" :key="p.id">
      <span v-if="i > 0" aria-hidden="true" class="text-text-muted">·</span>
      <RouterLink :to="`/concepts/${p.id}`" data-action="prerequisite">{{ p.name }}</RouterLink>
    </template>
  </p>
</template>
