// UX-16: 시안 화면에 없는 관리 기능(수정·삭제·담당·기록)은 항목마다 "관리" 화면으로 둔다. 틀은 DcLayout이 씌운다
const manage = (path, name, title, navSection, component) => ({
  path,
  name,
  component,
  meta: { title, requiresAuth: true, navSection },
})

export default [
  manage(
    '/me/settings/manage',
    'settings-manage',
    '자세한 설정',
    undefined,
    () => import('@/views/MySettingsView.vue'),
  ),
  manage(
    '/analyses/:id(\\d+)/tools',
    'analysis-tools',
    '분석 도구',
    'projects',
    () => import('@/views/AnalysisToolsView.vue'),
  ),
  manage(
    '/projects/:id(\\d+)/manage',
    'project-manage',
    '프로젝트 관리',
    'projects',
    () => import('@/views/project/ProjectDetailView.vue'),
  ),
  manage(
    '/teams/:id(\\d+)/manage',
    'team-manage',
    '팀 관리',
    'projects',
    () => import('@/views/team/TeamDetailView.vue'),
  ),
  manage(
    '/teams/:id(\\d+)/projects/:projectId(\\d+)/manage',
    'team-project-manage',
    '팀 프로젝트 관리',
    'projects',
    () => import('@/views/team/TeamProjectView.vue'),
  ),
  manage(
    '/teams/:id(\\d+)/status/manage',
    'team-status-manage',
    '팀 현황 관리',
    'projects',
    () => import('@/views/team/TeamStatusView.vue'),
  ),
  manage(
    '/review/plans/manage',
    'review-plans-manage',
    '복습 계획 관리',
    'review',
    () => import('@/views/reviewplan/ReviewPlanView.vue'),
  ),
  manage(
    '/dashboard/more',
    'dashboard-more',
    '학습 기록',
    undefined,
    () => import('@/views/dashboard/DashboardView.vue'),
  ),
  manage(
    '/projects/:id(\\d+)/interview/manage',
    'interview-manage',
    '면접 기록',
    'interview',
    () => import('@/views/interview/ProjectInterviewView.vue'),
  ),
]
