import http from '@/api/http'

// 회원가입(F-01), 로그인·재발급·로그아웃(F-02), 가입 설정·비밀번호 변경·모든 기기 로그아웃(WP-3).
// Refresh 토큰은 HttpOnly 쿠키라 JS에서 다루지 않는다.

/**
 * 가입 화면 설정 (WP-3 AC5). termsVersion은 가입 요청에 그대로 보낸다.
 * @returns {Promise<{ inviteRequired: boolean, termsVersion: string }>}
 */
export function fetchSignupOptions() {
  return http.get('/auth/signup-options').then((res) => res.data)
}

/**
 * 400 COMMON_400(검증·동의·고지 버전), 400 USER_004(초대 코드, details.inviteCode), 409 USER_409.
 * @returns {Promise<{ id: number }>}
 */
export function signup({
  email,
  password,
  nickname,
  level,
  inviteCode,
  agreeTerms,
  ageOver14,
  termsVersion,
}) {
  return http
    .post('/auth/signup', {
      email,
      password,
      nickname,
      level,
      inviteCode,
      agreeTerms,
      ageOver14,
      termsVersion,
    })
    .then((res) => res.data)
}

/** @returns {Promise<{ accessToken: string, expiresIn: number, user: object }>} */
export function login({ email, password }) {
  return http.post('/auth/login', { email, password }).then((res) => res.data)
}

/** refresh_token 쿠키로 새 Access 토큰을 받는다. 응답 형식은 login과 같다. */
export function refresh() {
  const call = () => http.post('/auth/refresh').then((res) => res.data)
  // 재발급마다 쿠키가 바뀌어, 여러 탭이 함께 열리면 늦은 탭이 옛 쿠키를 보내 로그아웃됐다. 탭끼리 한 번에 하나씩 부른다.
  // 앞 탭이 멈춰도 요청 제한 시간(15초)이나 탭을 닫을 때 풀린다. 이 기능이 없는 브라우저는 그대로 부른다
  return globalThis.navigator?.locks?.request
    ? navigator.locks.request('vibenote.refresh', call)
    : call()
}

export function logout() {
  return http.post('/auth/logout')
}

/**
 * 비밀번호 변경 (WP-3 AC17). 성공하면 로그인과 같은 형식으로 새 토큰을 주고 다른 기기의 Refresh 토큰은 폐기된다.
 * 호출한 쪽이 auth store의 setSession으로 새 세션을 넣는다. 400 USER_001(details.currentPassword)·COMMON_400, 403 USER_005.
 */
export function changePassword({ currentPassword, newPassword }) {
  return http.post('/auth/password', { currentPassword, newPassword }).then((res) => res.data)
}

/** 모든 기기에서 로그아웃 (WP-3 AC18, 204). 호출한 쪽이 auth store를 비우고 로그인 화면으로 보낸다. */
export function logoutAll() {
  return http.post('/auth/logout-all').then(() => undefined)
}
