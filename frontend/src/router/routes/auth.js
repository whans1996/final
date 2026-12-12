// 로그인·회원가입 (공통 F-01·F-02). meta.nav 규칙은 utils/navItems.js
export default [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '로그인', guestOnly: true, nav: { label: '로그인', order: 10, show: 'guest' } },
  },
  {
    path: '/signup',
    name: 'signup',
    component: () => import('@/views/SignupView.vue'),
    meta: {
      title: '회원가입',
      guestOnly: true,
      nav: { label: '회원가입', order: 20, show: 'guest' },
    },
  },
  {
    // 이용 안내·개인정보 처리 방침 (WP-3 AC9). 공개, 메뉴에 없고 가입 화면·분석 요청 고지에서 연결 (랜딩 푸터 링크는 B, WP-3 spec 5.2)
    path: '/terms',
    name: 'terms',
    meta: { title: '이용 안내' },
    component: () => import('@/views/TermsView.vue'),
  },
]
