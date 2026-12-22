<script setup>
// UX-16 (시안 landing-mockup-final): 랜딩에 있던 샘플 두 절(샘플 길 투어·샘플 분석 결과)을 샘플 체험 화면(/samples)으로 옮긴 것.
// 샘플은 고정 JSON이라 실패하지 않는다. ?motion=off면 투어가 1단계에서 멈춘 채 나온다 (WP-12b AC5).
// 연출(스크롤 펴짐): [data-unfold]의 CSS 변수 --p(0→1) 하나만 바꾼다. 동작 줄이기·?motion=off면 처음부터 1이다 (NU-1d AC-D5).
// 전역 keydown은 듣지 않는다 (AC-D2).
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import LandingHeroTour from './LandingHeroTour.vue'
import LandingSample from './LandingSample.vue'
import sample from './sample.json'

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
  <div ref="root" class="flex min-w-0 flex-col gap-16" data-role="sample-way">
    <section
      id="sample"
      class="flex scroll-mt-20 flex-col gap-9"
      aria-labelledby="landing-sample-title"
    >
      <div class="flex max-w-[820px] flex-col gap-3">
        <span
          class="self-start rounded-full border-2 border-ink bg-yel px-3 py-0.5 font-cute text-xs text-on-yel"
          >SAMPLE WAY</span
        >
        <h2
          id="landing-sample-title"
          tabindex="-1"
          class="m-0 text-2xl font-normal tracking-[-0.035em] break-keep outline-none"
        >
          샘플 길을 한 줄씩 따라가 보세요
        </h2>
        <p class="m-0 max-w-[40em] text-lg break-keep text-text-muted">
          공개 저장소 <span class="font-mono text-base">{{ sample.projectName }}</span>을 분석한
          실제 결과예요. 3초마다 다음 개념으로 넘어가고, 마우스를 올리거나 정거장을 누르면 멈춰요.
        </p>
      </div>
      <div class="[perspective:1900px] [perspective-origin:50%_0]">
        <div data-unfold :style="unfoldStyle">
          <LandingHeroTour :still="still" />
        </div>
      </div>
    </section>

    <section class="flex flex-col gap-6" aria-labelledby="landing-sample-detail-title">
      <div class="flex flex-col gap-2">
        <h2 id="landing-sample-detail-title" class="m-0 text-xl">
          샘플 분석 결과를 직접 눌러 보세요
        </h2>
        <p class="m-0 max-w-2xl break-keep text-text-muted">
          공개 저장소 <span class="font-mono text-sm">{{ sample.projectName }}</span>을 분석한 실제
          결과예요. 개념을 누르면 그 개념이 나온 코드 줄에 형광펜이 칠해져요.
        </p>
      </div>
      <LandingSample />
    </section>
  </div>
</template>
