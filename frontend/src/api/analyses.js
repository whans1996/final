import http from '@/api/http'
import { SHARE_TOKEN_HEADER, shareTokenOf } from '@/api/shareToken'
import { filenameFromDisposition } from '@/api/pitches'

// 분석 요청(ZIP F-05a·저장소 URL F-05b)·목록·진행 상태 (docs/specs/F-05a-analysis-request-zip.md·F-05b 3절)

// 10MB 업로드는 느린 회선에서 기본 15초를 넘길 수 있다
const UPLOAD_TIMEOUT_MS = 60000
// 코드 질문은 서버가 임베딩·답 생성(LLM 60초, 형식 오류면 1회 더, OpenAI·GMS 실패면 다음 공급자로 폴백)을 기다린 뒤 답한다 (WP-11 AC30, PR #444 Codex P1).
// 최악 대기 = 임베딩 + 2 × (OpenAI 60초 + GMS 60초) ≈ 240초 남짓이라 그보다 길게 둔다 (O-1b AC11, #506)
const QA_TIMEOUT_MS = 300_000

/**
 * multipart로 `file` 또는 `sourceUrl` 파트 하나와 `level`·`consent` 파트를 보낸다. file이 있으면 file을,
 * 없으면 sourceUrl을 보낸다. level을 생략하면 서버가 내 프로필 수준을 쓴다.
 * projectId가 있으면 그 프로젝트의 새 버전으로 분석한다 (P-1a AC1·AC4·AC5, 잘못되면 400 COMMON_400·404 PROJECT_404).
 * branch·subdir가 비어 있지 않으면 그 파트를 보낸다: 그 브랜치의 최신 커밋, 그 폴더 아래만 분석한다 (WP-4 AC22,
 * 형식이 틀리면 400 COMMON_400 details.branch·details.subdir).
 * onUploadProgress(percent 0~100)를 주면 올리는 동안 부른다 (WP-4 AC10). 접수 직후 status는 QUEUED (WP-4 AC6).
 * focus(WP-5 AC32, 200자 이하, 넘으면 400 COMMON_400 details.focus)가 비어 있지 않으면 `focus` 파트로 보낸다.
 * fullAnalysis(AX-1 AC1)를 주면 `fullAnalysis` 파트로 보낸다. 빼면 서버 기본(켬)이다.
 * @returns {Promise<{ analysisId: number, status: string, projectId: number }>} 202
 */
export function createAnalysis(
  { file, sourceUrl, level, consent, projectId, branch, subdir, focus, fullAnalysis },
  { onUploadProgress } = {},
) {
  const form = new FormData()
  if (file) form.append('file', file)
  else form.append('sourceUrl', sourceUrl)
  if (level) form.append('level', level)
  form.append('consent', String(consent))
  if (projectId != null) form.append('projectId', String(projectId))
  if (branch) form.append('branch', branch)
  if (subdir) form.append('subdir', subdir)
  if (focus) form.append('focus', focus)
  if (fullAnalysis != null) form.append('fullAnalysis', String(fullAnalysis))
  const config = { timeout: UPLOAD_TIMEOUT_MS }
  if (onUploadProgress) {
    config.onUploadProgress = (event) => {
      if (event.total)
        onUploadProgress(Math.min(100, Math.round((event.loaded / event.total) * 100)))
    }
  }
  return http.post('/analyses', form, config).then((res) => res.data)
}

/**
 * 최근 끝난 분석 20개의 소요 시간 중앙값 (WP-4 AC21). 표본이 3개 미만이면 typicalSeconds가 null이다.
 * @returns {Promise<{ typicalSeconds: number|null, sampleSize: number }>}
 */
export function fetchAnalysisEstimate() {
  return http.get('/analyses/estimate').then((res) => res.data)
}

/**
 * 내 분석 목록 (최신순). 항목에 memo(F-19)·hasQuiz(T-1a, 퀴즈 유무)가 있다.
 * keyword(제목·메모·프로젝트 이름, 50자까지)·status(DONE·RUNNING·FAILED 묶음)는 있을 때만 보낸다 (WP-11 U6 AC1~AC3).
 * @returns {Promise<{ items: object[], page: number, size: number, total: number }>}
 */
export function fetchAnalyses({ page, size, keyword, status }, { signal } = {}) {
  const params = { page, size }
  if (keyword) params.keyword = keyword
  if (status) params.status = status
  return http.get('/analyses', { params, signal }).then((res) => res.data)
}

/**
 * 진행 상태. 없거나 볼 수 없는 분석이면 404 ANALYSIS_404.
 * sourceUrl은 URL 분석의 저장소 주소이고 ZIP 분석이면 null이다 (FAILED 화면의 "저장소 보기", F-19 AC12).
 * overviewReady·selectedFileCount·explainedFileCount는 진행 단계 표시용이다 (F-28a AC7, 개수는 상세의 fileCount·explainedFileCount와 같은 정의).
 * queuePosition은 QUEUED일 때 대기 순번(아니면 null), recentFiles는 설명이 저장된 파일 경로(저장 순, 최대 30개)다 (WP-4 AC6·AC7).
 * @returns {Promise<{ analysisId: number, status: string, progress: number, errorCode: string|null, errorMessage: string|null, sourceUrl: string|null, updatedAt: string, quizStatus: 'GENERATING'|'READY'|'FAILED'|null, overviewReady: boolean, selectedFileCount: number, explainedFileCount: number, queuePosition: number|null, recentFiles: string[] }>}
 */
export function fetchAnalysisStatus(id) {
  return http.get(`/analyses/${id}/status`).then((res) => res.data)
}

/**
 * 내 분석에서 인덱스 상한으로 뺀 파일 (AU-1 AC16). 경로는 앞 200개만 폴더별로 묶어 준다. 남의 분석·삭제된 분석은 404 ANALYSIS_404.
 * @returns {Promise<{ total: number, shown: number, groups: { folder: string, count: number, paths: string[] }[] }>}
 */
export function fetchExcludedFiles(id) {
  return http.get(`/analyses/${id}/excluded-files`).then((res) => res.data)
}

/**
 * 진행 중(QUEUED~QUIZ)인 내 분석을 취소한다 (WP-4 AC9). 200과 상태 응답(status FAILED, errorCode ANALYSIS_021)을 준다.
 * 이미 끝났으면 409 ANALYSIS_020, 남의 것·없음이면 404 ANALYSIS_404.
 */
