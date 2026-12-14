// 분석 (A F-05~07·F-19)
export default [
  {
    path: '/analyses',
    name: 'analyses',
    component: () => import('@/views/AnalysisListView.vue'),
    meta: {
      title: '내 분석',
      requiresAuth: true,
      nav: { label: '내 분석', order: 20, show: 'user', group: 'code', icon: 'FileSearch' },
    },
  },
  {
    path: '/analyses/new',
    name: 'analysis-new',
    component: () => import('@/views/AnalysisRequestView.vue'),
    meta: {
      title: '분석 요청',
      requiresAuth: true,
      nav: { label: '분석 요청', order: 10, show: 'user', group: 'code', icon: 'FilePlus2' },
    },
  },
  {
    path: '/analyses/:id(\\d+)',
    name: 'analysis-detail',
    component: () => import('@/views/AnalysisDetailView.vue'),
    // 비회원도 공개 분석을 본다 (WP-1 AC6). 볼 수 없으면 화면이 404 안내와 로그인 버튼을 보인다
    meta: { title: '분석 결과', wide: true },
  },
  {
    // 비회원 샘플 체험 (WP-4 AC16·AC17). 샘플을 고르면 /analyses/{id}?sample=1 (설명 → 개념 카드 → 퀴즈 띠)
    path: '/samples',
    name: 'samples',
    component: () => import('@/views/SampleListView.vue'),
    meta: {
      title: '샘플 체험',
      nav: { label: '샘플 체험', order: 30, show: 'all', group: 'code', icon: 'Compass' },
    },
  },
  {
    // 비밀 링크 열기 (WP-1 AC19). 비회원·회원 모두. 링크 {origin}/shared#{토큰}의 조각에서 토큰을 읽는다
    path: '/shared',
    name: 'shared-link',
    meta: { title: '공유된 분석' },
    component: () => import('@/views/SharedLinkView.vue'),
  },
  {
    // SC-08 퀴즈 풀이 (F-14)
    path: '/analyses/:id(\\d+)/quiz',
    name: 'analysis-quiz',
    component: () => import('@/views/QuizView.vue'),
    meta: { title: '퀴즈', requiresAuth: true },
  },
  {
    // SC-27 오답 노트 (L-1b)
    path: '/wrong-notes',
    name: 'wrong-notes',
    component: () => import('@/views/WrongNoteView.vue'),
    meta: {
      title: '오답 노트',
      requiresAuth: true,
      nav: { label: '오답 노트', order: 35, show: 'user', group: 'learn', icon: 'NotebookPen' },
    },
  },
]

// ── A WP-6 F4 관리자 설명 신고·수준 지표 (/admin 자식) ──
export const adminChildren = [
  {
    path: 'explanation-reports',
    name: 'admin-explanation-reports',
    component: () => import('@/views/admin/AdminExplanationReportsView.vue'),
    meta: { title: '설명 신고·수준 지표', adminNav: { label: '설명 신고·수준 지표', order: 30 } },
  },
  // UC-2 R1 퀴즈 문항 신고 처리
  {
    path: 'quiz-reports',
    name: 'admin-quiz-reports',
    component: () => import('@/views/admin/AdminQuizReportsView.vue'),
    meta: { title: '퀴즈 신고', adminNav: { label: '퀴즈 신고', order: 35 } },
  },
]
