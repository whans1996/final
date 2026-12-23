<script setup>
// 묶음 탭 줄 (NU-3 AC8). 옆 메뉴를 7개로 줄이며 빠진 화면(분석 요청·내 분석·프로젝트·샘플 / 글·공개 분석·피드·챌린지)을
// 한 번에 옮겨 다니게 화면 머리에 두는 링크 탭이다. 쿼리 탭(BaseTabs, role=tablist)과 달리 주소가 바뀌는 이동이라
// nav + 링크로 두고 지금 화면에 aria-current="page"를 단다. 모양은 BaseTabs 알약 묶음과 같다 (UX-17).
// 탭 목록은 utils/navItems.js SECTION_TABS, 어느 화면에 그릴지는 route meta.sectionTabs (회원 셸 AppShell이 그린다).
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { SECTION_TABS } from '@/utils/navItems'

const props = defineProps({
  /** SECTION_TABS의 key ('projects' | 'community') */
  section: { type: String, required: true },
})

const route = useRoute()
const tabs = computed(() => SECTION_TABS[props.section] ?? null)
</script>

<template>
  <nav v-if="tabs" :aria-label="`${tabs.label} 화면`" :data-section-tabs="section" class="pt-6">
    <ul
      class="m-0 flex w-max max-w-full list-none gap-1 overflow-x-auto p-0 [scrollbar-width:none]"
    >
      <li v-for="item in tabs.items" :key="item.to" class="shrink-0">
        <RouterLink
          :to="item.to"
          :aria-current="item.to === route.path ? 'page' : undefined"
          class="flex items-center no-underline lane-mark min-h-12 shrink-0 rounded-sm px-3 text-[15px] font-bold whitespace-nowrap text-text-muted hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary sm:px-4 sm:text-base aria-[current=page]:text-text"
        >
          {{ item.label }}
        </RouterLink>
      </li>
    </ul>
  </nav>
</template>
