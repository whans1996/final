// 팀 (F-20a·F-20b·T-1a, 11-26부터 A): SC-22 내 팀 목록, SC-23 팀 상세, SC-24 팀 이해도, SC-29 팀 프로젝트, SC-41 팀 현황(WP-10)
export default [
  {
    path: '/teams',
    name: 'teams',
    component: () => import('@/design/screens/team/TeamsScreen.vue'),
    meta: {
      title: '팀',
      layout: 'bare',
      requiresAuth: true,
      // UX-8 AC41: 내 프로젝트 묶음 (내 프로젝트·분석 요청 다음)
      nav: { label: '팀', order: 22, show: 'user', group: 'project', icon: 'Users' },
      // UX-16 AC19: 왼쪽 메뉴 "프로젝트" 아래 화면
      navSection: 'projects',
      sectionTabs: 'projects',
    },
  },
  {
    // 숫자가 아닌 id는 여기 걸리지 않고 not-found로 간다
    path: '/teams/:id(\\d+)',
    name: 'team-detail',
    component: () => import('@/design/screens/team/TeamScreen.vue'),
    meta: { title: '팀', layout: 'bare', requiresAuth: true, navSection: 'projects' },
  },
  {
    // WP-10 SC-41 팀 현황. ?days=7|30, ?project=팀 프로젝트 id
    path: '/teams/:id(\\d+)/status',
    name: 'team-status',
    component: () => import('@/design/screens/team/TeamStatusScreen.vue'),
    meta: {
      title: '팀 현황',
      layout: 'bare',
      requiresAuth: true,
      wide: true,
      navSection: 'projects',
    },
  },
  {
    path: '/teams/:id(\\d+)/analyses/:analysisId(\\d+)',
    name: 'team-understanding',
    component: () => import('@/views/team/TeamUnderstandingView.vue'),
    meta: { title: '팀 이해도', requiresAuth: true, wide: true, navSection: 'projects' },
  },
  {
    path: '/teams/:id(\\d+)/projects/:projectId(\\d+)',
    name: 'team-project',
    component: () => import('@/design/screens/team/TeamProjectScreen.vue'),
    meta: {
      title: '팀 프로젝트',
      layout: 'bare',
      requiresAuth: true,
      wide: true,
      navSection: 'projects',
    },
  },
]
