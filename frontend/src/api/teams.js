import http from '@/api/http'

// 팀 생성·초대 코드 가입·멤버 관리 (F-20a, docs/specs/F-20a-team.md 3절). 모두 로그인 필요.

export const TEAM_NAME_MAX = 30
export const TEAM_DESCRIPTION_MAX = 200
export const INVITE_CODE_LENGTH = 8

/**
 * @typedef {'OWNER' | 'MEMBER'} TeamRole
 * @typedef {{ id: number, name: string, description: string | null, myRole: TeamRole,
 *   memberCount: number, ownerNickname: string, joinedAt: string }} MyTeam
 * @typedef {{ userId: number, nickname: string, level: string, role: TeamRole, joinedAt: string }} TeamMember
 * @typedef {{ id: number, name: string, description: string | null, myRole: TeamRole,
 *   inviteCode: string | null, memberCount: number, maxMembers: number, createdAt: string,
 *   members: TeamMember[], myShareLevel: ShareLevel, inviteCodeExpiresAt: string | null,
 *   nextOwnerId: number | null }} TeamDetail (myShareLevel: WP-1 내 공개 수준, ShareLevel은 아래.
 *   inviteCodeExpiresAt·nextOwnerId: WP-3, 팀장에게만 값이 있다. nextOwnerId는 팀장이 떠나면 팀장이 될 회원, 혼자면 null)
 */

/** 내가 가입한 시각 최신순, 최대 5개. @returns {Promise<MyTeam[]>} */
export function fetchMyTeams() {
  return http.get('/users/me/teams').then((res) => res.data)
}

/** 400 COMMON_400(name·description), 409 TEAM_003. @returns {Promise<{ id: number, inviteCode: string, inviteCodeExpiresAt: string }>} */
export function createTeam(body) {
  return http.post('/teams', body).then((res) => res.data)
}

/** 멤버만. inviteCode는 팀장에게만 값이 있다. 404 TEAM_404. @returns {Promise<TeamDetail>} */
export function fetchTeam(id) {
  return http.get(`/teams/${id}`).then((res) => res.data)
}

/** 팀장. 이름·소개를 통째로 바꾼다. @returns {Promise<TeamDetail>} */
export function updateTeam(id, body) {
  return http.put(`/teams/${id}`, body).then((res) => res.data)
}

/** 팀장. 204. */
export function deleteTeam(id) {
  return http.delete(`/teams/${id}`).then(() => undefined)
}

/** 팀장. 이전 코드는 바로 무효이고 새 코드는 7일 뒤 만료된다 (WP-3 AC25). @returns {Promise<{ inviteCode: string, inviteCodeExpiresAt: string }>} */
export function regenerateInviteCode(id) {
  return http.post(`/teams/${id}/invite-code`).then((res) => res.data)
}

/** 404 TEAM_001, 409 TEAM_409·TEAM_002·TEAM_003, 400 COMMON_400(inviteCode). @returns {Promise<{ teamId: number }>} */
export function joinTeam(inviteCode) {
  return http.post('/teams/join', { inviteCode }).then((res) => res.data)
}

/** 팀 떠나기. 팀장이면 가장 먼저 가입한 팀원(상세 nextOwnerId)이 팀장이 되고, 혼자면 팀이 지워진다 (WP-3 AC13). 204. */
export function leaveTeam(id) {
  return http.delete(`/teams/${id}/members/me`).then(() => undefined)
}

/** 팀장 넘기기 (WP-3 AC12). 204. 404 TEAM_005, 400 COMMON_400(자기 자신), 403 TEAM_403. */
export function transferOwner(id, userId) {
  return http.put(`/teams/${id}/owner`, { userId }).then(() => undefined)
}

/** 팀장이 팀원을 내보낸다. 204. 404 TEAM_005, 400 COMMON_400(자기 자신). */
export function removeTeamMember(id, userId) {
  return http.delete(`/teams/${id}/members/${userId}`).then(() => undefined)
}

