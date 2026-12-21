<script setup>
// FR-1d AC51 흐름 완료 축하 (결정 21: 축하는 설명이 통과한 그때만). FR-1-ui 5절: 길잡이가 두 번 뛰고
// 작은 별 6개가 한 번 퍼진다(1.2초, 반복 없음) + 글. 모션 끄기(useReducedMotion: OS·설정·?motion=off)면 글만.
// 글은 role=status라 화면 읽기도 한 번 알린다. 그림은 장식(aria-hidden)이다.
import WayBuddy from '@/components/brand/WayBuddy.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const reduced = useReducedMotion()
// 별 6개가 퍼지는 방향 (60°씩)
const STARS = [0, 60, 120, 180, 240, 300]
</script>

<template>
  <div
    class="flex items-center gap-3 rounded-md border-2 border-ink bg-yel px-4 py-3 text-on-yel"
    role="status"
    data-role="flow-celebration"
    :data-motion="reduced ? 'off' : 'on'"
  >
    <span
      v-if="!reduced"
      class="relative inline-grid size-12 shrink-0 place-items-center"
      aria-hidden="true"
    >
      <WayBuddy :size="40" class="flow-party-jump" />
      <span
        v-for="deg in STARS"
        :key="deg"
        class="flow-party-star absolute top-1/2 left-1/2 size-1.5 bg-way"
        :style="{ '--star-angle': `${deg}deg` }"
        data-part="star"
      />
    </span>
    <p class="m-0 font-semibold">이 흐름을 내 말로 설명할 수 있어요!</p>
  </div>
</template>

<style scoped>
/* 토큰으로 안 되는 한 번짜리 움직임만 둔다 (frontend/CLAUDE.md 예외). 반복 없음 */
.flow-party-jump {
  animation: vn-party-jump 0.6s ease-out 2;
}
.flow-party-star {
  opacity: 0;
  animation: vn-party-star 1.2s ease-out 1 forwards;
}
@keyframes vn-party-jump {
  0%,
  100% {
    transform: translateY(0);
  }
  40% {
    transform: translateY(-8px);
  }
}
@keyframes vn-party-star {
  0% {
    opacity: 1;
    transform: translate(-50%, -50%) rotate(var(--star-angle)) translateY(0);
  }
  100% {
    opacity: 0;
    transform: translate(-50%, -50%) rotate(var(--star-angle)) translateY(-28px);
  }
}
</style>
