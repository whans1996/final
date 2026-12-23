<script setup>
// 회원 셸 (F-29b, UX-18): 위쪽 메뉴 네 칸(내 길·복습·면접·사람들, 640 미만은 하단) + 헤더 아래 탭 줄(묶음 안의 화면·분석 방 네 개) + 본문.
// 메뉴는 route meta.nav의 group으로 만든다 (navGroups). 셸은 데이터를 부르지 않는다. 나머지 화면은 내 얼굴 메뉴(640 미만은 드로어).
// meta.focus가 있는 화면(흐름 단원)은 위쪽·하단 메뉴를 감춘다: 나가는 길은 화면이 맡는다 (FlowUnitView).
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
import AppTopNav from '@/components/shell/AppTopNav.vue'
import ShellTabs from '@/components/shell/ShellTabs.vue'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import NavDrawer from '@/components/shell/NavDrawer.vue'
import BuddyFace from '@/components/way/BuddyFace.vue'
import UserMenu from '@/components/shell/UserMenu.vue'
import { useLogout } from '@/components/shell/useLogout'
import { useAuthStore } from '@/stores/auth'
import { openPalette } from '@/composables/useShellDialogs'
import { roomOfRouteName } from '@/utils/codeLink'
import { navGroups, shellTabs } from '@/utils/navItems'
import SkipLink from './SkipLink.vue'

defineProps({
  /** 본문 최대 폭 75rem (meta.wide: 코드·표가 넓은 화면), 아니면 65rem(1040px) */
  wide: { type: Boolean, default: false },
})

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const logout = useLogout()
const restartCoach = useCoachRestart()
const groups = computed(() => navGroups(router.options.routes, auth))
const focus = computed(() => Boolean(route.meta?.focus))
// 분석 방에서는 방 네 개(JourneyRail)가 #shell-tabs로 온다 (RoomLayout이 아래 값을 받아 Teleport한다)
const inRoom = computed(() => roomOfRouteName(route.name) != null)
const tabs = computed(() => (inRoom.value ? null : shellTabs(route, groups.value)))
provide('shellTabsTarget', '#shell-tabs')
const sectionTabs = computed(() => route.meta?.sectionTabs ?? null)
const drawerOpen = ref(false)
</script>

<template>
  <SkipLink />
  <AppHeader v-if="!focus" member>
    <template #nav><AppTopNav :groups="groups" /></template>
    <template #notifications>
      <NotificationBell />
    </template>
    <template #account>
      <div class="hidden sm:block"><UserMenu /></div>
      <button
        type="button"
        aria-label="전체 메뉴"
        aria-haspopup="dialog"
        :aria-expanded="drawerOpen ? 'true' : 'false'"
        class="grid size-11 shrink-0 cursor-pointer place-items-center rounded-full border-0 bg-transparent p-0 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary sm:hidden"
        data-action="open-drawer"
        @click="drawerOpen = true"
      >
        <BuddyFace :name="auth.user?.nickname" :size="38" />
      </button>
    </template>
  </AppHeader>
  <!-- 헤더 아래 탭 줄: 묶음 안의 화면이나 분석 방 네 개. 아무것도 없으면 접힌다. 헤더와 달리 붙어 다니지 않는다 -->
  <div
    class="hidden border-b-2 border-border bg-bg px-2.5 has-[nav]:block sm:px-6"
    data-role="sub-bar"
  >
    <div class="mx-auto flex w-full items-center" :class="wide ? 'max-w-[75rem]' : 'max-w-[65rem]'">
      <ShellTabs
        v-if="tabs"
        :items="tabs.items"
        :active="tabs.active"
        :label="`${tabs.label} 화면`"
        :data-shell-tabs="tabs.key"
      />
      <div id="shell-tabs" class="contents" />
    </div>
  </div>
  <main
    id="main"
    tabindex="-1"
    class="min-w-0 flex-1 overflow-x-clip px-4 outline-none sm:px-6"
    :class="focus ? 'pb-4' : 'pb-[calc(88px+env(safe-area-inset-bottom))] sm:pb-14'"
  >
    <div :class="['mx-auto w-full', wide ? 'max-w-[75rem]' : 'max-w-[65rem]']">
      <SectionTabs v-if="sectionTabs" :section="sectionTabs" />
      <slot />
    </div>
  </main>
  <AppBottomTabs v-if="!focus" :groups="groups" />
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
