// 관리자 (공통 F-00b). 자식 route는 각 도메인 파일의 adminChildren에서 가져온다.
// 부모의 requiresAuth·requiresAdmin은 vue-router가 자식의 to.meta에 합쳐 주므로 자식에 다시 달지 않는다.
// 관리 탭은 자식의 meta.adminNav = { label, order, group? }로 만든다 (utils/navItems.js adminTabs, UX-4)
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
      wide: true, // UX-17: 표가 넓어 다른 화면과 같은 왼쪽 선·폭을 쓴다
      nav: { label: '관리자', order: 90, show: 'admin' },
    },
    children: [
      {
        path: '',
        name: 'admin-home',
        // UX-4 (AU-1 AC55): 관리자 홈의 카드 6개는 관리 탭과 같은 목록이라 뺐다. /admin은 첫 관리 탭으로 보낸다
        // (NU-3 AC31 "관리자 홈" 메뉴 대체, 결정로그 12-19)
        meta: { title: '관리자' },
        redirect: { name: 'admin-concepts' },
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
