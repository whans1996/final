// 관리자 (공통 F-00b). 자식 route는 각 도메인 파일의 adminChildren에서 가져온다.
// 부모의 requiresAuth·requiresAdmin은 vue-router가 자식의 to.meta에 합쳐 주므로 자식에 다시 달지 않는다.
// 사이드 메뉴는 자식의 meta.adminNav = { label, order }로 만든다 (utils/navItems.js adminNavItems)
import { adminChildren as analysisAdmin } from './analysis'
import { adminChildren as challengeAdmin } from './challenge'
import { adminChildren as communityAdmin } from './community'
import { adminChildren as conceptAdmin } from './concept'

export default [
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: {
      title: '관리자',
      requiresAuth: true,
      requiresAdmin: true,
      nav: { label: '관리자', order: 90, show: 'admin' },
    },
    children: [
      {
        path: '',
        name: 'admin-home',
        // NU-3 AC31: 관리 메뉴 맨 위 "관리자 홈" (AdminLayout은 /admin에 있을 때만 강조, 관리자 홈 카드에는 빠진다)
        meta: { title: '관리자', adminNav: { label: '관리자 홈', order: 0 } },
        component: () => import('@/views/admin/AdminHomeView.vue'),
      },
      ...conceptAdmin,
      ...challengeAdmin,
      ...analysisAdmin,
      ...communityAdmin,
      {
        // 가입 초대 코드 목록·만들기·취소 (O-1a AC13~AC15, #448). 승격은 웹에 두지 않는다 (deploy/admin.sh, 결정 ㉘)
        path: 'signup-invites',
        name: 'admin-signup-invites',
        meta: { title: '가입 초대', adminNav: { label: '가입 초대', order: 50 } },
        component: () => import('@/views/admin/AdminSignupInvitesView.vue'),
      },
    ],
  },
]
