<script setup>
// SC-01 랜딩 (LP-1). 로그아웃 상태 전용, 셸 없이(meta.layout: 'bare') 전체 폭으로 그린다.
// 셸이 없으므로 "본문으로 건너뛰기"와 <main id="main">을 이 화면이 직접 단다 (AC1).
import SkipLink from '@/layouts/SkipLink.vue'
import LandingFooter from './LandingFooter.vue'
import LandingTopBar from './LandingTopBar.vue'
</script>

<template>
  <div class="flex min-h-screen flex-col bg-bg text-text" data-view="landing">
    <SkipLink />
    <LandingTopBar />
    <main id="main" tabindex="-1" class="flex-1 outline-none">
      <h1>AI가 쓴 코드, 이제 내가 설명할 수 있게</h1>
    </main>
    <LandingFooter />
  </div>
</template>
