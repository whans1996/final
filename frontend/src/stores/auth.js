import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'

/** 로그인한 탭의 재발급이 AUTH_002면 이만큼 기다린 뒤 한 번 더 시도한다 (WP-3 AC24, 다른 탭이 먼저 회전한 경우). */
export const REFRESH_RETRY_DELAY_MS = 500

const isAuth002 = (error) => error?.response?.data?.code === 'AUTH_002'

/**
 * 재발급이 429(같은 IP 요청 한도)면 Retry-After(초) 또는 이만큼 기다린 뒤 한 번 더 시도한다 (UC-1 S3, 발표장 공인 IP 하나).
 * 서버가 알려 준 시간보다 일찍 다시 보내지 않는다 (Codex #495). 요청을 붙잡고 기다리는 것은 REFRESH_429_INLINE_MAX_MS까지이고,
 * 그보다 길면 바로 실패로 돌려주고 그 시간이 지날 때까지 재발급을 보내지 않는다.
 */
export const REFRESH_429_DELAY_MS = 2000
export const REFRESH_429_INLINE_MAX_MS = 10_000
const REFRESH_429_MAX_MS = 120_000

export const isTooManyRequests = (error) => error?.response?.status === 429

const retryAfterMs = (error) => {
  const seconds = Number(error?.response?.headers?.['retry-after'])
  return Number.isFinite(seconds) && seconds > 0
    ? Math.min(seconds * 1000, REFRESH_429_MAX_MS)
    : REFRESH_429_DELAY_MS
}

const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

/**
 * 로그인 상태, Access 토큰, 사용자 수준(level)을 관리한다 (F-02).
 *
 * Access 토큰은 메모리에만 둔다(localStorage 금지). Refresh 토큰은 HttpOnly 쿠키라 JS가 볼 수 없고,
 * 새로고침하면 restore()가 refresh로 세션을 되살린다.
 */
