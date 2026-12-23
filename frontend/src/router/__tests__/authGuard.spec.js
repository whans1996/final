import { describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import { authGuard, installAuthGuard, redirectTarget, restoredTarget, routes } from '@/router'
import { isPopNavigation, trackPopNavigation } from '@/router/navigation'

const loggedOut = { isLoggedIn: false, isAdmin: false }
const user = { isLoggedIn: true, isAdmin: false }
const admin = { isLoggedIn: true, isAdmin: true }

const route = (meta, fullPath = '/somewhere') => ({ meta, fullPath })

describe('authGuard', () => {
  it('공개 화면은 누구나 들어간다', () => {
    expect(authGuard(route({}), loggedOut)).toBe(true)
  })

  it('F-02 AC9 requiresAuth 화면에 비로그인으로 들어가면 로그인 화면으로 원래 주소를 넘긴다', () => {
    expect(authGuard(route({ requiresAuth: true }, '/review-plans'), loggedOut)).toEqual({
      name: 'login',
      query: { redirect: '/review-plans' },
    })
  })

  it('requiresAuth 화면은 로그인하면 들어간다', () => {
    expect(authGuard(route({ requiresAuth: true }), user)).toBe(true)
  })

  it('requiresAdmin 화면은 관리자만 들어가고, 아니면 대시보드로 보낸다 (LP-1 AC2)', () => {
    const meta = { requiresAuth: true, requiresAdmin: true }
    expect(authGuard(route(meta), user)).toEqual({ name: 'dashboard' })
    expect(authGuard(route(meta), admin)).toBe(true)
  })

  it('F-00b AC9 /admin은 자식 route에도 부모의 관리자 전용 meta가 적용된다', () => {
    const router = createRouter({ history: createMemoryHistory(), routes })
    const to = router.resolve('/admin')

    expect(to.name).toBe('admin-home')
    expect(authGuard(to, loggedOut)).toEqual({ name: 'login', query: { redirect: '/admin' } })
    expect(authGuard(to, user)).toEqual({ name: 'dashboard' })
    expect(authGuard(to, admin)).toBe(true)
  })

  it('UX-4 /admin으로 가면 첫 관리 탭(개념 카드)으로 옮겨지고 거기도 관리자 전용이다', async () => {
    const router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/admin')
    const to = router.currentRoute.value

    expect(to.name).toBe('admin-concepts')
    expect(to.meta).toMatchObject({ requiresAuth: true, requiresAdmin: true })
    expect(authGuard(to, loggedOut)).toEqual({
      name: 'login',
      query: { redirect: '/admin/concepts' },
    })
    expect(authGuard(to, user)).toEqual({ name: 'dashboard' })
  })

  it('F-02 AC8 guestOnly 화면(로그인·회원가입)은 로그인 상태면 대시보드로 보낸다 (LP-1 AC2)', () => {
    expect(authGuard(route({ guestOnly: true }), user)).toEqual({ name: 'dashboard' })
    expect(authGuard(route({ guestOnly: true }), loggedOut)).toBe(true)
  })

  it('LP-1 AC2 /(랜딩)는 셸 없이 그리고, 로그인 상태면 대시보드로 보낸다', () => {
    const router = createRouter({ history: createMemoryHistory(), routes })
    const to = router.resolve('/')

    expect(to.name).toBe('home')
    expect(to.meta.layout).toBe('bare')
    expect(authGuard(to, loggedOut)).toBe(true)
    expect(authGuard(to, user)).toEqual({ name: 'dashboard' })
    expect(authGuard(to, admin)).toEqual({ name: 'dashboard' })
  })

  it('LP-1 AC2 가드가 보내는 대시보드는 다시 보내지 않는다 (두 번 돌지 않음)', () => {
    const router = createRouter({ history: createMemoryHistory(), routes })
    expect(authGuard(router.resolve('/dashboard'), user)).toBe(true)
  })
})

describe('redirectTarget (F-02 AC8)', () => {
  it('AC8 앱 내부 경로는 그대로 돌려준다', () => {
    expect(redirectTarget({ redirect: '/concepts?x=1' })).toBe('/concepts?x=1')
  })

  it.each([
    ['없음', undefined],
    ['프로토콜 상대 주소', '//evil.com'],
    ['절대 URL', 'https://evil.com'],
    ['역슬래시', '/\\evil.com'],
    ['상대 경로', 'evil.com'],
    ['배열 쿼리', ['/a', '/b']],
  ])('AC8 %s이면 대시보드(/dashboard)로 보낸다 (F-16 AC9)', (_, redirect) => {
    expect(redirectTarget({ redirect })).toBe('/dashboard')
  })
})

describe('restoredTarget (UC-1, Codex #495)', () => {
  it('UC-1 AC9 로그인 화면이면 돌아갈 주소로, 다른 화면이면 지금 주소로 다시 간다', () => {
    expect(
      restoredTarget({ name: 'login', query: { redirect: '/analyses/3' }, fullPath: '/login' }),
    ).toBe('/analyses/3')
    expect(restoredTarget({ name: 'login', query: {}, fullPath: '/login' })).toBe('/dashboard')
    expect(
      restoredTarget({ name: 'home', meta: { guestOnly: true }, query: {}, fullPath: '/' }),
    ).toBe('/dashboard')
    expect(
      restoredTarget({
        name: 'signup',
        matched: [{ meta: { guestOnly: true } }],
        query: {},
        fullPath: '/signup',
      }),
    ).toBe('/dashboard')
    expect(restoredTarget({ name: 'concepts', query: {}, fullPath: '/concepts?q=a' })).toBe(
      '/concepts?q=a',
    )
  })
})

describe('뒤로 가기와 가드 (UX-17 AC39)', () => {
  const Blank = { template: '<div />' }
  const auth = { isLoggedIn: false, isAdmin: false }
  async function start() {
    auth.isLoggedIn = false
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', component: Blank },
        { path: '/concepts', component: Blank },
        { path: '/login', name: 'login', component: Blank, meta: { guestOnly: true } },
        { path: '/dashboard', name: 'dashboard', component: Blank, meta: { requiresAuth: true } },
        { path: '/review', component: Blank, meta: { requiresAuth: true } },
      ],
    })
    trackPopNavigation(router)
    installAuthGuard(router, () => auth)
    await router.push('/concepts')
    await router.push('/login')
    return router
  }
  const at = (router, path) =>
    vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe(path))

  it('UX-17 AC39 로그인한 뒤 뒤로 가기로 /login에 닿아도 대시보드에 갇히지 않고 한 번 더 누르면 원래 화면이다', async () => {
    const router = await start()
    auth.isLoggedIn = true
    await router.push('/review')

    router.back()
    await at(router, '/dashboard')
    router.back()
    await at(router, '/concepts')
    expect(router.currentRoute.value.fullPath).toBe('/concepts')
  })

  it('UX-17 AC39 링크로 간 비회원 전용 화면은 지금 화면의 기록을 지우지 않는다', async () => {
    const router = await start()
    auth.isLoggedIn = true
    await router.push('/review')
    await router.push('/login')
    expect(router.currentRoute.value.fullPath).toBe('/dashboard')

    router.back()
    await at(router, '/review')
  })

  it('UX-17 AC39 뒤로 가기로 온 이동인지 알 수 있다', async () => {
    const router = await start()
    expect(isPopNavigation()).toBe(false)
    router.back()
    await at(router, '/concepts')
    expect(isPopNavigation()).toBe(true)
    await router.push('/login')
    expect(isPopNavigation()).toBe(false)
  })
})
