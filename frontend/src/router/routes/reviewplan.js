// 복습 (A F-15 복습 계획, A WP-7 오늘 복습, A L-1b 오답 노트)
// NU-3 AC9: /review 한 화면에 탭 3개(오늘·복습 계획 ?tab=plans·오답 노트 ?tab=wrong, AU-1 AC40 이름). 옛 주소(/review-plans·/wrong-notes)는
// 쿼리(기간 ?from=&to= 등)를 지켜 그 탭으로 보낸다 (AC10). 이름(review-plans·wrong-notes)으로 가는 링크도 그대로 풀린다
// AU-1 AC40: 이름은 "복습 계획"·"오답 노트" 하나로 쓴다
export const REVIEW_TABS = { plans: '복습 계획', wrong: '오답 노트' }

export default [
  {
    // WP-7 AC10 오늘 복습(기본 탭, ?plan=id면 그 카드부터) · F-15 복습 계획 · L-1b 오답 노트
    path: '/review',
    name: 'today-review',
    component: () => import('@/views/reviewplan/ReviewHubView.vue'),
    meta: {
      title: '복습',
      requiresAuth: true,
      wide: true,
      // UX-8 AC41: 복습 묶음 = 오늘 복습 · 오답 노트(같은 화면 ?tab=wrong, 주소의 tab이 같을 때만 지금 위치)
      nav: {
        label: '오늘 복습',
        order: 30,
        show: 'user',
        group: 'review',
        icon: 'RotateCcw',
        extra: [{ label: '오답 노트', order: 32, query: { tab: 'wrong' }, icon: 'NotebookPen' }],
      },
      navSection: 'review',
      ownTabs: true,
      tabs: REVIEW_TABS,
    },
  },
  {
    // SC-11 복습 계획 → /review?tab=plans
    path: '/review-plans',
    name: 'review-plans',
    redirect: (to) => ({ path: '/review', query: { ...to.query, tab: 'plans' }, hash: to.hash }),
    meta: { title: '복습 계획' },
  },
  {
    // SC-27 오답 노트 → /review?tab=wrong
    path: '/wrong-notes',
    name: 'wrong-notes',
    redirect: (to) => ({ path: '/review', query: { ...to.query, tab: 'wrong' }, hash: to.hash }),
    meta: { title: '오답 노트' },
  },
]
