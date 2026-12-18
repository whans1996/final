import { afterEach, describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import AdminLayout from '@/layouts/AdminLayout.vue'
import AdminHomeView from '@/views/admin/AdminHomeView.vue'
import {
  REDUCED,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

const Stub = { template: '<p>stub</p>' }

async function mountAdmin(children, path = '/admin') {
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
  return wrapper
}

// F-00b AC9: 관리자 레이아웃은 /admin 자식 route의 meta.adminNav로 사이드 메뉴를 만든다
describe('AdminLayout (F-00b AC9)', () => {
  it('AC9 관리자 홈은 사이드 메뉴와 안내 문구를 보인다', async () => {
    const wrapper = await mountAdmin([
      { path: '', name: 'admin-home', component: AdminHomeView },
      {
        path: 'concepts',
        name: 'admin-concepts',
        component: Stub,
        meta: { adminNav: { label: '카드 관리', order: 10 } },
      },
    ])

    const link = wrapper.find('nav[aria-label="관리 메뉴"] a')
    expect(link.text()).toBe('카드 관리')
    expect(link.attributes('href')).toBe('/admin/concepts')
    expect(wrapper.text()).toContain('관리할 항목을 고르세요')
  })

  // #449 (O-1a): 메뉴가 6개로 늘자 375px 가로 스크롤 줄에서 지금 탭(가입 초대)이 화면 밖에 있었다.
  // jsdom은 배치를 계산하지 않으므로 좁은 폭의 배치 클래스로 확인하고, 실제 화면은 ui-check로 본다
  it('#449 좁은 폭에서는 메뉴를 가로 스크롤 대신 여러 줄로 감아 모든 항목이 보인다', async () => {
    const wrapper = await mountAdmin([
      { path: '', name: 'admin-home', component: AdminHomeView },
      {
        path: 'concepts',
        name: 'admin-concepts',
        component: Stub,
        meta: { adminNav: { label: '카드 관리', order: 10 } },
      },
    ])

    const list = wrapper.find('nav[aria-label="관리 메뉴"] ul').classes()
    expect(list).toContain('flex-wrap')
    expect(list).not.toContain('overflow-x-auto')
    expect(list).toContain('sm:flex-col')
  })

  it('AC9 관리 메뉴가 붙은 자식 route가 없으면 안내를 보인다', async () => {
    const wrapper = await mountAdmin([{ path: '', name: 'admin-home', component: AdminHomeView }])

    expect(wrapper.find('nav[aria-label="관리 메뉴"]').text()).toBe('아직 관리 메뉴가 없어요.')
    expect(wrapper.text()).toContain('관리할 항목을 고르세요')
  })
})

// NU-1c 물음길 앱 셸: 관리자 메뉴도 회원 옆 메뉴와 같은 지금 위치 막대·토큰을 쓴다 (meta.adminNav 그대로)
describe('AdminLayout (NU-1c AC-C5)', () => {
  const children = [
    { path: '', name: 'admin-home', component: AdminHomeView },
    {
      path: 'concepts',
      name: 'admin-concepts',
      component: Stub,
      meta: { adminNav: { label: '카드 관리', order: 10 } },
    },
    {
      path: 'users',
      name: 'admin-users',
      component: Stub,
      meta: { adminNav: { label: '회원 관리', order: 20 } },
    },
  ]
  const BAR = 'aria-[current=page]:shadow-[inset_3px_0_0_var(--color-evidence)]'

  it('NU1c AC-C5 메뉴 이름·순서·경로는 meta.adminNav 그대로다', async () => {
    const wrapper = await mountAdmin(children)
    const links = wrapper.findAll('nav[aria-label="관리 메뉴"] a')

    expect(links.map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['카드 관리', '/admin/concepts'],
      ['회원 관리', '/admin/users'],
    ])
  })

  it('NU1c AC-C5 지금 위치는 aria-current + 왼쪽 evidence 막대 + 굵은 글자다', async () => {
    const wrapper = await mountAdmin(children, '/admin/users')
    const [cards, users] = wrapper.findAll('nav[aria-label="관리 메뉴"] a')

    expect(users.attributes('aria-current')).toBe('page')
    expect(users.classes()).toEqual(expect.arrayContaining([BAR, 'font-bold', 'text-evidence']))
    expect(cards.attributes('aria-current')).toBeUndefined()
    expect(cards.classes()).not.toContain('font-bold')
  })

  it('NU1c AC-C5 메뉴 판은 옆 메뉴와 같은 토큰(surface·border·반경 14)이다', async () => {
    const wrapper = await mountAdmin(children)
    const nav = wrapper.find('nav[aria-label="관리 메뉴"]').classes()

    expect(nav).toEqual(expect.arrayContaining(['bg-surface', 'border-border', 'rounded-md']))
  })
})

// NU-1h 시안 Q-Settings-Admin: 관리 메뉴 판에 작은 제목·아이콘, 관리자 홈은 관리 화면 카드(포인터·포커스 때 길이 그려짐)
describe('AdminLayout·AdminHomeView (NU-1h AC-H3)', () => {
  const children = [
    { path: '', name: 'admin-home', component: AdminHomeView },
    {
      path: 'concepts',
      name: 'admin-concepts',
      component: Stub,
      meta: { adminNav: { label: '개념 카드', order: 10 } },
    },
    {
      path: 'quiz-reports',
      name: 'admin-quiz-reports',
      component: Stub,
      meta: { adminNav: { label: '퀴즈 신고', order: 35 } },
    },
  ]

  afterEach(restoreBrowserMocks)

  it('NU1h AC-H3 관리 메뉴는 "관리 메뉴" 제목 아래 meta.adminNav 항목마다 아이콘(장식)을 단다', async () => {
    const wrapper = await mountAdmin(children)
    const nav = wrapper.find('nav[aria-label="관리 메뉴"]')

    // 머리 글은 제목 요소가 아닌 글이고 nav 이름으로 잇는다 (reviewer: 본문 h1보다 앞에 h2가 오지 않게)
    expect(nav.find('#admin-nav-title').text()).toBe('관리 메뉴')
    const links = nav.findAll('a')
    expect(links.map((a) => a.text())).toEqual(['개념 카드', '퀴즈 신고'])
    for (const a of links) expect(a.find('svg').attributes('aria-hidden')).toBe('true')
  })

  it('NU1h AC-H3 관리 메뉴 머리는 제목 요소가 아닌 글(p)이고 nav가 aria-labelledby로 그 글을 이름으로 쓴다 (reviewer)', async () => {
    const wrapper = await mountAdmin(children)
    const nav = wrapper.find('nav[aria-label="관리 메뉴"]')

    expect(nav.findAll('h1, h2, h3, h4, h5, h6')).toHaveLength(0)
    const title = nav.find('p#admin-nav-title')
    expect(title.text()).toBe('관리 메뉴')
    expect(nav.attributes('aria-labelledby')).toBe('admin-nav-title')
  })

  it('NU1h AC-H3 관리자 홈은 meta.adminNav 순서대로 관리 화면 카드(제목·설명)를 링크로 보인다', async () => {
    const wrapper = await mountAdmin(children)
    const cards = wrapper.findAll('[data-admin-card]')

    expect(cards.map((c) => [c.find('b').text(), c.attributes('href')])).toEqual([
      ['개념 카드', '/admin/concepts'],
      ['퀴즈 신고', '/admin/quiz-reports'],
    ])
    expect(cards[1].text()).toContain('근거 코드와 함께 보고 인정·기각해요')
  })

  it('NU1h AC-H3 카드 길은 포인터·포커스 때만 그려지고(평소 폭 0) 그리는 동안 transition이 있다', async () => {
    mockMatchMedia({})
    const wrapper = await mountAdmin(children)
    const path = wrapper.find('[data-admin-card] [data-role="card-path"]')

    expect(path.attributes('aria-hidden')).toBe('true')
    expect(path.classes()).toEqual(
      expect.arrayContaining([
        'w-0',
        'group-hover:w-[calc(100%-44px)]',
        'group-focus-visible:w-[calc(100%-44px)]',
        'transition-[width]',
      ]),
    )
  })

  it('NU1h AC-H3 동작 줄이기면 카드 길에 transition이 없어 끝 상태로 바로 보인다', async () => {
    mockMatchMedia(REDUCED)
    const wrapper = await mountAdmin(children)
    const path = wrapper.find('[data-admin-card] [data-role="card-path"]')

    expect(path.classes()).not.toContain('transition-[width]')
    expect(path.classes()).toContain('group-hover:w-[calc(100%-44px)]')
  })
})

// NU-3 AC31: 관리 메뉴 맨 위 "관리자 홈" (admin-home의 meta.adminNav order 0, 아이콘 LayoutDashboard). /admin에서만 강조된다
describe('AdminLayout 관리자 홈 (NU-3 AC31)', () => {
  const children = [
    {
      path: '',
      name: 'admin-home',
      component: AdminHomeView,
      meta: { adminNav: { label: '관리자 홈', order: 0 } },
    },
    {
      path: 'concepts',
      name: 'admin-concepts',
      component: Stub,
      meta: { adminNav: { label: '개념 카드', order: 10 } },
    },
    {
      path: 'quiz-reports',
      name: 'admin-quiz-reports',
      component: Stub,
      meta: { adminNav: { label: '퀴즈 신고', order: 35 } },
    },
  ]
  const nav = (wrapper) => wrapper.find('nav[aria-label="관리 메뉴"]')
  const current = (wrapper) =>
    nav(wrapper)
      .findAll('a[aria-current="page"]')
      .map((a) => a.text())

  it('AC31 맨 위가 아이콘 달린 "관리자 홈"(/admin)이다', async () => {
    const wrapper = await mountAdmin(children)
    const links = nav(wrapper).findAll('a')

    expect(links.map((a) => [a.text(), a.attributes('href')])).toEqual([
      ['관리자 홈', '/admin'],
      ['개념 카드', '/admin/concepts'],
      ['퀴즈 신고', '/admin/quiz-reports'],
    ])
    expect(links[0].find('svg').attributes('aria-hidden')).toBe('true')
  })

  it('AC31 /admin에서는 관리자 홈만, 하위 화면에서는 그 항목만 강조된다', async () => {
    expect(current(await mountAdmin(children, '/admin'))).toEqual(['관리자 홈'])
    expect(current(await mountAdmin(children, '/admin/concepts'))).toEqual(['개념 카드'])
    expect(current(await mountAdmin(children, '/admin/quiz-reports'))).toEqual(['퀴즈 신고'])
  })

  it('AC31 관리자 홈 카드에는 자기 자신(관리자 홈)이 없다', async () => {
    const wrapper = await mountAdmin(children)
    expect(wrapper.findAll('[data-admin-card]').map((c) => c.find('b').text())).toEqual([
      '개념 카드',
      '퀴즈 신고',
    ])
  })

  it('AC31 실제 관리자 route는 관리 메뉴가 7개이고 관리자 홈이 맨 앞이다', async () => {
    const { routes } = await import('@/router')
    const { adminNavItems } = await import('@/utils/navItems')
    const items = adminNavItems(routes.find((r) => r.path === '/admin'))

    expect(items).toHaveLength(7)
    expect(items[0]).toEqual({ label: '관리자 홈', to: { name: 'admin-home' } })
  })
})
