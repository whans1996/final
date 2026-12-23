import './assets/main.css'

import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router, { restoredTarget } from './router'
import { setUnauthorizedHandler } from './api/http'
import { useAuthStore } from './stores/auth'
import { initTheme } from './composables/useTheme'

// 테마 클래스는 index.html이 먼저 붙이고, 여기서 OS 설정 구독과 이후 변경 반영을 맡는다 (F-29a AC4)
initTheme()

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)

// 재발급까지 실패하면 로그인 화면으로 보내고, 로그인 후 지금 주소로 돌아온다 (F-02 AC9)
// soft: GET을 비회원으로 다시 요청하는 경우(이슈 376). 로그인이 필요한 화면이면 로그인 화면으로, 공개 화면이면 그 자리에서
// 같은 주소로 다시 이동해 셸(App.vue afterEach)이 비회원 셸로 바뀌게 한다
setUnauthorizedHandler(({ soft = false } = {}) => {
  const current = router.currentRoute.value
  if (soft && !current.matched.some((r) => r.meta.requiresAuth)) {
    router.replace(current.fullPath)
    return
  }
  if (current.name !== 'login') {
    router.push({ name: 'login', query: { redirect: current.fullPath } })
  }
})

// 앱 시작 복원이 429·백엔드 재시작(502) 등으로 늦게 성공하면 로그인 화면·비회원 셸에 머물지 않게 다시 이동한다 (UC-1, Codex #495)
useAuthStore(pinia).onRestored(() => {
  router.replace(restoredTarget(router.currentRoute.value))
})

// 첫 화면의 인증 가드가 로그인 상태를 알 수 있도록 세션 복원(refresh 쿠키) 후에 라우터를 붙인다 (F-02 AC8)
useAuthStore(pinia)
  .restore()
  .finally(() => {
    app.use(router)
    app.mount('#app')
  })
