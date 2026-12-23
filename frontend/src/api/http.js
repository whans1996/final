import axios from 'axios'
import { isTransientRefreshError, useAuthStore } from '@/stores/auth'
import { SHARE_TOKEN_HEADER, shareTokenFor } from '@/api/shareToken'

/**
 * 모든 HTTP 호출이 쓰는 Axios 인스턴스. 컴포넌트와 store는 axios를 직접 import하지 않고
 * src/api/<도메인>.js의 함수를 통해 호출한다 (frontend/CLAUDE.md).
 */
const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

let unauthorizedHandler = () => {}

/** 재발급까지 실패해 다시 로그인해야 할 때 부를 함수 (main.js가 로그인 화면 이동을 등록한다). */
export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

http.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.accessToken) {
    config.headers.Authorization = `Bearer ${auth.accessToken}`
  }
  // 비밀 링크로 연 분석의 GET에만 토큰을 헤더로 붙인다 (WP-1 AC19, 토큰은 주소에 넣지 않는다)
  const shareToken = shareTokenFor(config)
  if (shareToken && !config.headers[SHARE_TOKEN_HEADER]) {
    config.headers[SHARE_TOKEN_HEADER] = shareToken
  }
  return config
})

/**
 * `responseType: 'blob'` 요청(I-2 포트폴리오 내보내기)은 오류 본문(JSON)도 Blob으로 온다.
 * 인증 분기와 `errorMessage`·`errorCode`가 읽을 수 있게 먼저 객체로 바꾼다. JSON이 아니면 그대로 둔다.
 */
async function parseBlobErrorBody(response) {
  const data = response?.data
  if (!(data instanceof Blob) || (data.type && !data.type.includes('json'))) return
  try {
    response.data = JSON.parse(await data.text())
  } catch {
    // JSON이 아니면 그대로 둔다 (errorMessage가 기본 문구를 쓴다)
  }
}

/**
 * Access 만료(401 AUTH_401) → refresh 1회 → 원 요청 재시도 (F-02 AC9, docs/conventions.md 4절).
 * 로그인 없이 부르는 /auth 요청(로그인 실패 AUTH_001, 재발급 실패 AUTH_002 등)은 재시도하지 않는다.
 * 로그인이 필요한 /auth/password·/auth/logout-all(WP-3)은 다른 보호 API처럼 재시도한다 (Codex 리뷰).
 * 이슈 376: 공개 GET도 깨진 토큰이면 401이라 위처럼 재발급한다. 재발급까지 실패하면 GET은 로그인 상태를 지우고 토큰 없이
 * 한 번 더 요청해 공개 화면을 비회원으로 보인다. 그 요청도 401(로그인이 필요한 GET)이면 그때 로그인 화면으로 보낸다.
 */
const NO_REFRESH_AUTH_PATHS = new Set([
  '/auth/login',
  '/auth/signup',
  '/auth/signup-options',
  '/auth/refresh',
  '/auth/logout',
])
http.interceptors.response.use(
  (response) => response,
  async (error) => {
    const { config, response } = error
    await parseBlobErrorBody(response)
    const isAuthRequest = NO_REFRESH_AUTH_PATHS.has(config?.url?.split('?')[0])
    if (response?.status !== 401 || errorCode(error) !== 'AUTH_401' || isAuthRequest) {
      return Promise.reject(error)
    }

    const auth = useAuthStore()
    if (!config.retried) {
      try {
        const token = await auth.refresh()
        config.retried = true
        config.headers.Authorization = `Bearer ${token}`
        return http(config)
      } catch (refreshError) {
        // 로그인이 끝났는지 모르는 실패(429·5xx·연결 끊김)면 로그아웃하지 않고 그 오류를 그대로 돌려준다 (UC-1 S3, 강사 리뷰 8)
        if (isTransientRefreshError(refreshError)) return Promise.reject(refreshError)
        // GET이면 토큰 없이 한 번 더, 아니면 아래에서 로그인 화면으로 보낸다
        if ((config.method ?? 'get').toLowerCase() === 'get') {
          auth.clear()
          unauthorizedHandler({ soft: true })
          config.retried = true
          delete config.headers.Authorization
          return http(config)
        }
      }
    }
    auth.clear()
    unauthorizedHandler()
    return Promise.reject(error)
  },
)

export const NETWORK_ERROR_MESSAGE = '서버에 연결할 수 없어요. 잠시 후 다시 시도해 주세요.'

/** 사용자에게 보여 줄 메시지. 백엔드가 보낸 한국어 message를 우선한다. */
export function errorMessage(error) {
  return error?.response?.data?.message ?? NETWORK_ERROR_MESSAGE
}

/** 분기용 에러 코드 (예: 'CONCEPT_404'). 없으면 null. */
export function errorCode(error) {
  return error?.response?.data?.code ?? null
}

/** 필드별 사유 (COMMON_400, USER_409의 details). 없으면 빈 객체. */
export function errorDetails(error) {
  return error?.response?.data?.details ?? {}
}

export default http
