// 커뮤니티 게시판·댓글 (B F-17·F-18), 활동 피드 (B F-04), 공개 분석 쇼케이스 (B WP-13a P14), 함께하는 사람 (B WP-13b J4)
// NU-3 AC7·AC8: 회원 옆 메뉴는 "커뮤니티" 하나이고 공개 분석·피드·챌린지는 meta.navSection 'community'로 그 항목을 강조하고
// 화면 머리에 묶음 탭 줄(글·공개 분석·소식·챌린지)을 둔다. 사람 찾기는 피드의 탭(/feed?tab=people, AC11)이고 /people은 그리로 보낸다
export default [
  {
    path: '/community',
    name: 'community',
    component: () => import('@/design/screens/explore/CommunityScreen.vue'),
    meta: {
      layout: 'bare',
      title: '커뮤니티',
      // UX-8 AC41·AC44: 둘러보기 묶음 = 커뮤니티 · 공개 분석 · 소식 · 챌린지 (비회원은 소식 없음)
      nav: { label: '커뮤니티', order: 50, show: 'all', group: 'explore', icon: 'MessagesSquare' },
      navSection: 'community',
      sectionTabs: 'community',
    },
  },
  {
    // 숫자가 아닌 id는 여기 걸리지 않고 not-found로 간다
    path: '/community/:id(\\d+)',
    name: 'post-detail',
    meta: { layout: 'bare', title: '게시글', navSection: 'community' },
    component: () => import('@/design/screens/explore/PostScreen.vue'),
  },
  {
    path: '/community/write',
    name: 'post-write',
    component: () => import('@/design/screens/explore/WriteScreen.vue'),
    meta: { layout: 'bare', title: '글쓰기', requiresAuth: true, navSection: 'community' },
  },
  {
    path: '/community/:id(\\d+)/edit',
    name: 'post-edit',
    component: () => import('@/design/screens/explore/WriteScreen.vue'),
    meta: { layout: 'bare', title: '글 수정', requiresAuth: true, navSection: 'community' },
  },
  {
    // WP-13b J4 회원 검색·추천은 피드의 "사람 찾기" 탭이 됐다 (NU-3 AC10·AC11). 옛 주소는 검색어(?q=) 등 쿼리를 지켜 보낸다
    path: '/people',
    name: 'people',
    redirect: (to) => ({ path: '/feed', query: { ...to.query, tab: 'people' }, hash: to.hash }),
    meta: { title: '사람 찾기' },
  },
  {
    path: '/showcase',
    name: 'showcase',
    component: () => import('@/design/screens/explore/ShowcaseScreen.vue'),
    meta: {
      layout: 'bare',
      title: '공개 분석',
      // UX-8 AC41: 회원·비회원 모두 둘러보기 묶음 (커뮤니티 탭 줄에도 남는다)
      nav: { label: '공개 분석', order: 51, show: 'all', group: 'explore', icon: 'LayoutGrid' },
      navSection: 'community',
      sectionTabs: 'community',
    },
  },
  {
    path: '/feed',
    name: 'feed',
    component: () => import('@/design/screens/explore/FeedScreen.vue'),
    // NU-3 AC11: 탭 "팔로우 중 소식"(기본)·"사람 찾기"(?tab=people, 검색어 ?q=)
    meta: {
      layout: 'bare',
      // UX-1 (AU-1 AC58): 화면 이름은 묶음 탭과 같은 "소식"
      title: '소식',
      requiresAuth: true,
      nav: { label: '소식', order: 52, show: 'user', group: 'explore', icon: 'Rss' },
      navSection: 'community',
      sectionTabs: 'community',
      tabs: { people: '사람 찾기' },
    },
  },
]

// WP-13b A2 관리자 커뮤니티 신고 대기열 (/admin 자식, admin.js가 합친다)
export const adminChildren = [
  {
    path: 'community-reports',
    name: 'admin-community-reports',
    component: () => import('@/views/admin/AdminCommunityReportsView.vue'),
    meta: { title: '글 신고', adminNav: { label: '글 신고', order: 40, group: 'reports' } },
  },
]