// ── 공유 분석·팀 이해도 (F-20b, docs/specs/F-20b-team-understanding.md 3절) ──

export const MAX_TEAM_ANALYSES = 10

/**
 * @typedef {{ attemptId: number, score: number, total: number, createdAt: string }} LastAttempt
 * @typedef {{ userId: number, nickname: string }} SharedBy
 * @typedef {{ analysisId: number, title: string | null, projectName: string, level: string,
 *   sharedBy: SharedBy, sharedAt: string, questionCount: number, solvedMemberCount: number,
 *   myLastAttempt: LastAttempt | null, canUnshare: boolean, contentOpen: boolean }} TeamAnalysis
 * @typedef {{ layer: string, questionCount: number, correctRate: number | null }} ModuleUnderstanding
 * @typedef {{ userId: number, nickname: string, role: TeamRole, shareLevel: ShareLevel, lastAttempt: LastAttempt | null,
 *   modules: { layer: string, correct: number, total: number }[] }} MemberUnderstanding
 * @typedef {{ analysisId: number, title: string | null, projectName: string, sharedBy: SharedBy,
 *   questionCount: number,
 *   memberCount: number, solvedMemberCount: number, modules: ModuleUnderstanding[],
 *   members: MemberUnderstanding[], totalsHidden: boolean }} TeamUnderstanding
 *   (totalsHidden: #454 합계로 "합계만" 팀원 한 명의 값을 알 수 있어 모듈 정답률을 null로 줌)
 */

/** 멤버. 공유 최신순, 최대 10개. 404 TEAM_404. @returns {Promise<TeamAnalysis[]>} */
export function fetchTeamAnalyses(id) {
  return http.get(`/teams/${id}/analyses`).then((res) => res.data)
}

/**
 * 내 DONE·퀴즈 있는 분석을 공유한다. `openContent`(WP-10 K5)면 팀원이 설명·개념·선별 파일도 읽는다.
 * 400 COMMON_400, 404 TEAM_404·ANALYSIS_404, 409 TEAM_009·TEAM_007·TEAM_008.
 * @returns {Promise<{ analysisId: number, sharedAt: string, openContent: boolean }>}
 */
export function shareTeamAnalysis(id, analysisId, { openContent = false } = {}) {
  return http.post(`/teams/${id}/analyses`, { analysisId, openContent }).then((res) => res.data)
}

/**
 * 공유한 사람만 내용 공개를 켜고 끈다 (WP-10 AC18). 400 COMMON_400, 403 TEAM_018, 404 TEAM_404·TEAM_006.
 * @returns {Promise<{ analysisId: number, openContent: boolean }>}
 */
export function updateTeamAnalysisOpen(id, analysisId, openContent) {
  return http.put(`/teams/${id}/analyses/${analysisId}`, { openContent }).then((res) => res.data)
}

/** 공유한 사람·팀장. 204. 403 TEAM_010, 404 TEAM_006. */
export function unshareTeamAnalysis(id, analysisId) {
  return http.delete(`/teams/${id}/analyses/${analysisId}`).then(() => undefined)
}

/** 멤버. 404 TEAM_404·TEAM_006. @returns {Promise<TeamUnderstanding>} */
export function fetchTeamUnderstanding(id, analysisId) {
  return http.get(`/teams/${id}/analyses/${analysisId}/understanding`).then((res) => res.data)
}

// ── 팀 기간 목표 (F-20c, docs/specs/F-20c-team-challenge.md 3절) ──

/**
 * @typedef {'UPCOMING' | 'ONGOING' | 'ENDED'} TeamChallengeStatus
 * @typedef {{ userId: number, nickname: string, role: TeamRole, attempt: LastAttempt | null,
 *   achieved: boolean }} TeamChallengeMember
 * @typedef {{ challengeId: number, analysisId: number, title: string | null, projectName: string,
 *   startDate: string, endDate: string, targetRate: number, status: TeamChallengeStatus,
 *   memberCount: number, solvedMemberCount: number, achievedMemberCount: number,
 *   achieved: boolean, members: TeamChallengeMember[], createdAt: string }} TeamChallenge
 */

