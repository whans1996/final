<script setup>
// 회원 왼쪽 레일 (F-29b AC2, UX-17 캔버스 셸): 640 이상에서 다섯 묶음(대시보드·내 프로젝트·복습·면접 준비·둘러보기)을
// 그림 + 이름으로 늘 같은 자리에 둔다. 묶음 안의 화면은 헤더 가운데 탭(ShellTabs)이 맡는다. 지금 묶음은 연주황 바탕 + aria-current.
// 낮은 화면(가로로 든 휴대폰)은 그림만 남기고 이름은 읽어 주는 글자로 둔다.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { navIcon } from '@/utils/navIcons'
import { activeGroup, railItems } from '@/utils/navItems'

const props = defineProps({
  /** navGroups() 결과 `[{ key, label, items: [{ label, to, icon }] }]` */
  groups: { type: Array, required: true },
})

const route = useRoute()
const items = computed(() => railItems(props.groups))
const activeKey = computed(() => activeGroup(route, props.groups)?.key ?? null)
</script>

<template>
  <aside
    id="app-sidebar"
    class="sticky top-16 z-20 hidden h-[calc(100dvh-4rem)] w-[5.25rem] shrink-0 bg-surface sm:block [@media(max-height:479px)]:w-14"
  >
    <nav aria-label="주 메뉴" class="h-full overflow-y-auto px-1.5 py-3 [scrollbar-width:none]">
      <ul class="m-0 flex list-none flex-col gap-1 p-0">
        <li v-for="item in items" :key="item.key">
          <RouterLink
            :to="item.to"
            :aria-current="item.key === activeKey ? 'page' : undefined"
            :data-nav-group="item.key"
            class="flex h-17 flex-col items-center justify-center gap-1 rounded-[14px] text-xs font-semibold whitespace-nowrap text-text no-underline hover:bg-bg focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=page]:bg-way-soft [@media(max-height:479px)]:h-11"
          >
            <component :is="navIcon(item.icon)" class="size-6 shrink-0" aria-hidden="true" />
            <span class="tracking-[-0.03em] [@media(max-height:479px)]:sr-only">{{
              item.label
            }}</span>
          </RouterLink>
        </li>
      </ul>
    </nav>
  </aside>
</template>
