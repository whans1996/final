<script setup>
// 640 미만 회원 하단 메뉴 네 칸 (F-29b AC5, UX-18): 위쪽 메뉴와 같은 묶음(내 길·복습·면접·사람들). 나머지는 헤더의 내 얼굴 → 드로어.
// 지금 칸은 그림 밑 주황 차선 + 진한 글자 + aria-current, 칸마다 터치 목표 44px 이상.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { navIcon } from '@/utils/navIcons'
import { activeGroup, mainMenu } from '@/utils/navItems'

const props = defineProps({
  /** navGroups() 결과 */
  groups: { type: Array, required: true },
})
const route = useRoute()
const items = computed(() => mainMenu(props.groups))
const activeKey = computed(() => activeGroup(route, props.groups)?.key ?? null)
</script>

<template>
  <nav
    aria-label="하단 메뉴"
    class="fixed inset-x-0 bottom-0 z-30 grid h-[calc(68px+env(safe-area-inset-bottom))] grid-cols-4 border-t-2 border-border bg-bg pb-[env(safe-area-inset-bottom)] sm:hidden"
  >
    <RouterLink
      v-for="item in items"
      :key="item.key"
      :to="item.to"
      :aria-current="item.key === activeKey ? 'page' : undefined"
      :data-nav-group="item.key"
      class="flex min-h-11 min-w-0 flex-col items-center justify-center gap-1 text-xs font-bold whitespace-nowrap text-text-muted no-underline focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=page]:text-text"
    >
      <span
        class="grid h-8 w-14 place-items-center rounded-full"
        :class="item.key === activeKey ? 'bg-way-soft' : ''"
      >
        <component :is="navIcon(item.icon)" class="size-6" aria-hidden="true" />
      </span>
      {{ item.label }}
    </RouterLink>
  </nav>
</template>
