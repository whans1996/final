<script setup>
// 헤더 가운데 알약 탭 (UX-17 캔버스 셸). 레일에서 고른 묶음의 화면들을 한 번에 옮겨 다닌다:
// 내 프로젝트·분석 요청·팀·개념 카드 / 오늘 복습·오답 노트 / 면접 질문·포트폴리오·자소서 / 글·공개 분석·소식·챌린지·개발 뉴스.
// 목록은 utils/navItems.js shellTabs(). 좁으면 옆으로 밀리고, 지금 탭이 보이게 맞춘다. 분석 방 네 개(JourneyRail)도 이 모양을 쓴다
import { nextTick, onMounted, useTemplateRef, watch } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps({
  /** `[{ label, to, attrs? }]` */
  items: { type: Array, required: true },
  label: { type: String, required: true },
  /** 지금 탭의 순서 (없으면 -1) */
  active: { type: Number, default: -1 },
})
const row = useTemplateRef('row')

async function showCurrent() {
  await nextTick()
  const el = row.value
  const now = el?.querySelector('[aria-current=page]')
  if (now) el.scrollLeft = now.offsetLeft - (el.clientWidth - now.offsetWidth) / 2
}
onMounted(showCurrent)
watch(() => props.active, showCurrent)
</script>

<template>
  <nav :aria-label="label" class="mx-auto min-w-0">
    <ul
      ref="row"
      class="relative m-0 flex list-none gap-0.5 overflow-x-auto rounded-full bg-field p-1 [scrollbar-width:none]"
    >
      <li v-for="(item, i) in items" :key="item.label" class="shrink-0">
        <RouterLink
          :to="item.to"
          v-bind="item.attrs"
          :aria-current="i === active ? 'page' : undefined"
          class="flex min-h-11 items-center rounded-full px-2.5 text-sm font-semibold whitespace-nowrap text-text no-underline hover:bg-surface focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=page]:bg-ink aria-[current=page]:text-bg sm:px-[clamp(12px,1.5vw,22px)] sm:text-base sm:leading-none"
        >
          {{ item.label }}
        </RouterLink>
      </li>
    </ul>
  </nav>
</template>
