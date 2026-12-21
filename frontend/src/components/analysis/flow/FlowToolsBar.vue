<script setup>
// UX-8 AC25 "보조 도구" 줄: 코드 지도 · 개념 카드 · 퀴즈 전체 · 파일. 누르면 지금(UX-7) 탭 화면(?tab=…)으로 간다.
// 기능은 하나도 빼지 않는다 (spec 1절). AI에게 묻기는 분석 화면 오른쪽 아래 버튼 그대로라 여기에 없다.
import { computed } from 'vue'

const props = defineProps({
  /** 퀴즈는 주인만 푼다 (F-14) */
  mine: { type: Boolean, default: false },
})
const emit = defineEmits(['tool'])

const TOOLS = [
  { tab: 'structure', label: '코드 지도' },
  { tab: 'concepts', label: '개념 카드' },
  { tab: 'quiz', label: '퀴즈 전체', owner: true },
  { tab: 'files', label: '파일' },
  { tab: 'flows', label: '실행 흐름' },
]
const tools = computed(() => TOOLS.filter((t) => !t.owner || props.mine))
</script>

<template>
  <nav
    class="flex flex-wrap items-center gap-x-3 gap-y-1 text-sm"
    aria-label="보조 도구"
    data-section="flow-tools"
  >
    <span class="text-xs font-medium text-text-muted">보조 도구</span>
    <button
      v-for="t in tools"
      :key="t.tab"
      type="button"
      class="inline-flex min-h-11 cursor-pointer items-center font-medium text-primary underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:min-h-8"
      :data-tool="t.tab"
      @click="emit('tool', t.tab)"
    >
      {{ t.label }}
    </button>
  </nav>
</template>
