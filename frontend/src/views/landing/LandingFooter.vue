<script setup>
// 랜딩 푸터 (LP-1 AC1, NU-1d 시안 Q-Landing: 1280 폭, 링크는 44px 높이 밑줄 글자). 서비스 한 줄과 공개 화면 링크(개념 카드·커뮤니티·챌린지·도움말 WP-12b AC21·참고 문서와 라이선스 #291·이용 안내 WP-13b AC6). 샘플 코드 출처는 샘플 절(LandingSample)에 있다.
import { RouterLink } from 'vue-router'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import { TAGLINE } from '@/utils/tagline'
</script>

<template>
  <footer class="border-t border-border bg-surface">
    <div
      class="mx-auto flex max-w-[1280px] flex-col gap-2 px-4 pt-8 pb-6 text-sm text-text-muted sm:flex-row sm:flex-wrap sm:items-center sm:justify-between sm:px-8"
    >
      <p class="m-0"><span class="font-semibold text-text">왜이코드</span> · {{ TAGLINE }}</p>
      <nav
        aria-label="바닥 메뉴"
        class="flex flex-wrap gap-x-1 [&>a]:inline-flex [&>a]:min-h-11 [&>a]:items-center [&>a]:px-2.5 [&>a]:underline-offset-4"
      >
        <RouterLink to="/concepts" class="text-text-muted">개념 카드</RouterLink>
        <RouterLink to="/community" class="text-text-muted">커뮤니티</RouterLink>
        <RouterLink to="/challenges" class="text-text-muted">챌린지</RouterLink>
        <RouterLink to="/help" class="text-text-muted">도움말</RouterLink>
        <RouterLink to="/licenses" class="text-text-muted">참고 문서와 라이선스</RouterLink>
        <RouterLink to="/terms" class="text-text-muted">이용 안내·개인정보 처리 방침</RouterLink>
      </nav>
      <ThemeToggle />
    </div>
  </footer>
</template>
