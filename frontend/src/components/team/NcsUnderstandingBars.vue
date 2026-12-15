<script setup>
// SC-29 팀 프로젝트 "능력단위별 이해도" (K-2b AC11). 응답 ncsUnits는 정답률 낮은 순이라 첫 항목에 "가장 약한 능력단위" 칩을 붙인다.
// 항목마다 그 능력단위로 거른 카드 목록 링크. 막대 모양은 ModuleUnderstandingBars와 같다.
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useSeenOnce } from '@/composables/useSeenOnce'

const props = defineProps({
  /** TeamProjectNcsUnitResponse 목록 (비어 있지 않음) */
  units: { type: Array, required: true },
  /** 들어올 때 막대가 자라고 빛이 한 번 지나간다 (NU-1g AC-T5, 팀 프로젝트) */
  glow: { type: Boolean, default: false },
})

// NU-1g AC-T5 (시안 Q-Career-Team "팀 프로젝트"): glow면 들어올 때 막대가 0에서 자라고 그 위로 빛이 한 번 지나간다.
// 팀 프로젝트 화면만 켠다(화면마다 대표 연출 하나). 동작 줄이기면 끝 상태(값만큼 찬 막대, 빛 없음)다.
const barRoot = ref(null)
const { seen } = useSeenOnce(barRoot, { threshold: 0.1 })
const delay = (index, extra = 0) => `${(0.15 + index * 0.12 + extra).toFixed(2)}s`
function barStyle(rate, index) {
  if (!props.glow) return { width: `${rate}%` }
  return {
    width: seen.value ? `${rate}%` : '0%',
    transitionDelay: seen.value ? delay(index) : '0s',
  }
}
</script>

<template>
  <ul ref="barRoot" class="m-0 flex list-none flex-col gap-3 ps-0">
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
          class="rounded-full border border-danger px-2 text-xs text-danger"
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
        <div class="h-3.5 flex-1 overflow-hidden rounded-full border border-border bg-surface-2">
          <div
            class="relative h-full overflow-hidden rounded-full bg-primary"
            :class="
              glow
                ? 'transition-[width] duration-[900ms] ease-(--vn-ease) motion-reduce:transition-none'
                : ''
            "
            data-role="bar"
            :style="barStyle(unit.correctRate, index)"
          >
            <span
              v-if="glow"
              class="absolute inset-0 bg-linear-to-r from-transparent via-path-glow to-transparent transition-transform duration-[900ms] ease-(--vn-ease) motion-reduce:hidden"
              :class="seen ? 'translate-x-[110%]' : '-translate-x-[110%]'"
              :style="{ transitionDelay: seen ? delay(index, 0.8) : '0s' }"
              aria-hidden="true"
              data-role="bar-glint"
            ></span>
          </div>
        </div>
        <span class="min-w-12 text-right">{{ unit.correctRate }}%</span>
      </div>
    </li>
  </ul>
</template>
