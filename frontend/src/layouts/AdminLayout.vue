<script setup>
// 관리자 공통 레이아웃 (F-00b AC9). 관리 메뉴는 /admin 자식 route의 meta.adminNav로 만든다.
// UX-4 (AU-1 AC55): 앱 옆 메뉴(AppSidebar) 옆에 220px 관리 메뉴 판이 하나 더 있고 관리자 홈 카드 6개가 같은 목록을
// 또 보여 메뉴가 세 겹이었다 → 판과 카드를 빼고 본문 머리에 링크 탭 줄 하나(SectionTabs와 같은 모양)만 둔다.
// 신고 3종은 "신고 처리" 탭 하나로 묶고(adminNav.group 'reports'), 그 안의 종류 탭은 ReportTabs가 그린다.
// 지금 탭은 aria-current="page" + 잉크 밑줄 2px + 굵게. 새로 만들기·고치기처럼 탭 아래 화면에서도 그 탭이 지금 위치다.
// 좁은 폭에서는 가로 스크롤 대신 여러 줄로 감아 지금 탭이 화면 밖에 숨지 않게 한다 (#449).
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { adminTabs } from '@/utils/navItems'

const route = useRoute()

// matched[0]은 /admin 부모 route 레코드다 (children에 자식 route 정의가 들어 있다)
const tabs = computed(() => adminTabs(route.matched[0]))

function isCurrent(tab) {
  const base = route.matched[0]?.path ?? '/admin'
  return tab.paths.some(
    (p) => route.path === `${base}/${p}` || route.path.startsWith(`${base}/${p}/`),
  )
}
</script>

<template>
  <div class="flex flex-col gap-6 pt-4 pb-8 sm:pt-6">
    <nav aria-label="관리 메뉴" data-role="admin-tabs">
      <ul
        v-if="tabs.length > 0"
        class="m-0 flex list-none flex-wrap gap-x-1 border-b border-border p-0"
      >
        <li v-for="tab in tabs" :key="tab.to.name" class="shrink-0">
          <RouterLink
            :to="tab.to"
            :aria-current="isCurrent(tab) ? 'page' : undefined"
            :data-admin-tab="tab.to.name"
            :class="[
              '-mb-px flex min-h-11 items-center border-b-2 px-3 text-sm whitespace-nowrap no-underline transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:min-h-10',
              isCurrent(tab)
                ? 'border-text font-bold text-text'
                : 'border-transparent text-text-muted hover:text-text',
            ]"
          >
            {{ tab.label }}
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
