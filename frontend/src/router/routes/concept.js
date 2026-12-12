// 개념 카드 (A F-08 · B F-09~13). 관리자 화면(F-13)은 adminChildren에 넣으면 admin.js가 /admin 아래로 합친다
export default [
  // ── B F-09~13 ──
  {
    path: '/concepts',
    name: 'concepts',
    component: () => import('@/views/concept/ConceptListView.vue'),
    meta: {
      title: '개념 카드',
      nav: { label: '개념 카드', order: 36, show: 'all', group: 'learn', icon: 'BookOpen' },
    },
  },
  {
    // 숫자가 아닌 id는 여기 걸리지 않고 not-found로 간다 (F-10 3절)
    path: '/concepts/:id(\\d+)',
    name: 'concept-detail',
    meta: { title: '개념 카드' },
    component: () => import('@/views/concept/ConceptDetailView.vue'),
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
    meta: { title: '도움말' },
    component: () => import('@/views/help/HelpView.vue'),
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
