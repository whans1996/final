<script setup>
// 비회원 셸 (F-29b AC6, UX-8 AC44): 옆 메뉴 없이 윗쪽 메뉴(로고·샘플 체험·개념 카드·둘러보기(커뮤니티·공개 분석·챌린지)·검색·로그인·회원가입. 다크 토글은 본문 맨 아래(UX-16)).
// 640 미만에서는 메뉴와 로그인·회원가입이 햄버거 드로어로 접힌다.
// 메뉴는 group이 있는 meta.nav(navGroups), 로그인·회원가입은 group 없는 show: 'guest' 항목이다.
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Menu } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import AppHeader from '@/components/shell/AppHeader.vue'
import NavDrawer from '@/components/shell/NavDrawer.vue'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import { useAuthStore } from '@/stores/auth'
import { activeNavPath, navGroups, navItems } from '@/utils/navItems'
import { hasOwnSearch } from '@/utils/searchTargets'
import SkipLink from './SkipLink.vue'

defineProps({
  /** 본문 최대 폭 1440px (meta.wide), 아니면 1080px */
  wide: { type: Boolean, default: false },
})

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const groups = computed(() => navGroups(router.options.routes, auth))
const links = computed(() => groups.value.flatMap((g) => g.items))
const accountLinks = computed(() => {
  const grouped = new Set(links.value.map((i) => i.to))
  return navItems(router.options.routes, auth).filter((i) => !grouped.has(i.to))
})
const activeTo = computed(() => activeNavPath(route.path, links.value, undefined, route.query))
const drawerOpen = ref(false)
</script>

<template>
  <SkipLink />
  <!-- UX-1 (AU-1 AC52): 자기 검색 칸이 있는 목록(개념 카드·커뮤니티)에서는 헤더 검색을 숨긴다 -->
  <AppHeader inline-search-from="xl" :search="!hasOwnSearch(route.path)">
    <template #menu-button>
      <button
        type="button"
        aria-label="메뉴 열기"
        aria-haspopup="dialog"
        :aria-expanded="drawerOpen ? 'true' : 'false'"
        class="flex size-11 shrink-0 items-center justify-center rounded-sm text-text-muted hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary sm:size-9 lg:hidden"
        @click="drawerOpen = true"
      >
        <Menu class="size-5" aria-hidden="true" />
      </button>
    </template>
    <template #nav>
      <!-- UC-9 U2: 768px에서 메뉴·로그인 버튼이 헤더를 넘쳐 1024px부터 줄에 두고, 그 아래는 햄버거 드로어 -->
      <nav aria-label="주 메뉴" class="hidden shrink-0 items-center gap-1 lg:flex">
        <RouterLink
          v-for="item in links"
          :key="item.to"
          :to="item.to"
          :aria-current="item.to === activeTo ? 'page' : undefined"
          :class="[
            'rounded-sm px-2 py-1 text-sm whitespace-nowrap no-underline hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary',
            item.to === activeTo ? 'font-semibold text-primary' : 'text-text',
          ]"
        >
          {{ item.label }}
        </RouterLink>
      </nav>
    </template>
    <template #account>
      <div class="hidden items-center gap-1 lg:flex">
        <BaseButton
          v-for="(item, index) in accountLinks"
          :key="item.to"
          :to="item.to"
          size="sm"
          :variant="index === accountLinks.length - 1 ? 'primary' : 'ghost'"
        >
          {{ item.label }}
        </BaseButton>
      </div>
    </template>
  </AppHeader>
  <main
    id="main"
    tabindex="-1"
    class="flex min-h-[calc(100dvh-3.625rem)] flex-col px-4 pb-4 outline-none sm:px-6"
  >
    <div :class="['mx-auto w-full', wide ? 'max-w-[1440px]' : 'max-w-[1080px]']">
      <slot />
    </div>
    <!-- UX-16: 테마 전환은 자주 쓰지 않아 화면 맨 아래에 둔다 -->
    <div class="mt-auto flex justify-end pt-16" data-role="theme-footer">
      <ThemeToggle />
    </div>
  </main>
  <NavDrawer v-model:open="drawerOpen" :groups="groups">
    <template #default="{ rowClass }">
      <RouterLink v-for="item in accountLinks" :key="item.to" :to="item.to" :class="rowClass">
        {{ item.label }}
      </RouterLink>
    </template>
  </NavDrawer>
</template>
