// 학습 챌린지 (A F-24·F-25). 관리자 화면(F-24)은 adminChildren에 넣으면 admin.js가 /admin 아래로 합친다
// ── A F-25 회원 챌린지 목록·상세 (SC-12·13). 둘 다 공개, 참여는 화면 안에서 로그인으로 보낸다 ──
export default [
  {
    path: '/challenges',
    name: 'challenge-list',
    component: () => import('@/views/challenge/ChallengeListView.vue'),
    meta: {
      title: '챌린지',
      // 비회원 윗메뉴에만 (NU-3 AC7). 회원은 커뮤니티 탭 줄의 "챌린지"로 온다
      nav: { label: '챌린지', order: 9, show: 'all', guestGroup: 'together', icon: 'Trophy' },
      navSection: 'community',
      sectionTabs: 'community',
    },
  },
  {
    path: '/challenges/:id(\\d+)',
    name: 'challenge-detail',
    meta: { title: '챌린지', navSection: 'community' },
    component: () => import('@/views/challenge/ChallengeDetailView.vue'),
  },
]

// ── A F-24 관리자 챌린지 관리 (/admin 자식) ──
export const adminChildren = [
  {
    path: 'challenges',
    name: 'admin-challenges',
    component: () => import('@/views/admin/challenge/AdminChallengeListView.vue'),
    meta: { title: '챌린지 관리', adminNav: { label: '챌린지', order: 20 } },
  },
  {
    path: 'challenges/new',
    name: 'admin-challenge-new',
    meta: { title: '챌린지 만들기' },
    component: () => import('@/views/admin/challenge/AdminChallengeEditView.vue'),
  },
  {
    path: 'challenges/:id(\\d+)/edit',
    name: 'admin-challenge-edit',
    meta: { title: '챌린지 수정' },
    component: () => import('@/views/admin/challenge/AdminChallengeEditView.vue'),
  },
]
