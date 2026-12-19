import { describe, expect, it } from 'vitest'
import { routes } from '@/router'
import {
  activeNavPath,
  adminNavItems,
  adminTabs,
  breadcrumb,
  NAV_GROUPS,
  navGroups,
  navItems,
  SECTION_TABS,
  sectionScreens,
} from '@/utils/navItems'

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

  // NU-3 AC7: 옆 메뉴에서 빠진 화면도 meta.nav(명령창·탭 제목용)는 남는다. /people·/review-plans·/wrong-notes는 redirect라 없다
  const MEMBER = [
    { label: '대시보드', to: '/dashboard' },
    { label: '팀', to: '/teams' },
    { label: '커뮤니티', to: '/community' },
    { label: '공개 분석', to: '/showcase' }, // WP-13a 쇼케이스
    { label: '소식', to: '/feed' },
    { label: '챌린지', to: '/challenges' },
    { label: '분석 요청', to: '/analyses/new' },
    { label: '내 프로젝트', to: '/analyses' },
    { label: '저장소별 버전', to: '/projects' },
    { label: '복습', to: '/review' },
    { label: '샘플 체험', to: '/samples' },
    { label: '개념 카드', to: '/concepts' },
    { label: '면접 준비', to: '/interview' },
  ]

  it('AC8 로그인하면 대시보드(F-16 AC9)·팀·커뮤니티·공개 분석·피드·챌린지·분석 요청·내 프로젝트·프로젝트·복습·샘플 체험·개념 카드·면접 준비의 meta.nav가 보인다', () => {
    expect(navItems(routes, user)).toEqual(MEMBER)
  })

  it('AC8 ADMIN은 여기에 관리자가 더해진다', () => {
    expect(navItems(routes, admin)).toEqual([...MEMBER, { label: '관리자', to: '/admin' }])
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

  it('WP-12b AC8·NU-3 AC7 묶음 순서는 home(제목 없음)·내 코드·학습·함께다', () => {
    expect(NAV_GROUPS).toEqual([
      { key: 'home', label: '' },
      { key: 'code', label: '내 코드' },
      { key: 'learn', label: '학습' },
      { key: 'together', label: '함께' },
    ])
    expect(navGroups(routes, user).map(({ key, label }) => ({ key, label }))).toEqual(NAV_GROUPS)
  })

  it('NU-3 AC7 회원 옆 메뉴는 7개: 대시보드 / 내 코드: 내 프로젝트·면접 준비 / 학습: 복습·개념 카드 / 함께: 팀·커뮤니티', () => {
    const groups = navGroups(routes, user)

    expect(shape(groups)).toEqual([
      ['home', ['대시보드']],
      ['code', ['내 프로젝트', '면접 준비']],
      ['learn', ['복습', '개념 카드']],
      ['together', ['팀', '커뮤니티']],
    ])
    expect(groups.flatMap((g) => g.items)).toHaveLength(7)
    expect(groups.flatMap((g) => g.items.map((i) => [i.to, i.icon]))).toEqual([
      ['/dashboard', 'LayoutDashboard'],
      ['/analyses', 'FolderGit2'],
      ['/interview', 'Mic'],
      ['/review', 'RotateCcw'],
      ['/concepts', 'BookOpen'],
      ['/teams', 'Users'],
      ['/community', 'MessagesSquare'],
    ])
  })

  it('NU-3 AC7 관리자도 같은 7개이고 관리자는 묶음 밖(계정 자리·드로어)에 남는다', () => {
    expect(navGroups(routes, admin).flatMap((g) => labels(g.items))).toEqual([
      '대시보드',
      '내 프로젝트',
      '면접 준비',
      '복습',
      '개념 카드',
      '팀',
      '커뮤니티',
    ])
    expect(navItems(routes, admin).at(-1)).toEqual({ label: '관리자', to: '/admin' })
  })

  it('AC1 group이 없는 항목(로그인·회원가입·관리자)은 그룹에 들어가지 않는다', () => {
    const all = (auth) => navGroups(routes, auth).flatMap((g) => labels(g.items))

    expect(all(admin)).not.toContain('관리자')
    expect(all(loggedOut)).not.toContain('로그인')
    // NU-3 AC7: 비회원 윗메뉴(샘플 체험·개념 카드·커뮤니티·공개 분석·챌린지)는 그대로다 (guestGroup)
    expect(shape(navGroups(routes, loggedOut))).toEqual([
      ['code', ['샘플 체험']],
      ['learn', ['개념 카드']],
      ['together', ['커뮤니티', '공개 분석', '챌린지']],
    ])
  })

  it('NU-3 AC7 guestGroup은 비회원 윗메뉴에만 넣고 회원 옆 메뉴에는 넣지 않는다', () => {
    const fake = [
      { path: '/s', meta: { nav: { label: 'S', order: 1, show: 'all', guestGroup: 'code' } } },
      { path: '/c', meta: { nav: { label: 'C', order: 2, show: 'all', group: 'learn' } } },
    ]

    expect(shape(navGroups(fake, loggedOut))).toEqual([
      ['code', ['S']],
      ['learn', ['C']],
    ])
    expect(shape(navGroups(fake, user))).toEqual([['learn', ['C']]])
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

describe('activeNavPath (NU-3 AC8)', () => {
  const items = navGroups(routes, user).flatMap((g) => g.items)
  const sectionOf = (path) => routes.find((r) => r.path === path)?.meta?.navSection

  it('AC8 옆 메뉴에서 빠진 화면은 meta.navSection의 대표 항목(내 프로젝트·커뮤니티)을 강조한다', () => {
    expect(activeNavPath('/analyses/new', items, sectionOf('/analyses/new'))).toBe('/analyses')
    expect(activeNavPath('/projects', items, sectionOf('/projects'))).toBe('/analyses')
    expect(activeNavPath('/projects/3', items, 'projects')).toBe('/analyses')
    expect(activeNavPath('/samples', items, sectionOf('/samples'))).toBe('/analyses')
    expect(activeNavPath('/showcase', items, sectionOf('/showcase'))).toBe('/community')
    expect(activeNavPath('/feed', items, sectionOf('/feed'))).toBe('/community')
    expect(activeNavPath('/challenges', items, sectionOf('/challenges'))).toBe('/community')
    expect(activeNavPath('/challenges/4', items, 'community')).toBe('/community')
    expect(activeNavPath('/projects/3/interview', items, 'interview')).toBe('/interview')
  })

  it('AC8 navSection이 없거나 대표 항목이 메뉴에 없으면 지금처럼 경로로 고른다', () => {
    expect(activeNavPath('/concepts/3', items)).toBe('/concepts')
    expect(activeNavPath('/teams/1/status', items)).toBe('/teams')
    expect(activeNavPath('/users/2', items)).toBeNull()
    // 비회원 윗메뉴에는 /challenges가 그대로 있으므로 셸은 section을 넘기지 않는다. 대표가 없는 목록이면 경로로
    expect(activeNavPath('/challenges', [{ to: '/challenges' }], 'projects')).toBe('/challenges')
  })

  it('AC8 묶음 탭 줄: 내 프로젝트 = 전체 분석·저장소별 버전·샘플(AU-1 AC58), 커뮤니티 = 글·공개 분석·소식·챌린지', () => {
    expect(SECTION_TABS.projects.items).toEqual([
      { label: '전체 분석', to: '/analyses' },
      { label: '저장소별 버전', to: '/projects' },
      { label: '샘플', to: '/samples' },
    ])
    expect(SECTION_TABS.community.items.map((i) => [i.label, i.to])).toEqual([
      ['글', '/community'],
      ['공개 분석', '/showcase'],
      ['소식', '/feed'],
      ['챌린지', '/challenges'],
    ])
    // 탭 줄을 그리는 화면 (분석 요청은 탭이 아니지만 줄을 보인다)
    const withTabs = routes
      .filter((r) => r.meta?.sectionTabs)
      .map((r) => [r.path, r.meta.sectionTabs])
    expect(withTabs).toEqual(
      expect.arrayContaining([
        ['/analyses', 'projects'],
        ['/analyses/new', 'projects'],
        ['/projects', 'projects'],
        ['/samples', 'projects'],
        ['/community', 'community'],
        ['/showcase', 'community'],
        ['/feed', 'community'],
        ['/challenges', 'community'],
      ]),
    )
    expect(withTabs).toHaveLength(8)
  })

  it('NU-3 AC7 명령창용 sectionScreens: 회원은 옆 메뉴에서 빠진 묶음 화면을, 비회원은 없다', () => {
    expect(labels(sectionScreens(routes, user))).toEqual([
      '공개 분석',
      '소식',
      '챌린지',
      '분석 요청',
      '저장소별 버전',
      '샘플 체험',
    ])
    expect(sectionScreens(routes, loggedOut)).toEqual([])
  })
})

describe('breadcrumb (NU-3 AC13)', () => {
  const groups = navGroups(routes, user)
  const at = (path, query = {}) => {
    const meta = routes.find((r) => r.path === path)?.meta ?? {}
    return breadcrumb({ path, query, meta }, groups).map((c) => c.label)
  }

  it('AC13 "묶음 / 화면": 챌린지는 함께 / 챌린지, 프로젝트는 내 코드 / 프로젝트', () => {
    expect(at('/challenges')).toEqual(['함께', '챌린지'])
    expect(at('/projects')).toEqual(['내 코드', '저장소별 버전'])
    expect(at('/concepts')).toEqual(['학습', '개념 카드'])
  })

  it('AC13 탭 쿼리가 있으면 탭 이름이 붙는다: 학습 / 복습 / 오답 노트(AU-1 AC40), 함께 / 피드 / 사람 찾기', () => {
    expect(at('/review')).toEqual(['학습', '복습'])
    expect(at('/review', { tab: 'wrong' })).toEqual(['학습', '복습', '오답 노트'])
    expect(at('/review', { tab: 'plans' })).toEqual(['학습', '복습', '복습 계획'])
    expect(at('/review', { tab: 'nope' })).toEqual(['학습', '복습'])
    expect(at('/feed', { tab: 'people' })).toEqual(['함께', '소식', '사람 찾기'])
  })

  it('AC13 칸마다 종류(group·screen·tab)를 단다 (셸이 1280 미만에서 묶음만 숨긴다)', () => {
    const crumbs = breadcrumb(
      {
        path: '/review',
        query: { tab: 'wrong' },
        meta: routes.find((r) => r.path === '/review').meta,
      },
      groups,
    )
    expect(crumbs.map((c) => c.kind)).toEqual(['group', 'screen', 'tab'])
  })

  it('AC13 제목 없는 home 묶음(대시보드)과 메뉴 밖 화면은 화면 이름만', () => {
    expect(at('/dashboard')).toEqual(['대시보드'])
    expect(
      breadcrumb({ path: '/me/settings', query: {}, meta: { title: '설정' } }, groups),
    ).toEqual([{ kind: 'screen', label: '설정' }])
  })

  it('AC13 meta.title이 없으면 메뉴 이름을 쓴다', () => {
    expect(breadcrumb({ path: '/teams', query: {}, meta: {} }, groups)).toEqual([
      { kind: 'group', label: '함께' },
      { kind: 'screen', label: '팀' },
    ])
  })
})

describe('adminTabs (UX-4, AU-1 AC55)', () => {
  it('UX-4 adminNav를 order 순서로 탭으로 만들고 group이 같은 항목은 첫 항목으로 가는 탭 하나로 묶는다', () => {
    const adminRoute = {
      path: '/admin',
      children: [
        { path: '', name: 'admin-home' },
        {
          path: 'quiz-reports',
          name: 'admin-quiz-reports',
          meta: { adminNav: { label: '퀴즈 신고', order: 35, group: 'reports' } },
        },
        {
          path: 'explanation-reports',
          name: 'admin-explanation-reports',
          meta: { adminNav: { label: '설명 신고', order: 30, group: 'reports' } },
        },
        {
          path: 'concepts',
          name: 'admin-concepts',
          meta: { adminNav: { label: '카드', order: 10 } },
        },
      ],
    }

    expect(adminTabs(adminRoute)).toEqual([
      { label: '카드', to: { name: 'admin-concepts' }, paths: ['concepts'] },
      {
        label: '신고 처리',
        to: { name: 'admin-explanation-reports' },
        paths: ['explanation-reports', 'quiz-reports'],
      },
    ])
    expect(adminTabs(undefined)).toEqual([])
  })
})
