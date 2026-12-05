<script setup>
// 랜딩 히어로 (LP-1 AC3): 한 줄 가치 제안(h1)·보조 문구·주 버튼(가입 → 분석 요청)·보조 버튼(샘플 절로 이동).
// 보조 버튼의 스크롤·포커스는 샘플 절을 가진 LandingView가 한다 (show-sample 이벤트).
// 제목 핵심 구절의 형광펜 (U-1d AC2): motion이면 칠하지 않은 채 시작하고 useLandingMotion이 칠한다.
// 줄바꿈되는 inline 구절이라 transform 대신 배경 크기로 칠하고, box-decoration-clone으로 줄마다 칠해진다.
import { ArrowDown, Highlighter, Layers, ListChecks } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import { SIGNUP_TO } from './links'

defineProps({ motion: { type: Boolean, default: false } })
const emit = defineEmits(['show-sample'])

const points = [
  { icon: Layers, text: '입문·주니어·숙련 수준별 설명' },
  { icon: Highlighter, text: '개념이 나온 코드 줄에 형광펜' },
  { icon: ListChecks, text: '내 코드로 만든 퀴즈와 복습' },
]
</script>

<template>
  <section class="flex flex-col items-start gap-6 py-12 sm:py-20" aria-labelledby="landing-title">
    <p class="m-0 rounded-full bg-primary-soft px-3 py-1 text-sm font-semibold text-primary">
      AI로 만든 프로젝트를 내 지식으로
    </p>
    <h1 id="landing-title" class="m-0 max-w-3xl text-hero leading-tight break-keep">
      AI가 쓴 코드, 이제
      <span
        data-highlight
        class="box-decoration-clone rounded-sm bg-linear-to-r from-highlight to-highlight bg-no-repeat px-1"
        :class="motion ? 'bg-size-[0%_100%]' : 'bg-size-[100%_100%] text-on-highlight'"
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
    <ul class="m-0 flex list-none flex-col gap-2 p-0 text-sm text-text-muted sm:flex-row sm:gap-6">
      <li v-for="point in points" :key="point.text" class="flex items-center gap-2">
        <component :is="point.icon" class="size-4 text-primary" aria-hidden="true" />
        {{ point.text }}
      </li>
    </ul>
  </section>
</template>
