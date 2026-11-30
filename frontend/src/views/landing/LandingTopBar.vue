<script setup>
// 랜딩 전용 윗막대 (LP-1 AC1): 로고 · 개념 카드 · 다크 토글 · 로그인 · 회원가입.
// 랜딩은 셸 없이(bare) 그리므로 앱 셸의 메뉴·검색·드로어를 쓰지 않는다. 375px에서는 개념 카드 링크를 숨긴다.
import { RouterLink } from 'vue-router'
import BaseButton from '@/components/common/BaseButton.vue'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
</script>

<template>
  <header class="sticky top-0 z-30 border-b border-border bg-surface/90 backdrop-blur">
    <div class="mx-auto flex h-14 max-w-[1080px] items-center gap-2 px-4 sm:gap-4 sm:px-6">
      <RouterLink
        to="/"
        class="shrink-0 rounded-sm text-lg font-bold whitespace-nowrap text-primary no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      >
        바이브노트
      </RouterLink>
      <nav aria-label="주 메뉴" class="hidden sm:flex">
        <RouterLink
          to="/concepts"
          class="rounded-sm px-2 py-1 text-sm whitespace-nowrap text-text no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary"
        >
          개념 카드
        </RouterLink>
      </nav>
      <div class="ml-auto flex shrink-0 items-center gap-1">
        <ThemeToggle />
        <BaseButton to="/login" variant="ghost" size="sm">로그인</BaseButton>
        <BaseButton to="/signup" size="sm">회원가입</BaseButton>
      </div>
    </div>
  </header>
</template>
