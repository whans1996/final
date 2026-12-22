<script setup>
// UX-10 첫 입장 기능 지도: 왜이코드로 하는 일을 한 장에. 위 줄은 길(정거장 5개, 순서대로), 아래 줄은 길 옆 도구 4개.
// 랜딩(밤 띠, tone=night, 링크는 샘플 체험)과 첫 로그인 홈(tone=light, 링크는 실제 화면)이 같은 부품을 쓴다.
// FR-1b (FR-1-ui 10절): 비회원의 "따라 읽기" 칸은 샘플 흐름 체험(/try)의 시작점이고,
// 첫 로그인 홈의 "분석" 칸은 말풍선 도움말 첫 번째(분석 시작)가 가리키는 자리다 (data-coach).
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
  tone: { type: String, default: 'light', validator: (v) => ['light', 'night'].includes(v) },
  /** 비회원이면 모든 칸이 샘플 체험으로 간다 ("따라 읽기"는 샘플 흐름 체험 /try, 나머지는 샘플 목록) */
  guest: { type: Boolean, default: false },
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
    desc: '화면에서 DB까지 파일:\u2060줄로', // \u2060: '파일:줄'이 두 줄로 끊기지 않게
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
// 말풍선 도움말 핵심 4개의 자리 (FR-1b AC21). 분석이 없는 새 회원의 대시보드는 이 지도만 보이므로 여기에 모두 둔다
const COACH = { analyze: 'analyze-start', read: 'first-flow', map: 'map', review: 'today-path' }
const coachOf = (key) => (props.guest ? undefined : COACH[key])
const linkTo = (to, key) => {
  if (!props.guest) return to
  return key === 'read' ? '/try' : '/samples'
}
</script>

<template>
  <section
    class="rounded-md p-6 sm:p-8"
    :class="
      tone === 'night'
        ? 'bg-night text-night-text'
        : 'border-[1.5px] border-border bg-surface shadow-1 dark:bg-surface-raised'
    "
    aria-labelledby="way-feature-map-title"
    data-role="way-feature-map"
  >
    <div class="flex flex-wrap items-end justify-between gap-3">
      <div>
        <span
          class="inline-block rounded-full border-2 border-ink bg-yel px-3 py-0.5 font-cute text-xs text-on-yel"
          >ONE WAY</span
        >
        <h2 id="way-feature-map-title" class="m-0 mt-3 text-xl font-semibold tracking-[-0.03em]">
          {{ title }}
        </h2>
      </div>
      <p class="m-0 text-sm" :class="tone === 'night' ? 'text-night-muted' : 'text-text-muted'">
        왼쪽부터 순서대로 걸으면 면접에서 내 코드를 설명할 수 있어요
      </p>
    </div>

    <ol
      class="stations m-0 mt-6 grid list-none gap-3 ps-0 min-[1100px]:grid-cols-5 min-[1100px]:gap-6"
      aria-label="길 순서"
    >
      <li v-for="(s, i) in STATIONS" :key="s.key" class="relative">
        <RouterLink
          :to="linkTo(s.to, s.key)"
          class="station grid h-full grid-cols-[auto_minmax(0,1fr)] items-center gap-x-4 rounded-md border-[1.5px] p-4 no-underline transition-colors min-[1100px]:flex min-[1100px]:flex-col min-[1100px]:items-stretch min-[1100px]:gap-2"
          :class="
            tone === 'night'
              ? 'border-night-line bg-night-2 text-night-text hover:border-yel'
              : 'border-ink bg-bg text-text hover:bg-primary-soft'
          "
          :data-station="s.key"
          :data-coach="coachOf(s.key)"
        >
          <span class="row-span-2 flex items-center justify-between gap-3">
            <span
              class="grid size-9 place-items-center rounded-full border-2 border-ink bg-yel text-on-yel"
              aria-hidden="true"
              ><component :is="s.icon" class="size-4"
            /></span>
            <span
              class="font-cute text-xs"
              :class="tone === 'night' ? 'text-night-muted' : 'text-text-muted'"
              >0{{ i + 1 }}</span
            >
          </span>
          <b class="text-base font-semibold">{{ s.label }}</b>
          <span
            class="text-xs"
            :class="tone === 'night' ? 'text-night-muted' : 'text-text-muted'"
            >{{ s.desc }}</span
          >
        </RouterLink>
        <span v-if="i < STATIONS.length - 1" class="arrow" aria-hidden="true">→</span>
      </li>
    </ol>

    <div class="mt-5 flex flex-wrap items-center gap-2">
      <span class="me-1 text-sm" :class="tone === 'night' ? 'text-night-muted' : 'text-text-muted'"
        >길 옆 도구</span
      >
      <RouterLink
        v-for="t in TOOLS"
        :key="t.key"
        :to="linkTo(t.to, t.key)"
        class="inline-flex items-center gap-1.5 rounded-full border-[1.5px] px-3 py-1 text-sm font-semibold no-underline"
        :class="
          tone === 'night'
            ? 'border-night-line text-night-text hover:border-yel'
            : 'border-ink bg-surface text-text hover:bg-primary-soft'
        "
        :data-tool="t.key"
        :data-coach="coachOf(t.key)"
      >
        <component :is="t.icon" class="size-4" aria-hidden="true" />{{ t.label }}
      </RouterLink>
    </div>

    <!-- 이 지도에 붙이는 주 버튼 (분석이 없는 대시보드) -->
    <div v-if="$slots.action" class="mt-6"><slot name="action" /></div>
  </section>
</template>

<style scoped>
/* 정거장 사이 화살표는 다섯 칸이 한 줄일 때만 (1100 미만은 세로로 쌓인다. 좁은 다섯 칸은 글이 쪼개졌다) */
.arrow {
  display: none;
}
@media (width >= 68.75rem) {
  .arrow {
    position: absolute;
    top: 50%;
    right: -0.75rem; /* 칸 사이 간격(1.5rem)의 한가운데 */
    z-index: 1;
    display: block;
    transform: translate(50%, -50%);
    font-weight: 700;
    color: var(--vn-way);
  }
}
</style>
