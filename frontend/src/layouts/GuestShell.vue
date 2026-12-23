<script setup>
// 비회원 셸 (F-29b AC6, UX-8 AC44): 옆 메뉴 없이 윗쪽 메뉴(로고·샘플 체험·개념 카드·둘러보기(커뮤니티·공개 분석·챌린지)·검색·다크 토글·로그인·회원가입).
// 640 미만에서는 메뉴와 로그인·회원가입이 햄버거 드로어로 접힌다.
// 메뉴는 group이 있는 meta.nav(navGroups), 로그인·회원가입은 group 없는 show: 'guest' 항목이다.
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Menu } from 'lucide-vue-next'
import BaseButton from '@/components/common/BaseButton.vue'
import AppHeader from '@/components/shell/AppHeader.vue'
import ThemeToggle from '@/components/shell/ThemeToggle.vue'
import NavDrawer from '@/components/shell/NavDrawer.vue'
import { useAuthStore } from '@/stores/auth'
import { activeNavPath, navGroups, navItems } from '@/utils/navItems'
import SkipLink from './SkipLink.vue'

defineProps({
  /** 본문 최대 폭 105rem (meta.wide), 아니면 75rem */
  wide: { type: Boolean, default: false },
})

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const groups = computed(() => navGroups(router.options.routes, auth))
const links = computed(() => groups.value.flatMap((g) => g.items))
// 없는 주소로는 돌아올 곳이 없고, 비밀 링크는 조각(#)의 토큰이 쿼리로 옮겨 가 서버 기록에 남는다
const NO_RETURN = ['not-found', 'shared-link']
const accountLinks = computed(() => {
  const grouped = new Set(links.value.map((i) => i.to))
  // UX-17 AC39: 로그인·가입한 뒤 보던 화면으로 돌아오게 지금 주소를 넘긴다
  const redirect = NO_RETURN.includes(route.name) ? undefined : route.fullPath
  return navItems(router.options.routes, auth)
    .filter((i) => !grouped.has(i.to))
    .map((i) => ({ ...i, key: i.to, to: redirect ? { path: i.to, query: { redirect } } : i.to }))
})
const activeTo = computed(() => activeNavPath(route.path, links.value, undefined, route.query))
const drawerOpen = ref(false)
</script>

<template>
  <SkipLink />
  <AppHeader>
    <template #menu-button>
      <button
        type="button"
        aria-label="메뉴 열기"
        aria-haspopup="dialog"
        :aria-expanded="drawerOpen ? 'true' : 'false'"
        class="flex size-11 shrink-0 items-center justify-center rounded-full bg-field text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary lg:hidden"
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
            'flex min-h-11 items-center rounded-full px-3.5 text-base font-semibold whitespace-nowrap text-text no-underline hover:bg-bg focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary',
            item.to === activeTo ? 'bg-way-soft' : '',
          ]"
        >
          {{ item.label }}
        </RouterLink>
      </nav>
    </template>
    <template #notifications><ThemeToggle /></template>
    <template #account>
      <div class="hidden items-center gap-1 lg:flex">
        <BaseButton
          v-for="(item, index) in accountLinks"
          :key="item.key"
          :to="item.to"
          size="sm"
          :variant="index === accountLinks.length - 1 ? 'primary' : 'ghost'"
        >
          {{ item.label }}
        </BaseButton>
      </div>
    </template>
  </AppHeader>
  <main id="main" tabindex="-1" class="px-4 pb-8 overflow-x-clip outline-none sm:px-6">
    <div :class="['mx-auto w-full', wide ? 'max-w-[75rem]' : 'max-w-[65rem]']">
      <slot />
    </div>
  </main>
  <NavDrawer v-model:open="drawerOpen" :groups="groups">
    <template #default="{ rowClass }">
      <RouterLink v-for="item in accountLinks" :key="item.key" :to="item.to" :class="rowClass">
        {{ item.label }}
      </RouterLink>
    </template>
  </NavDrawer>
</template>
