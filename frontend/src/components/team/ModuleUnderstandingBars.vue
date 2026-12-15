<script setup>
// 레이어(모듈)별 이해도 막대. SC-24 공유 분석(F-20b AC12)과 SC-29 팀 프로젝트(T-1a AC13)가 함께 쓴다.
// 모듈마다 레이어 라벨·문항 수(questionCount, 없으면 total)·정답률 막대. null(풀이 없음)은 막대 없이 문구만.
// 정답률이 가장 낮은 모듈(같으면 앞 순서) 하나에 weakestLabel 칩. linkFor(layer)가 주소를 주면 그 줄에 "내 분석에서 보기".
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { layerLabel } from '@/utils/layers'
import { useSeenOnce } from '@/composables/useSeenOnce'

const props = defineProps({
  modules: { type: Array, required: true },
  weakestLabel: { type: String, default: '가장 약한 모듈' },
  /** (layer) => RouteLocation | null */
  linkFor: { type: Function, default: null },
  /** 팀 합계를 숨겼는지 (#454). 참이면 정답률이 없는 모듈을 "풀이 없음" 대신 "합계 숨김"으로 쓴다 */
  totalsHidden: { type: Boolean, default: false },
  /** 들어올 때 막대가 자라고 빛이 한 번 지나간다 (NU-1g AC-T5, 팀 프로젝트) */
  glow: { type: Boolean, default: false },
})

const weakest = computed(() => {
  let found = null
  for (const m of props.modules) {
    if (m.correctRate === null) continue
    if (found === null || m.correctRate < found.correctRate) found = m
  }
  return found?.layer ?? null
})

const count = (m) => m.questionCount ?? m.total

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
      v-for="(m, index) in modules"
      :key="m.layer"
      class="flex flex-col gap-1"
      :data-module="m.layer"
    >
      <div class="flex flex-wrap items-center gap-2">
        <strong>{{ layerLabel(m.layer) }}</strong>
        <span class="text-sm text-text-muted">{{ count(m) }}문항</span>
        <span
          v-if="m.layer === weakest"
          class="rounded-full border border-danger px-2 text-xs text-danger"
          data-role="weakest"
          >{{ weakestLabel }}</span
        >
        <RouterLink
          v-if="linkFor && linkFor(m.layer)"
          :to="linkFor(m.layer)"
          class="ms-auto text-sm"
          data-action="open-my-layer"
        >
          내 분석에서 보기
        </RouterLink>
      </div>
      <div v-if="m.correctRate !== null" class="flex items-center gap-2">
        <div class="h-3.5 flex-1 overflow-hidden rounded-full border border-border bg-surface-2">
          <div
            class="relative h-full overflow-hidden rounded-full bg-primary"
            :class="
              glow
                ? 'transition-[width] duration-[900ms] ease-(--vn-ease) motion-reduce:transition-none'
                : ''
            "
            data-role="bar"
            :style="barStyle(m.correctRate, index)"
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
        <span class="min-w-12 text-right">{{ m.correctRate }}%</span>
      </div>
      <span v-else class="text-sm text-text-muted">{{
        totalsHidden ? '합계 숨김' : '풀이 없음'
      }}</span>
    </li>
  </ul>
</template>
