import { describe, expect, it } from 'vitest'
import { routes } from '@/router'
import { BOTTOM_TABS } from '@/components/shell/bottomTabs'
import { commandSections, flatItems } from '@/utils/commandItems'
import {
  activeNavPath,
  adminTabs,
  breadcrumb,
  NAV_GROUPS,
  navGroups,
  navItems,
  SECTION_TABS,
  sectionScreens,
} from '@/utils/navItems'

const loggedOut = { isLoggedIn: false, isAdmin: false }
const user = { isLoggedIn: true, isAdmin: false, user: { id: 1 } }
const admin = { isLoggedIn: true, isAdmin: true, user: { id: 2 } }

const labels = (items) => items.map((i) => i.label)

describe('navItems (F-00b AC8)', () => {
  it('AC8 비로그인은 로그인·샘플 체험·회원가입·개념 카드·커뮤니티·공개 분석·챌린지를 order 순서로 본다', () => {
    // 셸은 묶음(navGroups)으로 그린다. UX-8 AC44: 샘플 체험(15)·개념 카드(23)가 둘러보기 앞
    expect(labels(navItems(routes, loggedOut))).toEqual([
      '로그인',
      '샘플 체험',
      '회원가입',
      '개념 카드',
      '커뮤니티',
      '공개 분석',
      '챌린지',
    ])
  })

  // route당 하나(extra 쿼리 항목은 navGroups에만). /people·/review-plans·/wrong-notes는 redirect라 없다
  const MEMBER = [
    { label: '오늘', to: '/dashboard' },
    { label: '샘플 체험', to: '/samples' },
    { label: '내 프로젝트', to: '/analyses' },
    { label: '분석 요청', to: '/analyses/new' },
    { label: '팀', to: '/teams' },
    { label: '개념 카드', to: '/concepts' },
    { label: '저장소별 버전', to: '/projects' },
    { label: '오늘 복습', to: '/review' },
    { label: '면접 질문', to: '/interview' },
    { label: '커뮤니티', to: '/community' },
    { label: '공개 분석', to: '/showcase' },
    { label: '소식', to: '/feed' },
    { label: '챌린지', to: '/challenges' },
    // FR-1f AC76: 묶음 없이 둘러보기 탭 줄·명령창에만 (옆 메뉴 네 묶음은 그대로)
    { label: '개발 뉴스', to: '/news' },
  ]

  it('AC8 로그인하면 회원 화면의 meta.nav가 order 순서로 보인다 (UX-8 AC41 순서)', () => {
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

describe('navGroups (F-29b AC1, UX-8 AC41)', () => {
  const shape = (groups) => groups.map((g) => [g.key, labels(g.items)])

  it('AC41 묶음 순서는 home(제목 없음)·내 프로젝트·복습·면접 준비·둘러보기다', () => {
    expect(NAV_GROUPS).toEqual([
      { key: 'home', label: '' },
      { key: 'project', label: '내 프로젝트' },
      { key: 'review', label: '복습' },
      { key: 'interview', label: '면접 준비' },
      { key: 'explore', label: '둘러보기' },
    ])
    expect(navGroups(routes, user).map(({ key, label }) => ({ key, label }))).toEqual(NAV_GROUPS)
  })

  it('AC41 회원 옆 메뉴: 대시보드 / 내 프로젝트·분석 요청·팀·개념 카드 / 오늘 복습·오답 노트 / 면접 질문·포트폴리오·자소서 / 커뮤니티·공개 분석·소식·챌린지', () => {
    const groups = navGroups(routes, user)

    expect(shape(groups)).toEqual([
      ['home', ['오늘']],
      ['project', ['내 프로젝트', '분석 요청', '팀', '개념 카드']],
      ['review', ['오늘 복습', '오답 노트']],
      ['interview', ['면접 질문', '포트폴리오·자소서']],
      ['explore', ['커뮤니티', '공개 분석', '소식', '챌린지']],
    ])
    expect(groups.flatMap((g) => g.items.map((i) => [i.to, i.icon]))).toEqual([
      ['/dashboard', 'LayoutDashboard'],
      ['/analyses', 'FolderGit2'],
      ['/analyses/new', 'FilePlus2'],
      ['/teams', 'Users'],
      ['/concepts', 'BookOpen'],
      ['/review', 'RotateCcw'],
      ['/review?tab=wrong', 'NotebookPen'],
      ['/interview', 'Mic'],
      ['/interview?tab=cover-letter', 'FileText'],
      ['/community', 'MessagesSquare'],
      ['/showcase', 'LayoutGrid'],
      ['/feed', 'Rss'],
      ['/challenges', 'Trophy'],
    ])
  })

  it('AC41 관리자도 같은 네 묶음이고 관리자는 묶음 밖(계정 자리·드로어)에 남는다', () => {
    expect(navGroups(routes, admin).flatMap((g) => labels(g.items))).toEqual(
      navGroups(routes, user).flatMap((g) => labels(g.items)),
    )
    expect(navItems(routes, admin).at(-1)).toEqual({ label: '관리자', to: '/admin' })
  })

  it('AC44 비회원 윗메뉴: 샘플 체험·개념 카드(제목 없음) · 둘러보기(커뮤니티·공개 분석·챌린지), 로그인·회원가입은 묶음 밖', () => {
    const all = (auth) => navGroups(routes, auth).flatMap((g) => labels(g.items))

    expect(all(admin)).not.toContain('관리자')
    expect(all(loggedOut)).not.toContain('로그인')
    expect(shape(navGroups(routes, loggedOut))).toEqual([
      ['home', ['샘플 체험', '개념 카드']],
      ['explore', ['커뮤니티', '공개 분석', '챌린지']],
    ])
  })

  it('NU-3 AC7 guestGroup은 비회원 윗메뉴에만 넣고 회원 옆 메뉴에는 넣지 않는다', () => {
    const fake = [
      { path: '/s', meta: { nav: { label: 'S', order: 1, show: 'all', guestGroup: 'home' } } },
      { path: '/c', meta: { nav: { label: 'C', order: 2, show: 'all', group: 'review' } } },
    ]

    expect(shape(navGroups(fake, loggedOut))).toEqual([
      ['home', ['S']],
      ['review', ['C']],
    ])
    expect(shape(navGroups(fake, user))).toEqual([['review', ['C']]])
  })

  it('AC41 extra 항목은 같은 route의 쿼리 주소이고 show·group을 물려받는다', () => {
    const fake = [
      {
        path: '/r',
        meta: {
          nav: {
            label: 'R',
            order: 1,
            show: 'user',
            group: 'review',
            icon: 'RotateCcw',
            extra: [{ label: 'W', order: 2, query: { tab: 'w' } }],
          },
        },
      },
    ]

    expect(navGroups(fake, user)[0].items).toEqual([
      { label: 'R', to: '/r', icon: 'RotateCcw' },
      { label: 'W', to: '/r?tab=w', icon: 'RotateCcw' },
    ])
    expect(navGroups(fake, loggedOut)).toEqual([])
    expect(navItems(fake, user)).toEqual([{ label: 'R', to: '/r' }])
  })

  it('AC1 보이는 항목이 없는 그룹은 빠지고, 모르는 group 값도 버린다', () => {
    const fake = [
      { path: '/i', meta: { nav: { label: 'I', order: 1, show: 'admin', group: 'explore' } } },
      { path: '/b', meta: { nav: { label: 'B', order: 20, show: 'user', group: 'review' } } },
      { path: '/a', meta: { nav: { label: 'A', order: 10, show: 'user', group: 'review' } } },
      { path: '/z', meta: { nav: { label: 'Z', order: 1, show: 'user', group: 'nope' } } },
    ]

    expect(shape(navGroups(fake, user))).toEqual([['review', ['A', 'B']]])
    expect(shape(navGroups(fake, admin))).toEqual([
      ['review', ['A', 'B']],
      ['explore', ['I']],
    ])
  })
})

// UX-8 AC42: 바꾸기 전(NU-3) meta.nav 항목이 하나도 없어지지 않는다 — 메뉴·탭 줄·명령창 어딘가에 같은 주소로 남는다
describe('메뉴 항목 보존 (UX-8 AC42)', () => {
  // 12-20 develop의 meta.nav 주소 전부 (회원·비회원·관리자)
  const BEFORE = [
    '/dashboard',
    '/teams',
    '/community',
    '/showcase',
    '/feed',
    '/challenges',
    '/analyses/new',
    '/analyses',
    '/projects',
    '/review',
    '/samples',
    '/concepts',
    '/interview',
    '/login',
    '/signup',
    '/admin',
  ]

  it('AC42 바꾸기 전 meta.nav 주소 ⊆ 바꾼 뒤 메뉴·탭 줄·명령창·계정 자리 항목', () => {
    const reachable = new Set()
    for (const auth of [loggedOut, user, admin]) {
      navGroups(routes, auth).forEach((g) => g.items.forEach((i) => reachable.add(i.to)))
      flatItems(commandSections(routes, auth, '')).forEach((i) => reachable.add(i.to))
      // 묶음 밖 항목(로그인·회원가입·관리자)은 셸 계정 자리에 나온다
      navItems(routes, auth).forEach((i) => reachable.add(i.to))
    }
    Object.values(SECTION_TABS).forEach((s) => s.items.forEach((i) => reachable.add(i.to)))
    BOTTOM_TABS.forEach((t) => reachable.add(t.to))

    expect(BEFORE.filter((to) => !reachable.has(to))).toEqual([])
    // 회원 옆 메뉴만 봐도 저장소별 버전·샘플을 뺀 회원 화면은 모두 있다
    const memberMenu = navGroups(routes, user).flatMap((g) => g.items.map((i) => i.to))
    expect(
      BEFORE.filter(
        (to) => !['/login', '/signup', '/admin', '/projects', '/samples'].includes(to),
      ).filter((to) => !memberMenu.includes(to)),
    ).toEqual([])
  })
})

describe('activeNavPath (NU-3 AC8, UX-8 AC41)', () => {
  const items = navGroups(routes, user).flatMap((g) => g.items)
  const sectionOf = (path) => routes.find((r) => r.path === path)?.meta?.navSection

  it('AC8 메뉴에 경로가 있으면 그 항목, 없으면 meta.navSection의 대표 항목을 강조한다', () => {
    expect(activeNavPath('/analyses/new', items, sectionOf('/analyses/new'))).toBe('/analyses/new')
    expect(activeNavPath('/analyses/12', items, 'projects')).toBe('/analyses')
    expect(activeNavPath('/projects', items, sectionOf('/projects'))).toBe('/analyses')
    expect(activeNavPath('/projects/3', items, 'projects')).toBe('/analyses')
    expect(activeNavPath('/samples', items, sectionOf('/samples'))).toBe('/analyses')
    expect(activeNavPath('/showcase', items, sectionOf('/showcase'))).toBe('/showcase')
    expect(activeNavPath('/feed', items, sectionOf('/feed'))).toBe('/feed')
    expect(activeNavPath('/challenges/4', items, 'community')).toBe('/challenges')
    expect(activeNavPath('/community/7', items, 'community')).toBe('/community')
    expect(activeNavPath('/projects/3/interview', items, 'interview')).toBe('/interview')
  })

  it('AC41 쿼리 항목은 주소의 tab이 같을 때만 지금 위치이고, 그때 같은 경로의 쿼리 없는 항목은 아니다', () => {
    expect(activeNavPath('/review', items, 'review', { tab: 'wrong' })).toBe('/review?tab=wrong')
    expect(activeNavPath('/review', items, 'review', {})).toBe('/review')
    expect(activeNavPath('/review', items, 'review', { tab: 'plans' })).toBe('/review')
    expect(activeNavPath('/interview', items, undefined, { tab: 'cover-letter' })).toBe(
      '/interview?tab=cover-letter',
    )
    expect(activeNavPath('/interview', items, undefined, { tab: 'pitch' })).toBe('/interview')
    // 프로젝트별 면접 준비의 자소서 탭도 포트폴리오·자소서 (section 대표 경로 /interview)
    expect(
      activeNavPath('/projects/3/interview', items, 'interview', { tab: 'cover-letter' }),
    ).toBe('/interview?tab=cover-letter')
    // 쿼리 없이 부르면(예전 호출) 쿼리 항목은 고르지 않는다
    expect(activeNavPath('/review', items, 'review')).toBe('/review')
  })

  it('AC8 navSection이 없거나 대표 항목이 메뉴에 없으면 경로로 고른다', () => {
    expect(activeNavPath('/concepts/3', items)).toBe('/concepts')
    expect(activeNavPath('/teams/1/status', items)).toBe('/teams')
    expect(activeNavPath('/users/2', items)).toBeNull()
    expect(activeNavPath('/challenges', [{ to: '/challenges' }], 'projects')).toBe('/challenges')
  })

  it('AC8 묶음 탭 줄: 내 프로젝트 = 전체 분석·분석 요청·저장소별 버전·팀·개념 카드·샘플(UX-16 AC19), 커뮤니티 = 글·공개 분석·소식·챌린지', () => {
    expect(SECTION_TABS.projects.items).toEqual([
      { label: '전체 분석', to: '/analyses' },
      { label: '분석 요청', to: '/analyses/new' },
      { label: '저장소별 버전', to: '/projects' },
      { label: '팀', to: '/teams' },
      { label: '개념 카드', to: '/concepts' },
      { label: '샘플', to: '/samples' },
    ])
    expect(SECTION_TABS.community.items.map((i) => [i.label, i.to])).toEqual([
      ['글', '/community'],
      ['공개 분석', '/showcase'],
      ['소식', '/feed'],
      ['챌린지', '/challenges'],
      ['개발 뉴스', '/news'],
    ])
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
        ['/news', 'community'],
      ]),
    )
    expect(withTabs).toHaveLength(11)
  })

  it('NU-3 AC7 명령창용 sectionScreens: 회원은 옆 메뉴에서 빠진 묶음 화면(샘플 체험·저장소별 버전), 비회원은 없다', () => {
    expect(labels(sectionScreens(routes, user))).toEqual([
      '샘플 체험',
      '저장소별 버전',
      '개발 뉴스',
    ])
    expect(sectionScreens(routes, loggedOut)).toEqual([])
  })
})

describe('breadcrumb (NU-3 AC13, UX-8 AC41)', () => {
  const groups = navGroups(routes, user)
  const at = (path, query = {}) => {
    const meta = routes.find((r) => r.path === path)?.meta ?? {}
    return breadcrumb({ path, query, meta }, groups).map((c) => c.label)
  }

  it('AC13 "묶음 / 화면": 챌린지는 둘러보기 / 챌린지, 저장소별 버전은 내 프로젝트 / 저장소별 버전', () => {
    expect(at('/challenges')).toEqual(['둘러보기', '챌린지'])
    expect(at('/projects')).toEqual(['내 프로젝트', '저장소별 버전'])
    expect(at('/concepts')).toEqual(['내 프로젝트', '개념 카드'])
  })

  it('AC13 묶음 이름과 화면 이름이 같으면 한 번만: 복습 / 오답 노트, 면접 준비', () => {
    expect(at('/review')).toEqual(['복습'])
    expect(at('/review', { tab: 'wrong' })).toEqual(['복습', '오답 노트'])
    expect(at('/review', { tab: 'plans' })).toEqual(['복습', '복습 계획'])
    expect(at('/review', { tab: 'nope' })).toEqual(['복습'])
    expect(at('/interview')).toEqual(['면접 준비'])
    expect(at('/analyses')).toEqual(['내 프로젝트'])
    expect(at('/feed', { tab: 'people' })).toEqual(['둘러보기', '소식', '사람 찾기'])
  })

  it('AC13 칸마다 종류(group·screen·tab)를 단다 (셸이 1280 미만에서 묶음만 숨긴다)', () => {
    const crumbs = breadcrumb(
      {
        path: '/feed',
        query: { tab: 'people' },
        meta: routes.find((r) => r.path === '/feed').meta,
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
      { kind: 'group', label: '내 프로젝트' },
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
