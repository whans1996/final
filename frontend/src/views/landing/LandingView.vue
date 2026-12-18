<script setup>
// SC-01 랜딩 (LP-1, NU-1d 시안 Q-Landing). 로그아웃 상태 전용(guestOnly, 로그인 상태면 가드가 대시보드로 보낸다), 셸 없이(bare) 전체 폭.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다 (AC1).
// 절 순서 (NU-1d, spec 1.1절 4): 히어로(글 + "?"→길 무대) → 투어(#sample, 샘플 코드 지도 자동 투어) → 분석할 수 있는 코드
// → 샘플 분석(코드·설명·개념·퀴즈·코드 지도) → 학습 흐름 4단계 → 공개 카드 → 마무리.
// 샘플은 고정 JSON이라 실패하지 않고, 서버를 부르는 공개 카드 절이 실패해도 다른 절은 그대로다.
// 연출: 히어로 무대(연출 1)와 스크롤 펴짐(연출 2). 펴짐은 [data-unfold] 절마다 문서 스크롤로 CSS 변수 --p(0→1) 하나만 바꾸고
// (spec 5.4 "랜딩 스크롤 펴짐 --p 하나는 예외"), 동작 줄이기·?motion=off(ui-check 스크린샷)면 처음부터 1이다 (AC-D5).
// 전역 keydown은 듣지 않는다 (AC-D2). ?motion=off면 투어가 1단계에서 멈춘 채 나온다 (WP-12b AC5).
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import SkipLink from '@/layouts/SkipLink.vue'
import LandingFooter from './LandingFooter.vue'
import LandingHero from './LandingHero.vue'
import LandingHeroTour from './LandingHeroTour.vue'
import LandingPopularConcepts from './LandingPopularConcepts.vue'
import LandingSample from './LandingSample.vue'
import LandingSteps from './LandingSteps.vue'
import LandingSupportedStacks from './LandingSupportedStacks.vue'
import LandingTopBar from './LandingTopBar.vue'
import { SIGNUP_TO } from './links'
import sample from './sample.json'

const route = useRoute()
const reduced = useReducedMotion()
const still = computed(() => route.query.motion === 'off')
const root = ref(null)
const sampleSection = ref(null)
const sampleTitle = ref(null)

// "샘플 분석 보기" (LP-1 AC3): 샘플 절로 스크롤하고(reduced-motion이면 즉시) 제목에 포커스를 옮긴다
function showSample() {
  sampleSection.value?.scrollIntoView?.({
    behavior: reduced.value ? 'auto' : 'smooth',
    block: 'start',
  })
  sampleTitle.value?.focus({ preventScroll: true })
}

// 스크롤 펴짐: 절 윗변이 화면 아래에서 들어와 화면 높이의 72%(최대 650px)만큼 올라오면 다 펴진다(1). 절이 다 보여도 1
const flat = computed(() => reduced.value || still.value)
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
// 글꼴·아래 절 높이가 늦게 정해지면 절 위치가 바뀌므로 다음 틱과 크기가 바뀔 때도 다시 잰다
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

const wide = 'mx-auto w-full max-w-[1280px] px-4 sm:px-8'
const container = 'mx-auto w-full max-w-[1080px] px-4 sm:px-6'
</script>

<template>
  <div
    ref="root"
    class="flex min-h-screen flex-col overflow-x-clip bg-bg text-text"
    data-view="landing"
  >
    <SkipLink />
    <LandingTopBar />
    <main id="main" tabindex="-1" class="flex flex-1 flex-col gap-20 pb-20 outline-none">
      <div :class="wide">
        <LandingHero :still="still" @show-sample="showSample" />
      </div>

      <section
        id="sample"
        ref="sampleSection"
        :class="[wide, 'flex scroll-mt-20 flex-col gap-9']"
        aria-labelledby="landing-sample-title"
      >
        <div class="flex max-w-[820px] flex-col gap-3">
          <p class="m-0 font-num text-sm font-bold tracking-wide text-evidence">샘플로 먼저 보기</p>
          <h2
            id="landing-sample-title"
            ref="sampleTitle"
            tabindex="-1"
            class="m-0 text-2xl font-black tracking-[-0.02em] break-keep outline-none"
          >
            펼친 지도 위에서 한 줄씩 따라가 보세요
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

      <div :class="container">
        <LandingSupportedStacks />
      </div>

      <div class="border-y border-border bg-surface py-12 sm:py-16">
        <section
          id="sample"
          :class="[container, 'flex flex-col gap-6']"
          aria-labelledby="landing-sample-detail-title"
        >
          <div class="flex flex-col gap-2">
            <h2 id="landing-sample-detail-title" class="m-0">샘플 분석 결과를 직접 눌러 보세요</h2>
            <p class="m-0 max-w-2xl break-keep text-text-muted">
              공개 저장소 <span class="font-mono text-sm">{{ sample.projectName }}</span>을 분석한
              실제 결과예요. 개념을 누르면 그 개념이 나온 코드 줄에 형광펜이 칠해져요.
            </p>
          </div>
          <LandingSample />
        </section>
      </div>

      <div :class="wide">
        <LandingSteps />
      </div>

      <div :class="container">
        <LandingPopularConcepts />
      </div>

      <div :class="wide">
        <section
          class="relative grid items-center gap-6 overflow-hidden rounded-md border-[1.5px] border-border bg-surface p-6 shadow-1 sm:p-10 lg:grid-cols-[minmax(0,1fr)_auto] lg:gap-8 lg:px-16 lg:py-14"
          aria-labelledby="landing-closing-title"
        >
          <svg
            viewBox="0 0 420 44"
            aria-hidden="true"
            focusable="false"
            class="pointer-events-none absolute top-2.5 right-7 hidden h-11 w-[420px] text-evidence opacity-60 sm:block"
          >
            <path
              d="M6 30 C 90 30 110 10 190 10 S 300 32 396 22"
              fill="none"
              stroke="currentColor"
              stroke-width="3"
              stroke-linecap="round"
              stroke-dasharray="2 10"
            />
            <circle cx="404" cy="22" r="8" fill="currentColor" />
          </svg>
          <div class="relative flex flex-col gap-2.5">
            <h2
              id="landing-closing-title"
              class="m-0 text-2xl font-black tracking-[-0.02em] break-keep"
            >
              내 프로젝트도 근거를 들어 설명해 보세요
            </h2>
            <p class="m-0 text-lg break-keep text-text-muted">
              가입하면 바로 내 코드 분석을 요청할 수 있어요. 공개 GitHub 주소나 ZIP 파일이면 돼요.
            </p>
          </div>
          <div class="relative flex flex-col gap-3 sm:flex-row">
            <BaseButton :to="SIGNUP_TO" class="w-full sm:w-auto" data-action="closing-signup">
              내 코드로 시작하기
            </BaseButton>
            <BaseButton variant="secondary" class="w-full sm:w-auto" @click="showSample">
              샘플 분석 보기
            </BaseButton>
          </div>
        </section>
      </div>
    </main>
    <LandingFooter />
  </div>
</template>
