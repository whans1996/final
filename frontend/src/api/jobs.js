import http from '@/api/http'

// 직무 (WP-8, docs/specs/WP-8-job.md 3절). 직무 코드는 APP_SW·DB·SECURITY·UI_UX·ARCHITECTURE·TEST (고정 순서).

/**
 * 6개 직무 (공개 GET, AC1·AC16).
 * @returns {Promise<{ code: string, name: string, subClass: string, description: string, unitCount: number, relatedCount: number, jobSearch: { provider: string, url: string } }[]>}
 */
export function fetchJobs() {
  return http.get('/jobs').then((res) => res.data)
}

/**
 * 직무 역량 지도 (회원, AC5~AC8). job을 생략하면 희망 직무이고, 희망 직무도 없으면 `{ job: null, stations: [], summary: null, next: null }`.
 * 6종 밖이면 400 COMMON_400.
 * @param {string} [job]
 * @returns {Promise<{ job: { code: string, name: string, subClass: string }|null, summary: { stationCount: number, withCards: number, done: number, inProgress: number, notStarted: number, noCards: number }|null, next: string|null,
 *   stations: { code: string, name: string, subClass: string, level: number, related: boolean, conceptCount: number, learnedCount: number, readCount: number, wrongNoteCount: number, progress: number, status: 'DONE'|'IN_PROGRESS'|'NOT_STARTED'|'NO_CARDS' }[] }>}
 */
export function fetchJobMap(job, { signal } = {}) {
  const params = job ? { job } : undefined
  return http.get('/users/me/job-map', { params, signal }).then((res) => res.data)
}

/**
 * 학습 기록·내 코드로 본 직무 추천 (회원, AC12·AC13). 6개 모두, score 내림차순.
 * @returns {Promise<{ code: string, name: string, score: number, learnedCount: number, readCount: number, codeConceptCount: number, recommended: boolean }[]>}
 */
export function fetchJobRecommendations() {
  return http.get('/users/me/job-recommendations').then((res) => res.data)
}

/**
 * 분석에서 직무와 이어지는 개념·파일 (공개 GET, AC9~AC11). job을 생략하면 내 희망 직무이고, 비로그인·희망 직무 없음이면 job이 null.
 * 비밀 링크 토큰(X-Share-Token)은 http 인터셉터가 그 분석의 GET에 붙인다 (shareToken.js).
 * FR-1f AC70: 보는 회원의 목표 공고가 있으면 hasPosting이 true이고 skills에 요구 스킬마다 이 분석의 코드 근거·내 이해도·빈칸 추천이 온다
 * (직무와 무관하게 채워진다. 비회원·공고 없음이면 hasPosting false·skills 빈 배열).
 * @param {number} analysisId
 * @param {string} [job]
 * @returns {Promise<{ job: { code: string, name: string, subClass: string }|null, units: { code: string, name: string, conceptCount: number }[], files: { fileId: number, path: string, conceptCount: number }[],
 *   concepts: { conceptId: number, name: string, fileId: number|null, filePath: string|null, lineHint: string|null, units: { code: string, name: string }[] }[],
 *   hasPosting: boolean,
 *   skills: { keyword: string, conceptId: number, name: string, evidence: { fileId: number, path: string, startLine: number|null, endLine: number|null }[], understood: boolean, explained: boolean, learned: boolean, gap: boolean, cards: { id: number, name: string }[], flowUnits: { id: number, title: string }[] }[] }>}
 */
export function fetchJobFocus(analysisId, job, { signal } = {}) {
  const params = job ? { job } : undefined
  return http.get(`/analyses/${analysisId}/job-focus`, { params, signal }).then((res) => res.data)
}

/**
 * 고용24 공채속보 (회원, AC17~AC19). 키가 없거나 실패하면 200 `{ available: false, items: [] }`. 항목 값은 받은 그대로 보인다.
 * @param {string} code 직무 코드
 * @returns {Promise<{ available: boolean, source: string, fetchedAt: string, searchUrl: string, items: { title: string, company: string, startDate: string, endDate: string, url: string|null }[] }>}
 */
export function fetchJobPostings(code) {
  return http.get(`/jobs/${encodeURIComponent(code)}/postings`).then((res) => res.data)
}
