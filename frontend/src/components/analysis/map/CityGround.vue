<script setup>
// 동네 지도의 바닥 (UX-18): 구역 색, 구역 사이 길, 큰길, 나무, 고른 흐름의 주황 길. 좌표는 cityLayout이 준다. 그림만이라 읽지 않는다.
const props = defineProps({
  /** cityLayout()의 결과 */
  layout: { type: Object, required: true },
  /** 고른 흐름의 길을 그릴지 */
  route: { type: Boolean, default: true },
  /** 화면 단위로 바꾸는 배율 (보는 법의 작은 지도) */
  zoom: { type: Number, default: 1 },
})
const ZONE_FILL = [
  'fill-(--city-ground)',
  'fill-(--zone-1)',
  'fill-(--zone-2)',
  'fill-(--zone-3)',
  'fill-(--zone-4)',
]
const rem = (v) => `${(v * props.zoom) / 16}rem`
</script>

<template>
  <svg
    class="block"
    :viewBox="`0 0 ${layout.width} ${layout.height}`"
    :style="{ width: rem(layout.width), height: rem(layout.height) }"
    fill="none"
    aria-hidden="true"
    focusable="false"
  >
    <path v-for="z in layout.zones" :key="z.key" :d="z.d" :class="ZONE_FILL[z.tone]" />
    <path
      v-for="(d, i) in layout.lanes"
      :key="`e${i}`"
      :d="d"
      class="stroke-(--city-road-edge)"
      :stroke-width="layout.laneWidth"
    />
    <path v-if="layout.outside" :d="layout.outside.d" :class="ZONE_FILL[0]" />
    <template v-if="layout.zones.length">
      <path
        :d="layout.avenue"
        class="stroke-(--city-road-edge)"
        :stroke-width="layout.avenueWidth"
      />
      <path
        v-for="(d, i) in layout.lanes"
        :key="`l${i}`"
        :d="d"
        class="stroke-(--city-road)"
        :stroke-width="layout.laneWidth - 4"
      />
      <path
        :d="layout.avenue"
        class="stroke-(--city-road)"
        :stroke-width="layout.avenueWidth - 4"
      />
      <path
        :d="layout.avenue"
        class="stroke-(--city-road-line)"
        stroke-width="3"
        stroke-dasharray="14 12"
      />
    </template>
    <g v-for="([x, y], i) in layout.trees" :key="`t${i}`">
      <circle :cx="x" :cy="y + 3" r="9" class="fill-(--city-tree-dark)" />
      <circle :cx="x" :cy="y" r="9" class="fill-(--city-tree)" />
    </g>
    <g v-if="route && layout.route" stroke-linecap="round" stroke-linejoin="round" data-way="route">
      <path :d="layout.route" class="stroke-(--city-road)" stroke-width="16" />
      <path :d="layout.route" class="stroke-way" stroke-width="10" />
    </g>
  </svg>
</template>