export function cancelAnalysis(id) {
  return http.post(`/analyses/${id}/cancel`).then((res) => res.data)
}

// 결과 조회 (F-06, docs/specs/F-06-overview-explanation.md 3절). 내 분석과 공개·완료된 남의 분석을 볼 수 있고 (F-19),
// 없거나 볼 수 없으면 404 ANALYSIS_404.

/**
 * 분석 상세 (overview·fileCount·explainedFileCount 포함). 진행 중이면 overview가 null일 수 있다.
 * sourceUrl은 URL 분석의 정규화한 저장소 주소이고 ZIP 분석이면 null이다 (F-05b AC12).
 * mine은 내 분석인지, owner는 주인 `{ id, nickname }`, memo는 주인에게만 온다 (남이면 null, F-19 AC9·AC11).
 * project는 묶인 프로젝트 `{ id, name }`, version은 버전 `{ id, number, commitSha, commitMessage, committedAt }`이고
 * 아직 버전이 없으면(FETCHING·FAILED) null이다 (P-1a AC12). 남의 분석이면 project·version 모두 null이다 (이슈 468). indexedFileCount·droppedFileCount는 커버리지이고 F-26a 이전 분석이면 null (F-28a AC7).
 * WP-5 AC32·AC34: focus(요청 때 적은 중점, 없으면 null), conceptStatus(개념 추출 결과 READY·EMPTY·FAILED·RUNNING, 이전 분석은 null),
 * conceptRerunsLeft(개념 다시 뽑기 남은 횟수).
 * @returns {Promise<{ focus: string|null, conceptStatus: 'READY'|'EMPTY'|'FAILED'|'RUNNING'|null, conceptRerunsLeft: number, id: number, title: string|null, memo: string|null, mine: boolean, owner: { id: number, nickname: string }, project: { id: number, name: string }|null, version: object|null, projectName: string|null, sourceType: string, sourceUrl: string|null, level: string, status: string, progress: number, isPublic: boolean, errorCode: string|null, errorMessage: string|null, createdAt: string, fileCount: number, explainedFileCount: number, indexedFileCount: number|null, droppedFileCount: number|null, overview: { summary: string, techStack: string[], layers: object[], readingOrder: object[], apis: { method: string, path: string, fileId: number, fileSelected?: boolean|null }[] }|null, quizStatus: 'GENERATING'|'READY'|'FAILED'|null, quizRegenerationsLeft: number, maxFlows: number }>}
 */
export function fetchAnalysis(id, { signal } = {}) {
  return http.get(`/analyses/${id}`, { signal }).then((res) => res.data)
}

/**
 * 선별 파일 목록 (id 오름차순 = 선별 우선순위). `{ selected: false }`면 분석 때 선별하지 않은 파일을 경로순으로 (F-28b AC1).
 * explainStatus는 요청 시 설명 상태(PENDING·DONE·FAILED), 요청한 적 없으면 null.
 * @returns {Promise<{ id: number, path: string, layer: string, role: string|null, summary: string|null, selected: boolean, explainStatus: string|null }[]>}
 */
export function fetchAnalysisFiles(id, { selected = true } = {}) {
  const url = `/analyses/${id}/files`
  const request = selected ? http.get(url) : http.get(url, { params: { selected: false } })
  return request.then((res) => res.data)
}

/**
 * 파일 하나 (content 포함). 그 분석의 파일이 아니면 404 ANALYSIS_001.
 * whyThisWay(왜 이렇게 썼나)·commonMisconception(흔한 오해)은 근거가 없거나 V21 이전 분석이면 null (F-27b AC5).
 * 선별 밖 파일도 연다 (F-28b AC2). selected·explainStatus는 목록과 같다.
 * unverifiedNames는 설명(모든 수준)의 백틱 이름 중 코드에 없는 것 (TR-1 AC7).
 * @returns {Promise<{ id: number, path: string, layer: string, role: string|null, summary: string|null, whyThisWay: string|null, commonMisconception: string|null, content: string, selected: boolean, explainStatus: string|null, unverifiedNames: string[] }>}
 */
export function fetchAnalysisFile(id, fileId) {
  return http.get(`/analyses/${id}/files/${fileId}`).then((res) => res.data)
}

/**
 * 설명이 없는 파일 하나를 AI로 설명해 달라고 요청한다 (F-28b AC3, 분석 주인만). 202와 explainStatus PENDING인 파일을 준다.
 * 끝났는지는 fetchAnalysisFile로 확인한다. 409 ANALYSIS_009(분석 진행 중)·ANALYSIS_010(이미 설명), 429 ANALYSIS_011(하루 한도).
 */
export function requestFileExplanation(id, fileId) {
  return http.post(`/analyses/${id}/files/${fileId}/explanation`).then((res) => res.data)
}

/**
 * 끝난 내 분석에 파일을 넣거나(true) 뺀다(false) (WP-5 AC30·AC31, 주인·DONE만). 200과 목록 항목 형식의 파일을 준다.
 * 넣을 때 설명이 없으면 서버가 설명을 요청해 explainStatus PENDING이다. 409 ANALYSIS_025(이미 30개)·ANALYSIS_026(마지막 1개)·
 * ANALYSIS_009(DONE 아님), 429 ANALYSIS_011(오늘 파일 설명 한도), 503 LLM_001, 404 ANALYSIS_404·ANALYSIS_001.
 * @returns {Promise<{ id: number, path: string, layer: string, role: string|null, summary: string|null, selected: boolean, explainStatus: string|null }>}
 */
export function updateFileSelected(id, fileId, selected) {
  return http.patch(`/analyses/${id}/files/${fileId}`, { selected }).then((res) => res.data)
}

// 실행 흐름 (F-07, docs/specs/F-07-execution-flow.md 3절). 생성은 비동기라 PENDING이 있으면 목록을 다시 불러 확인한다.

