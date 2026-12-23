import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import {
  installNavigation,
  isPopNavigation,
  scrollBehavior,
  trackPopNavigation,
} from './navigation'
import LandingView from '@/views/landing/LandingView.vue'
import adminRoutes from './routes/admin'
import analysisRoutes from './routes/analysis'
import authRoutes from './routes/auth'
import challengeRoutes from './routes/challenge'
import communityRoutes from './routes/community'
import conceptRoutes from './routes/concept'
import dashboardRoutes from './routes/dashboard'
import interviewRoutes from './routes/interview'
import newsRoutes from './routes/news'
import projectRoutes from './routes/project'
import reviewPlanRoutes from './routes/reviewplan'
import teamRoutes from './routes/team'
import userRoutes from './routes/user'

// 공통 컴포넌트 미리보기 (F-29a). 개발 서버에서만 등록하고 빌드에서는 빠진다
const devRoutes = import.meta.env.DEV
  ? [
      {
        path: '/dev/components',
        name: 'dev-components',
        meta: { title: '컴포넌트 미리보기' },
        component: () => import('@/views/dev/ComponentGalleryView.vue'),
      },
    ]
  : []

// 라우트는 도메인 파일(routes/*.js)에 두고 여기서는 합치기만 한다 (F-00b). 기능 PR은 자기 도메인 파일만 고친다.
// 헤더 메뉴는 route의 meta.nav, 관리자 사이드 메뉴는 /admin 자식의 meta.adminNav로 정한다 (utils/navItems.js)
export const routes = [
  // SC-01 랜딩 (LP-1): 셸 없이 그리고, 로그인 상태면 guestOnly라 대시보드로 간다 (AC2)
  {
    path: '/',
    name: 'home',
    component: LandingView,
    meta: { title: '', layout: 'bare', guestOnly: true },
  },
  ...authRoutes,
  ...dashboardRoutes,
  ...userRoutes,
  ...analysisRoutes,
  ...projectRoutes,
  ...interviewRoutes,
  ...conceptRoutes,
  ...reviewPlanRoutes,
  ...communityRoutes,
  ...teamRoutes,
  ...challengeRoutes,
  ...newsRoutes,
  ...adminRoutes,
  ...devRoutes,
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    meta: { title: '페이지를 찾을 수 없어요' },
    component: () => import('@/views/NotFoundView.vue'),
  },
]

/**
 * 인증 가드. 라우트에 meta.requiresAuth / meta.requiresAdmin / meta.guestOnly를 붙여 쓴다.
 * 비로그인으로 보호된 화면에 오면 로그인 화면으로 보내고, 로그인 후 원래 주소(redirect)로 돌아온다.
 * 권한이 없거나 로그인 상태로 guestOnly 화면(랜딩·로그인·가입)에 오면 대시보드로 보낸다 (LP-1 AC2).
 * home(랜딩)도 guestOnly라 home으로 보내면 다시 대시보드로 두 번 돌기 때문이다.
 */
export function authGuard(to, auth) {
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && !auth.isAdmin) {
    return { name: 'dashboard' }
  }
  if (to.meta.guestOnly && auth.isLoggedIn) {
    return { name: 'dashboard' }
  }
  return true
}

/**
 * 가드를 라우터에 붙인다. 뒤로 가기로 닿은 화면에서 돌려보낼 때는 그 기록을 바꿔 쓴다(replace):
 * 새로 쌓으면(push) 뒤로 갈 때마다 같은 곳으로 돌아와 앞 화면에 영영 못 간다 (UX-17 AC39).
 * 링크로 간 이동은 원래 그 자리에 쌓이므로 그대로 둔다.
 */
export function installAuthGuard(router, getAuth) {
  router.beforeEach((to) => {
    const result = authGuard(to, getAuth())
    return result !== true && isPopNavigation() ? { ...result, replace: true } : result
  })
}

/**
 * 로그인·가입 후 돌아갈 주소. 다른 사이트로 나가지 않게 앱 내부 경로만 허용하고,
 * 없거나 허용되지 않으면 대시보드로 보낸다 (F-16 AC9).
 * 브라우저는 URL의 `\`를 `/`로 읽으므로 `/\evil.com`도 `//evil.com`처럼 막는다.
 */
export function redirectTarget(query) {
  const target = query.redirect
  return typeof target === 'string' && target.startsWith('/') && !/^\/[/\\]/.test(target)
    ? target
    : '/dashboard'
}

/**
 * 앱 시작 복원이 429로 늦게(뒤에서) 성공했을 때 갈 곳 (UC-1, Codex #495). 로그인 화면이면 돌아갈 주소로,
 * 랜딩·가입처럼 비로그인 전용(guestOnly) 화면이면 대시보드로 보낸다 (같은 주소로 이동하면 가드가 다시 돌지 않는다).
 * 그 밖의 공개 화면은 지금 주소로 다시 이동해 셸(App.vue afterEach)만 회원 셸로 바꾼다.
 */
export function restoredTarget(route) {
  if (route.name === 'login') return redirectTarget(route.query)
  if (route.matched?.some((r) => r.meta?.guestOnly) || route.meta?.guestOnly) return '/dashboard'
  return route.fullPath
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior, // WP-12b AC13
})

trackPopNavigation(router)
installAuthGuard(router, useAuthStore)
installNavigation(router) // WP-12b AC16 조각 로드 실패

export default router