/**
 * 멤버. 진행 중 → 예정 → 종료 순, 최대 20개. analysisId를 주면 그 분석의 목표만.
 * 404 TEAM_404. @returns {Promise<TeamChallenge[]>}
 */
export function fetchTeamChallenges(id, { analysisId } = {}) {
  const params = analysisId == null ? undefined : { analysisId }
  return http.get(`/teams/${id}/challenges`, { params }).then((res) => res.data)
}

/**
 * 팀장. body `{ analysisId, startDate, endDate, targetRate }` (날짜 YYYY-MM-DD).
 * 400 COMMON_400, 403 TEAM_403, 404 TEAM_006, 409 TEAM_011·TEAM_012. @returns {Promise<TeamChallenge>}
 */
export function createTeamChallenge(id, body) {
  return http.post(`/teams/${id}/challenges`, body).then((res) => res.data)
}

/** 팀장. 204. 403 TEAM_403, 404 TEAM_013. */
export function deleteTeamChallenge(id, challengeId) {
  return http.delete(`/teams/${id}/challenges/${challengeId}`).then(() => undefined)
}

// ── 팀 프로젝트·담당 폴더 (T-1a, docs/specs/T-1a-team-project.md 3절) ──

export const MAX_TEAM_PROJECTS = 3
export const MAX_OWNED_PATHS = 10

/**
 * @typedef {{ id: number, name: string, sourceUrl: string,
 *   createdBy: { userId: number, nickname: string }, createdAt: string,
 *   memberCount: number, analyzedMemberCount: number }} TeamProjectSummary
 * @typedef {{ correct: number, total: number }} CorrectCount
 * @typedef {{ userId: number, nickname: string, role: TeamRole, shareLevel: ShareLevel,
 *   analysis: { analysisId: number, level: string, versionNumber: number | null, createdAt: string } | null,
 *   hasQuiz: boolean, ownedPaths: string[], lastAttempt: LastAttempt | null,
 *   modules: { layer: string, correct: number, total: number }[],
 *   mine: CorrectCount | null, notMine: CorrectCount | null, missingPaths: string[] }} TeamProjectMember
 *   (missingPaths: WP-10 T7, 담당 폴더 가운데 그 멤버의 기준 분석에 없는 폴더)
 * @typedef {{ id: number, name: string, sourceUrl: string, createdAt: string,
 *   memberCount: number, analyzedMemberCount: number, solvedMemberCount: number,
 *   modules: { layer: string, correct: number, total: number, correctRate: number }[],
 *   members: TeamProjectMember[], me: { userId: number, analysisId: number | null, participating: boolean },
 *   ncsUnits: { code: string, name: string, subClass: string, correct: number, total: number, correctRate: number }[],
 *   totalsHidden: boolean }} TeamProjectDetail
 *   (ncsUnits: K-2b 능력단위별 이해도, 정답률 낮은 순. totalsHidden: #454 참이면 modules·ncsUnits가 빈 배열)
 */

/** 멤버. 등록 최신순, 최대 3개. 404 TEAM_404. @returns {Promise<TeamProjectSummary[]>} */
export function fetchTeamProjects(id, { signal } = {}) {
  return http.get(`/teams/${id}/projects`, { signal }).then((res) => res.data)
}

/**
 * 팀장. 400 COMMON_400(sourceUrl), 403 TEAM_403, 409 TEAM_014·TEAM_015.
 * @returns {Promise<{ id: number, name: string, sourceUrl: string, createdAt: string }>}
 */
export function createTeamProject(id, sourceUrl) {
  return http.post(`/teams/${id}/projects`, { sourceUrl }).then((res) => res.data)
}

/** 멤버. 404 TEAM_404·TEAM_016. @returns {Promise<TeamProjectDetail>} */
export function fetchTeamProject(id, projectId, { signal } = {}) {
  return http.get(`/teams/${id}/projects/${projectId}`, { signal }).then((res) => res.data)
}

