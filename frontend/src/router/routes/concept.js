// 개념 카드 (A F-08 · B F-09~13). 관리자 화면(F-13)은 adminChildren에 넣으면 admin.js가 /admin 아래로 합친다
export default [
  // ── B F-09~13 ──
  {
    path: '/concepts',
    name: 'concepts',
    component: () => import('@/design/screens/explore/CardsScreen.vue'),
    meta: {
      layout: 'bare',
      title: '개념 카드',
      // UX-8 AC41·AC44: 회원은 내 프로젝트 묶음 끝, 비회원은 윗메뉴 샘플 체험 다음
      nav: {
        label: '개념 카드',
        order: 23,
        show: 'all',
        group: 'project',
        guestGroup: 'home',
        icon: 'BookOpen',
      },
      navSection: 'projects',
      sectionTabs: 'projects',
    },
  },
  {
    // 숫자가 아닌 id는 여기 걸리지 않고 not-found로 간다 (F-10 3절)
    path: '/concepts/:id(\\d+)',
    name: 'concept-detail',
    meta: { layout: 'bare', title: '개념 카드', navSection: 'projects' },
    component: () => import('@/design/screens/explore/CardDetailScreen.vue'),
  },
  {
    // UX-7 AC75 트랙 화면 (순서대로 읽는 카드 묶음). 공개, 메뉴에 없고 개념 카드 목록 위 트랙 줄에서 연결
    path: '/concepts/tracks/:key',
    name: 'concept-track',
    meta: { title: '개념 카드 트랙' },
    component: () => import('@/views/concept/ConceptTrackView.vue'),
  },
  {
    // 카드가 참고한 공식 문서와 라이선스 (#291, 09 DS-01 규칙 ⑥). 메뉴에 없고 랜딩 푸터·카드 출처 절에서 연결
    path: '/licenses',
    name: 'licenses',
    meta: { title: '참고 문서와 라이선스' },
    component: () => import('@/views/concept/LicensesView.vue'),
  },
  {
    // 도움말·문의 (WP-12b AC19~AC21, SC-35). 공개, 메뉴에 없고 닉네임 메뉴·더보기 드로어·랜딩 푸터·명령창에서 연결
    path: '/help',
    name: 'help',
    meta: { layout: 'bare', title: '도움말' },
    component: () => import('@/design/screens/me/HelpScreen.vue'),
  },
  // UX-7 AC79 도움말 문서 세 편. 공개, 메뉴에 없고 도움말 첫 화면 "처음이라면"에서 연결
  {
    path: '/help/start',
    name: 'help-start',
    meta: { layout: 'bare', title: '처음 시작하기' },
    component: () => import('@/design/screens/me/HelpScreen.vue'),
  },
  {
    path: '/help/map',
    name: 'help-map',
    meta: { layout: 'bare', title: '코드 지도 읽는 법' },
    component: () => import('@/design/screens/me/HelpScreen.vue'),
  },
  {
    path: '/help/glossary',
    name: 'help-glossary',
    meta: { layout: 'bare', title: '용어 사전' },
    component: () => import('@/design/screens/me/HelpScreen.vue'),
  },
]

// ── B F-13 관리자 카드 관리 (/admin 자식) ──
export const adminChildren = [
  {
    path: 'concepts',
    name: 'admin-concepts',
    component: () => import('@/views/admin/concept/AdminConceptListView.vue'),
    meta: { title: '개념 카드 관리', adminNav: { label: '개념 카드', order: 10 } },
  },
  {
    path: 'concepts/new',
    name: 'admin-concept-new',
    meta: { title: '개념 카드 만들기' },
    component: () => import('@/views/admin/concept/AdminConceptEditView.vue'),
  },
  {
    path: 'concepts/:id(\\d+)/edit',
    name: 'admin-concept-edit',
    meta: { title: '개념 카드 수정' },
    component: () => import('@/views/admin/concept/AdminConceptEditView.vue'),
  },
]