/**
 * 이 분석의 흐름 전체 (id 오름차순). DONE이 아니면 summary·steps가 null.
 * WP-5 AC1·AC2: 단계의 줄 범위(startLine·endLine, 못 찾으면 null)와 근거 등급(grade, 예전 응답에는 없을 수 있음)은 조회 때 붙는다.
 * 이슈 468: 남에게는 선별 밖 파일 단계의 path·symbol·fileId·layer가 null이고, 주인에게는 그 단계에도 fileId가 붙는다.
 * WP-5 AC23: scenario는 NORMAL(정상)·FAILURE(실패 경로). 실패 경로를 코드에서 못 찾으면 DONE이고 steps가 빈 배열이다 (AC25).
 * @returns {Promise<{ id: number, method: string, path: string, scenario: 'NORMAL'|'FAILURE', status: 'PENDING'|'DONE'|'FAILED', errorCode: string|null, errorMessage: string|null, summary: string|null, steps: { no: number, layer: string|null, fileId: number|null, path: string|null, symbol: string|null, title: string, description: string, startLine: number|null, endLine: number|null, grade: 'CODE'|'AI'|null }[]|null, webLayer: object|null, createdAt: string }[]>}
 */
export function fetchAnalysisFlows(id) {
  return http.get(`/analyses/${id}/flows`).then((res) => res.data)
}

/**
 * 개요 apis에서 고른 API의 흐름 생성을 요청한다. 202로 흐름 전체를 돌려준다.
 * WP-5 AC23·AC24: scenario는 NORMAL(정상, 빼면 이것)·FAILURE(실패 경로)이고 흐름 항목에도 scenario가 붙는다. 분석당 6개(FAILED 제외).
 * 400 COMMON_400·ANALYSIS_002·ANALYSIS_003, 409 ANALYSIS_409, 404 ANALYSIS_404, 429 ANALYSIS_019(FAILED 다시 시도 3회), 503 LLM_001.
 * @returns {Promise<object[]>} 흐름 전체 (fetchAnalysisFlows와 같은 형식, webLayer 포함)
 * @param {{ method: string, path: string, scenario?: 'NORMAL'|'FAILURE' }[]} endpoints
 */
export function requestAnalysisFlows(id, endpoints) {
  return http.post(`/analyses/${id}/flows`, { endpoints }).then((res) => res.data)
}

/**
 * 내 분석의 DONE·FAILED 흐름을 지운다 (204, WP-5 AC27). 상한 칸이 빈다.
 * PENDING이면 409 ANALYSIS_027, 그 분석의 흐름이 아니면 404 ANALYSIS_028, 없는·남의 분석 404 ANALYSIS_404.
 */
export function deleteFlow(id, flowId) {
  return http.delete(`/analyses/${id}/flows/${flowId}`).then(() => undefined)
}

// 개념 카드 (F-08, docs/specs/F-08-concept-extraction.md 3절). 없거나 남의 분석이면 404 ANALYSIS_404.

/**
 * 분석 코드에 쓰인 공개 카드와 위치. 검수 전 AI 초안은 수만 준다. 추출 전이면 빈 목록.
 * WP-7 AC28: 항목마다 source(AI·MANUAL), 주인에게만 hiddenConcepts(숨긴 연결, 아니면 빈 배열).
 * @returns {Promise<{ items: { concept: object, fileId: number|null, filePath: string|null, lineHint: string|null, contextNote: string|null, source: 'AI'|'MANUAL', startLine: number|null, endLine: number|null, grade: 'CODE'|'AI' }[], pendingCount: number, hiddenConcepts: { conceptId: number, name: string }[] }>}
 */
export function fetchAnalysisConcepts(id) {
  return http.get(`/analyses/${id}/concepts`).then((res) => res.data)
}

/**
 * 분석의 학습 경로 (UC-8 L2): 개념 탭 공개 카드와 그 공개 선수 개념(깊이 3, 10장까지, 학습함인 선수 제외)을 선수 관계 순서로.
 * 같은 단계는 난이도 → 선수 먼저 → 이름. status는 보는 회원 기준(비회원은 모두 TODO). 개념 탭과 같은 범위, 404 ANALYSIS_404.
 * @returns {Promise<{ steps: { order: number, stage: number, origin: 'CODE'|'PREREQ', concept: object, fileId: number|null, filePath: string|null, lineHint: string|null, startLine: number|null, endLine: number|null, prerequisiteIds: number[], status: 'LEARNED'|'READ'|'TODO' }[], nextConceptId: number|null, total: number, learned: number }>}
 */
export function fetchLearningPath(id) {
  return http.get(`/analyses/${id}/learning-path`).then((res) => res.data)
}

/**
 * 개념 추출이 실패(FAILED)·0개(EMPTY)였던 내 DONE 분석에서 개념만 다시 뽑는다 (202, WP-5 AC35). 끝났는지는 fetchAnalysis로 본다.
 * 분석당 2회를 넘으면 429 ANALYSIS_029, READY·RUNNING·null이면 409 ANALYSIS_030, DONE 아님 409 ANALYSIS_009, 503 LLM_001.
 * @returns {Promise<{ conceptStatus: 'RUNNING', conceptRerunsLeft: number }>}
 */
export function rerunConcepts(id) {
  return http.post(`/analyses/${id}/concepts/extract`).then((res) => res.data)
}

/**
 * 내 분석의 개념 연결 숨기기(true)·되살리기(false) (WP-7 AC28). 응답은 바뀐 개념 탭이다.
 * 주인이 아니면 404 ANALYSIS_404, 그 분석에 없는 연결이면 404 CONCEPT_404.
 * @param {number} id 분석 id
 * @param {number} conceptId
 * @param {boolean} hidden
 */
export function hideConceptLink(id, conceptId, hidden) {
  return http.patch(`/analyses/${id}/concepts/${conceptId}`, { hidden }).then((res) => res.data)
}

/**
 * 끝난 내 분석에 공개 카드를 직접 연결한다 (201, WP-7 AC28). 응답은 바뀐 개념 탭이다.
 * 이미 연결됐으면 409 ANALYSIS_023, 끝나지 않은 분석이면 409 ANALYSIS_024, 공개 카드가 아니면 404 CONCEPT_404.
 * @param {number} id 분석 id
 * @param {{ conceptId: number, fileId?: number }} body
 */
export function linkConcept(id, { conceptId, fileId }) {
  return http.post(`/analyses/${id}/concepts`, { conceptId, fileId }).then((res) => res.data)
}

