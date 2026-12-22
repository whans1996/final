<script setup>
// 얇은 헤더 (F-29b AC2·AC6·AC9·AC12). 회원·비회원 셸이 같이 쓰고, 셸마다 다른 부분은 슬롯으로 받는다.
//   #nav: 로고 옆 메뉴(비회원 윗쪽 메뉴), #notifications: 회원 셸의 알림 종(NT-1 NotificationBell),
//   #account: 닉네임 메뉴·로그인 버튼, #menu-button: 640 미만 햄버거(비회원)
// 좁은 폭에서는 검색 줄이 숨고 🔍 버튼을 누르면 헤더 아래로 펼쳐진다. 기본은 768 미만,
// 메뉴 링크·로그인 버튼까지 한 줄에 넣는 비회원 헤더는 1280 미만(inlineSearchFrom="xl").
// UX-16: 검색 칸이 옆 버튼과 겹치지 않는 폭부터 펼친다 (테마에 md·xl 구간이 없어 min-[768px]·min-[1280px]).
// NU-3 AC13: 회원 셸은 로고와 검색 사이에 이동 경로(crumbs, utils/navItems.js breadcrumb)를 1024 이상에서 보이고,
// 1280 미만은 묶음 이름을 빼고 화면 이름(+탭)만 보인다(테마에 xl 구간이 없어 min-[1280px]). 마지막 칸이 aria-current="page"다.
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { Search, X } from 'lucide-vue-next'
import QLogo from '@/components/motion/QLogo.vue'
import CommandPaletteButton from './CommandPaletteButton.vue'
import HeaderSearch from './HeaderSearch.vue'

const props = defineProps({
  /** 검색 줄을 헤더 안에 펼치기 시작하는 폭: 'md'(768) | 'xl'(1280) */
  inlineSearchFrom: { type: String, default: 'md' },
  /** 회원 셸(AppShell)이면 true: 헤더 검색에 "내 분석" 대상이 더해진다 (WP-11 U6 AC5) */
  member: { type: Boolean, default: false },
  /** 이동 경로 `[{ kind: 'group' | 'screen' | 'tab', label }]` (회원 셸, NU-3 AC13). 비면 그리지 않는다 */
  crumbs: { type: Array, default: () => [] },
  /** 헤더 검색을 보일지. 자기 검색 칸이 있는 목록 화면(개념 카드·커뮤니티)은 끈다 (UX-1, AU-1 AC52) */
  search: { type: Boolean, default: true },
  /** 헤더에 명령창 버튼("이동 ⌘K")을 둘지. 회원 셸은 "전체" 메뉴 안에 둔다 (UX-16 AC19). 단축키는 늘 된다 */
  palette: { type: Boolean, default: true },
})

const searchOpen = ref(false)
// Tailwind가 찾을 수 있게 클래스는 통째로 적는다
const xl = computed(() => props.inlineSearchFrom === 'xl')
const inlineClass = computed(() =>
  xl.value ? 'hidden min-[1280px]:flex' : 'hidden min-[768px]:flex',
)
const compactOnly = computed(() => (xl.value ? 'min-[1280px]:hidden' : 'min-[768px]:hidden'))

// NU-1c: 헤더 아이콘 버튼은 모두 물음길 .q-ib 모양(1.5px 선·surface·잉크 아이콘, ThemeToggle·NotificationBell과 같음)
const iconButton =
  'flex size-11 sm:size-9 shrink-0 items-center justify-center rounded-sm border-[1.5px] border-border-input bg-surface text-text hover:bg-primary-soft focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-primary'
</script>

<template>
  <header class="sticky top-0 z-30 border-b border-border bg-surface">
    <div class="flex h-14 items-center gap-2 px-3 sm:gap-4 sm:px-4">
      <slot name="menu-button" />
      <!-- NU-1c AC-C1 로고 묶음 (Q-Rules 06): 로고 + "왜이코드"(18px·900) + "WayCode"(13px, 640 이상).
           회원은 /dashboard, 비회원은 랜딩(/)으로 간다 -->
      <RouterLink
        data-logo
        :to="member ? '/dashboard' : '/'"
        class="flex shrink-0 items-center gap-2 rounded-sm whitespace-nowrap text-text no-underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      >
        <!-- 장식: 링크 이름은 옆 글자가 말한다 -->
        <QLogo :size="24" decorative />
        <span data-wordmark="ko" class="text-[1.125rem] leading-none font-black tracking-[-0.02em]"
          >왜이코드</span
        >
        <!-- UX-9: 이름이 Way(길) + Code라는 걸 보인다 -->
        <span data-wordmark="en" class="hidden text-xs font-medium text-text-muted sm:inline"
          ><b class="font-bold text-text">Way</b>Code</span
        >
      </RouterLink>
      <slot name="nav" />
      <nav
        v-if="crumbs.length"
        aria-label="이동 경로"
        class="hidden max-w-[22rem] min-w-0 shrink items-center lg:flex"
        data-breadcrumb
      >
        <ol class="m-0 flex min-w-0 list-none items-center gap-1.5 p-0 text-sm">
          <li
            v-for="(crumb, i) in crumbs"
            :key="`${crumb.kind}:${crumb.label}`"
            :data-crumb="crumb.kind"
            :class="[
              'flex min-w-0 items-center gap-1.5',
              crumb.kind === 'group' ? 'hidden min-[1280px]:flex' : '',
            ]"
          >
            <span
              v-if="i > 0"
              aria-hidden="true"
              :class="[
                'text-text-muted',
                i === 1 && crumbs[0].kind === 'group' ? 'hidden min-[1280px]:inline' : '',
              ]"
              >/</span
            >
            <span
              :aria-current="i === crumbs.length - 1 ? 'page' : undefined"
              :class="[
                'truncate whitespace-nowrap',
                i === crumbs.length - 1 ? 'font-semibold text-text' : 'text-text-muted',
              ]"
              >{{ crumb.label }}</span
            >
          </li>
        </ol>
      </nav>
      <div v-if="search" :class="[inlineClass, 'max-w-md min-w-0 flex-1']">
        <HeaderSearch :member="member" />
      </div>
      <div class="ml-auto flex shrink-0 items-center gap-2">
        <button
          v-if="search"
          type="button"
          :class="[iconButton, compactOnly]"
          aria-controls="mobile-search"
          :aria-expanded="searchOpen ? 'true' : 'false'"
          :aria-label="searchOpen ? '검색 닫기' : '검색 열기'"
          @click="searchOpen = !searchOpen"
        >
          <X v-if="searchOpen" class="size-5" aria-hidden="true" />
          <Search v-else class="size-5" aria-hidden="true" />
        </button>
        <!-- 명령창 (WP-12b AC9, 640 이상) -->
        <CommandPaletteButton v-if="palette" />
        <slot name="notifications" />
        <slot name="account" />
      </div>
    </div>
    <div
      v-if="search && searchOpen"
      id="mobile-search"
      :class="['border-t border-border px-3 py-2', compactOnly]"
    >
      <HeaderSearch stacked :member="member" @searched="searchOpen = false" />
    </div>
  </header>
</template>
