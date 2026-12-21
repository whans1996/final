<script setup>
import WayBuddy from '@/components/brand/WayBuddy.vue'
// 404 (F-00). 모양은 물음길 Q-Account 보드 (NU-1h AC-H2): 가운데 그림 + 제목 + 한 줄 + "홈으로".
// 연출(화면에 하나, 들어올 때 한 번): "?"에서 이어지던 길이 그려지다 끊긴다(QPath). 다 그리면 끊긴 자리의 점선과
// "여기서 끊겼어요"가 나타나고, 빛 점이 길을 거꾸로 한 번 되돌아간다. 동작 줄이기면 모두 끝 상태로 바로 보인다.
// 그림은 장식(aria-hidden)이고 읽을 글은 제목과 한 줄이 말한다.
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { House } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import QPath from '@/components/motion/QPath.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'

const ROAD = 'M120 110a70 70 0 1 1 102 63c-19 10-27 22-27 40v18c0 33 20 50 51 50H400'
// 끊긴 끝(400, 281)에서 "?" 머리로 되돌아가는 길 (빛 점용)
const BACK = 'M400 281H246c-31 0-51-17-51-50v-18c0-18 8-30 27-40A70 70 0 1 0 120 110'
const DRAW_MS = 1600
// UX-1 (AU-1 AC55): 그림(? 머리 ~ 끊긴 점선)이 상자 오른쪽으로 치우쳐 제목과 가운데가 어긋났다 → viewBox를 48만큼 옮겨 가운데 맞춤

const reduced = useReducedMotion()
// 처음 그린 뒤 한 프레임 뒤에 켜야 투명 → 보임 전환이 일어난다
const entered = ref(false)
let enterFrame = 0
onMounted(() => {
  enterFrame = requestAnimationFrame(() => (entered.value = true))
})
// 다음 프레임 전에 떠나면 예약한 프레임을 지운다
onBeforeUnmount(() => cancelAnimationFrame(enterFrame))

const fadeStyle = (delay) =>
  reduced.value ? {} : { transitionDelay: `${delay}ms`, transitionDuration: '500ms' }
const backStyle = {
  offsetPath: `path("${BACK}")`,
  offsetRotate: '0deg',
  opacity: 0,
  animation: `vn-glow-once 1400ms cubic-bezier(.45,0,.2,1) ${DRAW_MS + 600}ms both`,
}
const shown = () => (reduced.value || entered.value ? 'opacity-100' : 'opacity-0')
</script>

<template>
  <section class="flex flex-col items-center gap-5 py-14 text-center" data-view="not-found">
    <div
      data-role="broken-path"
      class="relative aspect-[560/320] w-full max-w-[560px]"
      aria-hidden="true"
    >
      <QPath
        :d="ROAD"
        view-box="48 0 560 320"
        :draw-ms="DRAW_MS"
        :stroke-width="9"
        class="absolute inset-0 size-full"
      />
      <svg viewBox="48 0 560 320" class="absolute inset-0 size-full overflow-visible">
        <path
          data-role="path-break"
          d="M424 281H540"
          fill="none"
          stroke="currentColor"
          stroke-width="5"
          stroke-linecap="round"
          stroke-dasharray="2 14"
          class="text-text-muted"
          :class="[shown(), reduced ? '' : 'transition-opacity']"
          :style="fadeStyle(DRAW_MS)"
        />
        <text
          data-role="path-gap"
          x="470"
          y="250"
          text-anchor="middle"
          class="fill-danger text-base font-semibold"
          :class="[shown(), reduced ? '' : 'transition-opacity']"
          :style="fadeStyle(DRAW_MS + 300)"
        >
          여기서 끊겼어요
        </text>
        <circle
          v-if="!reduced && entered"
          data-role="path-back"
          r="8"
          class="fill-path-glow"
          :style="backStyle"
        />
      </svg>
    </div>
    <!-- UX-9: 끊긴 길 앞에서 길잡이가 서성인다 -->
    <WayBuddy :size="96" walking class="-mt-6" />
    <h1 class="m-0 text-2xl">페이지를 찾을 수 없어요</h1>
    <p class="m-0 text-base text-text-muted">주소가 바뀌었거나 지워진 페이지예요.</p>
    <BaseButton to="/" class="min-h-12">
      <House class="size-5" aria-hidden="true" />
      홈으로
    </BaseButton>
  </section>
</template>
