// 회원 프로필·설정 (공통 F-03). 헤더의 닉네임·로그아웃은 App.vue가 고정으로 붙인다
export default [
  {
    path: '/users/:id(\\d+)',
    name: 'user-profile',
    meta: { wide: true, title: '프로필' },
    component: () => import('@/views/UserProfileView.vue'),
  },
  {
    // F-04 팔로워·팔로잉 목록 (?tab=followers|followings)
    path: '/users/:id(\\d+)/follows',
    name: 'user-follows',
    meta: { wide: true, title: '팔로우' },
    component: () => import('@/views/UserFollowsView.vue'),
  },
  {
    path: '/me/settings',
    name: 'my-settings',
    component: () => import('@/views/MySettingsView.vue'),
    meta: { wide: true, title: '설정', requiresAuth: true },
  },
  {
    // WP-13b AC16 알림 전체 목록 (?filter=unread). 메뉴 없이 종 드롭다운 "모든 알림 보기"로 온다
    path: '/notifications',
    name: 'notifications',
    component: () => import('@/views/NotificationsView.vue'),
    meta: { wide: true, title: '알림', requiresAuth: true },
  },
]
