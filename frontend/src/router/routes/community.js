// 커뮤니티 게시판·댓글 (B F-17·F-18), 활동 피드 (B F-04), 공개 분석 쇼케이스 (B WP-13a P14)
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
