<script setup>
// 회원 셸 (F-29b, UX-16 AC19 노선도 시안): 헤더 + 왼쪽 5칸(640 이상) + 본문 + 하단 5칸(640 미만) + "전체" 메뉴.
// "전체" 메뉴는 route meta.nav의 group으로 만든다 (navGroups, UX-8 AC41의 네 묶음). 셸은 데이터를 부르지 않는다.
// meta.sectionTabs가 있는 화면은 묶음 탭 줄(NU-3 AC8, 1024 이상은 헤더 가운데)을 두고, 없으면 헤더에 이동 경로(NU-3 AC13).
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { CircleHelp, LogOut, RotateCcw, Settings, Shield, User } from 'lucide-vue-next'
import NotificationBell from '@/components/notification/NotificationBell.vue'
import CoachHost from '@/components/onboarding/CoachHost.vue'
import { useCoachRestart } from '@/components/onboarding/useCoachRestart'
import SectionTabs from '@/components/common/SectionTabs.vue'
import CommandPaletteButton from '@/components/shell/CommandPaletteButton.vue'
import HeaderSearch from '@/components/shell/HeaderSearch.vue'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import AppBottomTabs from '@/components/shell/AppBottomTabs.vue'
import AppHeader from '@/components/shell/AppHeader.vue'
import AppSidebar from '@/components/shell/AppSidebar.vue'
import NavDrawer from '@/components/shell/NavDrawer.vue'
import UserMenu from '@/components/shell/UserMenu.vue'
import { useLogout } from '@/components/shell/useLogout'
import { useAuthStore } from '@/stores/auth'
import { breadcrumb, navGroups } from '@/utils/navItems'
import SkipLink from './SkipLink.vue'

defineProps({
  /** 본문 최대 폭 1440px (meta.wide), 아니면 1080px */
  wide: { type: Boolean, default: false },
})

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const logout = useLogout()
const restartCoach = useCoachRestart()
const groups = computed(() => navGroups(router.options.routes, auth))
const crumbs = computed(() => breadcrumb(route, groups.value))
const sectionTabs = computed(() => route.meta?.sectionTabs ?? null)
const drawerOpen = ref(false)
</script>

<template>
  <SkipLink />
  <!-- UX-16 AC19 노선도 시안: 헤더는 로고 · (묶음 탭) · 알림 · 나 · 전체. 검색·명령창은 "전체" 안에 있다 -->
  <AppHeader member :crumbs="sectionTabs ? [] : crumbs" :search="false" :palette="false">
    <template #notifications>
      <NotificationBell />
    </template>
    <template #account>
      <div class="hidden sm:block"><UserMenu /></div>
      <button
        type="button"
        data-action="open-full-menu"
        aria-haspopup="dialog"
        :aria-expanded="drawerOpen ? 'true' : 'false'"
        class="h-11 shrink-0 rounded-full bg-text px-4.5 text-sm font-bold whitespace-nowrap text-bg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
        @click="drawerOpen = true"
      >
        전체
      </button>
    </template>
  </AppHeader>
  <div class="flex">
    <AppSidebar />
    <main
      id="main"
      tabindex="-1"
      class="flex min-w-0 flex-1 flex-col px-4 pb-[calc(76px+env(safe-area-inset-bottom))] outline-none sm:px-6 sm:pb-4"
    >
      <div :class="['mx-auto w-full', wide ? 'max-w-[1440px]' : 'max-w-[1080px]']">
        <SectionTabs v-if="sectionTabs" :section="sectionTabs" />
        <slot />
      </div>
      <!-- UX-16: 테마 전환은 자주 쓰지 않아 화면 맨 아래에 둔다 -->
      <div class="mt-auto flex justify-end pt-6" data-role="theme-footer">
        <ThemeToggle />
      </div>
    </main>
  </div>
  <AppBottomTabs />
  <NavDrawer v-model:open="drawerOpen" :groups="groups" full title="전체">
    <template #top="{ close }">
      <div class="flex flex-wrap items-center gap-2 rounded-md bg-surface p-3">
        <div class="min-w-0 flex-1"><HeaderSearch stacked member @searched="close" /></div>
        <CommandPaletteButton @click="close" />
      </div>
    </template>
    <template #default="{ rowClass }">
      <template v-if="auth.user">
        <RouterLink :to="{ name: 'user-profile', params: { id: auth.user.id } }" :class="rowClass">
          <User class="size-5" aria-hidden="true" />프로필
        </RouterLink>
        <RouterLink :to="{ name: 'my-settings' }" :class="rowClass">
          <Settings class="size-5" aria-hidden="true" />설정
        </RouterLink>
        <RouterLink v-if="auth.isAdmin" to="/admin" :class="rowClass">
          <Shield class="size-5" aria-hidden="true" />관리자
        </RouterLink>
      </template>
      <RouterLink :to="{ name: 'help' }" :class="rowClass">
        <CircleHelp class="size-5" aria-hidden="true" />도움말·문의
      </RouterLink>
      <button
        type="button"
        data-drawer-close
        :class="rowClass"
        data-action="coach-restart"
        @click="restartCoach"
      >
        <RotateCcw class="size-5" aria-hidden="true" />도움말 다시 보기
      </button>
      <button type="button" data-drawer-close :class="rowClass" @click="logout">
        <LogOut class="size-5" aria-hidden="true" />로그아웃
      </button>
    </template>
  </NavDrawer>
  <!-- FR-1b AC21·AC22 말풍선 도움말 (회원 셸에 하나) -->
  <CoachHost />
</template>