/** 팀장. 204. 403 TEAM_403, 404 TEAM_016. */
export function deleteTeamProject(id, projectId) {
  return http.delete(`/teams/${id}/projects/${projectId}`).then(() => undefined)
}

/**
 * 멤버. 내 담당 폴더를 통째로 바꾼다. 400 COMMON_400(paths: 형식, 또는 내 기준 분석에 없는 폴더 "기준 분석에 없는 폴더예요: a, b"
 * WP-10 T7), 404 TEAM_016. @returns {Promise<{ paths: string[] }>} */
export function updateMyOwnership(id, projectId, paths) {
  return http.put(`/teams/${id}/projects/${projectId}/ownership`, { paths }).then((res) => res.data)
}

// ── 팀 프로젝트 참여·내 공개 수준 (WP-1 V1·T1, docs/specs/WP-1-visibility-security.md 3절) ──

/**
 * @typedef {'DETAIL' | 'SUMMARY' | 'HIDDEN'} ShareLevel
 * 멤버 행·이해도 행의 `shareLevel`. 본인이 아니고 DETAIL이 아니면 개인 값(analysis·lastAttempt·mine·notMine)이 null, modules가 [] (AC13).
 */

/**
 * 멤버. 이 저장소의 내 최신 DONE 분석(비공개 포함)을 이 팀 프로젝트의 기준 분석으로 연결한다 (멱등).
 * 404 TEAM_404(멤버 아님)·TEAM_016(없는 팀 프로젝트). @returns {Promise<{ participating: boolean }>}
 */
export function joinTeamProject(id, projectId) {
  return http.put(`/teams/${id}/projects/${projectId}/participation`).then((res) => res.data)
}

/** 멤버. 연결을 끊는다 (204, 멱등). 404 TEAM_404·TEAM_016. */
export function leaveTeamProject(id, projectId) {
  return http.delete(`/teams/${id}/projects/${projectId}/participation`).then(() => undefined)
}

/**
 * 멤버. 팀에서 내 퀴즈 결과 공개 수준을 바꾼다. 400 COMMON_400(목록 밖), 404 TEAM_404.
 * @param {ShareLevel} shareLevel
 * @returns {Promise<{ shareLevel: ShareLevel }>}
 */
export function updateShareLevel(id, shareLevel) {
  return http.put(`/teams/${id}/members/me/share-level`, { shareLevel }).then((res) => res.data)
}

// ── 팀 현황 (WP-10, docs/specs/WP-10-team-status.md 3절) ──

export const TEAM_STATUS_DAYS = [7, 30]

/**
 * @typedef {{ userId: number, nickname: string }} TeamMemberRef
 * @typedef {{ memberCount: number, countedMemberCount: number, analysisCount: number | null,
 *   quizCount: number | null, reviewCount: number | null, reviewDue: number | null, reviewDone: number | null,
 *   reviewDoneRate: number | null, ongoingChallengeCount: number, achievedChallengeCount: number,
 *   totalsHidden: boolean }} TeamStatusSummary
 *   (totalsHidden: #454 참이면 분석·퀴즈·복습 합계와 완료율이 null)
 * @typedef {{ userId: number, nickname: string, role: TeamRole, shareLevel: ShareLevel, me: boolean,
 *   ownedPaths: string[], lastStudyDate: string | null, quizCount: number | null,
 *   reviewCount: number | null, interviewAnswerCount: number | null,
 *   mine: CorrectCount | null, notMine: CorrectCount | null }} TeamMemberStatus
 *   (본인이 아니고 DETAIL이 아니면 개인 값이 null)
 * @typedef {{ path: string, owners: TeamMemberRef[], understoodCount: number | null,
 *   understoodBy: TeamMemberRef[], missing: boolean }} OwnershipFolder
 * @typedef {{ days: number, from: string, to: string, summary: TeamStatusSummary,
 *   projects: { id: number, name: string }[], projectId: number | null,
 *   members: TeamMemberStatus[], map: { folders: OwnershipFolder[] } | null }} TeamStatus
 */

