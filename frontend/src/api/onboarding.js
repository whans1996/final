import http from '@/api/http'

// FR-1b AC26 가입 직후 3질문·말풍선 도움말 기록 (docs/specs/FR-1-flow-redesign.md 2.2·3절). 본인 것만.

/**
 * 내 첫 안내 기록. 아무것도 안 했으면 welcomeDoneAt·hasProject가 null, coachSeen이 빈 배열.
 * @returns {Promise<{ welcomeDoneAt: string|null, hasProject: boolean|null, coachSeen: string[] }>}
 */
export function fetchOnboarding() {
  return http.get('/users/me/onboarding').then((res) => res.data)
}

/**
 * 보낸 필드만 바꾼다. welcomeDone=true는 처음 시각을 지키고(AC19) false는 아무것도 바꾸지 않는다. coachSeen은 새로 본 key를 이미 본 것에 더하고, 빈 배열이면 모두 지운다(AC23).
 * 400 COMMON_400(key 형식·더한 뒤 100개 넘음).
 * @param {{ welcomeDone?: boolean, hasProject?: boolean, coachSeen?: string[] }} patch
 * @returns {Promise<{ welcomeDoneAt: string|null, hasProject: boolean|null, coachSeen: string[] }>}
 */
export function saveOnboarding(patch) {
  return http.put('/users/me/onboarding', patch).then((res) => res.data)
}
