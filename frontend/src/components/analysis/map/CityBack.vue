<script setup>
// 동네 지도 위 실패하는 길 그림 (UX-18 AC22): 큰길 옆으로 돌아오는 빨간 점선과 멈춘 곳 앞의 막음대. 글은 CityFailCard가 말하므로 장식이다.
defineProps({
  /** cityLayout()의 결과 */
  layout: { type: Object, required: true },
  /** backRoad()의 결과 */
  back: { type: Object, required: true },
})
</script>

<template>
  <svg
    class="pointer-events-none absolute top-0 left-0 z-1 size-full"
    :viewBox="`0 0 ${layout.width} ${layout.height}`"
    fill="none"
    aria-hidden="true"
    data-way="back-road"
  >
    <template v-if="back.d">
      <path :d="back.d" class="stroke-(--city-road)" stroke-width="9" stroke-linejoin="round" />
      <path
        :d="back.d"
        class="stroke-danger"
        stroke-width="5"
        stroke-dasharray="9 7"
        stroke-linejoin="round"
      />
      <path :d="back.arrow" class="fill-danger" />
    </template>
    <g :transform="`translate(${back.barrier[0] - 29} ${back.barrier[1] - 27})`">
      <path
        d="M12 14v32M46 14v32"
        class="stroke-(--lamp)"
        stroke-width="5"
        stroke-linecap="round"
      />
      <rect
        x="3"
        y="8"
        width="52"
        height="20"
        rx="5"
        class="fill-(--lamp-light) stroke-(--buddy-ink)"
        stroke-width="3"
      />
      <path
        d="M12 27l10-18M26 27l10-18M40 27l10-18"
        class="stroke-(--buddy-ink)"
        stroke-width="5"
      />
    </g>
  </svg>
</template>
