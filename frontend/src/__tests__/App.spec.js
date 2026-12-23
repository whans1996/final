import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import App from '@/App.vue'
import CommandPalette from '@/components/shell/CommandPalette.vue'
import HotkeyHelpDialog from '@/components/shell/HotkeyHelpDialog.vue'
import { routes } from '@/router'
import { screenKey } from '@/composables/useOpenLink'
import { useAuthStore } from '@/stores/auth'
import { fetchLearningSummary } from '@/api/learning'

// 대시보드가 부르는 API (로그아웃 회귀 테스트). 다른 화면은 실제 호출이 실패해도 셸만 본다
vi.mock('@/api/auth', () => ({ logout: vi.fn().mockResolvedValue(undefined) }))
// NU-3 대시보드 3구역: 오늘의 길(학습 현황)·내 프로젝트(설명 준비도), 기록 더 보기는 펼칠 때 부른다
vi.mock('@/api/learning', () => ({
  fetchLearningSummary: vi.fn().mockResolvedValue({}),
  fetchNcsProgress: vi.fn().mockResolvedValue({ units: [] }),
}))
vi.mock('@/api/users', () => ({
  fetchInterviewReadiness: vi.fn().mockResolvedValue({ projects: [] }),
}))
vi.mock('@/api/challenges', () => ({
  fetchMyChallenges: vi.fn().mockResolvedValue({ items: [], total: 0 }),
}))
vi.mock('@/api/recommendations', () => ({
  fetchRecommendations: vi.fn().mockResolvedValue({ items: [] }),
}))

const Page = { template: '<p id="page">본문</p>' }
// 실제 route에 더해 셸 선택만 보는 가짜 화면 (F-29b에는 bare를 쓰는 실제 route가 없다)
const testRoutes = [
  { path: '/test/bare', component: Page, meta: { layout: 'bare' } },
  { path: '/test/wide', component: Page, meta: { wide: true } },
  { path: '/test/plain', component: Page },
]

function loginAs(role) {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role },
  })
}

async function mountApp(path, role) {
  setActivePinia(createPinia())
  if (role) loginAs(role)
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [...testRoutes, ...routes],
  })
  await router.push(path)
  await router.isReady()
  const wrapper = mount(App, { global: { plugins: [router] }, attachTo: document.body })
  await flushPromises()
  return wrapper
}

const sidebarLinks = (wrapper) => wrapper.findAll('aside nav a').map((a) => a.text())
const topLinks = (wrapper) => wrapper.findAll('header nav a').map((a) => a.text())
const contentWidth = (wrapper) => wrapper.find('#main > div').classes()

