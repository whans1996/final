// 면접 준비 (A I-1b): SC-30 면접 준비(프로젝트 고르기, 옆 메뉴 "준비"), SC-31 프로젝트별 면접 준비
export default [
  {
    path: '/interview',
    name: 'interview-home',
    component: () => import('@/views/interview/InterviewHomeView.vue'),
    meta: {
      title: '면접 준비',
      requiresAuth: true,
      nav: { label: '면접 준비', order: 40, show: 'user', group: 'code', icon: 'Mic' },
    },
  },
  {
    // 숫자가 아닌 id는 여기 걸리지 않고 not-found로 간다
    path: '/projects/:id(\\d+)/interview',
    name: 'project-interview',
    component: () => import('@/views/interview/ProjectInterviewView.vue'),
    meta: { title: '면접 준비', requiresAuth: true, navSection: 'interview' },
  },
]
