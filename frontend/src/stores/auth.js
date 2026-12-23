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

/**
 * 재발급 실패가 "로그인이 끝났다"는 서버의 답이 아닌지 (강사 리뷰 8). 408·429·5xx와 응답 없는 실패(시간 초과·연결 끊김)는
 * 로그인이 끝났는지 알 수 없으므로 세션을 지우지 않는다. 401 AUTH_002 같은 나머지는 로그아웃한다.
 */
export const isTransientRefreshError = (error) => {
  const status = error?.response?.status
  if (status) return status === 408 || status === 429 || status >= 500
  return error?.isAxiosError === true
}

/** 앱 시작 복원을 뒤에서 다시 시도하는 간격. 백엔드만 다시 뜨는 동안(배포)을 덮게 합쳐 약 1분이다 (강사 리뷰 8) */
export const RESTORE_RETRY_DELAYS_MS = [2000, 5000, 10_000, 20_000, 30_000]

/**
 * 이 브라우저에 로그인이 없다는 것을 서버가 확인해 준 기록 (UX-17, 토큰은 담지 않는다). 있으면 앱 시작 때 재발급을 묻지 않아
 * 비회원 화면마다 401이 남지 않는다.
 */
export const SESSION_HINT_KEY = 'vibenote.session'
const readHint = () => {
  try {
    return localStorage.getItem(SESSION_HINT_KEY)
  } catch {
    return null
  }
}
/**
 * 로그인이 없다는 답(AUTH_002)을 적는다. 로그인하던 브라우저면 "확인 중"과 시각만 적고, 1분 뒤에도 같은 답이면 "없음"으로 적는다:
 * 탭 여러 개를 한꺼번에 열면 재발급 하나만 성공하고 나머지는 로그인이 살아 있어도 같은 답을 받는다 (서버 회전 유예 30초).
 */
export const SESSION_DOUBT_MS = 60_000
const noteNoSession = () => {
  const hint = readHint()
  if (hint === 'yes') writeHint(`doubt:${Date.now()}`)
  else if (!(hint?.startsWith('doubt:') && Date.now() - Number(hint.slice(6)) < SESSION_DOUBT_MS))
    writeHint('none')
}
const writeHint = (value) => {
  try {
    localStorage.setItem(SESSION_HINT_KEY, value)
  } catch {
    // 저장할 수 없으면 예전처럼 매번 서버에 묻는다
  }
}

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
    writeHint('yes')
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
   * 실패하면 상태를 비우고 에러를 던진다. 단 로그인이 끝났는지 모르는 실패(429·5xx·연결 끊김)면 상태를 그대로 두고 에러만 던진다. 로그아웃 중이면 시작하지 않고, 도착한 결과도 버린다.
   * 기다리는 동안 clear(탈퇴 등)되었으면 도착한 결과를 버린다.
   */
  function refresh() {
    if (loggingOut && !refreshing) return Promise.reject(new Error('로그아웃 중이에요.'))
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
          if (loggingOut) throw new Error('로그아웃 중이에요.')
          if (epoch !== sessionEpoch) throw new Error('세션이 종료됐어요.')
          setSession(session)
          return session.accessToken
        })
        .catch((error) => {
          // 429·5xx·연결 끊김은 로그인이 끝난 것이 아니다: 세션을 지우지 않고 다음 요청에서 다시 재발급한다 (UC-1 S3, 강사 리뷰 8)
          if (isTooManyRequests(error)) {
            blockedUntil = Date.now() + retryAfterMs(error)
            blockedError = error
          } else if (!isTransientRefreshError(error)) {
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
   * 로그인이 끝났는지 모르는 실패(발표장처럼 한 IP에서 여럿이 열 때의 429, 백엔드 재시작 중의 502 등)면 화면을 먼저 열고
   * 뒤에서 다시 복원한다 (UC-1 리뷰, 강사 리뷰 8).
   */
  async function restore() {
    if (readHint() === 'none') return
    try {
      await refresh()
    } catch (error) {
      if (isTransientRefreshError(error)) restoreLater(error, sessionEpoch)
      else if (isAuth002(error)) noteNoSession()
    }
  }

  /** 그 사이 직접 로그인했거나 세션이 비워졌으면(epoch) 그만둔다. 서버가 로그인이 끝났다고 답해도(AUTH_002) 그만둔다 */
  function restoreLater(error, epoch, attempt = 0) {
    if (attempt >= RESTORE_RETRY_DELAYS_MS.length) return
    const delay = isTooManyRequests(error) ? retryAfterMs(error) : RESTORE_RETRY_DELAYS_MS[attempt]
    setTimeout(() => {
      if (epoch !== sessionEpoch || accessToken.value) return
      refresh()
        .then(() => restoredHandler?.())
        .catch((next) => {
          if (isTransientRefreshError(next)) restoreLater(next, epoch, attempt + 1)
        })
    }, delay)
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
