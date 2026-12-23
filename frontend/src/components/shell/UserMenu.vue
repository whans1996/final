<script setup>
// 닉네임 메뉴 (F-29b AC11, 도움말·문의 WP-12b AC21). Reka UI DropdownMenu가 키보드 이동·Esc·바깥 클릭·포커스 되돌리기를 맡는다.
// auth.user가 아직 없으면(세션 복원 중) 닉네임 자리에 "…" 글자만 둔다 (5.2 상태별 UI, 깜빡이 없이 WP-12a AC21).
import { RouterLink } from 'vue-router'
import { CircleHelp, LogOut, RotateCcw, Settings, Shield, User } from 'lucide-vue-next'
import {
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuPortal,
  DropdownMenuRoot,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from 'reka-ui'
import { useAuthStore } from '@/stores/auth'
import BuddyFace from '@/components/way/BuddyFace.vue'
import ThemeToggle from './ThemeToggle.vue'
import { useLogout } from './useLogout'
import { useCoachRestart } from '@/components/onboarding/useCoachRestart'

const auth = useAuthStore()
const onLogout = useLogout()
const restartCoach = useCoachRestart()

const item =
  'flex cursor-pointer items-center gap-2 min-h-11 rounded-sm px-3 py-2 text-sm text-text no-underline outline-none data-highlighted:bg-primary-soft'
</script>

<template>
  <span
    v-if="!auth.user"
    data-testid="user-menu-placeholder"
    class="grid size-11 shrink-0 place-items-center rounded-full bg-field text-text-muted"
    aria-hidden="true"
    >…</span
  >
  <DropdownMenuRoot v-else :modal="false">
    <DropdownMenuTrigger
      class="grid size-11 shrink-0 place-items-center cursor-pointer rounded-full border-0 bg-transparent p-0 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      :aria-label="`${auth.user.nickname} 메뉴`"
    >
      <BuddyFace :name="auth.user.nickname" :size="42" />
    </DropdownMenuTrigger>
    <DropdownMenuPortal>
      <DropdownMenuContent
        align="end"
        :side-offset="4"
        class="z-50 min-w-56 rounded-md bg-surface p-3 shadow-2 dark:bg-surface-raised"
      >
        <p class="m-0 max-w-64 truncate px-3 py-1.5 text-base font-bold" data-field="nickname">
          {{ auth.user.nickname }}
        </p>
        <DropdownMenuItem as-child>
          <RouterLink :to="{ name: 'user-profile', params: { id: auth.user.id } }" :class="item">
            <User class="size-4" aria-hidden="true" />프로필
          </RouterLink>
        </DropdownMenuItem>
        <DropdownMenuItem as-child>
          <RouterLink :to="{ name: 'my-settings' }" :class="item">
            <Settings class="size-4" aria-hidden="true" />설정
          </RouterLink>
        </DropdownMenuItem>
        <DropdownMenuItem v-if="auth.isAdmin" as-child>
          <RouterLink to="/admin" :class="item">
            <Shield class="size-4" aria-hidden="true" />관리자
          </RouterLink>
        </DropdownMenuItem>
        <DropdownMenuItem as-child>
          <RouterLink :to="{ name: 'help' }" :class="item">
            <CircleHelp class="size-4" aria-hidden="true" />도움말·문의
          </RouterLink>
        </DropdownMenuItem>
        <DropdownMenuItem :class="item" data-action="coach-restart" @select="restartCoach">
          <RotateCcw class="size-4" aria-hidden="true" />도움말 다시 보기
        </DropdownMenuItem>
        <!-- UX-17: 헤더에 있던 테마 전환. 눌러도 메뉴를 닫지 않아 밝게·어둡게·시스템을 이어서 바꿀 수 있다 -->
        <DropdownMenuItem as-child @select.prevent>
          <ThemeToggle :row="item + ' w-full text-left'" />
        </DropdownMenuItem>
        <DropdownMenuSeparator class="my-1 h-px bg-border" />
        <DropdownMenuItem :class="item" @select="onLogout">
          <LogOut class="size-4" aria-hidden="true" />로그아웃
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenuPortal>
  </DropdownMenuRoot>
</template>
