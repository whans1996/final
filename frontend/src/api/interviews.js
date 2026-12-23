import http from './http'

// 면접 예상 질문 (I-1a, docs/specs/I-1a-interview-prep.md 3절). 생성은 비동기라 PENDING이면 다시 불러 확인한다.
// 둘 다 내 분석만: 없거나 남의·삭제된 분석이면 404 ANALYSIS_404.

/**
 * 분석 하나의 면접 질문. 요청한 적이 없으면 status NONE, DONE이 아니면 questions가 null.
 * @param {number} analysisId
 * @param {{ signal?: AbortSignal }} [options]
 * @returns {Promise<{ analysisId: number, status: 'NONE'|'PENDING'|'DONE'|'FAILED', errorCode: string|null, errorMessage: string|null, regenerationsLeft: number, generatedAt: string|null, ownedPaths: string[]|null, teamProject: boolean, answeredQuestionCount: number, archivedSetCount: number, questions: object[]|null }>}
 */
export function fetchInterview(analysisId, { signal } = {}) {
  return http.get(`/analyses/${analysisId}/interview`, { signal }).then((res) => res.data)
}

/**
 * 다시 만들기로 보관한 지난 질문 묶음과 그때 쓴 답·피드백 (이슈 460, 읽기 전용). 최근 묶음 먼저.
 * @returns {Promise<Array<{generation: number, archivedAt: string, questions: Array}>>}
 */
export function fetchInterviewArchives(analysisId) {
  return http.get(`/analyses/${analysisId}/interview/archives`).then((res) => res.data)
}

/**
 * 처음 만들기·FAILED 다시 시도·DONE 다시 만들기를 요청한다. 202로 PENDING 응답을 준다.
 * 이슈 473: 다시 만들기가 실패하면 이전 묶음으로 DONE에 돌아오고 errorCode·errorMessage만 남는다 (DONE이어도 errorCode가 있을 수 있다).
 * 409 INTERVIEW_409(분석 미완료·이미 만드는 중), 429 INTERVIEW_429(다시 만들기 횟수 소진).
 * @param {number} analysisId
 */
export function requestInterview(analysisId) {
  return http.post(`/analyses/${analysisId}/interview`).then((res) => res.data)
}

// 면접 답·AI 피드백 (I-1b, docs/specs/I-1b-interview-feedback.md 3절). 생성은 비동기라 PENDING이면 fetchAnswer로 다시 확인한다.
// 모두 내 분석의 질문·답만: 없거나 남의·삭제된 분석이면 404 INTERVIEW_404.

/** 답 길이 (앞뒤 공백을 뗀 뒤, 서버 AC6과 같다). */
export const ANSWER_MIN = 10
export const ANSWER_MAX = 2000

/**
 * @typedef {{ quote: string, correction: string, concept: { id: number, name: string }|null }} ConceptError
 * @typedef {{ conceptId: number, conceptName: string|null, action: 'ADDED'|'ALREADY_PLANNED'|'CARD_PENDING'|'NO_CARD', planDate: string|null }} FeedbackReview
 * @typedef {{ grade: 'GOOD'|'PARTIAL'|'WEAK', coveredPoints: number[], missedPoints: number[], conceptErrors: ConceptError[], advice: string, review: FeedbackReview[], hint: string|null, followUp: string|null }} InterviewFeedback
 * @typedef {{ id: number, questionId: number, status: 'PENDING'|'DONE'|'FAILED', answer: string, errorCode: string|null, errorMessage: string|null, createdAt: string, feedbackAt: string|null, feedback: InterviewFeedback|null, version: number, followUpOf: number|null, followUpQuestion: string|null, followUpNo: number|null, followUpKeyPoints: string[]|null, elapsedSeconds: number|null }} InterviewAnswer
 */

/**
 * 질문에 답을 보낸다. 202로 PENDING 답을 준다.
 * 400 COMMON_400(details.answer 길이), 409 INTERVIEW_001(질문을 다시 만드는 중·그 질문에 PENDING 답이 있음),
 * 429 INTERVIEW_002(오늘 면접 답 피드백 하루 한도 소진, F-28a).
 * 꼬리 질문에 답하면 `followUpOf`(원래 답 id), 타이머를 켰으면 `elapsedSeconds`(0~3600)를 함께 보낸다 (WP-9 AC35).
 * 원래 답이 맞지 않으면 400 details.followUpOf.
 * 저장한 꼬리 질문(질문의 followUps)에 답하면 `followUpNo`(1~3)를 보낸다 (AU-1 AC45, followUpOf와 함께 쓰지 않는다).
 * 받아쓴 글로 답하면 `source: 'VOICE'`와 브라우저가 잰 `delivery`를 함께 보낸다 (FR-1e AC60·AC61, 없으면 서버가 TEXT로 본다).
 * @param {number} questionId
 * @param {string} answer
 * @param {{ followUpOf?: number|null, followUpNo?: number|null, elapsedSeconds?: number|null, source?: 'TEXT'|'VOICE', delivery?: { syllablesPerMinute: number|null, longPauses: number|null, fillers: number }|null }} [options]
 * @returns {Promise<InterviewAnswer>}
 */
