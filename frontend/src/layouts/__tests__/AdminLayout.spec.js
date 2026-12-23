import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AdminLayout from '@/layouts/AdminLayout.vue'

const Stub = { template: '<p>stub</p>' }

async function mountAdmin(children, path = '/admin/concepts') {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', name: 'home', component: Stub },
      { path: '/admin', component: AdminLayout, children },
    ],
  })
  await router.push(path)
  await router.isReady()
  const wrapper = mount({ template: '<RouterView />' }, { global: { plugins: [router] } })
  await flushPromises()
  return { wrapper, router }
}

const children = [
  { path: '', name: 'admin-home', redirect: { name: 'admin-concepts' } },
  {
    path: 'concepts',
    name: 'admin-concepts',
    component: Stub,
    meta: { adminNav: { label: '개념 카드', order: 10 } },
  },
  { path: 'concepts/new', name: 'admin-concept-new', component: Stub },
  {
    path: 'explanation-reports',
    name: 'admin-explanation-reports',
    component: Stub,
    meta: { adminNav: { label: '설명 신고·수준 지표', order: 30, group: 'reports' } },
  },
  {
    path: 'quiz-reports',
    name: 'admin-quiz-reports',
    component: Stub,
    meta: { adminNav: { label: '퀴즈 신고', order: 35, group: 'reports' } },
  },
  {
    path: 'signup-invites',
    name: 'admin-signup-invites',
    component: Stub,
    meta: { adminNav: { label: '가입 초대', order: 50 } },
  },
]
const nav = (wrapper) => wrapper.find('nav[aria-label="관리 메뉴"]')
const links = (wrapper) => nav(wrapper).findAll('a')
const current = (wrapper) =>
  links(wrapper)
    .filter((a) => a.attributes('aria-current') === 'page')
    .map((a) => a.text())

// F-00b AC9: 관리자 레이아웃은 /admin 자식 route의 meta.adminNav로 관리 메뉴를 만든다
describe('AdminLayout (F-00b AC9)', () => {
  it('AC9 관리 메뉴는 meta.adminNav 순서대로 각 관리 화면으로 가는 링크다', async () => {
    const { wrapper } = await mountAdmin(children)

    expect(links(wrapper).map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['개념 카드', '/admin/concepts'],
      ['신고 처리', '/admin/explanation-reports'],
      ['가입 초대', '/admin/signup-invites'],
    ])
    expect(wrapper.text()).toContain('stub')
  })

  it('AC9 관리 메뉴가 붙은 자식 route가 없으면 안내를 보인다', async () => {
    const { wrapper } = await mountAdmin(
      [{ path: 'concepts', name: 'admin-concepts', component: Stub }],
      '/admin/concepts',
    )

    expect(nav(wrapper).text()).toBe('아직 관리 메뉴가 없어요.')
  })
})

// UX-4 (AU-1 AC55): 앱 옆 메뉴 하나 + 관리 탭 줄. 관리 메뉴 판·관리자 홈 카드(같은 목록의 중복)는 없다
describe('AdminLayout 관리 탭 (UX-4, AU-1 AC55)', () => {
  it('UX-4 /admin은 관리자 홈 카드 대신 첫 관리 탭(개념 카드)으로 간다', async () => {
    const { wrapper, router } = await mountAdmin(children, '/admin')

    expect(router.currentRoute.value.name).toBe('admin-concepts')
    expect(wrapper.find('[data-admin-card]').exists()).toBe(false)
    expect(current(wrapper)).toEqual(['개념 카드'])
  })

  it('UX-4 관리 메뉴는 판이 아니라 본문 머리의 링크 탭 줄이다 (아이콘·"관리 메뉴" 머리 글 없음)', async () => {
    const { wrapper } = await mountAdmin(children)
    const el = nav(wrapper)

    expect(el.classes()).not.toContain('bg-surface')
    expect(el.find('#admin-nav-title').exists()).toBe(false)
    expect(el.find('svg').exists()).toBe(false)
    expect(el.find('ul').classes()).toEqual(
      expect.arrayContaining(['flex', 'rounded-md', 'bg-surface']),
    )
  })

  it('UX-4 신고 3종은 "신고 처리" 탭 하나이고 어느 신고 화면에서도 그 탭이 지금 위치다', async () => {
    expect(current((await mountAdmin(children, '/admin/explanation-reports')).wrapper)).toEqual([
      '신고 처리',
    ])
    expect(current((await mountAdmin(children, '/admin/quiz-reports')).wrapper)).toEqual([
      '신고 처리',
    ])
  })

  it('UX-4 새로 만들기 같은 탭 아래 화면에서도 그 탭이 지금 위치이고 잉크 알약이다 (UX-17)', async () => {
    const { wrapper } = await mountAdmin(children, '/admin/concepts/new')
    const [cards, reports] = links(wrapper)

    expect(cards.attributes('aria-current')).toBe('page')
    expect(cards.classes()).toEqual(
      expect.arrayContaining(['aria-[current=page]:bg-ink', 'aria-[current=page]:text-bg']),
    )
    expect(reports.attributes('aria-current')).toBeUndefined()
  })

  // #449 (O-1a): 375px 가로 스크롤 줄에서 지금 탭이 화면 밖에 숨었다. jsdom은 배치를 계산하지 않아 클래스로 본다
  it('#449 좁은 폭에서도 가로 스크롤 대신 여러 줄로 감아 모든 탭이 보인다', async () => {
    const { wrapper } = await mountAdmin(children)
    const list = nav(wrapper).find('ul').classes()

    expect(list).toContain('flex-wrap')
    expect(list).not.toContain('overflow-x-auto')
  })

  it('UX-4 실제 관리자 route는 관리 탭 4개(개념 카드·챌린지·신고 처리·가입 초대)다', async () => {
    const { routes } = await import('@/router')
    const { adminTabs } = await import('@/utils/navItems')
    const tabs = adminTabs(routes.find((r) => r.path === '/admin'))

    expect(tabs.map((t) => [t.label, t.to.name])).toEqual([
      ['개념 카드', 'admin-concepts'],
      ['챌린지', 'admin-challenges'],
      ['신고 처리', 'admin-explanation-reports'],
      ['가입 초대', 'admin-signup-invites'],
    ])
  })
})