/**
 * 이번 버전에서 바뀐 부분 (P-1b AC8·AC9, 주인만). DONE이 아니면 409 CHANGES_409, 남의 분석은 404.
 * @returns {Promise<{ base: { analysisId: number|null, versionId: number, versionNumber: number, commitSha: string|null, commitMessage: string|null, committedAt: string|null }|null,
 *   summary: { added: number, modified: number, removed: number, unchanged: number, reusedExplanations: number, newExplanations: number },
 *   files: { fileId: number, path: string, change: 'ADDED'|'MODIFIED', selected: boolean, explanationReused: boolean, role: string|null }[],
 *   removedPaths: string[], removedPathsTruncated: boolean,
 *   newConcepts: { conceptId: number, name: string, category: string, fileId: number|null, lineHint: string|null, contextNote: string|null }[],
 *   bases: { analysisId: number, versionNumber: number|null, level: 'BEGINNER'|'JUNIOR'|'SENIOR', createdAt: string }[] }>}
 * base(WP-11 AC16)를 주면 그 이전 분석과 비교한다. 고를 수 없는 base면 400 CHANGES_400.
 */
export function fetchAnalysisChanges(id, { base, signal } = {}) {
  const params = base != null ? { base } : undefined
  return http.get(`/analyses/${id}/changes`, { params, signal }).then((res) => res.data)
}

/**
 * 바뀐 파일 하나의 줄 차이 (WP-11 AC17, 주인만). base가 없으면 저장한 기준 분석과 비교한다.
 * 기준이 없거나 고를 수 없는 base면 400 CHANGES_400, 어느 쪽에도 없는 path면 404 ANALYSIS_404. 파일당 2,000줄까지(넘으면 truncated).
 * @returns {Promise<{ path: string, hunks: { oldStart: number, newStart: number, lines: { type: 'CONTEXT'|'ADDED'|'REMOVED', text: string }[] }[], truncated: boolean }>}
 */
export function fetchFileDiff(id, { path, base }, { signal } = {}) {
  const params = { path }
  if (base != null) params.base = base
  return http.get(`/analyses/${id}/changes/diff`, { params, signal }).then((res) => res.data)
}

/**
 * 분석 안 코드 검색 (WP-11 AC12·AC13). 경로·줄 내용에 q가 들어간 곳(대소문자 무시, 글자 그대로). 주인은 인덱스 전체, 그 밖은 선정 파일만.
 * q 2~50자가 아니면 400 COMMON_400, 진행 중이면 409 ANALYSIS_031. 파일당 5줄·전체 50곳까지(넘으면 truncated).
 * @returns {Promise<{ query: string, hits: { fileId: number, path: string, line: number|null, preview: string|null }[], truncated: boolean }>}
 */
export function searchAnalysisCode(id, q, { signal } = {}) {
  return http.get(`/analyses/${id}/search`, { params: { q }, signal }).then((res) => res.data)
}

/**
 * 분석 코드에 묻는다 (WP-11 K2 AC18·AC27·AC31). 주인은 인덱스 전체, 주인이 아니면(공개·비밀 링크) 선정 파일만 근거로 쓴다.
 * 비밀 링크로 연 분석이면 그 토큰을 헤더로 보낸다 (http 인터셉터는 GET에만 붙인다).
 * conversationId를 주면 그 대화의 다음 턴으로 이어 묻는다 (WP-15 AC8). 응답 conversationId는 새 대화면 이 질문 id.
 * 400 COMMON_400(대화 DONE 턴 10개면 details.conversationId), 404 ANALYSIS_404(없는·남의 대화 포함), 409 ANALYSIS_031·QA_409(같은 대화에 답을 기다리는 질문),
 * 429 QA_429, 502 QA_502(횟수 차감 없음), 503 LLM_001.
 * FR-1c AC28: room(OVERVIEW|MAP|LEARN|TALK)·context(서랍 맥락 FR-1 0.2절)를 함께 보내고, 배우기 방 + context.quizQuestionId면 힌트·되묻기로 답한다 (AC33).
 * 출처 kind는 CODE(파일:줄)·CARD(conceptId·ref)·NCS(ref)·RECORD(ref) (AC29·AC30).
 * @param {{ question: string, conversationId?: number|null, fileId?: number|null, startLine?: number|null, endLine?: number|null, presetKey?: 'entry'|'storage'|'errors'|null, room?: 'OVERVIEW'|'MAP'|'LEARN'|'TALK'|null, context?: { room?: string|null, fileId?: number|null, startLine?: number|null, endLine?: number|null, nodeId?: string|null, flowUnitId?: number|null, stepOrder?: number|null, quizQuestionId?: number|null, conceptId?: number|null, hint?: boolean|null }|null }} body
 * @returns {Promise<{ id: number, conversationId: number, question: string, answer: string, found: boolean, citations: { fileId: number|null, path: string|null, startLine: number|null, endLine: number|null, kind: 'CODE'|'CARD'|'NCS'|'RECORD', conceptId: number|null, ref: string|null }[], presetKey: string|null, room: string|null, context: object|null, createdAt: string }>}
 */
export function askQuestion(id, body, { signal } = {}) {
  const token = shareTokenOf(id)
  return http
    .post(`/analyses/${id}/questions`, body, {
      signal,
      timeout: QA_TIMEOUT_MS,
      headers: token ? { [SHARE_TOKEN_HEADER]: token } : undefined,
    })
    .then((res) => res.data)
}

/**
 * 그 분석에 내가 한 질문 (WP-11 AC29, 최신순, 쪽당 20).
 * @returns {Promise<{ items: object[], page: number, size: number, total: number }>}
 */
export function fetchQuestions(id, { page = 1, size = 20 } = {}, { signal } = {}) {
  return http
    .get(`/analyses/${id}/questions`, { params: { page, size }, signal })
    .then((res) => res.data)
}

/**
 * 그 분석의 내 코드 질문 대화 (WP-15 AC13, 마지막 질문 최신순, 쪽당 20). 답을 받은 턴이 없는 대화는 빠진다.
 * 401 AUTH_401, 404 ANALYSIS_404.
 * @returns {Promise<{ items: { conversationId: number, title: string, turns: number, lastAskedAt: string }[], page: number, size: number, total: number }>}
 */
