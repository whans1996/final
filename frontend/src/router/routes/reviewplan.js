// 복습 계획 (A F-15), 오늘 복습 (A WP-7)
export default [
  {
    // WP-7 AC10 오늘 복습: 한 장씩 보고 4버튼으로 평가
    path: '/review',
    name: 'today-review',
    component: () => import('@/views/reviewplan/TodayReviewView.vue'),
    meta: {
      title: '오늘 복습',
      requiresAuth: true,
      nav: { label: '오늘 복습', order: 29, show: 'user', group: 'learn', icon: 'CalendarCheck' },
    },
  },
  {
    // SC-11 복습 계획
    path: '/review-plans',
    name: 'review-plans',
    component: () => import('@/views/reviewplan/ReviewPlanView.vue'),
    meta: {
      title: '복습 계획',
      requiresAuth: true,
      // 이슈 466: 하단 탭 "복습"은 오늘 복습(/review)이라 계획 목록은 이름을 나눈다
      nav: { label: '복습 계획', order: 30, show: 'user', group: 'learn', icon: 'RotateCcw' },
    },
  },
]
