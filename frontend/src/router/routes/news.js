// 개발 뉴스 (A FR-1f AC76, SC-47). 회원만 본다 (GET /api/news가 내 분석 개념으로 순서를 정한다).
// 옆 메뉴 네 묶음은 그대로 두고(UX-8 AC41) 둘러보기 묶음 탭 줄(글·공개 분석·소식·챌린지·개발 뉴스)과 명령창 화면 목록에 넣는다
export default [
  {
    path: '/news',
    name: 'news',
    component: () => import('@/design/screens/explore/NewsScreen.vue'),
    meta: {
      layout: 'bare',
      title: '개발 뉴스',
      requiresAuth: true,
      nav: { label: '개발 뉴스', order: 54, show: 'user', icon: 'Newspaper' },
      navSection: 'community',
      sectionTabs: 'community',
    },
  },
]
