<script setup>
// 랜딩 전용 윗막대 (LP-1 AC1): 로고 · 주 메뉴 · 다크 토글 · 로그인 · 회원가입.
// 랜딩은 셸 없이(bare) 그리므로 드로어·검색은 쓰지 않는다. 메뉴는 비회원 셸과 같은 항목(navGroups)을
// 1024px부터 보인다 (UC-9 U13, GuestShell U2와 같은 기준). 가입은 분석 요청으로 돌아오는 SIGNUP_TO
// NU-1d (시안 Q-Landing): 72px 높이, 로고 묶음은 앱 헤더와 같은 QLogo(장식) + "왜이코드" + "WayCode"(640 이상), 바탕은 반투명 bg + 흐림
import { computed } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import QLogo from '@/components/motion/QLogo.vue'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import { useAuthStore } from '@/stores/auth'
import { navGroups } from '@/utils/navItems'
import { SIGNUP_TO } from './links'

const router = useRouter()
const auth = useAuthStore()
const links = computed(() => navGroups(router.options.routes, auth).flatMap((g) => g.items))
</script>

<template>
  <header class="sticky top-0 z-30 bg-bg/90 backdrop-blur-md">
    <div
      class="mx-auto flex h-18 max-w-none items-center gap-2 px-4 max-[380px]:gap-1 max-[380px]:px-3 sm:gap-5 sm:px-8"
    >
      <RouterLink
        to="/"
        class="flex min-h-11 shrink-0 items-center gap-2.5 rounded-sm whitespace-nowrap text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      >
        <!-- 장식: 링크 이름은 옆 글자가 말한다 -->
        <QLogo :size="28" decorative />
        <span data-wordmark="ko" class="text-xl leading-none font-black tracking-[-0.02em]"
          >왜이코드</span
        >
        <span
          data-wordmark="en"
          class="hidden font-num text-xs font-medium tracking-wide text-text-muted sm:inline"
          >WayCode</span
        >
      </RouterLink>
      <nav aria-label="주 메뉴" class="hidden items-center gap-0.5 lg:flex">
        <RouterLink
          v-for="item in links"
          :key="item.to"
          :to="item.to"
          class="inline-flex min-h-11 items-center rounded-sm px-3 text-sm font-medium whitespace-nowrap text-text no-underline hover:bg-surface-2 focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary"
        >
          {{ item.label }}
        </RouterLink>
      </nav>
      <div class="ml-auto flex shrink-0 items-center gap-1.5">
        <ThemeToggle class="max-[380px]:hidden" />
        <BaseButton to="/login" variant="ghost" size="sm" class="max-[380px]:px-2"
          >로그인</BaseButton
        >
        <BaseButton :to="SIGNUP_TO" size="sm" class="max-[380px]:px-3" data-action="topbar-signup"
          >회원가입</BaseButton
        >
      </div>
    </div>
  </header>
</template>
