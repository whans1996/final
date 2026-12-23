<script setup>
// FR-1d AC51 흐름 완료 축하 (결정 21: 축하는 설명이 통과한 그때만). UX-17: 물음표가 한 번 펴져 길이 된다 (시안 S-Done). 반복 없음.
// 글은 role=status라 화면 읽기도 한 번 알린다. 그림은 장식(aria-hidden)이고, 동작 줄이기(useReducedMotion)면 처음부터 편 길이다.
import { onBeforeUnmount, onMounted, ref, useTemplateRef } from 'vue'
import { useCurls } from '@/composables/useCurls'
import { useElementWidth } from '@/composables/useElementWidth'
import { useReducedMotion } from '@/composables/useReducedMotion'
import { curlTo } from '@/components/motion/curl'

const reduced = useReducedMotion()
const box = useTemplateRef('box')
const width = useElementWidth(box, 220)
const target = ref(reduced.value ? 0 : 1)
const curl = useCurls(() => [target.value])
const Y = 56
const path = () => curlTo(curl.value[0], width.value - 14, Y, width.value - 28, 0.42).join('')
let timer = 0
onMounted(() => {
  // 물음표를 한 번 보인 뒤 편다
  timer = setTimeout(() => (target.value = 0), 350)
})
onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div
    class="flex flex-wrap items-center gap-x-6 gap-y-2 rounded-md bg-way px-6 py-5 text-on-way"
    role="status"
    data-role="flow-celebration"
    :data-motion="reduced ? 'off' : 'on'"
  >
    <p class="m-0 text-2xl leading-snug font-bold tracking-tight break-keep">
      이 흐름을 내 말로 설명할 수 있어요!
    </p>
    <div ref="box" class="min-w-40 flex-1" aria-hidden="true">
      <svg
        :viewBox="`0 0 ${width} 70`"
        :width="width"
        height="70"
        class="block max-w-full overflow-visible"
        fill="none"
        stroke-linecap="round"
        stroke-linejoin="round"
        focusable="false"
      >
        <path :d="path()" class="stroke-on-way" stroke-width="9" />
        <circle :cx="width - 12" :cy="Y" r="9" class="fill-on-way" />
      </svg>
    </div>
  </div>
</template>