describe('App 셸 선택 (F-29b AC6·AC7, F-00b AC8)', () => {
  // 대시보드는 lazy route라 첫 테스트 안에서 청크를 변환·import한다. 부하(pre-push의 BE·FE 동시 검증)에서는
  // 그것만으로 테스트 제한 5초를 넘으므로 시간 제한이 넉넉한 훅에서 미리 받는다 (#288)
  beforeAll(async () => {
    await routes.find((route) => route.name === 'dashboard').component()
  }, 60_000)

  afterEach(() => {
    document.body.innerHTML = ''
    vi.clearAllMocks()
  })

  it('AC6 비회원은 옆 메뉴 없이 윗쪽 메뉴(개념 카드·커뮤니티·챌린지)와 로그인·회원가입을 본다', async () => {
    const wrapper = await mountApp('/concepts')

    expect(wrapper.find('aside').exists()).toBe(false)
    expect(wrapper.find('nav[aria-label="하단 탭"]').exists()).toBe(false)
    expect(topLinks(wrapper)).toEqual(['샘플 체험', '개념 카드', '커뮤니티', '공개 분석', '챌린지']) // WP-4 샘플·WP-13a 쇼케이스
    expect(wrapper.find('header nav a[aria-current="page"]').text()).toBe('개념 카드')
    // UX-17 AC39: 로그인·가입한 뒤 보던 화면으로 돌아온다
    expect(wrapper.find('header a[href="/login?redirect=/concepts"]').text()).toBe('로그인')
    expect(wrapper.find('header a[href="/signup?redirect=/concepts"]').text()).toBe('회원가입')
    expect(wrapper.find('header button[aria-label="메뉴 열기"]').exists()).toBe(true)
  })

  it.each(['/no-such-page', '/shared#secret-token'])(
    'UX-17 AC39 없는 주소·비밀 링크(%s)에서는 지금 주소를 로그인 화면에 넘기지 않는다',
    async (path) => {
      const wrapper = await mountApp(path)
      expect(wrapper.find('header a[href="/login"]').exists()).toBe(true)
    },
  )

  it('UX-17 AC39 보고 있는 화면의 알림을 열면 화면을 새로 그린다', async () => {
    const wrapper = await mountApp('/test/plain', 'USER')
    const first = wrapper.get('#page').element
    screenKey.value += 1
    await flushPromises()
    expect(wrapper.get('#page').element).not.toBe(first)
  })

  it('AC2 회원은 공개 화면(개념 카드)에서도 회원 셸: 묶음 레일·헤더 탭·하단 탭·내 메뉴 (관리자 없음)', async () => {
    const wrapper = await mountApp('/concepts', 'USER')

    // 비회원 윗메뉴(주 메뉴)는 없고 헤더에는 지금 묶음의 탭이 있다 (UX-17)
    expect(wrapper.find('header nav[aria-label="주 메뉴"]').exists()).toBe(false)
    expect(wrapper.get('header nav[data-shell-tabs] a[aria-current="page"]').text()).toBe(
      '개념 카드',
    )
    // UX-8 AC41·UX-17: 레일은 대시보드와 네 묶음
    expect(sidebarLinks(wrapper)).toEqual([
      '대시보드',
      '내 프로젝트',
      '복습',
      '면접 준비',
      '둘러보기',
    ])
    expect(wrapper.get('aside a[aria-current="page"]').text()).toBe('내 프로젝트')
    expect(wrapper.find('nav[aria-label="하단 탭"]').exists()).toBe(true)
    expect(wrapper.find('header button[aria-label="코딩초보 메뉴"]').exists()).toBe(true)
    expect(wrapper.find('a[href="/admin"]').exists()).toBe(false)
    expect(wrapper.find('header a[href="/login"]').exists()).toBe(false)
  })

  it('AC13 ADMIN이 /admin을 열면 회원 셸 본문 안에 관리자 사이드 메뉴(AdminLayout)가 들어간다', async () => {
    const wrapper = await mountApp('/admin', 'ADMIN')

    expect(wrapper.find('aside nav[aria-label="주 메뉴"]').exists()).toBe(true)
    expect(wrapper.find('#main nav[aria-label="관리 메뉴"]').exists()).toBe(true)
  })

  it('AC7 meta.layout이 bare면 셸 없이 본문만 그린다', async () => {
    const wrapper = await mountApp('/test/bare', 'USER')

    expect(wrapper.find('#page').exists()).toBe(true)
    expect(wrapper.find('header').exists()).toBe(false)
    expect(wrapper.find('aside').exists()).toBe(false)
  })

  it('AC7 본문 최대 폭은 meta.wide면 105rem, 아니면 75rem (회원·비회원 모두)', async () => {
    expect(contentWidth(await mountApp('/test/wide', 'USER'))).toContain('max-w-[105rem]')
    document.body.innerHTML = ''
    expect(contentWidth(await mountApp('/test/plain', 'USER'))).toContain('max-w-[75rem]')
    document.body.innerHTML = ''
    expect(contentWidth(await mountApp('/test/wide'))).toContain('max-w-[105rem]')
  })

  it('AC7 /analyses/:id와 팀 분석 상세는 wide다', () => {
    const meta = (name) => routes.find((r) => r.name === name)?.meta
    // FR-1a: 분석 방 네 개는 부모 route(/analyses/:id)의 wide를 물려받는다
    expect(routes.find((r) => r.path === '/analyses/:id(\\d+)' && r.children)?.meta.wide).toBe(true)
    expect(meta('team-understanding').wide).toBe(true)
  })

  it('AC14 첫 Tab 대상은 본문으로 건너뛰기 링크이고 #main으로 간다', async () => {
    const wrapper = await mountApp('/concepts', 'USER')
    const first = wrapper.find('a')

    expect(first.text()).toBe('본문으로 건너뛰기')
    expect(first.attributes('href')).toBe('#main')
    expect(wrapper.find('main#main').attributes('tabindex')).toBe('-1')
  })

  it('AC11 회원이 /dashboard에서 로그아웃하면 home(랜딩, LP-1 AC2)에 도착하고, 대시보드가 비회원 셸에서 다시 마운트되지 않는다', async () => {
    const wrapper = await mountApp('/dashboard', 'USER')
    const router = wrapper.vm.$router
    expect(fetchLearningSummary).toHaveBeenCalledTimes(1)

    await wrapper.find('header button[aria-haspopup="menu"]').trigger('keydown', { key: 'Enter' })
    await flushPromises()
    ;[...document.querySelectorAll('[role="menuitem"]')]
      .find((el) => el.textContent.trim() === '로그아웃')
      .click()
    await vi.waitFor(() => expect(router.currentRoute.value.name).toBe('home'))
    await flushPromises()

    expect(useAuthStore().isLoggedIn).toBe(false)
    expect(fetchLearningSummary).toHaveBeenCalledTimes(1)
    expect(wrapper.find('aside').exists()).toBe(false)
    expect(wrapper.find('header a[href="/login"]').exists()).toBe(true)
  })

  it('AC11 로그아웃 이동이 취소되면(떠나기 확인에서 머묾) 셸을 바꾸지 않고 지금 화면을 다시 그리지 않는다 (Codex P1)', async () => {
    const wrapper = await mountApp('/dashboard', 'USER')
    const router = wrapper.vm.$router
    router.beforeEach(() => false) // PostWriteView의 떠나기 확인에서 '머물기'를 고른 것처럼

    await wrapper.find('header button[aria-haspopup="menu"]').trigger('keydown', { key: 'Enter' })
    await flushPromises()
    ;[...document.querySelectorAll('[role="menuitem"]')]
      .find((el) => el.textContent.trim() === '로그아웃')
      .click()
    await flushPromises()

    expect(router.currentRoute.value.name).toBe('dashboard')
    expect(wrapper.find('aside').exists()).toBe(true)
    expect(fetchLearningSummary).toHaveBeenCalledTimes(1)
  })

  it('LP-1 AC1 비회원이 /에 오면 앱 셸 없이 랜딩(윗막대·본문·푸터)만 그린다', async () => {
    const wrapper = await mountApp('/')

    expect(wrapper.find('[data-view="landing"]').exists()).toBe(true)
    expect(wrapper.find('aside').exists()).toBe(false)
    expect(wrapper.findAll('header')).toHaveLength(1)
    expect(wrapper.findAll('main')).toHaveLength(1)
    expect(wrapper.find('header a[href="/login"]').exists()).toBe(true)
  })
})

describe('App 명령창·단축키 도움말 (WP-12b AC9·AC12)', () => {
  // 열기·닫기·키 동작은 CommandPalette.spec·HotkeyHelpDialog.spec이 본다. 여기서는 셸과 상관없이 한 번씩 붙는지만 본다
  it('AC9·AC12 셸이 없는 랜딩·회원 셸 모두 명령창과 단축키 도움말이 한 번씩 마운트된다', async () => {
    for (const [path, role] of [
      ['/', undefined],
      ['/concepts', 'USER'],
    ]) {
      const wrapper = await mountApp(path, role)
      expect(wrapper.findAllComponents(CommandPalette)).toHaveLength(1)
      expect(wrapper.findAllComponents(HotkeyHelpDialog)).toHaveLength(1)
      wrapper.unmount()
    }
  })
})