/**
 * 멤버. 기간(7·30일) 팀 요약·멤버 행, projectId를 주면 담당 지도.
 * 400 COMMON_400(days·projectId), 404 TEAM_404·TEAM_016. @returns {Promise<TeamStatus>}
 */
export function fetchTeamStatus(id, { days, projectId, signal } = {}) {
  const params = {}
  if (days != null) params.days = days
  if (projectId != null) params.projectId = projectId
  return http.get(`/teams/${id}/status`, { params, signal }).then((res) => res.data)
}

// ── WP-10 P13 피어 질문 ──

export const PEER_QUESTION_MAX = 500
export const PEER_ANSWER_MAX = 2000

/**
 * @typedef {{ id: number, from: { userId: number, nickname: string }, to: { userId: number, nickname: string },
 *   question: string, projectId: number | null, path: string | null, answer: string | null,
 *   answeredAt: string | null, createdAt: string }} PeerQuestion
 */

/** 멤버. box = 'received'|'sent', 보낸 시각 최신순. 400 COMMON_400(box), 404 TEAM_404. @returns {Promise<PeerQuestion[]>} */
export function fetchPeerQuestions(id, box, { signal } = {}) {
  return http
    .get(`/teams/${id}/peer-questions`, { params: { box }, signal })
    .then((res) => res.data)
}

/**
 * 팀원에게 질문을 보낸다. 400 COMMON_400(question·path·toUserId), 404 TEAM_404·TEAM_005·TEAM_016, 409 TEAM_019.
 * @param {{ toUserId: number, question: string, projectId?: number | null, path?: string | null }} body
 * @returns {Promise<{ id: number, createdAt: string }>}
 */
export function sendPeerQuestion(id, body) {
  return http.post(`/teams/${id}/peer-questions`, body).then((res) => res.data)
}

/** 받은 사람만. 다시 보내면 고쳐 쓴다. 400 COMMON_400(answer), 403 TEAM_020, 404 TEAM_404·TEAM_021. @returns {Promise<PeerQuestion>} */
export function answerPeerQuestion(id, questionId, answer) {
  return http
    .put(`/teams/${id}/peer-questions/${questionId}/answer`, { answer })
    .then((res) => res.data)
}

/** 보낸 사람만. 204. 403 TEAM_022, 404 TEAM_404·TEAM_021. */
export function deletePeerQuestion(id, questionId) {
  return http.delete(`/teams/${id}/peer-questions/${questionId}`).then(() => undefined)
}

/**
 * @typedef {{ weeks: { from: string, to: string, correct: number, total: number }[],
 *   weakConcepts: { conceptId: number, name: string, wrong: number }[] }} MemberStatus
 */

/** 팀원 상세 서랍 (WP-10 AC27). 남의 것은 DETAIL만. 403 TEAM_023, 404 TEAM_404·TEAM_005. @returns {Promise<MemberStatus>} */
export function fetchMemberStatus(id, userId, { signal } = {}) {
  return http.get(`/teams/${id}/members/${userId}/status`, { signal }).then((res) => res.data)
}

// ── FR-1h 팀 히트맵·개인 레이더·작성 × 이해 (docs/specs/FR-1-flow-redesign.md 2.8절) ──

/** 히트맵·레이더 영역 순서 (BE `TeamArea`). */
export const TEAM_AREAS = ['FE', 'BE', 'NETWORK', 'CS', 'DB']

