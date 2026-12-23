// 면접 준비 (A I-1b): SC-30 면접 준비(프로젝트 고르기, 옆 메뉴 "준비"), SC-31 프로젝트별 면접 준비
export default [
  {
    path: '/interview',
    name: 'interview-home',
    component: () => import('@/views/interview/InterviewHomeView.vue'),
    meta: {
      title: '면접 준비',
      requiresAuth: true,
      wide: true,
      // UX-8 AC41: 면접 준비 묶음 = 면접 질문 · 포트폴리오·자소서(?tab=cover-letter, 홈이 프로젝트 링크에 tab을 넘긴다)
      nav: {
        label: '면접 질문',
        order: 40,
        show: 'user',
        group: 'interview',
        icon: 'Mic',
        extra: [
          {
            label: '포트폴리오·자소서',
            order: 41,
            query: { tab: 'cover-letter' },
            icon: 'FileText',
          },
        ],
      },
    },
  },
  {
    // 숫자가 아닌 id는 여기 걸리지 않고 not-found로 간다
    path: '/projects/:id(\\d+)/interview',
    name: 'project-interview',
    component: () => import('@/views/interview/ProjectInterviewView.vue'),
    meta: { title: '면접 준비', requiresAuth: true, wide: true, navSection: 'interview' },
  },
]
