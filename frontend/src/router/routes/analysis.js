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
  {
    // FR-1a 분석 방 네 개 (FR-1 0.1절). 부모 화면이 상태 불러오기·머리·대기 화면·여정 막대·서랍을 맡고 방은 자식 route다.
    // 비회원도 공개 분석을 본다 (WP-1 AC6). 볼 수 없으면 화면이 404 안내와 로그인 버튼을 보인다
    path: '/analyses/:id(\\d+)',
    component: () => import('@/views/AnalysisDetailView.vue'),
    meta: { title: '분석 결과', wide: true, navSection: 'projects' },
    children: [
      {
        path: 'map',
        name: 'analysis-map',
        component: () => import('@/views/analysis/rooms/MapRoom.vue'),
        meta: { room: 'MAP', title: '코드 지도' },
      },
      {
        path: 'learn',
        name: 'analysis-learn',
        component: () => import('@/views/analysis/rooms/LearnRoom.vue'),
        meta: { room: 'LEARN', title: '배우기' },
      },
      {
        path: 'learn/:unitId(\\d+)',
        name: 'analysis-learn-unit',
        component: () => import('@/views/analysis/rooms/LearnRoom.vue'),
        meta: { room: 'LEARN', title: '배우기' },
      },
      {
        path: 'talk',
        name: 'analysis-talk',
        component: () => import('@/views/analysis/rooms/TalkRoom.vue'),
        meta: { room: 'TALK', title: '말하기' },
      },
    ],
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
    component: () => import('@/views/SampleListView.vue'),
    meta: {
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
    component: () => import('@/views/QuizView.vue'),
    meta: { title: '퀴즈', requiresAuth: true, navSection: 'projects' },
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
