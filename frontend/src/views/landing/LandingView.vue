<script setup>
// SC-01 랜딩 (LP-1, NU-1d 시안 Q-Landing). 로그아웃 상태 전용(guestOnly, 로그인 상태면 가드가 대시보드로 보낸다), 셸 없이(bare) 전체 폭.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다 (AC1).
// 절 순서 (UX-18 시안 land): "왜?" 문제 하나(히어로) → 네 역(지도·왜?·확인·면접) → 샘플 흐름 투어(#sample) → 샘플 분석 → 공개 카드 → 마지막 가입 상자.
// 샘플은 고정 JSON이라 실패하지 않고, 서버를 부르는 공개 카드 절이 실패해도 다른 절은 그대로다.
// 연출: 답을 맞히면 걷는 캐릭터와 스크롤 펴짐. 펴짐은 [data-unfold] 절마다 문서 스크롤로 CSS 변수 --p(0→1) 하나만 바꾸고
// (spec 5.4 "랜딩 스크롤 펴짐 --p 하나는 예외"), 동작 줄이기·?motion=off(ui-check 스크린샷)면 처음부터 1이다 (AC-D5).
// 전역 keydown은 듣지 않는다 (AC-D2). ?motion=off면 투어가 1단계에서 멈춘 채 나온다 (WP-12b AC5).
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useReducedMotion } from '@/composables/useReducedMotion'
import BaseButton from '@/components/common/BaseButton.vue'
import WayBuddy from '@/components/way/WayBuddy.vue'
import SkipLink from '@/layouts/SkipLink.vue'
import LandingFooter from './LandingFooter.vue'
import LandingHeroTour from './LandingHeroTour.vue'
import LandingPopularConcepts from './LandingPopularConcepts.vue'
import LandingSample from './LandingSample.vue'
import LandingStops from './LandingStops.vue'
import LandingTopBar from './LandingTopBar.vue'
import LandingWayHero from './LandingWayHero.vue'
import { SIGNUP_TO } from './links'
import sample from './sample.json'

const route = useRoute()
const reduced = useReducedMotion()
const still = computed(() => route.query.motion === 'off')
const root = ref(null)
const sampleSection = ref(null)
const sampleTitle = ref(null)
const sampleOpen = ref(false)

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

// 투어 패널이 펴지는 모양: 조금 작고 옅게 있다가(--p 0) 올라온다(--p 1). 좁은 화면에서는 패널이 길어 기울이지 않는다
const unfoldStyle = {
  transformOrigin: '50% 0',
  transform: 'translateY(calc((1 - var(--p, 1)) * 32px)) scale(calc(0.95 + var(--p, 1) * 0.05))',
  opacity: 'calc(0.4 + var(--p, 1) * 0.6)',
}

const wide = 'mx-auto w-full max-w-[74rem] px-5 sm:px-8'
</script>

<template>
  <div
    ref="root"
    class="relative flex min-h-screen flex-col overflow-x-clip bg-bg text-text"
    data-view="landing"
  >
    <SkipLink />
    <LandingTopBar />
    <main id="main" tabindex="-1" class="relative flex flex-1 flex-col outline-none">
      <LandingWayHero :still="still" @show-sample="showSample" />

      <div :class="[wide, 'pt-16 lg:pt-20']">
        <LandingStops :still="still" />
      </div>

      <section
        id="sample"
        ref="sampleSection"
        :class="[wide, 'flex scroll-mt-20 flex-col gap-8 pt-24 pb-24 sm:pt-28']"
        aria-labelledby="landing-sample-title"
      >
        <div class="flex max-w-[820px] flex-col gap-2">
          <h2
            id="landing-sample-title"
            ref="sampleTitle"
            tabindex="-1"
            class="m-0 text-xl font-black tracking-[-0.03em] break-keep outline-none"
          >
            샘플 흐름을 한 줄씩 따라가 보세요
          </h2>
          <p class="m-0 text-base break-keep text-text-muted">
            공개 저장소 <span class="font-mono text-sm">{{ sample.projectName }}</span>을 분석한
            실제 결과예요. 마우스를 올리거나 역을 누르면 멈춰요.
          </p>
        </div>
        <div>
          <div data-unfold :style="unfoldStyle">
            <LandingHeroTour :still="still" />
          </div>
        </div>
      </section>

      <section
        :class="[wide, 'flex flex-col gap-6 pb-24']"
        aria-labelledby="landing-sample-detail-title"
      >
        <div class="flex flex-col gap-2">
          <h2
            id="landing-sample-detail-title"
            class="m-0 text-xl font-black tracking-[-0.04em] break-keep"
          >
            샘플 분석 결과를 직접 눌러 보세요
          </h2>
          <p v-if="sampleOpen" class="m-0 break-keep text-text-muted">
            개념을 누르면 그 개념이 나온 코드 줄이 칠해져요.
          </p>
        </div>
        <!-- 긴 절이라 접어 둔다: 첫 화면은 짧게, 더 보고 싶은 사람만 편다 -->
        <LandingSample v-if="sampleOpen" id="landing-sample-detail" class="motion-drop" />
        <BaseButton
          variant="secondary"
          class="self-start"
          :aria-expanded="sampleOpen ? 'true' : 'false'"
          aria-controls="landing-sample-detail"
          data-action="toggle-sample"
          @click="sampleOpen = !sampleOpen"
        >
          {{ sampleOpen ? '접기' : '코드·개념·퀴즈 펼쳐 보기' }}
        </BaseButton>
      </section>

      <div :class="[wide, 'pb-24']">
        <LandingPopularConcepts />
      </div>

      <div :class="[wide, 'pb-20']">
        <section
          class="press flex flex-col items-center gap-3.5 rounded-md bg-way/7 px-5 py-7 text-center [--edge:var(--vn-way)] [--line:var(--vn-way)]"
          aria-labelledby="landing-closing-title"
        >
          <WayBuddy :size="130" pose="ex" mood="star" :still="still" />
          <h2
            id="landing-closing-title"
            class="m-0 text-xl leading-tight font-black tracking-[-0.03em] break-keep"
          >
            오늘 첫 왜?에 답해 볼까요
          </h2>
          <BaseButton :to="SIGNUP_TO" class="min-h-15 px-8 text-lg" data-action="closing-signup"
            >무료로 시작하기</BaseButton
          >
        </section>
      </div>
    </main>
    <LandingFooter />
  </div>
</template>
