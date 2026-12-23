<script setup>
// UX-10 첫 입장 기능 지도: 왜이코드로 하는 일을 길 하나로 (UX-18 시안 helpstart). 정류장 5개(순서대로) + 길 옆 도구 4개.
// 길은 WayRoad라 넓으면 가로, 좁으면 세로다. 정류장 이름이 그 화면으로 가는 링크다.
// FR-1b (FR-1-ui 10절): 비회원의 "따라 읽기" 역은 샘플 흐름 체험(/try)의 시작점이고,
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { BookOpen, MessageCircle, Map, RotateCcw } from 'lucide-vue-next'
import WayRoad from '@/components/way/WayRoad.vue'
import WaySign from '@/components/way/WaySign.vue'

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
    label: '분석',
    desc: '저장소를 넣으면 핵심 흐름을 찾아요',
    to: '/analyses/new',
  },
  {
    key: 'read',
    label: '따라 읽기',
    desc: '화면에서 DB까지 파일:줄로',
    to: '/analyses',
  },
  {
    key: 'check',
    label: '확인 문제',
    desc: '틀리면 그 단계로 돌아가요',
    to: '/analyses',
  },
  {
    key: 'explain',
    label: '내 말로 설명',
    desc: '빠진 곳을 빨간 펜으로',
    to: '/analyses',
  },
  {
    key: 'interview',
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
// 아직 답하지 않은 길이라 표지판은 모두 "?"다. 읽어 줄 상태는 없다
const stops = computed(() =>
  STATIONS.map((s) => ({
    key: s.key,
    label: s.label,
    note: s.desc,
    to: linkTo(s.to, s.key),
    state: '',
  })),
)
</script>

<template>
  <section aria-labelledby="way-feature-map-title" data-role="way-feature-map">
    <h2 id="way-feature-map-title" class="m-0 text-lg leading-tight font-bold">
      {{ title }}
    </h2>

    <WayRoad class="mt-4" :stops="stops" :at="0" :done="0" label="길 순서" />

    <ul
      class="m-0 mt-4 flex list-none flex-wrap items-center justify-center gap-x-7 gap-y-2 ps-0 text-base font-bold"
    >
      <li class="flex items-center gap-3"><WaySign :size="40" />아직 답하지 않은 왜?</li>
      <li class="flex items-center gap-3"><WaySign known :size="40" />설명할 수 있게 된 곳</li>
    </ul>

    <div class="mt-7 flex flex-wrap items-center gap-3">
      <span class="w-full text-base font-bold sm:me-1 sm:w-auto">길 옆 도구</span>
      <RouterLink
        v-for="t in TOOLS"
        :key="t.key"
        :to="linkTo(t.to, t.key)"
        class="press inline-flex min-h-12 items-center gap-2 rounded-sm bg-surface px-4 text-base font-bold text-text no-underline [--edge:var(--vn-edge)] [--line:var(--vn-edge)] hover:bg-code-bg focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-primary"
        :data-tool="t.key"
      >
        <component :is="t.icon" class="size-5" aria-hidden="true" />{{ t.label }}
      </RouterLink>
    </div>
  </section>
</template>
