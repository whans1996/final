<script setup>
// UX-8 AC24·AC32 흐름 진행 한 문장: "흐름 5개 중 2개를 설명할 수 있어요". 하나도 없으면 "첫 흐름부터 따라가 볼까요?".
// ui=FLOW_UNITS일 때 분석 결과 맨 위 UX-7 학습 길 막대(JourneyBar) 자리에 온다. 비주인은 진행이 없어 흐름 수만.
import { computed } from 'vue'

const props = defineProps({
  /** { total, explained } */
  summary: { type: Object, default: null },
  mine: { type: Boolean, default: false },
})

const total = computed(() => props.summary?.total ?? 0)
const explained = computed(() => props.summary?.explained ?? 0)
</script>

<template>
  <p
    v-if="total > 0"
    class="m-0 rounded-sm border border-border px-3 py-2 text-base font-semibold"
    role="status"
    data-role="flow-summary"
  >
    <template v-if="!mine">핵심 흐름 {{ total }}개를 따라 읽을 수 있어요</template>
    <template v-else-if="explained === 0">
      흐름 <span class="font-num">{{ total }}</span>개 · 첫 흐름부터 따라가 볼까요?
    </template>
    <template v-else>
      흐름 <span class="font-num">{{ total }}</span>개 중
      <span class="font-num">{{ explained }}</span>개를 설명할 수 있어요
    </template>
  </p>
</template>