export function fetchConversations(id, { page = 1, size = 20 } = {}, { signal } = {}) {
  return http
    .get(`/analyses/${id}/conversations`, { params: { page, size }, signal })
    .then((res) => res.data)
}

/**
 * 내 대화 하나의 답을 받은 턴 전부, 오래된 순 (WP-15 AC14). 없는·남의 대화는 404 ANALYSIS_404.
 * @returns {Promise<object[]>} askQuestion 응답과 같은 모양의 목록
 */
export function fetchConversation(id, conversationId, { signal } = {}) {
  return http
    .get(`/analyses/${id}/conversations/${conversationId}`, { signal })
    .then((res) => res.data)
}

/**
 * 내 대화를 지운다 (WP-15 AC14, 204). 오늘 쓴 질문 횟수는 돌아오지 않는다. 없는·남의 대화는 404 ANALYSIS_404,
 * 답을 기다리는 질문이 있으면 409 QA_409.
 * @returns {Promise<void>}
 */
export function deleteConversation(id, conversationId) {
  // 비밀 링크로 연 분석이면 토큰을 직접 붙인다 (http 인터셉터는 GET에만 붙인다, PR 리뷰)
  const token = shareTokenOf(id)
  return http
    .delete(`/analyses/${id}/conversations/${conversationId}`, {
      headers: token ? { [SHARE_TOKEN_HEADER]: token } : undefined,
    })
    .then(() => undefined)
}

/**
 * 분석을 Markdown 파일로 받는다 (WP-11 AC15, 주인만). 진행 중이면 409 ANALYSIS_031.
 * 에러 본문(JSON)은 http.js 인터셉터가 객체로 바꿔 두므로 errorMessage가 서버 문구를 꺼낸다.
 * @returns {Promise<{ blob: Blob, filename: string }>}
 */
export async function downloadAnalysisMarkdown(id, { level } = {}) {
  const res = await http.get(`/analyses/${id}/export`, {
    params: level ? { level } : undefined,
    responseType: 'blob',
  })
  return {
    blob: res.data,
    filename: filenameFromDisposition(res.headers?.['content-disposition']) ?? `analysis-${id}.md`,
  }
}

// 분석 관리 (F-19, docs/specs/F-19-analysis-manage.md 3절). 주인만 되고, 남의 분석·삭제·없음은 404 ANALYSIS_404.

/**
 * 제목·메모를 보낸 값으로 바꾼다 (빈 문자열은 null). 400 COMMON_400(title 100자·memo 1000자 초과).
 * @returns {Promise<object>} 바뀐 상세 (fetchAnalysis와 같은 형식)
 */
export function updateAnalysis(id, { title, memo }) {
  return http.patch(`/analyses/${id}`, { title, memo }).then((res) => res.data)
}

/**
 * 공개 여부. 공개는 DONE일 때만 되고 아니면 409 ANALYSIS_006.
 * @returns {Promise<{ id: number, isPublic: boolean }>}
 */
export function updateVisibility(id, isPublic) {
  return http.patch(`/analyses/${id}/visibility`, { isPublic }).then((res) => res.data)
}

/**
 * 공개 전 미리보기 (WP-1 AC7, 주인만). 남에게 보일 선별 파일과 가린 값(`[REDACTED]`) 수, 선별 밖(남에게 안 보이는) 파일 수.
 * DONE이 아니면 409 ANALYSIS_006, 남의 것·없으면 404 ANALYSIS_404.
 * @returns {Promise<{ files: { fileId: number, path: string, layer: string|null, redactedCount: number }[], hiddenFileCount: number, redactedCount: number }>}
 */
export function fetchVisibilityPreview(id) {
  return http.get(`/analyses/${id}/visibility/preview`).then((res) => res.data)
}

// 비밀 링크 (WP-1 P11·R3, docs/specs/WP-1-visibility-security.md 3절). 만들기·목록·취소는 주인만, 없거나 남의 것이면 404 ANALYSIS_404.

/**
 * 비밀 링크 만들기 (201). 토큰 원문은 이 응답에서만 온다. expiresInDays는 1·7·30 (밖이면 400 COMMON_400).
 * 활성 링크가 5개면 409 ANALYSIS_012, DONE이 아니면 409 ANALYSIS_006.
 * @returns {Promise<{ id: number, token: string, expiresAt: string }>}
 */
export function createShareLink(id, expiresInDays) {
  return http.post(`/analyses/${id}/share-links`, { expiresInDays }).then((res) => res.data)
}

/**
 * 비밀 링크 목록, 만든 최신순. 토큰은 오지 않는다.
 * @returns {Promise<{ id: number, createdAt: string, expiresAt: string, status: 'ACTIVE'|'EXPIRED'|'REVOKED' }[]>}
 */
export function fetchShareLinks(id) {
  return http.get(`/analyses/${id}/share-links`).then((res) => res.data)
}

/** 비밀 링크 취소 (204, 이미 취소돼도 204). 이 분석의 링크가 아니면 404 ANALYSIS_013. */
export function revokeShareLink(id, linkId) {
  return http.delete(`/analyses/${id}/share-links/${linkId}`).then(() => undefined)
}

/**
 * 토큰이 가리키는 분석 (비회원도). 토큰은 주소에 넣지 않고 X-Share-Token 헤더로만 보낸다 (AC19).
 * 만료·취소·볼 수 없는 분석이면 404 ANALYSIS_404.
 * @returns {Promise<{ analysisId: number, expiresAt: string }>}
 */
export function resolveShareLink(token) {
  return http
    .get('/share-links/current', { headers: { [SHARE_TOKEN_HEADER]: token } })
    .then((res) => res.data)
}

/** 삭제 (204). 진행 중이면 409 ANALYSIS_005. 퀴즈 풀이 기록은 남는다. */
export function deleteAnalysis(id) {
  return http.delete(`/analyses/${id}`).then(() => undefined)
}

// 구조 시각화 (F-21a, docs/specs/F-21a-structure-graph.md 3절). 없거나 볼 수 없는 분석이면 404 ANALYSIS_404.

