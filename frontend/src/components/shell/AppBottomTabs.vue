<script setup>
// 640 미만 회원 하단 탭 5칸 (UX-16 AC19). 왼쪽 메뉴와 같은 목록(bottomTabs.js)이고, 나머지 화면은 헤더 "전체"로 간다.
// 지금 탭은 옅은 주황 바탕 + 굵은 글자 + aria-current, 칸마다 터치 목표 44px 이상.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { navIcon } from '@/utils/navIcons'
import { activeNavPath } from '@/utils/navItems'
import { BOTTOM_TABS } from './bottomTabs'

const route = useRoute()
const activeTo = computed(() =>
  activeNavPath(route.path, BOTTOM_TABS, route.meta?.navSection, route.query),
)
</script>

<template>
  <nav
    aria-label="하단 탭"
    class="fixed inset-x-0 bottom-0 z-30 grid h-[calc(60px+env(safe-area-inset-bottom))] grid-cols-5 bg-surface pb-[env(safe-area-inset-bottom)] sm:hidden"
  >
    <RouterLink
      v-for="item in BOTTOM_TABS"
      :key="item.to"
      :to="item.to"
      :aria-current="item.to === activeTo ? 'page' : undefined"
      :class="[
        'flex min-h-11 flex-col items-center justify-center gap-0.5 text-xs font-bold text-text no-underline focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary',
        item.to === activeTo ? 'bg-way-soft' : '',
      ]"
    >
      <component :is="navIcon(item.icon)" class="size-5" aria-hidden="true" />
      {{ item.label }}
    </RouterLink>
  </nav>
</template>
