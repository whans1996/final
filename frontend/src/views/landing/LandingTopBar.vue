<script setup>
// 랜딩 전용 윗막대 (LP-1 AC1): 로고 · 주 메뉴 · 다크 토글 · 로그인 · 회원가입.
// 랜딩은 셸 없이(bare) 그리므로 드로어·검색은 쓰지 않는다. 메뉴는 비회원 셸과 같은 항목(navGroups)을
// 1024px부터 보인다 (UC-9 U13, GuestShell U2와 같은 기준). 가입은 분석 요청으로 돌아오는 SIGNUP_TO
import { computed } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import { useAuthStore } from '@/stores/auth'
import { navGroups } from '@/utils/navItems'
import { SIGNUP_TO } from './links'

const router = useRouter()
const auth = useAuthStore()
const links = computed(() => navGroups(router.options.routes, auth).flatMap((g) => g.items))
</script>

<template>
  <header class="sticky top-0 z-30 border-b border-border bg-surface/90 backdrop-blur">
    <div class="mx-auto flex h-14 max-w-[1080px] items-center gap-2 px-4 sm:gap-4 sm:px-6">
      <RouterLink
        to="/"
        class="shrink-0 rounded-sm text-lg font-bold whitespace-nowrap text-primary no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      >
        왜이코드
      </RouterLink>
      <nav aria-label="주 메뉴" class="hidden items-center gap-1 lg:flex">
        <RouterLink
          v-for="item in links"
          :key="item.to"
          :to="item.to"
          class="rounded-sm px-2 py-1 text-sm whitespace-nowrap text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary"
        >
          {{ item.label }}
        </RouterLink>
      </nav>
      <div class="ml-auto flex shrink-0 items-center gap-1">
        <ThemeToggle />
        <BaseButton to="/login" variant="ghost" size="sm">로그인</BaseButton>
        <BaseButton :to="SIGNUP_TO" size="sm" data-action="topbar-signup">회원가입</BaseButton>
      </div>
    </div>
  </header>
</template>