/**
 * 파일 의존 그래프. 간선은 코드에서 확정한 연결만 오고, 확정하지 못한 연결은 unresolved에 사유와 함께 온다.
 * WP-5 AC15: scope 'all'이면 주인에게 인덱스 파일 전체(선별 밖은 selected=false)를 주고, 남의 분석은 선별 파일만 준다.
 * 잘못된 scope는 400 COMMON_400.
 * @param {number} id
 * @param {{ scope?: 'selected'|'all' }} [options]
 * @returns {Promise<{ nodes: { fileId: number, path: string, name: string, layer: string, role: string|null, summary: string|null, tags: string[], selected: boolean }[], edges: { from: number, to: number, type: 'IMPORT'|'MYBATIS'|'HTTP', line: number, grade: 'CODE'|'AI' }[], unresolved: { fileId: number, line: number, kind: string, reason: string, detail: string }[], edgesTruncated: boolean, unresolvedTruncated: boolean, nodesTruncated: boolean }>}
 */
export function fetchAnalysisStructure(id, { scope } = {}) {
  const url = `/analyses/${id}/structure`
  const request = scope ? http.get(url, { params: { scope } }) : http.get(url)
  return request.then((res) => res.data)
}

/**
 * 파일의 함수·메서드 선언 목록 (WP-5 AC16, 코드 지도 메서드 단계). 권한은 파일 하나 조회와 같다
 * (없거나 볼 수 없는 분석 404 ANALYSIS_404, 그 분석 파일이 아니거나 남에게 선별 밖 파일 404 ANALYSIS_001).
 * @returns {Promise<{ symbols: { name: string, kind: 'METHOD'|'CONSTRUCTOR'|'FUNCTION', startLine: number, endLine: number }[] }>}
 */
export function fetchFileSymbols(id, fileId) {
  return http.get(`/analyses/${id}/files/${fileId}/symbols`).then((res) => res.data)
}

// 실패 분석 재실행 (L-1a, docs/specs/L-1a-rerun-quiz-regenerate.md 3절). 주인만 되고, 남의 분석·삭제·없음은 404 ANALYSIS_404.

/**
 * FAILED로 끝난 내 URL 분석을 같은 설정으로 새 분석으로 다시 접수한다 (202). 실패한 분석은 삭제된다.
 * ZIP이거나 FAILED가 아니면 409 ANALYSIS_008, 오늘 한도를 넘으면 429 ANALYSIS_429.
 * @returns {Promise<{ analysisId: number, status: string }>}
 */
export function rerunAnalysis(id) {
  return http.post(`/analyses/${id}/rerun`).then((res) => res.data)
}

// 모든 파일 해설 (AX-1, docs/specs/AX-1-ai-full-file-analysis.md 3절).

/**
 * 전체 실행 진행 (AX-1 AC19). 볼 수 있는 사람이면 누구나, tokensUsed는 주인에게만 온다. 없거나 볼 수 없으면 404 ANALYSIS_404.
 * @returns {Promise<{ status: 'OFF'|'PENDING'|'RUNNING'|'DONE'|'PARTIAL'|'FAILED', phase: string|null, phases: { phase: string, status: string, done: number, total: number, failed: number }[], tokensUsed: number|null, errorCode: string|null, startedAt: string|null, updatedAt: string|null }>}
 */
export function fetchFullRun(id) {
  return http.get(`/analyses/${id}/full-run`).then((res) => res.data)
}

/**
 * 전체 실행 켜기·빠진 것 다시 채우기 (주인, 202). 분석이 DONE이 아니면 409 ANALYSIS_033, 이미 진행 중이면 409 ANALYSIS_034,
 * 예산 소진이면 503 LLM_001, 남의 분석이면 404 ANALYSIS_404.
 */
export function startFullRun(id) {
  return http.post(`/analyses/${id}/full-run`).then((res) => res.data)
}

/**
 * 층 → 모듈 → 파일 지도 (AX-1 AC18·AC21). 주인이 아니면 선별 파일과 그 모듈·층만 온다.
 * 주인이고 비교할 이전 분석이 있으면 base·파일 change·모듈 changed·deletedFiles가 붙는다 (AC32·AC33. "바뀐 파일만"은 화면이 거른다).
 * @returns {Promise<{ fullRunStatus: string, base: { analysisId: number, versionNumber: number|null }|null, layers: { group: 'SCREEN'|'API'|'SERVICE'|'DATA'|'CONFIG'|'TEST'|'OTHER', label: string, summary: string|null, grounded: boolean, fileCount: number, modules: { key: string, name: string, summary: string|null, grounded: boolean, fileCount: number, changed: 'ADDED'|'MODIFIED'|null, files: { fileId: number, path: string, name: string, layer: string, kind: string, selected: boolean, role: string|null, summarySource: 'EXPLANATION'|'DIGEST'|null, tags: string[], grounded: boolean, change: 'ADDED'|'MODIFIED'|null }[] }[] }[], deletedFiles: { path: string, moduleKey: string }[] }>}
 */
export function fetchAnalysisMap(id, { base } = {}) {
  // base: 예전 바뀐 부분 주소의 기준 분석 (AC42). 고를 수 없는 값이면 BE가 기본 기준을 쓴다
  const params = base != null ? { base } : undefined
  return http.get(`/analyses/${id}/map`, { params }).then((res) => res.data)
}

/**
 * 모든 요청 경로 (AX-1 AC24). 엔드포인트마다 코드로 이은 단계(FE 호출 → 컨트롤러 → 서비스 → 매퍼 → XML)와 AI 단계 문장.
 * 주인이 아니면 단계 파일이 모두 선별 파일인 경로만 온다. 볼 수 없으면 404 ANALYSIS_404.
 * @returns {Promise<{ status: 'OFF'|'PENDING'|'RUNNING'|'DONE'|'PARTIAL'|'SKIPPED'|'FAILED', routes: { method: string, path: string, grounded: boolean, steps: { order: number, layer: string, fileId: number, path: string, symbol: string|null, startLine: number|null, endLine: number|null, sentence: string|null, grounded: boolean }[] }[] }>}
 */
export function fetchRoutes(id) {
  return http.get(`/analyses/${id}/routes`).then((res) => res.data)
}

