<script setup>
// FR-1h AC88 팀 화면 기본: 이름 없는 모듈 × 영역 히트맵. 칸마다 이해한 수/전체 수와 비율을 글자로 보이고
// 바탕 진하기는 보조다(색만으로 상태를 말하지 않는다). 순위·사람 이름은 없다.
import { computed } from 'vue'
import { TEAM_AREAS } from '@/api/teams'
import { AREA_LABELS, moduleShortName } from '@/components/team/teamLabels'

const props = defineProps({
  /** @type {import('@/api/teams').TeamHeatmap} */
  heatmap: { type: Object, required: true },
})

const areas = computed(() => props.heatmap.areas ?? TEAM_AREAS)
const modules = computed(() => [...new Set(props.heatmap.cells.map((c) => c.module))])
const byKey = computed(() =>
  Object.fromEntries(props.heatmap.cells.map((c) => [`${c.module}\n${c.area}`, c])),
)

function cell(module, area) {
  return byKey.value[`${module}\n${area}`] ?? null
}

function percent(c) {
  return Math.round((c.understood * 100) / c.total)
}

// 비율 구간: 70 이상 진한 파랑 · 40 이상 연한 파랑 · 그 아래 연한 주황 · 0은 잉크 (시안 TeamProject). 글자(%)가 상태를 말하고 바탕은 훑어보기용
function tone(c) {
  const p = percent(c)
  if (p >= 70) return 'bg-primary/30'
  if (p === 0) return 'bg-ink text-bg'
  if (p >= 40) return 'bg-primary-soft'
  return 'bg-way-soft'
}
</script>

<template>
  <div class="flex flex-col gap-2" data-component="team-heatmap">
    <p
      v-if="heatmap.hidden"
      class="m-0 rounded-[22px] bg-field px-5 py-4 text-text-muted"
      data-role="heatmap-hidden"
    >
      합계로 한 사람의 결과를 알 수 있어 아직 보여 주지 않아요. 팀원이 더 풀면 보여요.
    </p>
    <p
      v-else-if="modules.length === 0"
      class="m-0 rounded-[22px] bg-field px-5 py-4 text-text-muted"
      data-role="heatmap-empty"
    >
      아직 팀 합계에 들어간 풀이·설명이 없어요. 각자 분석을 연결하고 퀴즈를 풀거나 흐름을 설명하면
      칸이 채워져요.
    </p>
    <div v-else class="overflow-x-auto">
      <table class="w-full border-separate border-spacing-1.5" data-role="heatmap-table">
        <caption class="sr-only">
          모듈별·영역별 팀 이해 비율 (이해한 수 / 전체 수)
        </caption>
        <thead>
          <tr>
            <th scope="col" class="px-2 py-1 text-left font-semibold">모듈</th>
            <th
              v-for="area in areas"
              :key="area"
              scope="col"
              class="px-2 py-1 text-center text-sm font-semibold whitespace-nowrap"
              :data-area="area"
            >
              {{ AREA_LABELS[area] ?? area }}
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="module in modules" :key="module" :data-heatmap-module="module">
            <th
              scope="row"
              class="max-w-48 min-w-28 px-1 py-1 text-left font-mono text-sm font-semibold wrap-anywhere"
              :title="module"
            >
              {{ moduleShortName(module) }}
            </th>
            <td
              v-for="area in areas"
              :key="area"
              class="rounded-[18px] px-2 py-2.5 text-center font-num whitespace-nowrap"
              :class="cell(module, area) ? tone(cell(module, area)) : ''"
              :data-cell="`${module}|${area}`"
            >
              <template v-if="cell(module, area)">
                <span class="text-lg font-black">{{ percent(cell(module, area)) }}%</span>
                <span class="text-xs">
                  {{ cell(module, area).understood }}/{{ cell(module, area).total }}
                </span>
              </template>
              <template v-else>
                <span class="text-text-muted" aria-hidden="true">–</span>
                <span class="sr-only">자료 없음</span>
              </template>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <p v-if="!heatmap.hidden" class="m-0 text-sm text-text-muted" data-role="heatmap-note">
      팀원 {{ heatmap.contributorCount }}명의 합계예요. 누가 몇 점인지는 보이지 않아요.
    </p>
  </div>
</template>
