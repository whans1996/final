<script setup>
// 길가의 마름모 표지판 (UX-18): 아직 모르면 파란 ?, 알게 되면 주황 !. 상태는 옆 글자가 말하므로 장식이다.
defineProps({
  /** 알게 됨 (! 표지판) */
  known: { type: Boolean, default: false },
  size: { type: Number, default: 36 },
})
</script>

<template>
  <svg
    class="block shrink-0"
    :width="size"
    :height="size"
    viewBox="-34 -33 68 71"
    aria-hidden="true"
    data-way="sign"
    :data-known="known ? 'true' : 'false'"
  >
    <g transform="rotate(45)">
      <rect
        x="-20"
        y="-20"
        width="44"
        height="44"
        rx="10"
        :class="known ? 'fill-(--sign-know-dark)' : 'fill-(--sign-why-dark)'"
      />
      <rect
        x="-22"
        y="-22"
        width="44"
        height="44"
        rx="10"
        :class="known ? 'fill-(--sign-know)' : 'fill-(--sign-why)'"
      />
      <rect
        x="-17"
        y="-17"
        width="34"
        height="34"
        rx="6"
        fill="none"
        class="stroke-(--buddy-white) opacity-80"
        stroke-width="2.5"
      />
    </g>
    <path
      v-if="known"
      d="M0-11V1M0 9v.1"
      class="stroke-(--buddy-ink)"
      stroke-width="5.5"
      stroke-linecap="round"
    />
    <path
      v-else
      d="M-6.5-5a6.5 6.5 0 1 1 10 5.6q-3.5 2-3.5 4M0 10.500v.1"
      fill="none"
      class="stroke-(--buddy-white)"
      stroke-width="4.6"
      stroke-linecap="round"
    />
  </svg>
</template>