export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref(null)
  /** @type {import('vue').Ref<{ id: number, nickname: string, level: string, role: string } | null>} */
  const user = ref(null)

  const isLoggedIn = computed(() => !!accessToken.value)
  const isAdmin = computed(() => user.value?.role === 'ADMIN')
  const level = computed(() => user.value?.level ?? 'BEGINNER')

  function setSession(session) {
    accessToken.value = session.accessToken
    user.value = session.user ?? null
  }

  // clear할 때마다 올린다. 진행 중이던 재발급은 시작할 때의 값과 다르면 결과를 버린다 (탈퇴 직후 세션이 되살아나지 않게, F-03)
  let sessionEpoch = 0

  function clear() {
    sessionEpoch += 1
    accessToken.value = null
    user.value = null
  }

  /** 프로필 수정 후 헤더 등에 바로 반영한다 (F-03). 비로그인이면 아무것도 하지 않는다. */
  function updateUser(partial) {
    if (!user.value) return
    user.value = { ...user.value, ...partial }
  }

  async function login({ email, password }) {
    setSession(await authApi.login({ email, password }))
    return user.value
  }

  let refreshing = null
  // UC-1 리뷰: 429를 받은 뒤 Retry-After 동안은 재발급을 서버에 보내지 않는다 (폴링 401마다 한도를 갉아먹지 않게)
  let blockedUntil = 0
  let blockedError = null
  // UC-1: 앱 시작 복원이 뒤에서 늦게 성공하면 부를 함수 (main.js가 라우터 이동을 등록한다, Codex #495)
  let restoredHandler = null
  function onRestored(handler) {
    restoredHandler = handler
  }
  let loggingOut = false

  /**
   * 서버 세션(Refresh 토큰)을 폐기한다. 서버 호출이 실패해도 이 기기에서는 로그아웃한다.
   * 진행 중인 재발급이 있으면 그 응답(새 쿠키)을 받은 뒤에 로그아웃해야 새 토큰까지 폐기된다.
   */
  async function logout() {
    loggingOut = true
    try {
      if (refreshing) await refreshing.catch(() => {})
      await authApi.logout()
    } catch {
      // 쿠키가 남아도 서버에서 14일 뒤 만료된다
    } finally {
      clear()
      loggingOut = false
    }
  }

  /**
   * 새 Access 토큰을 받아 돌려준다. 동시에 여러 번 불러도 서버 호출은 한 번이다 (F-02 AC9).
   * 여러 탭이 같은 쿠키로 동시에 재발급하면 늦은 탭은 AUTH_002를 받는다. 로그인 상태였던 탭이면 그 사이 먼저 탭이 받은 새 쿠키로
   * 한 번만 다시 시도하고, 또 실패하면 로그아웃 처리한다 (WP-3 AC24). 세션이 없던 탭(앱 시작 restore, 비회원)은 다시 시도하지 않는다:
   * 쿠키가 없어도 AUTH_002라 비회원 첫 화면마다 500ms와 요청 하나가 더 든다 (리뷰). 기다리는 동안 로그아웃·clear되었으면 시도하지 않는다.
   * 실패하면 상태를 비우고 에러를 던진다. 로그아웃 중이면 시작하지 않고, 도착한 결과도 버린다.
   * 기다리는 동안 clear(탈퇴 등)되었으면 도착한 결과를 버린다.
   */
  function refresh() {
    if (loggingOut && !refreshing) return Promise.reject(new Error('로그아웃 중입니다.'))
    if (!refreshing && Date.now() < blockedUntil) return Promise.reject(blockedError)
    if (!refreshing) {
      const epoch = sessionEpoch
      const hadSession = !!accessToken.value
      refreshing = authApi
        .refresh()
        .catch(async (error) => {
          // UC-1 S3: 한도 초과는 세션이 있든 없든(앱 시작 restore 포함) 한 번 기다렸다 다시 시도한다
          const tooMany = isTooManyRequests(error)
          if (!tooMany && (!hadSession || !isAuth002(error))) throw error
          if (tooMany && retryAfterMs(error) > REFRESH_429_INLINE_MAX_MS) throw error
          await wait(tooMany ? retryAfterMs(error) : REFRESH_RETRY_DELAY_MS)
          if (loggingOut || epoch !== sessionEpoch) throw error
          return authApi.refresh()
        })
        .then((session) => {
          if (loggingOut) throw new Error('로그아웃 중입니다.')
          if (epoch !== sessionEpoch) throw new Error('세션이 종료되었습니다.')
          setSession(session)
          return session.accessToken
        })
        .catch((error) => {
          // 429는 로그인이 끊긴 것이 아니다: 세션을 지우지 않고 다음 요청에서 다시 재발급한다 (UC-1 S3)
          if (isTooManyRequests(error)) {
            blockedUntil = Date.now() + retryAfterMs(error)
            blockedError = error
          } else {
            clear()
          }
          throw error
        })
        .finally(() => {
          refreshing = null
        })
    }
    return refreshing
  }

  /**
   * 앱 시작 시 1회. 쿠키가 없거나 만료되었으면 조용히 비로그인으로 시작한다.
   * 다시 시도까지 429면(발표장처럼 한 IP에서 여럿이 동시에 열 때) 기다림이 끝난 뒤 뒤에서 한 번 더 복원한다 (UC-1 리뷰).
   */
  async function restore() {
    try {
      await refresh()
    } catch (error) {
      if (!isTooManyRequests(error)) return
      const epoch = sessionEpoch
      setTimeout(() => {
        if (epoch !== sessionEpoch || accessToken.value) return
        refresh()
          .then(() => restoredHandler?.())
          .catch(() => {})
      }, retryAfterMs(error))
    }
  }

  return {
    accessToken,
    user,
    isLoggedIn,
    isAdmin,
    level,
    setSession,
    clear,
    updateUser,
    login,
    logout,
    refresh,
    restore,
    onRestored,
  }
})