/**
 * 파일 간단 해설 (AX-1 AC20). 주인, 또는 선별 파일이면 볼 수 있는 사람. 파일·요약이 없으면 404 ANALYSIS_001.
 * testedBy는 이 파일을 대상으로 하는 테스트(AC26), previous는 기준 분석에서 내용이 달랐던 같은 경로 파일의 요약(AC32, 주인만).
 * @returns {Promise<{ fileId: number, kind: string, role: string|null, summary: string|null, tags: string[], symbols: string[], evidence: { startLine: number, endLine: number, symbol: string|null }[], grounded: boolean, verifies: string|null, targets: string[], schemaChange: string[]|null, testedBy: { fileId: number, path: string, verifies: string|null }[], previous: { summary: string, analysisId: number }|null }>}
 */
export function fetchFileDigest(id, fileId) {
  return http.get(`/analyses/${id}/files/${fileId}/digest`).then((res) => res.data)
}

// ── 파일 단위 내 말로 설명 (AX-1 AC35·AC37~AC39). 지우기는 카드 단위 deleteSelfExplanation(api/concepts) ──

/**
 * 파일 하나를 내 말로 쓴 글과 근거 줄(0~5개)을 보내 첨삭을 요청한다 (202, 하루 한도는 카드 단위와 합산 CONCEPT_004,
 * 글 30~1000자·근거 줄 개수·범위 COMMON_400, 남의 분석 ANALYSIS_404, DONE 전 ANALYSIS_033).
 * @param {{ text: string, citedLines: { startLine: number, endLine: number }[] }} body
 * @returns {Promise<{ id: number, status: 'PENDING' }>}
 */
export function requestFileSelfExplanation(analysisId, fileId, body) {
  return http
    .post(`/analyses/${analysisId}/files/${fileId}/self-explanations`, body)
    .then((res) => res.data)
}

/**
 * 그 파일의 내 설명 (지운 것 빼고 최근 순 5개). PENDING이 있으면 2초마다 다시 부른다.
 * @returns {Promise<{ items: { id: number, fileId: number, status: 'PENDING'|'DONE'|'FAILED', text: string,
 *   citedLines: { startLine: number, endLine: number }[],
 *   result: { items: { verdict: 'CORRECT'|'PARTIAL'|'MISSING'|'WRONG', quote: string|null, comment: string,
 *     startLine: number|null, endLine: number|null }[], feedback: string } | null,
 *   errorCode: string | null, requestedAt: string }[] }>}
 */
export function fetchFileSelfExplanations(analysisId, fileId) {
  return http
    .get(`/analyses/${analysisId}/files/${fileId}/self-explanations`)
    .then((res) => res.data)
}

// ── 학습 길 진행 (UX-7 AC49~AC51). 진행은 요청한 회원 기준이다 ──

/**
 * 읽기·정리·풀기·말하기 진행과 다음 할 일 하나. 로그인 필요, 볼 수 없는 분석이면 404 ANALYSIS_404.
 * next.kind: TOUR(지도 따라 읽기) · FILE(targetId 파일) · CONCEPT(targetId 카드) · QUIZ · INTERVIEW · DONE
 * @returns {Promise<{ read: { tourDone: boolean, readFiles: number, totalFiles: number, goal: number, readFileIds: number[], done: boolean },
 *   organize: { checked: number, goal: number, linked: number, done: boolean },
 *   solve: { answered: number, total: number, submitted: boolean, done: boolean },
 *   speak: { answered: number, goal: number, questions: number, available: boolean, done: boolean },
 *   next: { kind: 'TOUR'|'FILE'|'CONCEPT'|'QUIZ'|'INTERVIEW'|'DONE', targetId: number|null, name: string|null } }>}
 */
export function fetchJourney(id, { signal } = {}) {
  return http.get(`/analyses/${id}/journey`, { signal }).then((res) => res.data)
}

/** 코드 지도 따라 읽기를 끝냈다고 남긴다 (멱등). 바뀐 진행을 돌려준다 */
export function completeJourneyTour(id) {
  return http
    .put(`/analyses/${id}/journey/tour`, null, { headers: shareHeaders(id) })
    .then((res) => res.data)
}

/** 파일 읽음(read=true)·취소(false). 볼 수 없는 파일이면 404 ANALYSIS_001. 바뀐 진행을 돌려준다 */
export function markJourneyFile(id, fileId, read) {
  return http
    .put(`/analyses/${id}/journey/files/${fileId}`, { read }, { headers: shareHeaders(id) })
    .then((res) => res.data)
}

/** 비밀 링크로 연 분석이면 학습 길 쓰기(PUT)에도 토큰을 붙인다 (GET은 http가 붙인다) */
function shareHeaders(id) {
  const token = shareTokenOf(id)
  return token ? { [SHARE_TOKEN_HEADER]: token } : undefined
}

// ── 실무 수준으로 고쳐 보기 (UX-7 AC89), 포트폴리오 Markdown (AC90). 규칙으로 만들고 AI를 쓰지 않는다 ──

/**
 * 선정 파일에서 규칙으로 찾은 고쳐 볼 곳 (최대 3개, 중요한 규칙 먼저). 로그인 필요, 볼 수 없는 분석이면 404 ANALYSIS_404.
 * 비밀값 규칙(HARDCODED_SECRET)은 값 없이 줄 번호만 준다.
 * @returns {Promise<{ tasks: Array<{ rule: 'HARDCODED_SECRET'|'MYBATIS_RAW_PARAM'|'EMPTY_CATCH'|'TRANSACTIONAL_SELF_CALL'|'FIELD_INJECTION'|'TEST_WITHOUT_ASSERT'|'SYSTEM_OUT'|'CONSOLE_LOG'|'SELECT_STAR',
 *   title: string, why: string, fixHint: string, fileId: number, path: string, startLine: number, endLine: number }> }>}
 */
export function fetchPracticeTasks(id, { signal } = {}) {
  return http.get(`/analyses/${id}/practice-tasks`, { signal }).then((res) => res.data)
}

/**
 * 포트폴리오 Markdown(요약·스택·Mermaid 한 장 그림·증명된 역량·내가 답한 면접 질문)을 받는다. 주인·완료 분석만,
 * 남의 분석은 404 ANALYSIS_404, 끝나지 않은 분석은 409 ANALYSIS_031. 소개 자료(pitches.js downloadPortfolio)와 다른 파일이다.
 * @returns {Promise<{ blob: Blob, filename: string }>}
 */
