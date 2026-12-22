<script setup>
// 회원 왼쪽 메뉴 (UX-16 AC19 노선도 시안): 640 이상에서 84px, 아이콘 + 이름 5칸(bottomTabs.js). 640 미만은 하단 탭.
// 지금 위치는 옅은 주황 바탕 + 굵은 글자 + aria-current.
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
  <aside
    id="app-sidebar"
    class="sticky top-14 z-20 hidden h-[calc(100dvh-3.5rem)] w-21 shrink-0 flex-col overflow-y-auto bg-surface sm:flex"
  >
    <nav aria-label="주 메뉴">
      <ul class="m-0 flex list-none flex-col gap-1 px-2 py-3">
        <li v-for="item in BOTTOM_TABS" :key="item.to">
          <RouterLink
            :to="item.to"
            :aria-current="item.to === activeTo ? 'page' : undefined"
            :class="[
              'flex h-17 flex-col items-center justify-center gap-1 rounded-sm text-xs font-bold text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary',
              item.to === activeTo ? 'bg-way-soft' : 'hover:bg-primary-soft',
            ]"
          >
            <component :is="navIcon(item.icon)" class="size-6" aria-hidden="true" />
            {{ item.label }}
          </RouterLink>
        </li>
      </ul>
    </nav>
  </aside>
</template>
