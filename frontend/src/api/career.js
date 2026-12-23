import http from '@/api/http'

// 취업 목표·목표 직무 준비도 (UX-7 AC81~AC87, docs/specs/UX-7-beginner-ux.md 4절). 본인 것만 다룬다.
// jobRole은 BACKEND·FRONTEND·FULLSTACK·DATA·UNDECIDED, 카드 상태는 PROVEN(내 코드에 있음)·STUDIED(공부함)·TODO(아직)

/**
 * 내 취업 목표. 정하지 않았으면 set=false (AC84 첫 방문 안내).
 * @returns {Promise<{ set: boolean, jobRole: string|null, jobRoleName: string|null, ncsJob: string|null, company: string|null, postingText: string|null, interviewDate: string|null, updatedAt: string|null }>}
 */
export function fetchCareerGoal() {
  return http.get('/users/me/career-goal').then((res) => res.data)
}

/**
 * 취업 목표를 통째로 저장한다. company(100자)·postingText(5,000자)가 빈 값이면 지운다. 응답은 fetchCareerGoal과 같은 형식.
 * @param {{ jobRole: string, company?: string|null, postingText?: string|null }} goal
 */
export function saveCareerGoal({ jobRole, company, postingText }) {
  return http
    .put('/users/me/career-goal', {
      jobRole,
      company: company ?? null,
      postingText: postingText ?? null,
    })
    .then((res) => res.data)
}

/** "공고 지우기": 목표 회사·공고 본문을 지운다 (직무는 남음). 응답은 fetchCareerGoal과 같은 형식. */
export function clearCareerPosting() {
  return http.delete('/users/me/career-goal').then((res) => res.data)
}

/**
 * 목표 직무 준비도 (AC83·AC86·AC87). 공고 본문은 담지 않는다.
 * @returns {Promise<{ set: boolean, jobRole: string|null, jobRoleName: string|null, company: string|null, interviewDate: string|null,
 *   posting: { hasPosting: boolean, total: number, ready: number, proven: number, keywords: { keyword: string, conceptId: number, name: string, status: 'PROVEN'|'STUDIED'|'TODO' }[] },
 *   tracks: { key: string, name: string, total: number, proven: number, studied: number, cards: { conceptId: number, name: string, status: 'PROVEN'|'STUDIED'|'TODO' }[] }[] }>}
 */
export function fetchCareerReadiness({ signal } = {}) {
  return http.get('/users/me/career-readiness', { signal }).then((res) => res.data)
}
