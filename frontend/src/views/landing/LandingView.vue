<script setup>
// SC-01 랜딩 (LP-1). 로그아웃 상태 전용(guestOnly, 로그인 상태면 가드가 대시보드로 보낸다), 셸 없이(bare) 전체 폭.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다 (AC1).
// 절 순서: 히어로 → 샘플 분석(코드·설명·개념·퀴즈·코드 지도) → 학습 흐름 → 공개 카드 → 마무리.
// 샘플은 고정 JSON이라 실패하지 않고, 서버를 부르는 공개 카드 절이 실패해도 다른 절은 그대로다.
// 스크롤 연출 (U-1d): 히어로 형광펜 + 첫 화면 아래 절(data-reveal)이 한 번 떠오른다. reduced-motion이나
// ?motion=off(ui-check 스크린샷용)면 꺼지고 GSAP도 받지 않는다. 히어로는 연출 대상이 아니다.
import { computed, nextTick, ref } from 'vue'
import { useRoute } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import { useReducedMotion } from '@/composables/useReducedMotion'
import SkipLink from '@/layouts/SkipLink.vue'
import LandingFooter from './LandingFooter.vue'
import LandingHero from './LandingHero.vue'
import LandingPopularConcepts from './LandingPopularConcepts.vue'
import LandingSample from './LandingSample.vue'
import LandingSteps from './LandingSteps.vue'
import LandingTopBar from './LandingTopBar.vue'
import { SIGNUP_TO } from './links'
import { useLandingMotion } from './useLandingMotion'

const route = useRoute()
const reduced = useReducedMotion()
const root = ref(null)
const motionEnabled = computed(() => !reduced.value && route.query.motion !== 'off')
const {
  active: motionActive,
  revealNow,
  refresh: refreshMotion,
} = useLandingMotion(root, { enabled: motionEnabled })
const sampleSection = ref(null)
const sampleTitle = ref(null)

// "샘플 분석 보기" (AC3): 샘플 절로 스크롤하고(reduced-motion이면 즉시) 제목에 포커스를 옮긴다.
// 숨겨 둔 샘플 절은 스크롤을 기다리지 않고 먼저 보이게 한다 (U-1d AC5)
async function showSample() {
  revealNow(sampleSection.value)
  await nextTick()
  sampleSection.value?.scrollIntoView?.({
    behavior: reduced.value ? 'auto' : 'smooth',
    block: 'start',
  })
  sampleTitle.value?.focus({ preventScroll: true })
}

const container = 'mx-auto w-full max-w-[1080px] px-4 sm:px-6'
</script>

<template>
  <div ref="root" class="flex min-h-screen flex-col bg-bg text-text" data-view="landing">
    <SkipLink />
    <LandingTopBar />
    <main id="main" tabindex="-1" class="flex flex-1 flex-col gap-20 pb-20 outline-none">
      <div :class="container">
        <LandingHero :motion="motionActive" @show-sample="showSample" />
      </div>

      <div class="border-y border-border bg-surface py-12 sm:py-16">
        <section
          id="sample"
          ref="sampleSection"
          :class="[container, 'flex scroll-mt-16 flex-col gap-6']"
          aria-labelledby="landing-sample-title"
        >
          <div class="flex flex-col gap-2" data-reveal>
            <h2 id="landing-sample-title" ref="sampleTitle" tabindex="-1" class="m-0 outline-none">
              샘플 분석 결과를 직접 눌러 보세요
            </h2>
            <p class="m-0 max-w-2xl break-keep text-text-muted">
              공개 저장소 <span class="font-mono text-sm">mybatis-spring-boot-sample-xml</span>을
              분석한 실제 결과예요. 개념을 누르면 그 개념이 나온 코드 줄에 형광펜이 칠해져요.
            </p>
          </div>
          <LandingSample data-reveal />
        </section>
      </div>

      <div :class="container" data-reveal>
        <LandingSteps />
      </div>

      <div :class="container" data-reveal>
        <LandingPopularConcepts @settled="refreshMotion" />
      </div>

      <div :class="container" data-reveal>
        <section
          class="flex flex-col items-start gap-4 rounded-md border border-border bg-surface p-6 shadow-1 sm:flex-row sm:items-center sm:justify-between sm:p-8"
          aria-labelledby="landing-closing-title"
        >
          <div class="flex flex-col gap-1">
            <h2 id="landing-closing-title" class="m-0">내 프로젝트도 근거를 들어 설명해 보세요</h2>
            <p class="m-0 text-text-muted">가입하면 바로 내 코드 분석을 요청할 수 있어요.</p>
          </div>
          <BaseButton :to="SIGNUP_TO" class="w-full sm:w-auto" data-action="closing-signup">
            내 코드로 시작하기
          </BaseButton>
        </section>
      </div>
    </main>
    <LandingFooter />
  </div>
</template>
