<script setup>
// UX-10 첫 입장 기능 지도: 왜이코드로 하는 일을 노선 하나로 (UX-17 시안 S-First). 정거장 5개(순서대로) + 길 옆 도구 4개.
// 첫 로그인 홈과 도움말 "처음 시작하기"가 같은 부품을 쓴다. 넓으면 가로 노선, 좁으면 세로 노선이다.
// FR-1b (FR-1-ui 10절): 비회원의 "따라 읽기" 역은 샘플 흐름 체험(/try)의 시작점이고,
import { RouterLink } from 'vue-router'
import {
  BookOpen,
  MessageCircle,
  Mic,
  PenLine,
  ListChecks,
  Map,
  RotateCcw,
  ScanSearch,
  Footprints,
} from 'lucide-vue-next'

const props = defineProps({
  /** 비회원이면 모든 역이 샘플 체험으로 간다 ("따라 읽기"는 샘플 흐름 체험 /try, 나머지는 샘플 목록) */
  guest: { type: Boolean, default: false },
  /** 아직 분석이 없는 회원이면 분석이 있어야 하는 칸은 빈 목록 대신 샘플 체험으로 간다 (UX-17 AC39) */
  empty: { type: Boolean, default: false },
  title: { type: String, default: '왜이코드로 하는 일, 한눈에' },
})

const STATIONS = [
  {
    key: 'analyze',
    icon: ScanSearch,
    label: '분석',
    desc: '저장소를 넣으면 핵심 흐름을 찾아요',
    to: '/analyses/new',
  },
  {
    key: 'read',
    icon: Footprints,
    label: '따라 읽기',
    desc: '화면에서 DB까지 파일:줄로',
    to: '/analyses',
  },
  {
    key: 'check',
    icon: ListChecks,
    label: '확인 문제',
    desc: '틀리면 그 단계로 돌아가요',
    to: '/analyses',
  },
  {
    key: 'explain',
    icon: PenLine,
    label: '내 말로 설명',
    desc: '빠진 곳을 빨간 펜으로',
    to: '/analyses',
  },
  {
    key: 'interview',
    icon: Mic,
    label: '면접 답하기',
    desc: '코드 근거로 답하고 피드백',
    to: '/interview',
  },
]
const TOOLS = [
  { key: 'map', icon: Map, label: '코드 지도', to: '/analyses' },
  { key: 'concepts', icon: BookOpen, label: '개념 카드', to: '/concepts' },
  { key: 'review', icon: RotateCcw, label: '복습', to: '/review' },
  { key: 'ask', icon: MessageCircle, label: 'AI에게 묻기', to: '/analyses' },
]
const WITHOUT_ANALYSIS = {
  read: '/try',
  check: '/try?stage=check',
  explain: '/try?stage=explain',
  map: '/samples',
  ask: '/samples',
}
const linkTo = (to, key) => {
  if (!props.guest) return (props.empty && WITHOUT_ANALYSIS[key]) || to
  return key === 'read' ? '/try' : '/samples'
}
</script>

<template>
  <section
    class="rounded-md bg-surface p-5 sm:p-8"
    aria-labelledby="way-feature-map-title"
    data-role="way-feature-map"
  >
    <h2 id="way-feature-map-title" class="m-0 text-xl leading-tight font-black tracking-[-0.03em]">
      {{ title }}
    </h2>

    <ol class="m-0 mt-6 flex list-none flex-col ps-0 lg:grid lg:grid-cols-5" aria-label="길 순서">
      <li
        v-for="(s, i) in STATIONS"
        :key="s.key"
        class="relative pb-5 last:pb-0 lg:pb-0"
        :class="
          i < STATIONS.length - 1
            ? 'before:absolute before:top-7 before:bottom-0 before:left-[25px] before:w-1.5 before:bg-rail lg:before:top-[25px] lg:before:right-0 lg:before:bottom-auto lg:before:left-7 lg:before:h-1.5 lg:before:w-full'
            : ''
        "
      >
        <RouterLink
          :to="linkTo(s.to, s.key)"
          class="group relative flex items-center gap-4 rounded-md text-text no-underline focus-visible:outline-3 focus-visible:outline-offset-4 focus-visible:outline-primary lg:flex-col lg:items-start lg:gap-3 lg:pe-4"
          :data-station="s.key"
        >
          <span
            class="relative grid size-14 shrink-0 place-items-center rounded-full border-4 bg-surface transition-colors duration-200 group-hover:border-primary group-hover:bg-primary group-hover:text-on-solid"
            :class="i ? 'border-rail' : 'border-ink'"
            aria-hidden="true"
            ><component :is="s.icon" class="size-6"
          /></span>
          <span class="flex min-w-0 flex-col gap-0.5">
            <b class="text-base font-bold">{{ s.label }}</b>
            <span class="text-sm break-keep text-text-muted">{{ s.desc }}</span>
          </span>
        </RouterLink>
      </li>
    </ol>

    <div class="mt-6 flex flex-wrap items-center gap-2">
      <span class="me-1 w-full text-sm text-text-muted sm:w-auto">길 옆 도구</span>
      <RouterLink
        v-for="t in TOOLS"
        :key="t.key"
        :to="linkTo(t.to, t.key)"
        class="inline-flex min-h-11 items-center gap-2 rounded-full bg-field px-4 text-sm font-semibold text-text no-underline transition-colors hover:bg-primary-soft focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary"
        :data-tool="t.key"
      >
        <component :is="t.icon" class="size-4.5" aria-hidden="true" />{{ t.label }}
      </RouterLink>
    </div>
  </section>
</template>
