import { describe, expect, it } from 'vitest'
import { routes } from '@/router'
import { adminNavItems, NAV_GROUPS, navGroups, navItems } from '@/utils/navItems'

const loggedOut = { isLoggedIn: false, isAdmin: false }
const user = { isLoggedIn: true, isAdmin: false }
const admin = { isLoggedIn: true, isAdmin: true }

const labels = (items) => items.map((i) => i.label)

describe('navItems (F-00b AC8)', () => {
  it('AC8 비로그인은 개념 카드·커뮤니티·챌린지·로그인·회원가입을 본다 (F-09 AC9, F-17 AC13, F-25 AC12)', () => {
    // 순서는 order 값 그대로다 (개념 카드는 WP-12b AC8에서 오늘 할 학습 끝으로 옮겨 36). 셸은 묶음(navGroups)으로 그린다
    // WP-4 AC16: 샘플 체험(30)도 모두에게 보인다
    expect(labels(navItems(routes, loggedOut))).toEqual([
      '커뮤니티',
      '공개 분석', // WP-13a 쇼케이스
      '챌린지',
      '로그인',
      '회원가입',
      '샘플 체험',
      '개념 카드',
    ])
  })

  it('AC8 로그인하면 대시보드(F-16 AC9)·개념 카드·커뮤니티(F-17 AC13)·피드(F-04 AC11)·팀(F-20a AC12)·챌린지(F-25 AC12)·분석 요청·내 분석·프로젝트(P-1a)·복습(F-15 AC12)·오답 노트(L-1b AC13)·면접 준비(I-1b AC16)를 본다', () => {
    expect(navItems(routes, user)).toEqual([
      { label: '대시보드', to: '/dashboard' },
      { label: '커뮤니티', to: '/community' },
      { label: '공개 분석', to: '/showcase' }, // WP-13a 쇼케이스
      { label: '피드', to: '/feed' },
      { label: '팀', to: '/teams' },
      { label: '함께하는 사람', to: '/people' }, // WP-13b J4
      { label: '챌린지', to: '/challenges' },
      { label: '분석 요청', to: '/analyses/new' },
      { label: '내 분석', to: '/analyses' },
      { label: '프로젝트', to: '/projects' },
      { label: '오늘 복습', to: '/review' },
      { label: '샘플 체험', to: '/samples' },
      { label: '복습 계획', to: '/review-plans' },
      { label: '오답 노트', to: '/wrong-notes' },
      { label: '개념 카드', to: '/concepts' },
      { label: '면접 준비', to: '/interview' },
    ])
  })

  it('AC8 ADMIN은 여기에 관리자가 더해진다', () => {
    expect(navItems(routes, admin)).toEqual([
      { label: '대시보드', to: '/dashboard' },
      { label: '커뮤니티', to: '/community' },
      { label: '공개 분석', to: '/showcase' }, // WP-13a 쇼케이스
      { label: '피드', to: '/feed' },
      { label: '팀', to: '/teams' },
      { label: '함께하는 사람', to: '/people' }, // WP-13b J4
      { label: '챌린지', to: '/challenges' },
      { label: '분석 요청', to: '/analyses/new' },
      { label: '내 분석', to: '/analyses' },
      { label: '프로젝트', to: '/projects' },
      { label: '오늘 복습', to: '/review' },
      { label: '샘플 체험', to: '/samples' },
      { label: '복습 계획', to: '/review-plans' },
      { label: '오답 노트', to: '/wrong-notes' },
      { label: '개념 카드', to: '/concepts' },
      { label: '면접 준비', to: '/interview' },
      { label: '관리자', to: '/admin' },
    ])
  })

  it('AC8 order 순서로 정렬하고 meta.nav가 없는 route는 뺀다', () => {
    const fake = [
      { path: '/b', meta: { nav: { label: 'B', order: 20, show: 'user' } } },
      { path: '/x' },
      { path: '/a', meta: { nav: { label: 'A', order: 10, show: 'user' } } },
      { path: '/g', meta: { nav: { label: 'G', order: 5, show: 'guest' } } },
    ]

    expect(labels(navItems(fake, user))).toEqual(['A', 'B'])
  })

  it("F-09 AC9 show: 'all'은 비로그인·회원·ADMIN 모두에게 보인다", () => {
    const fake = [{ path: '/c', meta: { nav: { label: 'C', order: 1, show: 'all' } } }]

    expect(labels(navItems(fake, loggedOut))).toEqual(['C'])
    expect(labels(navItems(fake, user))).toEqual(['C'])
    expect(labels(navItems(fake, admin))).toEqual(['C'])
  })
})

