<script setup>
// 랜딩 히어로 (LP-1 AC3, WP-12b AC1). 1024px 이상은 왼쪽 글 + 오른쪽 샘플 코드 지도 자동 투어, 그 아래는 글 → 투어 한 칸.
// 글: 한 줄 가치 제안(h1)·보조 문구·주 버튼(가입 → 분석 요청)·보조 버튼(샘플 절로 이동)·흐린 글자 한 줄(알약 배지·아이콘 줄 대신, 금지 목록).
// 보조 버튼의 스크롤·포커스는 샘플 절을 가진 LandingView가 한다 (show-sample 이벤트).
// 제목 핵심 구절은 처음부터 형광펜이 칠해져 있다 (U-1d 스크롤 연출은 WP-12b AC6에서 지움). box-decoration-clone으로 줄마다 칠해진다.
import { ArrowDown } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import LandingHeroTour from './LandingHeroTour.vue'
import { SIGNUP_TO } from './links'

defineProps({
  still: { type: Boolean, default: false }, // ?motion=off: 투어 자동 재생 없이 1단계 (ui-check 스크린샷)
})
const emit = defineEmits(['show-sample'])
</script>

<template>
  <section class="py-12 sm:py-16" aria-labelledby="landing-title">
    <div data-role="hero-grid" class="grid items-center gap-10 lg:grid-cols-2">
      <div data-role="hero-copy" class="flex min-w-0 flex-col items-start gap-6">
        <h1 id="landing-title" class="m-0 text-hero leading-tight break-keep">
          AI가 쓴 코드, 이제
          <span
            data-highlight
            class="box-decoration-clone rounded-sm bg-linear-to-r from-highlight to-highlight bg-size-[100%_100%] bg-no-repeat px-1 text-on-highlight"
            >내가 설명할 수 있게</span
          >
        </h1>
        <p class="m-0 max-w-2xl text-lg leading-relaxed break-keep text-text-muted">
          수준별 설명 → 개념 카드 → 퀴즈·복습으로 내 프로젝트를 근거를 들어 설명하세요.
        </p>
        <div class="flex w-full flex-col gap-2 sm:w-auto sm:flex-row">
          <BaseButton :to="SIGNUP_TO" data-action="hero-signup">무료로 시작하기</BaseButton>
          <BaseButton variant="secondary" data-action="show-sample" @click="emit('show-sample')">
            샘플 분석 보기
            <ArrowDown class="size-4" aria-hidden="true" />
          </BaseButton>
        </div>
        <p data-role="hero-points" class="m-0 text-sm break-keep text-text-muted">
          AI로 만든 프로젝트를 내 지식으로 · 입문·주니어·숙련 수준별 설명 · 개념이 나온 코드 줄에
          형광펜 · 내 코드로 만든 퀴즈와 복습
        </p>
      </div>
      <div class="min-w-0">
        <LandingHeroTour :still="still" />
      </div>
    </div>
  </section>
</template>
