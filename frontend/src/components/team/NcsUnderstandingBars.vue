<script setup>
// SC-29 팀 프로젝트 "능력단위별 이해도" (K-2b AC11). 응답 ncsUnits는 정답률 낮은 순이라 첫 항목에 "가장 약한 능력단위" 칩을 붙인다.
// 항목마다 그 능력단위로 거른 카드 목록 링크. 막대 모양은 ModuleUnderstandingBars와 같다.
import { RouterLink } from 'vue-router'

defineProps({
  /** TeamProjectNcsUnitResponse 목록 (비어 있지 않음) */
  units: { type: Array, required: true },
})
</script>

<template>
  <ul class="m-0 flex list-none flex-col gap-3 ps-0">
    <li
      v-for="(unit, index) in units"
      :key="unit.code"
      class="flex flex-col gap-1"
      :data-ncs-unit="unit.code"
    >
      <div class="flex flex-wrap items-center gap-2">
        <strong>{{ unit.name }}</strong>
        <span class="text-xs text-text-muted">{{ unit.subClass }}</span>
        <span class="text-sm text-text-muted">{{ unit.total }}문항</span>
        <span
          v-if="index === 0"
          class="rounded-full bg-danger-soft px-3 py-0.5 text-xs font-semibold text-danger"
          data-role="weakest"
          >가장 약한 능력단위</span
        >
        <RouterLink
          :to="{ path: '/concepts', query: { ncsUnit: unit.code } }"
          class="ms-auto text-sm"
          data-action="open-ncs-cards"
        >
          카드 보기
        </RouterLink>
      </div>
      <div class="flex items-center gap-2">
        <div class="h-3.5 flex-1 overflow-hidden rounded-full bg-field">
          <div
            class="h-full rounded-full bg-primary"
            data-role="bar"
            :style="{ width: `${unit.correctRate}%` }"
          ></div>
        </div>
        <span class="min-w-12 text-right">{{ unit.correctRate }}%</span>
      </div>
    </li>
  </ul>
</template>
