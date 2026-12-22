<script setup>
// FR-1h AC90 내 레이더: 나 vs 내 목표 직무 요구선. 본인만 본다. 그림은 보조이고 같은 값을 표로도 보인다.
import { computed } from 'vue'

const props = defineProps({
  /** @type {import('@/api/teams').MyRadar} */
  radar: { type: Object, required: true },
})

const SIZE = 220
const CENTER = SIZE / 2
const RADIUS = 80

const axes = computed(() => props.radar.axes)

function point(index, value) {
  const angle = -Math.PI / 2 + (index * 2 * Math.PI) / axes.value.length
  const r = (RADIUS * Math.max(0, Math.min(100, value))) / 100
  return [CENTER + r * Math.cos(angle), CENTER + r * Math.sin(angle)]
}

function polygon(values) {
  return values.map((v, i) => point(i, v).join(',')).join(' ')
}

const requiredPoints = computed(() => polygon(axes.value.map((a) => a.required)))
const minePoints = computed(() => polygon(axes.value.map((a) => a.mine ?? 0)))
const hasMine = computed(() => axes.value.some((a) => a.mine !== null))
const rings = [25, 50, 75, 100]

function labelPoint(index) {
  const angle = -Math.PI / 2 + (index * 2 * Math.PI) / axes.value.length
  return [CENTER + (RADIUS + 18) * Math.cos(angle), CENTER + (RADIUS + 18) * Math.sin(angle)]
}

/** 요구선보다 낮은 영역 (더 보면 좋은 곳) */
const below = computed(() =>
  axes.value.filter((a) => a.mine !== null && a.mine < a.required).map((a) => a.label),
)
</script>

<template>
  <div class="flex flex-col gap-3" data-component="my-radar">
    <p class="m-0 text-sm text-text-muted">
      목표 직무 <strong class="text-text">{{ radar.jobRoleLabel }}</strong> 요구선과 이 프로젝트에서
      내가 이해한 비율이에요. 나에게만 보여요.
    </p>
    <p v-if="!radar.participating" class="m-0 text-sm" data-role="radar-not-connected">
      내 분석을 연결하면 내 값이 채워져요.
    </p>
    <div class="flex flex-wrap items-start gap-4">
      <svg
        :viewBox="`0 0 ${SIZE} ${SIZE}`"
        class="w-56 max-w-full shrink-0"
        role="img"
        aria-label="내 레이더 그림. 같은 값이 옆 표에 있어요"
      >
        <polygon
          v-for="ring in rings"
          :key="ring"
          :points="polygon(axes.map(() => ring))"
          class="fill-none stroke-border"
        />
        <line
          v-for="(axis, i) in axes"
          :key="`axis-${axis.area}`"
          :x1="CENTER"
          :y1="CENTER"
          :x2="point(i, 100)[0]"
          :y2="point(i, 100)[1]"
          class="stroke-border"
        />
        <polygon
          :points="requiredPoints"
          class="fill-none stroke-text-muted"
          stroke-dasharray="4 3"
          stroke-width="1.5"
          data-role="required-line"
        />
        <polygon
          v-if="hasMine"
          :points="minePoints"
          class="fill-primary/20 stroke-primary"
          stroke-width="2"
          data-role="mine-line"
        />
        <text
          v-for="(axis, i) in axes"
          :key="`label-${axis.area}`"
          :x="labelPoint(i)[0]"
          :y="labelPoint(i)[1]"
          text-anchor="middle"
          dominant-baseline="middle"
          class="fill-text text-xs"
        >
          <!-- 값이 없는 축은 가운데(0)로 그리므로 표와 어긋나지 않게 이름에 적는다 -->
          {{ axis.mine === null && hasMine ? `${axis.label} (없음)` : axis.label }}
        </text>
      </svg>
      <table class="border-collapse text-sm" data-role="radar-table">
        <caption class="sr-only">
          영역별 내 이해 비율과 요구선
        </caption>
        <thead>
          <tr>
            <th scope="col" class="px-2 py-1 text-left">영역</th>
            <th scope="col" class="px-2 py-1 text-right">나 (실선)</th>
            <th scope="col" class="px-2 py-1 text-right">요구선 (점선)</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="axis in axes" :key="axis.area" :data-axis="axis.area">
            <th scope="row" class="px-2 py-1 text-left font-normal">{{ axis.label }}</th>
            <td class="px-2 py-1 text-right font-num">
              <template v-if="axis.mine !== null">
                {{ axis.mine }}%
                <span class="text-xs text-text-muted"
                  >({{ axis.understood }}/{{ axis.total }})</span
                >
              </template>
              <span v-else class="text-text-muted">아직 없음</span>
            </td>
            <td class="px-2 py-1 text-right font-num">{{ axis.required }}%</td>
          </tr>
        </tbody>
      </table>
    </div>
    <p v-if="below.length > 0" class="m-0 text-sm" data-role="radar-below">
      요구선보다 낮은 영역: {{ below.join(' · ') }}
    </p>
  </div>
</template>