describe('adminNavItems (F-00b AC9)', () => {
  it('AC9 자식 route의 meta.adminNav를 order 순서로 메뉴로 만든다', () => {
    const adminRoute = {
      path: '/admin',
      children: [
        { path: '', name: 'admin-home' },
        {
          path: 'challenges',
          name: 'admin-challenges',
          meta: { adminNav: { label: '챌린지', order: 20 } },
        },
        {
          path: 'concepts',
          name: 'admin-concepts',
          meta: { adminNav: { label: '카드', order: 10 } },
        },
      ],
    }

    expect(adminNavItems(adminRoute)).toEqual([
      { label: '카드', to: { name: 'admin-concepts' } },
      { label: '챌린지', to: { name: 'admin-challenges' } },
    ])
  })

  it('AC9 메뉴가 붙은 자식이 없으면 빈 목록', () => {
    expect(adminNavItems({ path: '/admin', children: [{ path: '', name: 'admin-home' }] })).toEqual(
      [],
    )
    expect(adminNavItems(undefined)).toEqual([])
  })
})

describe('navGroups (F-29b AC1)', () => {
  const shape = (groups) => groups.map((g) => [g.key, labels(g.items)])

  it('WP-12b AC8 묶음 순서는 home(제목 없음)·내 코드·오늘 할 학습·함께다', () => {
    expect(NAV_GROUPS).toEqual([
      { key: 'home', label: '' },
      { key: 'code', label: '내 코드' },
      { key: 'learn', label: '오늘 할 학습' },
      { key: 'together', label: '함께' },
    ])
    expect(navGroups(routes, user).map(({ key, label }) => ({ key, label }))).toEqual(NAV_GROUPS)
  })

  it('WP-12b AC8 회원: 맨 위 대시보드 한 줄, 내 코드·오늘 할 학습·함께 순이고 아이콘 이름을 함께 돌려준다', () => {
    const groups = navGroups(routes, user)

    expect(shape(groups)).toEqual([
      ['home', ['대시보드']],
      ['code', ['분석 요청', '내 분석', '프로젝트', '샘플 체험', '면접 준비']],
      ['learn', ['오늘 복습', '복습 계획', '오답 노트', '개념 카드']],
      ['together', ['커뮤니티', '공개 분석', '피드', '팀', '함께하는 사람', '챌린지']],
    ])
    expect(groups[0].items[0]).toEqual({
      label: '대시보드',
      to: '/dashboard',
      icon: 'LayoutDashboard',
    })
    expect(groups[1].items.map((i) => i.icon)).toEqual([
      'FilePlus2',
      'FileSearch',
      'FolderGit2',
      'Compass',
      'Mic',
    ])
    expect(groups[2].items.map((i) => i.icon)).toEqual([
      'CalendarCheck',
      'RotateCcw',
      'NotebookPen',
      'BookOpen',
    ])
    expect(groups[3].items.map((i) => i.icon)).toEqual([
      'MessagesSquare',
      'LayoutGrid',
      'Rss',
      'Users',
      'UserSearch',
      'Trophy',
    ])
  })

  it('AC1 group이 없는 항목(로그인·회원가입·관리자)은 그룹에 들어가지 않는다', () => {
    const all = (auth) => navGroups(routes, auth).flatMap((g) => labels(g.items))

    expect(all(admin)).not.toContain('관리자')
    expect(all(loggedOut)).not.toContain('로그인')
    expect(shape(navGroups(routes, loggedOut))).toEqual([
      ['code', ['샘플 체험']],
      ['learn', ['개념 카드']],
      ['together', ['커뮤니티', '공개 분석', '챌린지']],
    ])
  })

  it('AC1 보이는 항목이 없는 그룹은 빠지고, 모르는 group 값도 버린다', () => {
    const fake = [
      { path: '/i', meta: { nav: { label: 'I', order: 1, show: 'admin', group: 'together' } } },
      { path: '/b', meta: { nav: { label: 'B', order: 20, show: 'user', group: 'learn' } } },
      { path: '/a', meta: { nav: { label: 'A', order: 10, show: 'user', group: 'learn' } } },
      { path: '/z', meta: { nav: { label: 'Z', order: 1, show: 'user', group: 'nope' } } },
    ]

    expect(shape(navGroups(fake, user))).toEqual([['learn', ['A', 'B']]])
    expect(shape(navGroups(fake, admin))).toEqual([
      ['learn', ['A', 'B']],
      ['together', ['I']],
    ])
  })
})
