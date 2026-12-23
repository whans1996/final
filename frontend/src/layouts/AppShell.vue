<script setup>
// 회원 셸 (F-29b AC2~AC5·AC13·AC14): 얇은 헤더 + 옆 메뉴(640 이상) + 본문 + 하단 탭·드로어(640 미만).
// 메뉴는 route meta.nav의 group으로 만든다 (navGroups). 셸은 데이터를 부르지 않는다.
// UX-17: 왼쪽 레일은 묶음 다섯 칸, 묶음 안의 화면은 헤더 가운데 탭(shellTabs). 640 미만은 하단 탭 + 더보기 드로어(모든 화면).
// meta.sectionTabs가 있는 화면은 본문 머리에 한 단계 아래 탭 줄(NU-3 AC8, 전체 분석·저장소별 버전·샘플).
import { computed, provide, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { CircleHelp, LogOut, RotateCcw, Settings, Search, Shield, User } from 'lucide-vue-next'
import NotificationBell from '@/components/notification/NotificationBell.vue'
import CoachHost from '@/components/onboarding/CoachHost.vue'
import { useCoachRestart } from '@/components/onboarding/useCoachRestart'
import SectionTabs from '@/components/common/SectionTabs.vue'
import AppBottomTabs from '@/components/shell/AppBottomTabs.vue'
import AppHeader from '@/components/shell/AppHeader.vue'
import AppSidebar from '@/components/shell/AppSidebar.vue'
import ShellTabs from '@/components/shell/ShellTabs.vue'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import NavDrawer from '@/components/shell/NavDrawer.vue'
import UserMenu from '@/components/shell/UserMenu.vue'
import { useLogout } from '@/components/shell/useLogout'
import { useAuthStore } from '@/stores/auth'
import { openPalette } from '@/composables/useShellDialogs'
import { roomOfRouteName } from '@/utils/codeLink'
import { navGroups, shellTabs } from '@/utils/navItems'
import SkipLink from './SkipLink.vue'

defineProps({
  /** 본문 최대 폭 105rem (meta.wide), 아니면 75rem */
  wide: { type: Boolean, default: false },
})

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const logout = useLogout()
const restartCoach = useCoachRestart()
const groups = computed(() => navGroups(router.options.routes, auth))
// 분석 방에서는 방 네 개(JourneyRail)가 #shell-tabs로 올라온다 (RoomLayout이 아래 값을 받아 Teleport한다)
const inRoom = computed(() => roomOfRouteName(route.name) != null)
const tabs = computed(() => (inRoom.value ? null : shellTabs(route, groups.value)))
provide('shellTabsTarget', '#shell-tabs')
const sectionTabs = computed(() => route.meta?.sectionTabs ?? null)
const drawerOpen = ref(false)
</script>

<template>
  <SkipLink />
  <AppHeader member :compact-search="inRoom || tabs != null">
    <template #tabs>
      <ShellTabs
        v-if="tabs"
        :items="tabs.items"
        :active="tabs.active"
        :label="`${tabs.label} 화면`"
        :data-shell-tabs="tabs.key"
      />
      <div id="shell-tabs" class="contents" />
    </template>
    <template #notifications>
      <NotificationBell />
    </template>
    <template #account>
      <div class="hidden sm:block"><UserMenu /></div>
    </template>
  </AppHeader>
  <div class="flex">
    <AppSidebar :groups="groups" />
    <main
      id="main"
      tabindex="-1"
      class="min-w-0 flex-1 px-4 pb-[calc(88px+env(safe-area-inset-bottom))] outline-none sm:px-6 sm:pb-8 lg:px-9"
    >
      <div :class="['mx-auto w-full', wide ? 'max-w-[105rem]' : 'max-w-[75rem]']">
        <SectionTabs v-if="sectionTabs" :section="sectionTabs" />
        <slot />
      </div>
    </main>
  </div>
  <AppBottomTabs :more-open="drawerOpen" @more="drawerOpen = true" />
  <NavDrawer v-model:open="drawerOpen" :groups="groups">
    <template #default="{ rowClass }">
      <button type="button" data-drawer-close :class="rowClass" @click="openPalette">
        <Search class="size-5" aria-hidden="true" />찾기
      </button>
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
      <ThemeToggle :row="rowClass" />
      <button type="button" data-drawer-close :class="rowClass" @click="logout">
        <LogOut class="size-5" aria-hidden="true" />로그아웃
      </button>
    </template>
  </NavDrawer>
  <!-- FR-1b AC21·AC22 말풍선 도움말 (회원 셸에 하나) -->
  <CoachHost />
</template>
