<script setup>
// 관리자 공통 레이아웃 (F-00b AC9, NU-1c AC-C5). 사이드 메뉴는 /admin 자식 route의 meta.adminNav로 만든다.
// 지금 위치는 회원 옆 메뉴(AppSidebar)와 같은 왼쪽 evidence 막대 + 굵은 글자 + aria-current.
// 375px 같은 좁은 폭에서는 메뉴가 본문 위 가로 메뉴로 접힌다 (AC12).
// 가로 스크롤 줄이면 뒤쪽 탭(지금 화면 포함)이 화면 밖에 숨어서 여러 줄로 감는다 (#449).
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
      class="self-start rounded-md border border-border bg-surface p-2 sm:p-2.5"
      aria-label="관리 메뉴"
    >
      <ul
        v-if="items.length > 0"
        class="m-0 flex list-none flex-wrap gap-1 p-0 sm:flex-col sm:flex-nowrap sm:gap-0.5"
      >
        <li v-for="item in items" :key="item.to.name">
          <!-- NU-1c AC-C5: 회원 옆 메뉴와 같은 지금 위치 표시. 중첩 자식 route에서도 aria-current를 단다 (형제 route인 새로 만들기·고치기 화면은 전처럼 강조 없음) -->
          <RouterLink v-slot="{ href, navigate, isActive }" :to="item.to" custom>
            <a
              :href="href"
              :aria-current="isActive ? 'page' : undefined"
              :class="[
                'flex h-10 items-center rounded-sm px-2.5 text-sm whitespace-nowrap text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary aria-[current=page]:shadow-[inset_3px_0_0_var(--color-evidence)]',
                isActive ? 'bg-primary-soft font-bold text-evidence' : '',
              ]"
              @click="navigate"
              >{{ item.label }}</a
            >
          </RouterLink>
        </li>
      </ul>
      <p v-else class="m-0 text-sm text-text-muted">아직 관리 메뉴가 없어요.</p>
    </nav>
    <section class="min-w-0">
      <RouterView />
    </section>
  </div>
</template>
