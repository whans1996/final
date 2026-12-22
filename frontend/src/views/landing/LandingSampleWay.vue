<script setup>
// UX-16 (시안 landing-mockup-final): 랜딩에 있던 샘플 두 절(샘플 길 투어·샘플 분석 결과)을 샘플 체험 화면(/samples)으로 옮긴 것.
// 샘플은 고정 JSON이라 실패하지 않는다. ?motion=off면 투어가 1단계에서 멈춘 채 나온다 (WP-12b AC5).
// 연출(스크롤 펴짐): [data-unfold]의 CSS 변수 --p(0→1) 하나만 바꾼다. 동작 줄이기·?motion=off면 처음부터 1이다 (NU-1d AC-D5).
// 전역 keydown은 듣지 않는다 (AC-D2).
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import LandingHeroTour from './LandingHeroTour.vue'
import LandingSample from './LandingSample.vue'

const props = defineProps({
  still: { type: Boolean, default: false },
})

const reduced = useReducedMotion()
const root = ref(null)

// 스크롤 펴짐: 절 윗변이 화면 아래에서 들어와 화면 높이의 72%(최대 650px)만큼 올라오면 다 펴진다(1). 절이 다 보여도 1
const flat = computed(() => reduced.value || props.still)
let frame = 0
function unfold() {
  frame = 0
  const vh = window.innerHeight || 900
  for (const el of root.value?.querySelectorAll('[data-unfold]') ?? []) {
    let p = 1
    if (!flat.value) {
      const rect = el.getBoundingClientRect()
      p =
        rect.bottom <= vh ? 1 : Math.min(1, Math.max(0, (vh - rect.top) / Math.min(vh * 0.72, 650)))
    }
    el.style.setProperty('--p', p === 1 || p === 0 ? String(p) : p.toFixed(3))
  }
}
function onScroll() {
  if (frame) return
  frame = typeof requestAnimationFrame === 'function' ? requestAnimationFrame(unfold) : 0
  if (!frame) unfold()
}
watch(flat, unfold)
// 위 절 높이가 늦게 정해지면 위치가 바뀌므로 다음 틱과 크기가 바뀔 때도 다시 잰다
let resizeObserver = null
onMounted(() => {
  unfold()
  nextTick(unfold)
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', onScroll)
  if (typeof ResizeObserver === 'function' && root.value) {
    resizeObserver = new ResizeObserver(onScroll)
    resizeObserver.observe(root.value)
  }
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', onScroll)
  resizeObserver?.disconnect()
  if (frame) cancelAnimationFrame(frame)
})

// 투어 패널이 펴지는 모양: 눕혀 있다가(--p 0) 세워진다(--p 1)
const unfoldStyle = {
  transformOrigin: '50% 0',
  transform:
    'rotateX(calc((1 - var(--p, 1)) * 36deg)) translateY(calc((1 - var(--p, 1)) * -24px)) scale(calc(0.92 + var(--p, 1) * 0.08))',
  opacity: 'calc(0.4 + var(--p, 1) * 0.6)',
}
</script>

<template>
  <div ref="root" class="flex min-w-0 flex-col gap-10" data-role="sample-way">
    <section id="sample" class="flex scroll-mt-20 flex-col" aria-labelledby="landing-sample-title">
      <!-- 화면 제목("샘플 체험")과 겹쳐 눈에는 보이지 않는 절 제목. #sample로 오면 포커스를 받는다 -->
      <h2 id="landing-sample-title" tabindex="-1" class="sr-only">
        샘플 길을 한 줄씩 따라가 보세요
      </h2>
      <div class="[perspective:1900px] [perspective-origin:50%_0]">
        <div data-unfold :style="unfoldStyle">
          <LandingHeroTour :still="still" />
        </div>
      </div>
    </section>

    <section class="flex flex-col gap-4" aria-labelledby="landing-sample-detail-title">
      <h2 id="landing-sample-detail-title" class="m-0 text-xl">분석 결과 눌러 보기</h2>
      <LandingSample />
    </section>
  </div>
</template>
