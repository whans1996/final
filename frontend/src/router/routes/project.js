// 프로젝트·버전 (A P-1a): SC-25 내 프로젝트 목록, SC-26 프로젝트 상세
export default [
  {
    path: '/projects',
    name: 'projects',
    component: () => import('@/design/screens/ProjectsScreen.vue'),
    meta: {
      layout: 'bare',
      title: '저장소별 버전',
      requiresAuth: true,
      // 옆 메뉴는 "내 프로젝트"(/analyses) 하나, 이 화면은 그 묶음 탭 줄의 "프로젝트" (NU-3 AC7·AC8)
      nav: { label: '저장소별 버전', order: 25, show: 'user', icon: 'FolderGit2' },
      navSection: 'projects',
      sectionTabs: 'projects',
    },
  },
  {
    // 숫자가 아닌 id는 여기 걸리지 않고 not-found로 간다
    path: '/projects/:id(\\d+)',
    name: 'project-detail',
    component: () => import('@/design/screens/ProjectScreen.vue'),
    meta: { layout: 'bare', title: '프로젝트', requiresAuth: true, navSection: 'projects' },
  },
]
