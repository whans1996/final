<script setup>
// 관리자 공통 레이아웃 (F-00b AC9, NU-1c AC-C5). 사이드 메뉴는 /admin 자식 route의 meta.adminNav로 만든다.
// 지금 위치는 회원 옆 메뉴(AppSidebar)와 같은 왼쪽 evidence 막대 + 굵은 글자 + aria-current.
// 375px 같은 좁은 폭에서는 메뉴가 본문 위 가로 메뉴로 접힌다 (AC12).
// 가로 스크롤 줄이면 뒤쪽 탭(지금 화면 포함)이 화면 밖에 숨어서 여러 줄로 감는다 (#449).
// NU-1h AC-H3 (시안 Q-Settings-Admin): 220px 메뉴 판 + "관리 메뉴" 작은 제목 + 항목마다 아이콘(라우트 이름으로 고름, 없으면 아이콘 없이).
// 신고 3종은 같은 탭 머리(ReportTabs)를 공유하고, 탭을 누르면 라우트가 바뀌므로 이 메뉴의 지금 항목(isActive)도 함께 바뀐다.
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import {
  BookOpen,
  ChartColumn,
  Flag,
  LayoutDashboard,
  MessageCircle,
  Ticket,
  Trophy,
} from 'lucide-vue-next'
import { adminNavItems } from '@/utils/navItems'

/** 빈 경로 자식(/admin)이라 vue-router가 다른 자식에서도 isActive로 보는 항목: 정확히 그 주소일 때만 강조한다 (NU-3 AC31) */
const EXACT = new Set(['admin-home'])

const ICONS = {
  'admin-home': LayoutDashboard,
  'admin-concepts': BookOpen,
  'admin-challenges': Trophy,
  'admin-explanation-reports': ChartColumn,
  'admin-quiz-reports': Flag,
  'admin-community-reports': MessageCircle,
  'admin-signup-invites': Ticket,
}

const route = useRoute()

// matched[0]은 /admin 부모 route 레코드다 (children에 자식 route 정의가 들어 있다)
const items = computed(() => adminNavItems(route.matched[0]))
</script>

<template>
  <div
    class="grid grid-cols-[minmax(0,1fr)] gap-4 pt-4 pb-8 sm:grid-cols-[200px_minmax(0,1fr)] sm:gap-6 sm:pt-8 lg:grid-cols-[220px_minmax(0,1fr)] lg:gap-10"
  >
    <!-- 판 머리 "관리 메뉴"는 본문 h1보다 앞에 오므로 제목 요소가 아닌 글로 두고 nav 이름으로 잇는다.
         aria-label은 항목이 없어 머리 글이 없을 때의 이름이자 기존 선택자라 그대로 둔다 (같은 이름) -->
    <nav
      class="self-start rounded-md border border-border bg-surface p-2 sm:p-3"
      aria-label="관리 메뉴"
      :aria-labelledby="items.length > 0 ? 'admin-nav-title' : undefined"
    >
      <p
        v-if="items.length > 0"
        id="admin-nav-title"
        class="m-0 hidden px-2.5 pt-1 pb-1.5 text-xs font-semibold text-text-muted sm:block"
      >
        관리 메뉴
      </p>
      <ul
        v-if="items.length > 0"
        class="m-0 flex list-none flex-wrap gap-1 p-0 sm:flex-col sm:flex-nowrap sm:gap-0.5"
      >
        <li v-for="item in items" :key="item.to.name">
          <!-- NU-1c AC-C5: 회원 옆 메뉴와 같은 지금 위치 표시. 중첩 자식 route에서도 aria-current를 단다 (형제 route인 새로 만들기·고치기 화면은 전처럼 강조 없음) -->
          <RouterLink v-slot="{ href, navigate, isActive, isExactActive }" :to="item.to" custom>
            <a
              :href="href"
              :aria-current="
                (EXACT.has(item.to.name) ? isExactActive : isActive) ? 'page' : undefined
              "
              :class="[
                'flex h-10 items-center gap-2.5 rounded-sm px-2.5 text-sm whitespace-nowrap sm:h-11 text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary aria-[current=page]:shadow-[inset_3px_0_0_var(--color-evidence)]',
                (EXACT.has(item.to.name) ? isExactActive : isActive)
                  ? 'bg-primary-soft font-bold text-evidence'
                  : '',
              ]"
              @click="navigate"
            >
              <component
                :is="ICONS[item.to.name]"
                v-if="ICONS[item.to.name]"
                class="size-[18px] shrink-0"
                aria-hidden="true"
              />{{ item.label }}</a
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
