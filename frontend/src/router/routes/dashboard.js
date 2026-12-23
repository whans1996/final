// 대시보드 (A F-16)
export default [
  {
    // SC-04 대시보드: 오늘 복습·맞춤 추천·최근 분석. 로그인·가입 후 기본 이동 화면 (redirectTarget)
    path: '/dashboard',
    name: 'dashboard',
    component: () => import('@/views/dashboard/DashboardView.vue'),
    meta: {
      title: '대시보드',
      requiresAuth: true,
      wide: true,
      nav: {
        label: '내 길',
        order: 1,
        show: 'user',
        group: 'home',
        icon: 'Way',
      },
      // UX-18: 내 길 묶음의 첫 화면이라 헤더 아래 탭 줄을 두지 않는다 (화면 안에 링크가 있다)
      ownTabs: true,
    },
  },
  {
    // FR-1b AC18·AC19 가입 직후 3질문 (목표 직무·내 프로젝트·코드 3줄 자가 진단). 셸 없는 한 화면 (FR-1-ui 5.2절)
    path: '/welcome',
    name: 'welcome',
    component: () => import('@/views/onboarding/WelcomeView.vue'),
    meta: { title: '시작하기', requiresAuth: true, layout: 'bare' },
  },
  {
    // FR-1b AC15~AC17 비회원 샘플 흐름 체험 (공개 샘플의 흐름 단원 하나를 4단계로, 저장 없음)
    path: '/try',
    name: 'trial',
    component: () => import('@/views/onboarding/TrialView.vue'),
    meta: { title: '샘플 흐름 따라가 보기' },
  },
]