export async function downloadAnalysisPortfolio(id) {
  const res = await http.get(`/analyses/${id}/portfolio.md`, { responseType: 'blob' })
  return {
    blob: res.data,
    filename: filenameFromDisposition(res.headers?.['content-disposition']) ?? `portfolio-${id}.md`,
  }
}

// ── 흐름 단원 (UX-8, docs/specs/UX-8-interview-flow-units.md 3절). 확인 문제 제출은 submitQuizAttempt(api/quizzes), 면접 답은 기존 면접 API ──

/**
 * 핵심 흐름 목록과 진행 (3.1). 볼 수 있는 사람이면 누구나(비회원 공개 분석 포함), 비주인은 선별 파일만 거친 흐름만 온다.
 * ui: FLOW_UNITS | CLASSIC(되돌리기 스위치 꺼짐). status: OFF·PENDING·RUNNING·DONE·PARTIAL·NONE. 없거나 볼 수 없으면 404 ANALYSIS_404.
 * @returns {Promise<{ ui: 'FLOW_UNITS'|'CLASSIC', status: 'OFF'|'PENDING'|'RUNNING'|'DONE'|'PARTIAL'|'NONE',
 *   summary: { total: number, explained: number },
 *   units: { id: number, no: number, title: string, oneLine: string|null, method: string, path: string, stepCount: number, grounded: boolean,
 *     progress: { read: boolean, checked: boolean, explained: boolean, interviewAnswered: number },
 *     nextStage: 'READ'|'CHECK'|'EXPLAIN'|'INTERVIEW'|'DONE' }[] }>}
 */
export function fetchFlowUnits(id, { signal } = {}) {
  return http.get(`/analyses/${id}/flow-units`, { signal }).then((res) => res.data)
}

/**
 * 흐름 만들기 (3.2, 주인, 202 { status: 'PENDING' }. 곧바로 목록 status가 PENDING이 된다). 404 ANALYSIS_404 ·
 * 409 ANALYSIS_033(DONE 아님)·ANALYSIS_034(전체 실행 진행 중)·ANALYSIS_035(이미 있음)·ANALYSIS_036(요청 경로 없음) · 503 LLM_001.
 */
export function startFlowUnits(id) {
  return http.post(`/analyses/${id}/flow-units`).then((res) => res.data)
}

/**
 * 선택 단원 만들기 (FR-1d AC46, 주인). 지도 방에서 고른 파일 1~5개(fileIds) 또는 모듈 경로(modulePath)로
 * CUSTOM_UNIT 흐름 단원을 만든다. 202 { unitId, status }. 400 고른 파일 0개·6개 이상 · 429 ANALYSIS_038(하루 3개).
 * @param {number} id
 * @param {{ fileIds?: number[], modulePath?: string }} body
 */
export function createCustomFlowUnit(id, body) {
  return http.post(`/analyses/${id}/flow-units/custom`, body).then((res) => res.data)
}

/**
 * 흐름 하나 (3.3): 단계·확인 문항(정답 없음)·면접 질문·내 말로 설명 마지막 결과·진행. 비주인은 checks·interview·selfExplanation이 available=false.
 * 404 ANALYSIS_404(분석) / ANALYSIS_037(흐름 없음·볼 수 없음).
 * @returns {Promise<{ id: number, no: number, title: string, oneLine: string|null, method: string, path: string, grounded: boolean,
 *   steps: { order: number, layer: string, fileId: number, path: string, symbol: string|null, startLine: number|null, endLine: number|null,
 *     sentence: string|null, why: string|null, grounded: boolean }[],
 *   checks: { available: boolean, quizId: number|null, questions: { id: number, type: string, question: string, code: string|null,
 *     choices: string[], stepOrder: number|null, lastResult: 'CORRECT'|'WRONG'|null }[] },
 *   interview: { available: boolean, questions: { id: number, question: string, stepOrders: number[], lastGrade: string|null }[] },
 *   selfExplanation: { available: boolean, last: { id: number, status: 'PENDING'|'DONE'|'FAILED', passed: boolean|null }|null },
 *   progress: { read: boolean, checked: boolean, explained: boolean, interviewAnswered: number },
 *   nextStage: 'READ'|'CHECK'|'EXPLAIN'|'INTERVIEW'|'DONE' }>}
 */
export function fetchFlowUnit(id, unitId, { signal } = {}) {
  return http.get(`/analyses/${id}/flow-units/${unitId}`, { signal }).then((res) => res.data)
}

/** 흐름을 다 읽었다고 남긴다 (3.4, 로그인, 멱등, 남의 공유 분석은 X-Share-Token). 응답 { read: true } */
export function markFlowUnitRead(id, unitId) {
  return http
    .put(`/analyses/${id}/flow-units/${unitId}/read`, { read: true }, { headers: shareHeaders(id) })
    .then((res) => res.data)
}

/**
 * 흐름을 내 말로 쓴 글(30~1,000자)로 첨삭을 요청한다 (3.6, 주인, 202 { id, status: 'PENDING' }).
 * 400 COMMON_400(글 길이) · 401 AUTH_401 · 404 ANALYSIS_404·ANALYSIS_037 · 409 ANALYSIS_033 ·
 * 429 CONCEPT_004(카드·파일·흐름 합산 하루 20회) · 503 LLM_001. 화면은 서버 메시지를 그대로 보인다.
 */
export function requestFlowSelfExplanation(id, unitId, text) {
  return http
    .post(`/analyses/${id}/flow-units/${unitId}/self-explanations`, { text })
    .then((res) => res.data)
}

/**
 * 그 흐름의 내 설명 최근 5개 (3.7, 주인). PENDING이면 2초마다 다시 부른다.
 * @returns {Promise<{ items: { id: number, flowUnitId: number, status: 'PENDING'|'DONE'|'FAILED', text: string, passed: boolean|null,
 *   result: { items: { verdict: 'CORRECT'|'PARTIAL'|'MISSING'|'WRONG', quote: string|null, comment: string, stepOrder: number|null,
 *     startLine: number|null, endLine: number|null }[], feedback: string }|null, errorCode: string|null, requestedAt: string }[] }>}
 */
export function fetchFlowSelfExplanations(id, unitId) {
  return http.get(`/analyses/${id}/flow-units/${unitId}/self-explanations`).then((res) => res.data)
}
