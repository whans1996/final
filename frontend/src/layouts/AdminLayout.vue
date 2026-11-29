<script setup>
// 관리자 공통 레이아웃 (F-00b AC9). 사이드 메뉴는 /admin 자식 route의 meta.adminNav로 만든다.
// 375px 같은 좁은 폭에서는 메뉴가 본문 위 가로 메뉴로 접힌다 (AC12).
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { adminNavItems } from '@/utils/navItems'

const route = useRoute()

// matched[0]은 /admin 부모 route 레코드다 (children에 자식 route 정의가 들어 있다)
const items = computed(() => adminNavItems(route.matched[0]))
</script>

<template>
  <div
    class="grid grid-cols-[minmax(0,1fr)] gap-4 pt-4 pb-8 sm:grid-cols-[200px_minmax(0,1fr)] sm:gap-6 sm:pt-8"
  >
    <nav
      class="self-start rounded-sm border border-border bg-surface p-2 sm:p-4"
      aria-label="관리 메뉴"
    >
      <ul v-if="items.length > 0" class="m-0 flex list-none gap-2 overflow-x-auto p-0 sm:flex-col">
        <li v-for="item in items" :key="item.to.name">
          <RouterLink
            :to="item.to"
            class="block rounded-sm px-3 py-2 whitespace-nowrap text-text no-underline [&.router-link-active]:bg-bg [&.router-link-active]:font-bold [&.router-link-active]:text-primary"
            >{{ item.label }}</RouterLink
          >
        </li>
      </ul>
      <p v-else class="m-0 text-sm text-text-muted">아직 관리 메뉴가 없습니다.</p>
    </nav>
    <section class="min-w-0">
      <RouterView />
    </section>
  </div>
</template>