/**
 * @typedef {'FE' | 'BE' | 'NETWORK' | 'CS' | 'DB'} TeamArea
 * @typedef {{ module: string, area: TeamArea, understood: number, total: number }} HeatmapCell
 * @typedef {{ areas: TeamArea[], cells: HeatmapCell[], contributorCount: number, hidden: boolean }} TeamHeatmap
 *   (이름·아이디 없음. hidden이면 합계로 한 명을 알아낼 수 있어 cells가 비었다)
 * @typedef {{ area: TeamArea, label: string, mine: number | null, required: number,
 *   understood: number, total: number }} RadarAxis
 * @typedef {{ jobRole: string, jobRoleLabel: string, participating: boolean, axes: RadarAxis[] }} MyRadar
 * @typedef {{ userId: number | null, nickname: string | null, githubLogin: string | null, commits: number }} FileAuthor
 * @typedef {{ path: string, module: string, confirmed: boolean, authors: FileAuthor[] }} FileAuthors
 * @typedef {{ module: string, authorCount: number, explainerCount: number | null, onlyAuthorsKnow: boolean | null,
 *   busFactorOne: boolean, gap: boolean,
 *   suggestedFlowUnit: { analysisId: number, flowUnitId: number, title: string } | null,
 *   askUserIds: number[] }} ModuleAuthorship
 * @typedef {{ canSync: boolean, syncedAt: string | null,
 *   me: { participating: boolean, githubLogin: string | null },
 *   files: FileAuthors[], modules: ModuleAuthorship[] }} TeamAuthors
 */

/** 멤버. AC88·AC89. 404 TEAM_404·TEAM_016. @returns {Promise<TeamHeatmap>} */
export function fetchTeamHeatmap(id, projectId, { signal } = {}) {
  return http.get(`/teams/${id}/projects/${projectId}/heatmap`, { signal }).then((res) => res.data)
}

/** 본인만 (AC90). 404 TEAM_404·TEAM_016. @returns {Promise<MyRadar>} */
export function fetchMyRadar(id, projectId, { signal } = {}) {
  return http.get(`/teams/${id}/projects/${projectId}/me/radar`, { signal }).then((res) => res.data)
}

/** 자세히 공유 (AC91): 켜면 DETAIL, 끄면 SUMMARY(숨김이면 그대로). @returns {Promise<{ enabled: boolean, shareLevel: ShareLevel }>} */
export function updateShareDetail(id, enabled) {
  return http.put(`/teams/${id}/me/share-detail`, { enabled }).then((res) => res.data)
}

/** 내 GitHub 아이디 (AC98). 400 COMMON_400(githubLogin), 409 TEAM_025. @returns {Promise<{ githubLogin: string | null }>} */
export function updateMyGithubLogin(id, projectId, githubLogin) {
  return http
    .put(`/teams/${id}/projects/${projectId}/me/github-login`, { githubLogin })
    .then((res) => res.data)
}

/** 작성 × 이해 지도 (AC92~AC96). @returns {Promise<TeamAuthors>} */
export function fetchTeamAuthors(id, projectId, { signal } = {}) {
  return http.get(`/teams/${id}/projects/${projectId}/authors`, { signal }).then((res) => res.data)
}

/**
 * 만든 사람 불러오기 제한 시간. 서버는 파일을 차례로 받아 전체 마감 40초 뒤 저장까지 하므로 기본 15초보다 길게 둔다 (PR #607 Codex)
 */
export const AUTHOR_SYNC_TIMEOUT_MS = 60_000

/** GitHub에서 만든 사람 불러오기 (AC92). 409 TEAM_026(직접 지정), 503 TEAM_027. @returns {Promise<TeamAuthors>} */
export function syncTeamAuthors(id, projectId) {
  return http
    .post(`/teams/${id}/projects/${projectId}/authors/sync`, null, {
      timeout: AUTHOR_SYNC_TIMEOUT_MS,
    })
    .then((res) => res.data)
}

/** 만든 사람 저장 한 번에 보낼 수 있는 파일 수 (서버 검사와 같다) */
export const AUTHOR_SAVE_MAX_FILES = 30

/**
 * 만든 사람 확인·수정 저장 (AC93). 400 COMMON_400(files). 파일 1~30개 (더 많으면 쓰는 쪽이 나눠 보낸다).
 * @param {{ path: string, userIds: number[] }[]} files
 * @returns {Promise<TeamAuthors>}
 */
export function saveTeamAuthors(id, projectId, files) {
  return http.put(`/teams/${id}/projects/${projectId}/authors`, { files }).then((res) => res.data)
}
