import http from '@/api/http'

// 프로필 조회·수정, 학습 통계, 회원 탈퇴 (F-03, docs/specs/F-03-profile.md 3절)

/** desiredJob은 희망 직무 코드이고 없으면 null (WP-8 AC2). dailyGoal·targetDate는 WP-7 AC25. @returns {Promise<{ id: number, email: string, nickname: string, bio: string|null, level: string, role: string, createdAt: string, desiredJob: string|null, dailyGoal: number, targetDate: string|null }>} */
export function fetchMe() {
  return http.get('/users/me').then((res) => res.data)
}

/**
 * 보낸 필드만 바뀐다. bio·desiredJob·targetDate를 ''로 보내면 지운다 (WP-8 AC2, WP-7 AC25).
 * dailyGoal은 1~20, targetDate는 'yyyy-MM-dd'(오늘 이후). 응답은 fetchMe와 같은 형식.
 */
export function updateMe({ nickname, bio, level, desiredJob, dailyGoal, targetDate }) {
  return http
    .patch('/users/me', { nickname, bio, level, desiredJob, dailyGoal, targetDate })
    .then((res) => res.data)
}

/** 비밀번호를 다시 확인하고 탈퇴한다. 서버가 refresh 쿠키와 토큰을 폐기한다 (204). */
export function withdraw(password) {
  return http.delete('/users/me', { data: { password } })
}

/** 공개 프로필 (email 없음). 없거나 탈퇴했으면 404 USER_404. */
export function fetchUser(id) {
  return http.get(`/users/${id}`).then((res) => res.data)
}

/** @returns {Promise<{ analysisCount: number, learnedConceptCount: number, quizAccuracy: number|null }>} */
export function fetchUserStats(id) {
  return http.get(`/users/${id}/stats`).then((res) => res.data)
}

// ── 알림 종류별 끄기 (WP-3 AC27·AC28, 설정 화면 B) ──

/** @returns {Promise<{ settings: { type: string, enabled: boolean }[] }>} */
export function fetchNotificationSettings() {
  return http.get('/users/me/notification-settings').then((res) => res.data)
}

/** 한 종류를 켜거나 끈다. 응답은 바뀐 전체 목록 (fetchNotificationSettings와 같은 형식). */
export function updateNotificationSetting(type, enabled) {
  return http.put('/users/me/notification-settings', { type, enabled }).then((res) => res.data)
}

// ── 회원 검색·추천 (WP-13b J4 AC17·AC18, B. 로그인 필요) ──

export const PEOPLE_PAGE_SIZE = 20

/**
 * 닉네임 검색 (같음 → 앞 일치 → 포함). 400 COMMON_400(details.q: 1~30자).
 * @returns {Promise<{ items: { id: number, nickname: string, level: string, bio: string|null, followerCount: number, following: boolean }[], page: number, size: number, total: number }>}
 */
export function searchUsers(q, page = 1) {
  return http
    .get('/users/search', { params: { q, page, size: PEOPLE_PAGE_SIZE } })
    .then((res) => res.data)
}

/**
 * 추천 회원 최대 10명. reason FOLLOWED_BY_FOLLOWING(mutualCount·via) | POPULAR.
 * @returns {Promise<{ items: object[] }>}
 */
export function fetchRecommendations() {
  return http.get('/users/recommendations').then((res) => res.data)
}

/**
 * 설명 준비도 (NU-3 AC17). 최근에 분석한 프로젝트 순, 프로젝트마다 최신 분석의 면접 질문 기준
 * `{ projects: [{ projectId, projectName, analysisId, analysisStatus, questionCount, answeredCount, goodCount }] }`.
 * 꼬리 질문의 답은 세지 않는다.
 */
export function fetchInterviewReadiness({ limit = 3 } = {}, { signal } = {}) {
  return http
    .get('/users/me/interview-readiness', { params: { limit }, signal })
    .then((res) => res.data)
}
