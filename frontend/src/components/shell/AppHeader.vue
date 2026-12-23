<script setup>
// 흰 헤더 64px (F-29b, UX-17 캔버스 셸). 회원·비회원 셸이 같이 쓰고, 셸마다 다른 부분은 슬롯으로 받는다.
//   #nav: 메뉴 (회원 AppTopNav, 비회원 윗쪽 메뉴), #notifications: 회원 셸의 알림 종(NT-1 NotificationBell),
//   #account: 내 메뉴·로그인 버튼, #menu-button: 비회원 햄버거. 묶음 안의 탭은 헤더 아래 줄(AppShell)이다 (UX-18)
// 찾기는 단추 하나(CommandPaletteButton)로 모은다: 화면 이동과 카드·글·내 분석 검색을 명령창이 같이 한다.
import { RouterLink } from 'vue-router'
import BrandName from '@/components/brand/BrandName.vue'
import QLogo from '@/components/motion/QLogo.vue'
import CommandPaletteButton from './CommandPaletteButton.vue'
import GuideButton from './GuideButton.vue'

defineProps({
  /** 회원 셸(AppShell)이면 true: 로고가 내 길(/dashboard)로 간다 */
  member: { type: Boolean, default: false },
})
</script>

<template>
  <header class="sticky top-0 z-30 border-b-2 border-border bg-bg">
    <div class="flex h-16 items-center gap-1.5 px-2.5 sm:gap-4 sm:px-6 lg:px-9">
      <slot name="menu-button" />
      <RouterLink
        data-logo
        :to="member ? '/dashboard' : '/'"
        :aria-label="member ? '왜이코드 WayCode, 내 길로' : '왜이코드 WayCode, 처음으로'"
        class="flex min-h-11 min-w-11 shrink-0 items-center gap-2.5 rounded-sm whitespace-nowrap text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      >
        <QLogo :size="27" decorative />
        <BrandName :class="member ? 'sm:max-lg:hidden' : ''" />
      </RouterLink>
      <slot name="nav" />
      <div class="ml-auto flex shrink-0 items-center gap-1.5 sm:gap-2.5">
        <CommandPaletteButton />
        <GuideButton :class="member ? 'max-sm:hidden' : ''" />
        <slot name="notifications" />
        <slot name="account" />
      </div>
    </div>
  </header>
</template>