export function submitAnswer(
  questionId,
  answer,
  {
    followUpOf = null,
    followUpNo = null,
    elapsedSeconds = null,
    source = null,
    delivery = null,
  } = {},
) {
  const body = { answer }
  if (source != null) body.source = source
  if (delivery != null) body.delivery = delivery
  if (followUpOf != null) body.followUpOf = followUpOf
  if (followUpNo != null) body.followUpNo = followUpNo
  if (elapsedSeconds != null) body.elapsedSeconds = elapsedSeconds
  return http.post(`/interview-questions/${questionId}/answers`, body).then((res) => res.data)
}

/** 답 하나와 피드백. @returns {Promise<InterviewAnswer>} */
export function fetchAnswer(answerId, { signal } = {}) {
  return http.get(`/interview-answers/${answerId}`, { signal }).then((res) => res.data)
}

/** FAILED 답의 피드백을 다시 만든다 (202 PENDING). FAILED가 아니면 409 INTERVIEW_001, 하루 한도 소진은 429 INTERVIEW_002 (F-28a). @returns {Promise<InterviewAnswer>} */
export function retryAnswer(answerId) {
  return http.post(`/interview-answers/${answerId}/retry`).then((res) => res.data)
}

/** 받아쓰기 응답을 기다리는 시간 (FR-1e). 서버 공급자 대기가 60초라 그보다 조금 길게 둔다. */
export const TRANSCRIBE_TIMEOUT_MS = 70000

/** 녹음 MIME 기본형 → 파일 확장자 (서버가 받는 webm·ogg·mp4·m4a). */
function audioExtension(type) {
  const base = (type ?? '').split(';')[0].trim().toLowerCase()
  if (base === 'audio/ogg') return 'ogg'
  if (base === 'audio/mp4') return 'mp4'
  if (base === 'audio/m4a' || base === 'audio/x-m4a') return 'm4a'
  return 'webm'
}

/**
 * 녹음한 답을 글로 받아쓴다 (FR-1e AC59). 음성은 서버에 저장되지 않고 받아쓴 뒤 버려진다.
 * 400 SPEECH_400(형식·길이), 404 INTERVIEW_404, 409 SPEECH_409(앞서 보낸 받아쓰기가 진행 중),
 * 413 SPEECH_413·COMMON_413(10MB 초과), 429 SPEECH_429(오늘 받아쓰기 한도)·COMMON_429(업로드 몰림),
 * 502 SPEECH_502(받아쓰기 실패, 횟수 차감 없음), 503 LLM_001.
 * @param {number} questionId
 * @param {Blob} audio webm·ogg·mp4·m4a, 10MB·3분 이하
 * @param {number|null} durationSeconds 브라우저가 잰 녹음 길이(초)
 * @returns {Promise<{ text: string, durationSeconds: number|null, sample: boolean }>} sample이면 연습용 서버의 예시 글
 */
export function transcribeAnswer(questionId, audio, durationSeconds = null) {
  return postRecording(`/interview-questions/${questionId}/transcriptions`, audio, durationSeconds)
}

/**
 * 흐름 "내 말로" 단계의 녹음을 받아쓴다 (UX-17 AC32). 규칙·응답은 transcribeAnswer와 같고 하루 횟수도 함께 센다.
 * 404 ANALYSIS_404·ANALYSIS_037, 409 SPEECH_409·ANALYSIS_033
 */
export function transcribeFlowExplanation(analysisId, unitId, audio, durationSeconds = null) {
  return postRecording(
    `/analyses/${analysisId}/flow-units/${unitId}/transcriptions`,
    audio,
    durationSeconds,
  )
}

function postRecording(url, audio, durationSeconds) {
  const data = new FormData()
  data.append('audio', audio, `answer.${audioExtension(audio.type)}`)
  if (durationSeconds != null) data.append('durationSeconds', String(durationSeconds))
  return http.post(url, data, { timeout: TRANSCRIBE_TIMEOUT_MS }).then((res) => res.data)
}
