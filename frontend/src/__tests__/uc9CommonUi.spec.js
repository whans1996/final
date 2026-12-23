// UC-9 공통 UI·일관성: 셸·공통 부품의 반응형 기준과 터치 크기를 소스·마운트로 확인한다
import { describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'
import LandingTopBar from '@/views/landing/LandingTopBar.vue'
import { SIGNUP_TO } from '@/views/landing/links'
import { navGroups } from '@/utils/navItems'
import { useAuthStore } from '@/stores/auth'
import baseTabsSource from '@/components/common/BaseTabs.vue?raw'
import baseButtonSource from '@/components/common/BaseButton.vue?raw'
import guestShellSource from '@/layouts/GuestShell.vue?raw'
import commonCodeBlockSource from '@/components/common/CodeBlock.vue?raw'
import conceptCodeBlockSource from '@/components/concept/CodeBlock.vue?raw'
import paletteButtonSource from '@/components/shell/CommandPaletteButton.vue?raw'
import themeToggleSource from '@/components/shell/ThemeToggle.vue?raw'
import bellSource from '@/components/notification/NotificationBell.vue?raw'
import navDrawerSource from '@/components/shell/NavDrawer.vue?raw'
import userMenuSource from '@/components/shell/UserMenu.vue?raw'
import memberDrawerSource from '@/components/team/MemberStatusDrawer.vue?raw'
import settingsSource from '@/views/MySettingsView.vue?raw'
import projectListSource from '@/views/project/ProjectListView.vue?raw'
import threadListSource from '@/components/analysis/CodeQaThreadList.vue?raw'

vi.mock('@/api/auth', () => ({ logout: vi.fn().mockResolvedValue(undefined) }))

describe('UC-9 셸·공통 부품', () => {
  it('UC-9 AC1 탭 줄은 가로로만 넘치고 세로 스크롤바를 만들지 않는다', () => {
    expect(baseTabsSource).toMatch(/overflow-x-auto overflow-y-hidden/)
  })

  it('UC-9 AC2 비회원 셸은 1024px부터 메뉴·계정 버튼을 줄에 두고 그 아래는 햄버거만 보인다', () => {
    expect(guestShellSource).toMatch(/aria-label="주 메뉴" class="hidden [^"]*lg:flex"/)
    expect(guestShellSource).toMatch(/aria-label="메뉴 열기"[\s\S]*?lg:hidden/)
    expect(guestShellSource).not.toMatch(/sm:flex|sm:hidden/)
  })

  it('UC-9 AC8 셸 아이콘 버튼과 sm 버튼은 640px 미만에서 44px이다', () => {
    // UX-17: 헤더 단추(찾기·테마·알림·내 메뉴·햄버거)와 BaseButton sm은 어느 폭에서나 44px
    for (const source of [
      paletteButtonSource,
      themeToggleSource,
      bellSource,
      userMenuSource,
      guestShellSource,
    ]) {
      expect(source).toMatch(/size-11/)
      expect(source).not.toMatch(/sm:size-9/)
    }
    for (const source of [navDrawerSource, memberDrawerSource, threadListSource]) {
      expect(source).toMatch(/size-11 [^"']*sm:size-9/)
    }
    // UX-12: 고정 높이 대신 최소 높이 (긴 글이 두 줄이 되어도 넘치지 않게)
    expect(baseButtonSource).toMatch(/sm: 'min-h-11 /)
  })

  it('UC-9 AC8 코드 복사 버튼은 키보드 포커스 테두리가 있다', () => {
    for (const source of [commonCodeBlockSource, conceptCodeBlockSource]) {
      expect(source).toMatch(/data-action="copy-code"/)
      expect(source).toMatch(/focus-visible:outline-2/)
    }
  })

  it('UC-9 AC13 랜딩 윗막대는 비회원 셸과 같은 메뉴를 보이고 가입은 분석 요청으로 돌아온다', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/')
    await router.isReady()
    const wrapper = mount(LandingTopBar, { global: { plugins: [pinia, router] } })
    await flushPromises()

    const expected = navGroups(routes, useAuthStore())
      .flatMap((g) => g.items)
      .map((i) => i.label)
    expect(expected.length).toBeGreaterThan(1)
    const nav = wrapper.find('nav[aria-label="주 메뉴"]')
    expect(nav.classes()).toContain('lg:flex')
    expect(nav.findAll('a').map((a) => a.text())).toEqual(expected)
    expect(wrapper.find('[data-action="topbar-signup"]').attributes('href')).toBe(SIGNUP_TO)
  })

  it('UC-9 AC6 BaseButton 안에서 "…중…" 글자를 삼항으로 바꾸지 않고 loading·loading-label을 쓴다', () => {
    const sources = import.meta.glob('/src/**/*.vue', {
      query: '?raw',
      import: 'default',
      eager: true,
    })
    const offenders = Object.entries(sources)
      .filter(([, src]) => /<BaseButton[^>]*>\s*\{\{[^}]*\?\s*'[^']*중…'/.test(src))
      .map(([path]) => path)
    expect(offenders).toEqual([])
  })

  it('UC-9 AC9 설정·프로젝트 화면 제목은 메뉴·탭 제목과 같다', () => {
    const titleOf = (path) => routes.find((r) => r.path === path)?.meta?.title
    expect(titleOf('/me/settings')).toBe('설정')
    expect(settingsSource).toMatch(/<h1[^>]*>설정<\/h1>/)
    expect(projectListSource).toMatch(/<h1[^>]*>저장소별 버전<\/h1>/)
  })
})
