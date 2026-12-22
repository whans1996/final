// 분석 (A F-05~07·F-19)
// NU-3 AC7·AC8: 옆 메뉴는 "내 프로젝트"(/analyses) 하나이고, 분석 요청·프로젝트·샘플은 meta.navSection 'projects'로 그 항목을 강조하고
// 화면 머리에 묶음 탭 줄(meta.sectionTabs 'projects': 분석 기록·프로젝트·샘플)을 둔다. 오답 노트 행은 routes/reviewplan.js로 옮겼다
import { legacyRoomTarget, roomLink } from '@/utils/codeLink'

export default [
  {
    path: '/analyses',
    name: 'analyses',
    component: () => import('@/design/screens/ProjectsScreen.vue'),
    meta: {
      layout: 'bare',
      title: '내 프로젝트',
      requiresAuth: true,
      // UX-8 AC41: 내 프로젝트 묶음 = 내 프로젝트 · 분석 요청 · 팀 · 개념 카드
      nav: { label: '내 프로젝트', order: 20, show: 'user', group: 'project', icon: 'FolderGit2' },
      navSection: 'projects',
      sectionTabs: 'projects',
    },
  },
  {
    path: '/analyses/new',
    name: 'analysis-new',
    component: () => import('@/design/screens/AnalyzeScreen.vue'),
    meta: {
      layout: 'bare',
      title: '분석 요청',
      requiresAuth: true,
      // UX-8 AC41: 옆 메뉴 내 프로젝트 묶음으로 돌아왔다 (NU-3 AC7에서는 명령창에만 있었다)
      nav: { label: '분석 요청', order: 21, show: 'user', group: 'project', icon: 'FilePlus2' },
      navSection: 'projects',
      sectionTabs: 'projects',
    },
  },
  {
    // 한눈에 (UX-16 시안 12-23 Overview). 분석 중이면 같은 주소가 진행 화면(A-Run)을 보인다.
    // 비회원도 공개 분석을 본다 (WP-1 AC6)
    path: '/analyses/:id(\\d+)',
    name: 'analysis-overview',
    component: () => import('@/design/screens/OverviewScreen.vue'),
    // 옛 주소(?tab=…·?flow=·?ask=1·?glance=1·?view=classic)는 새 방 주소로 바꿔 보낸다 (AC3)
    beforeEnter: (to) => legacyRoomTarget(to.params.id, to.query) ?? true,
    meta: { layout: 'bare', title: '분석 결과', room: 'OVERVIEW', navSection: 'projects' },
  },
  // 지도와 배우기 (UX-16 시안 12-23 Main): 지도 → 따라 읽기 → 확인 → 내 말로 → 면접이 한 화면이다
  {
    path: '/analyses/:id(\\d+)/map',
    name: 'analysis-map',
    component: () => import('@/design/screens/MapRoute.vue'),
    meta: { layout: 'bare', title: '코드 지도', room: 'MAP', navSection: 'projects' },
  },
  {
    path: '/analyses/:id(\\d+)/learn',
    name: 'analysis-learn',
    component: () => import('@/design/screens/MainScreen.vue'),
    // 새 화면의 퀴즈는 따로 있다. 다음 할 일 링크(?tab=quiz)를 그리로 보낸다
    // 퀴즈는 따로 있는 화면이다. 나머지 주소 값(sample 등)은 그대로 넘긴다
    beforeEnter: (to) => {
      if (to.query.tab !== 'quiz') return true
      const query = { ...to.query }
      delete query.tab
      return { path: `/analyses/${to.params.id}/quiz`, query }
    },
    meta: { layout: 'bare', title: '배우기', room: 'LEARN', navSection: 'projects' },
  },
  {
    path: '/analyses/:id(\\d+)/learn/:unitId(\\d+)',
    name: 'analysis-learn-unit',
    component: () => import('@/design/screens/MainScreen.vue'),
    meta: { layout: 'bare', title: '배우기', room: 'LEARN', navSection: 'projects' },
  },
  {
    path: '/analyses/:id(\\d+)/talk',
    name: 'analysis-talk',
    component: () => import('@/design/screens/MainScreen.vue'),
    meta: { layout: 'bare', title: '말하기', room: 'TALK', navSection: 'projects' },
  },
  {
    // 예전 route 이름 'analysis-detail' (다른 묶음 파일이 아직 쓴다). 쿼리를 별칭 표대로 새 방 주소로 바꾼다.
    // 새 링크는 utils/codeLink.js의 roomLink·codeLink를 쓴다 (FR-1a AC14).
    // 경로는 한눈에 방과 같아 링크 주소(href)가 예전 그대로 깔끔하다. 주소로 들어오면 먼저 등록한 한눈에 방이 받으므로
    // 이 기록은 이름으로 이동할 때만 쓰인다 (analysisRooms.spec.js가 확인)
    path: '/analyses/:id(\\d+)',
    name: 'analysis-detail',
    meta: { title: '분석 결과' },
    // 대상에 query가 없으면 Vue Router가 원래 query를 그대로 붙이므로(옛 ?flow=가 남는다) 빈 query를 먼저 둔다
    redirect: (to) => ({
      query: {},
      ...(legacyRoomTarget(to.params.id, to.query) ?? roomLink(to.params.id)),
    }),
  },
  {
    // 비회원 샘플 체험 (WP-4 AC16·AC17). 샘플을 고르면 /analyses/{id}?sample=1 (설명 → 개념 카드 → 퀴즈 띠)
    path: '/samples',
    name: 'samples',
    component: () => import('@/design/screens/SampleScreen.vue'),
    meta: {
      layout: 'bare',
      title: '샘플 체험',
      // 비회원 윗메뉴 맨 앞에만 (NU-3 AC7, UX-8 AC44). 회원은 내 프로젝트 탭 줄의 "샘플"로 온다
      nav: { label: '샘플 체험', order: 15, show: 'all', guestGroup: 'home', icon: 'Compass' },
      navSection: 'projects',
      sectionTabs: 'projects',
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
    component: () => import('@/design/screens/QuizScreen.vue'),
    meta: { title: '퀴즈', layout: 'bare', requiresAuth: true, navSection: 'projects' },
  },
]

// ── A WP-6 F4 관리자 설명 신고·수준 지표 (/admin 자식) ──
export const adminChildren = [
  {
    path: 'explanation-reports',
    name: 'admin-explanation-reports',
    component: () => import('@/views/admin/AdminExplanationReportsView.vue'),
    meta: {
      title: '설명 신고·수준 지표',
      adminNav: { label: '설명 신고·수준 지표', order: 30, group: 'reports' },
    },
  },
  // UC-2 R1 퀴즈 문항 신고 처리
  {
    path: 'quiz-reports',
    name: 'admin-quiz-reports',
    component: () => import('@/views/admin/AdminQuizReportsView.vue'),
    meta: { title: '퀴즈 신고', adminNav: { label: '퀴즈 신고', order: 35, group: 'reports' } },
  },
]
