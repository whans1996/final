import http from '@/api/http'

/**
 * 관리자 가입 초대 코드 (WP-3 AC6, 화면 O-1a AC13~AC15 #448).
 * 목록은 최근 만든 순이고 `code`는 null이다. 원문 코드는 만든 응답에만 한 번 온다.
 * @typedef {{ id: number, code: string | null, label: string, maxUses: number, usedCount: number, expiresAt: string, revoked: boolean, createdAt: string }} SignupInvite
 */

/** @returns {Promise<SignupInvite[]>} */
export function fetchSignupInvites({ signal } = {}) {
  return http.get('/admin/signup-invites', { signal }).then((res) => res.data)
}

/**
 * @param {{ label: string, maxUses: number, validDays: number }} body 이름표 1~50자, 최대 사용 수 1~500, 유효 일수 1~30
 * @returns {Promise<SignupInvite>} 201. `code`에 원문
 */
export function createSignupInvite(body) {
  return http.post('/admin/signup-invites', body).then((res) => res.data)
}

/** 204. 없으면 404 */
export function revokeSignupInvite(id) {
  return http.delete(`/admin/signup-invites/${id}`).then(() => undefined)
}
