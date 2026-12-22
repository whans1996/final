import { afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import App from '@/App.vue'
import CommandPalette from '@/components/shell/CommandPalette.vue'
import HotkeyHelpDialog from '@/components/shell/HotkeyHelpDialog.vue'
import { routes } from '@/router'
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

const railLinks = (wrapper) => wrapper.findAll('nav.rail a').map((a) => a.text())
const contentStyle = (wrapper) => wrapper.find('#main .pg > div').attributes('style')
/** 머리말의 머리글자 원을 눌러 내 메뉴에서 로그아웃 */
async function clickLogout(wrapper) {
  await wrapper.find('header button[aria-label="코딩초보 메뉴"]').trigger('click')
  await wrapper
    .findAll('button')
    .find((b) => b.text() === '로그아웃')
    .trigger('click')
}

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

  it('AC6 비회원은 머리말에 로그인만 보고 알림·내 메뉴가 없다', async () => {
    const wrapper = await mountApp('/concepts')

    expect(wrapper.find('header a[href="/login?redirect=/concepts"]').text()).toBe('로그인')
    expect(wrapper.find('header button[aria-label^="알림"]').exists()).toBe(false)
    expect(wrapper.find('header button[aria-label$="메뉴"]').exists()).toBe(false)
  })

  it('AC2 회원은 공개 화면(개념 카드)에서도 왼쪽 메뉴 5칸과 묶음 탭을 본다', async () => {
    const wrapper = await mountApp('/concepts', 'USER')

    expect(railLinks(wrapper)).toEqual(['대시보드', '내 프로젝트', '복습', '면접 준비', '둘러보기'])
    expect(wrapper.find('nav.rail a[aria-current="page"]').text()).toBe('내 프로젝트')
    expect(wrapper.find('header nav[aria-label="보기"] a[aria-current="page"]').text()).toBe(
      '개념 카드',
    )
    expect(wrapper.find('header button[aria-label="코딩초보 메뉴"]').exists()).toBe(true)
    expect(wrapper.find('a[href="/admin"]').exists()).toBe(false)
  })

  it('AC13 ADMIN이 /admin을 열면 시안 틀 본문 안에 관리 탭(AdminLayout)이 들어간다', async () => {
    const wrapper = await mountApp('/admin', 'ADMIN')

    expect(wrapper.find('nav.rail').exists()).toBe(true)
    expect(wrapper.find('#main nav[aria-label="관리 메뉴"]').exists()).toBe(true)
  })

  it('AC7 meta.layout이 bare면 셸 없이 본문만 그린다', async () => {
    const wrapper = await mountApp('/test/bare', 'USER')

    expect(wrapper.find('#page').exists()).toBe(true)
    expect(wrapper.find('header').exists()).toBe(false)
    expect(wrapper.find('aside').exists()).toBe(false)
  })

  it('AC7 본문 최대 폭은 meta.wide면 1440px, 아니면 1080px (회원·비회원 모두)', async () => {
    expect(contentStyle(await mountApp('/test/wide', 'USER'))).toContain('max-width: 1440px')
    document.body.innerHTML = ''
    expect(contentStyle(await mountApp('/test/plain', 'USER'))).toContain('max-width: 1080px')
    document.body.innerHTML = ''
    expect(contentStyle(await mountApp('/test/wide'))).toContain('max-width: 1440px')
  })

  it('AC7 팀 분석 상세는 wide다', () => {
    expect(routes.find((r) => r.name === 'team-understanding')?.meta.wide).toBe(true)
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

    await clickLogout(wrapper)
    await vi.waitFor(() => expect(router.currentRoute.value.name).toBe('home'))
    await flushPromises()

    expect(useAuthStore().isLoggedIn).toBe(false)
    expect(fetchLearningSummary).toHaveBeenCalledTimes(1)
    expect(wrapper.find('nav.rail').exists()).toBe(false)
    expect(wrapper.find('header a[href="/login"]').exists()).toBe(true)
  })

  it('AC11 로그아웃 이동이 취소되면(떠나기 확인에서 머묾) 셸을 바꾸지 않고 지금 화면을 다시 그리지 않는다 (Codex P1)', async () => {
    const wrapper = await mountApp('/dashboard', 'USER')
    const router = wrapper.vm.$router
    router.beforeEach(() => false) // PostWriteView의 떠나기 확인에서 '머물기'를 고른 것처럼

    await clickLogout(wrapper)
    await flushPromises()

    expect(router.currentRoute.value.name).toBe('dashboard')
    expect(wrapper.find('nav.rail').exists()).toBe(true)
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
  it('AC9·AC12 랜딩은 명령창, 시안 틀 화면은 틀의 찾기를 쓰고 단축키 도움말은 한 번씩 마운트된다', async () => {
    for (const [path, role, palettes] of [
      ['/', undefined, 1],
      ['/concepts', 'USER', 0],
    ]) {
      const wrapper = await mountApp(path, role)
      expect(wrapper.findAllComponents(CommandPalette)).toHaveLength(palettes)
      expect(wrapper.findAllComponents(HotkeyHelpDialog)).toHaveLength(1)
      wrapper.unmount()
    }
  })
})
