// 커뮤니티 게시판·댓글 (B F-17·F-18), 활동 피드 (B F-04), 공개 분석 쇼케이스 (B WP-13a P14), 함께하는 사람 (B WP-13b J4)
export default [
  {
    path: '/community',
    name: 'community',
    component: () => import('@/views/community/PostListView.vue'),
    meta: {
      title: '커뮤니티',
      nav: { label: '커뮤니티', order: 6, show: 'all', group: 'together', icon: 'MessagesSquare' },
    },
  },
  {
    // 숫자가 아닌 id는 여기 걸리지 않고 not-found로 간다
    path: '/community/:id(\\d+)',
    name: 'post-detail',
    meta: { title: '게시글' },
    component: () => import('@/views/community/PostDetailView.vue'),
  },
  {
    path: '/community/write',
    name: 'post-write',
    component: () => import('@/views/community/PostWriteView.vue'),
    meta: { title: '글쓰기', requiresAuth: true },
  },
  {
    path: '/community/:id(\\d+)/edit',
    name: 'post-edit',
    component: () => import('@/views/community/PostWriteView.vue'),
    meta: { title: '글 수정', requiresAuth: true },
  },
  {
    // WP-13b J4 회원 검색·추천 (?q=)
    path: '/people',
    name: 'people',
    component: () => import('@/views/community/PeopleView.vue'),
    meta: {
      title: '함께하는 사람',
      requiresAuth: true,
      nav: {
        label: '함께하는 사람',
        order: 8.5,
        show: 'user',
        group: 'together',
        icon: 'UserSearch',
      },
    },
  },
  {
    path: '/showcase',
    name: 'showcase',
    component: () => import('@/views/showcase/ShowcaseView.vue'),
    meta: {
      title: '공개 분석',
      nav: { label: '공개 분석', order: 6.5, show: 'all', group: 'together', icon: 'LayoutGrid' },
    },
  },
  {
    path: '/feed',
    name: 'feed',
    component: () => import('@/views/community/FeedView.vue'),
    meta: {
      title: '피드',
      requiresAuth: true,
      nav: { label: '피드', order: 7, show: 'user', group: 'together', icon: 'Rss' },
    },
  },
]

// WP-13b A2 관리자 커뮤니티 신고 대기열 (/admin 자식, admin.js가 합친다)
export const adminChildren = [
  {
    path: 'community-reports',
    name: 'admin-community-reports',
    component: () => import('@/views/admin/AdminCommunityReportsView.vue'),
    meta: { title: '글 신고', adminNav: { label: '글 신고', order: 40 } },
  },
]
