<script setup>
// 퀴즈 결과의 축하 배너 (U-1c AC6). quizCelebration()이 준 PERFECT·LEARNED를 한 줄로 알린다.
// 결과 직후 나타나는 블록이라 role="status"로 낭독한다. 동작 줄이기여도 그대로 보인다 (AC11).
import { computed } from 'vue'
import WayBuddy from '@/components/way/WayBuddy.vue'

const props = defineProps({
  /** { kind: 'PERFECT' } | { kind: 'LEARNED', count } */
  celebration: { type: Object, required: true },
})

const message = computed(() =>
  props.celebration.kind === 'PERFECT'
    ? '만점이에요! 모든 문항을 맞혔어요'
    : `개념 ${props.celebration.count}개를 학습함으로 만들었어요`,
)
</script>

<template>
  <p
    class="flex items-center gap-2 rounded-md bg-way-soft px-4 py-3 font-bold break-words text-text"
    role="status"
    data-message="celebration"
    :data-kind="celebration.kind"
  >
    <WayBuddy :size="48" pose="ex" mood="happy" />
    <span class="min-w-0">{{ message }}</span>
  </p>
</template>
