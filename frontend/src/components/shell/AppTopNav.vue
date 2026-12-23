<script setup>
// 회원 위쪽 메뉴 (UX-18): 640 이상에서 네 묶음(내 길·복습·면접·사람들). 지금 묶음은 글자 밑에 주황 차선이 깔린다 + aria-current.
// 640 미만은 같은 항목이 하단 메뉴(AppBottomTabs)로 간다. 묶음 안의 화면은 헤더 아래 탭 줄(ShellTabs)이 맡는다.
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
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
  <nav aria-label="주 메뉴" class="hidden min-w-0 sm:block">
    <ul class="m-0 flex list-none gap-1 p-0 lg:gap-2.5">
      <li v-for="item in items" :key="item.key">
        <RouterLink
          :to="item.to"
          :aria-current="item.key === activeKey ? 'page' : undefined"
          :data-nav-group="item.key"
          class="lane-mark flex min-h-12 items-center rounded-sm px-3.5 text-[17px] font-bold whitespace-nowrap text-text-muted no-underline hover:text-text focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary aria-[current=page]:text-text lg:px-4"
        >
          {{ item.label }}
        </RouterLink>
      </li>
    </ul>
  </nav>
</template>
