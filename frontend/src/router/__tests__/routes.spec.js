import { describe, expect, it } from 'vitest'
import { routes } from '@/router'

// F-00b AC7: 라우트를 도메인 파일(router/routes/*.js)로 나눠도 기존 경로·이름이 그대로다
describe('routes (F-00b AC7)', () => {
  const names = routes.flatMap((r) => [r.name, ...(r.children ?? []).map((c) => c.name)])

  it('AC7 기존 경로·이름이 그대로 있다', () => {
    const byName = Object.fromEntries(routes.filter((r) => r.name).map((r) => [r.name, r.path]))

    expect(byName).toMatchObject({
      home: '/',
      login: '/login',
      signup: '/signup',
      'user-profile': '/users/:id(\\d+)',
      'my-settings': '/me/settings',
      analyses: '/analyses',
      'analysis-new': '/analyses/new',
      'analysis-detail': '/analyses/:id(\\d+)/detail',
      'not-found': '/:pathMatch(.*)*',
    })
  })

  it('AC7 라우트 이름이 겹치지 않는다', () => {
    const named = names.filter(Boolean)
    expect(new Set(named).size).toBe(named.length)
  })

  it('AC7 not-found가 마지막이다', () => {
    expect(routes.at(-1).name).toBe('not-found')
  })

  it('NU-3 AC9·UX-8 AC41 /review는 로그인이 필요한 복습 한 화면이고 복습 묶음의 "오늘 복습"·"오답 노트"(?tab=wrong)다', () => {
    const review = routes.find((r) => r.name === 'today-review')

    expect(review.path).toBe('/review')
    expect(review.meta).toMatchObject({
      title: '복습',
      requiresAuth: true,
      nav: {
        label: '오늘 복습',
        order: 30,
        show: 'user',
        group: 'review',
        icon: 'RotateCcw',
        extra: [{ label: '오답 노트', order: 31, query: { tab: 'wrong' }, icon: 'NotebookPen' }],
      },
      navSection: 'review',
      tabs: { plans: '복습 계획', wrong: '오답 노트' },
    })
  })

  it('NU-3 AC10 /review-plans·/wrong-notes·/people은 이름을 지닌 redirect라 이름으로 가는 링크도 풀린다', () => {
    for (const [name, path] of [
      ['review-plans', '/review-plans'],
      ['wrong-notes', '/wrong-notes'],
      ['people', '/people'],
    ]) {
      const route = routes.find((r) => r.name === name)
      expect(route.path).toBe(path)
      expect(typeof route.redirect).toBe('function')
      expect(route.component).toBeUndefined()
      expect(route.meta.nav).toBeUndefined()
    }
  })

  it('F-16 AC9 /dashboard는 로그인이 필요하고 헤더 메뉴 맨 앞(order 1)이다', () => {
    const dashboard = routes.find((r) => r.name === 'dashboard')

    expect(dashboard.path).toBe('/dashboard')
    expect(dashboard.meta).toMatchObject({
      requiresAuth: true,
      nav: { label: '대시보드', order: 1, show: 'user' },
    })
  })

  it('#291 /licenses는 로그인 없이 열리고 메뉴에는 나오지 않는다 (랜딩 푸터·카드 출처 절에서 연결)', () => {
    const licenses = routes.find((r) => r.name === 'licenses')

    expect(licenses.path).toBe('/licenses')
    expect(licenses.meta?.requiresAuth).toBeFalsy()
    expect(licenses.meta?.guestOnly).toBeFalsy()
    expect(licenses.meta?.nav).toBeUndefined()
  })

  it('AC9 /admin은 관리자 전용이고 자식 route를 가진다', () => {
    const admin = routes.find((r) => r.path === '/admin')

    expect(admin.meta).toMatchObject({ requiresAuth: true, requiresAdmin: true })
    expect(admin.children.find((c) => c.path === '').name).toBe('admin-home')
  })

  it('UX-4 (AU-1 AC55, NU-3 AC31 대체) 관리자 홈(admin-home)은 관리 탭에 없고 첫 탭 개념 카드로 보낸다', () => {
    const admin = routes.find((r) => r.path === '/admin')
    const home = admin.children.find((c) => c.name === 'admin-home')

    expect(home.meta.adminNav).toBeUndefined()
    expect(home.redirect).toEqual({ name: 'admin-concepts' })
  })
})

// WP-12b AC14: 탭 제목은 각 route의 meta.title (없으면 nav.label). 빠진 route가 없게 목록을 돈다
describe('route meta.title (WP-12b AC14)', () => {
  const all = (rs, parent = '') =>
    rs.flatMap((r) => [
      { ...r, full: parent + r.path },
      ...all(r.children ?? [], `${parent}${r.path}/`),
    ])

  it('AC14 모든 route(관리자 자식 포함)에 문자열 meta.title이 있다 (랜딩만 빈 문자열 = 사이트 이름만)', () => {
    const missing = all(routes)
      .filter((r) => typeof r.meta?.title !== 'string')
      .map((r) => r.name ?? r.full)
    expect(missing).toEqual([])
    const blank = all(routes)
      .filter((r) => r.meta.title === '')
      .map((r) => r.name)
    expect(blank).toEqual(['home'])
  })
})
