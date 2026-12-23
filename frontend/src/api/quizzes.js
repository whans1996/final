import http from '@/api/http'

// 코드 이해 퀴즈 (F-14, docs/specs/F-14-code-quiz.md 3절). 로그인 필요 · 본인 분석만.

/**
 * 분석의 퀴즈 (정답·해설·개념은 담지 않는다). 남의·없는 분석이면 404 ANALYSIS_404, 퀴즈가 없으면 404 QUIZ_404.
 * @returns {Promise<{ quizId: number, analysisId: number, questions: { id: number, no: number, question: string, choices: string[], type: 'MCQ' | 'OX' | 'CODE_BLANK', code: string | null, origin: 'PIPELINE' | 'EXPANDED' }[], lastAttempt: { attemptId: number, score: number, total: number, createdAt: string } | null, owner: boolean, hiddenQuestions: { id: number, question: string, invalidated: boolean }[] }>}
 */
export function fetchAnalysisQuiz(analysisId) {
  return http.get(`/analyses/${analysisId}/quiz`).then((res) => res.data)
}

/**
 * 풀이 제출·채점 (201). 틀린 문항의 공개 개념은 내일부터 빈 날짜의 복습 계획에 들어간다 (reviewAdded).
 * 문항마다 복습 처리 review(L-1c): { action: ADDED|ALREADY_PLANNED|CARD_PENDING|NO_CARD|COMPLETED|RESET, planDate, grade, nextPlanDate } 또는 null.
 * WP-7 AC5: 확신하고 틀리면 RESET(그 카드 TODO를 내일·단계 0으로), COMPLETED면 grade(GOOD·HARD)와 다음 복습 날짜 nextPlanDate.
 * @param {{ questionId: number, selectedIndex: number, confident?: boolean }[]} answers 문항마다 정확히 한 번 (confident 생략은 false). partial이면 일부 문항만
 * @returns {Promise<{ attemptId: number, score: number, total: number, createdAt: string, results: { questionId: number, no: number, question: string, choices: string[], selectedIndex: number, answerIndex: number, correct: boolean, explanation: string, concept: object | null, review: { action: string, planDate: string | null, grade: 'GOOD' | 'HARD' | null, nextPlanDate: string | null } | null, type: 'MCQ' | 'OX' | 'CODE_BLANK', code: string | null }[], reviewAdded: { conceptId: number, planDate: string }[] }>}
 */
export function submitQuizAttempt(quizId, answers, { partial = false } = {}) {
  // WP-7 AC16: partial이면 보낸 문항만 채점한다 (틀린 문항만 다시 풀기). 아니면 필드를 보내지 않는다
  const body = partial ? { answers, partial: true } : { answers }
  return http.post(`/quizzes/${quizId}/attempts`, body).then((res) => res.data)
}

/**
 * 생성에 실패한(quizStatus FAILED) 내 분석의 퀴즈를 다시 만든다 (202, L-1a). 결과는 fetchAnalysisStatus의 quizStatus로 본다.
 * 404 ANALYSIS_404, 409 QUIZ_409(DONE 아님·이미 있음·만드는 중), 429 QUIZ_429(횟수 소진).
 * @returns {Promise<{ analysisId: number, quizStatus: 'GENERATING', quizRegenerationsLeft: number, mode: 'APPEND' | 'CREATE' }>}
 */
export function regenerateQuiz(analysisId, options) {
  // WP-7 AC20: READY 퀴즈면 { count: 3~10, difficulty: EASY|NORMAL|HARD }로 문항을 덧붙인다 (같은 횟수를 쓴다)
  return http.post(`/analyses/${analysisId}/quiz`, options).then((res) => res.data)
}

// 풀이 기록·오답 노트 (L-1b, docs/specs/L-1b-wrong-notes.md 3절). 선택지·위치는 저장된 순서 기준이다.

/**
 * 그 퀴즈의 내 풀이 최신순 최대 20개. 없으면 []. 열 수 없는 퀴즈면 404 QUIZ_404.
 * @returns {Promise<{ attemptId: number, score: number, total: number, createdAt: string }[]>}
 */
export function fetchQuizAttempts(quizId) {
  return http.get(`/quizzes/${quizId}/attempts`).then((res) => res.data)
}

/**
 * 내 지난 풀이 하나의 문항별 결과 (results는 submitQuizAttempt의 results와 같은 모양, reviewAdded 없음).
 * 404 QUIZ_404(퀴즈를 열 수 없음), QUIZ_001(남의·다른 퀴즈의·없는 풀이).
 * @returns {Promise<{ attemptId: number, score: number, total: number, createdAt: string, results: { questionId: number, no: number, question: string, choices: string[], selectedIndex: number, answerIndex: number, correct: boolean, explanation: string, concept: object | null, review: null, type: 'MCQ' | 'OX' | 'CODE_BLANK', code: string | null }[] }>}
 */
export function fetchQuizAttempt(quizId, attemptId) {
  return http.get(`/quizzes/${quizId}/attempts/${attemptId}`).then((res) => res.data)
}

/**
 * 내 오답 노트: 지금 열 수 있는 분석에서 마지막 답이 틀린 문항을 개념별로 묶는다 (최근 200개, totalCount는 전체 수).
 * concept가 null인 묶음은 개념이 없거나 공개되지 않은 문항이고 맨 뒤에 온다.
 * @returns {Promise<{ totalCount: number, groups: { concept: object | null, items: { questionId: number, quizId: number, analysisId: number, analysisTitle: string, question: string, choices: string[], selectedIndex: number, answerIndex: number, explanation: string, wrongCount: number, lastAnsweredAt: string, type: 'MCQ' | 'OX' | 'CODE_BLANK', code: string | null }[] }[] }>}
 */
export function fetchWrongNotes() {
  return http.get('/users/me/wrong-notes').then((res) => res.data)
}

/**
 * 내 분석 퀴즈 문항을 숨기거나 다시 보인다 (WP-7 AC19). 응답은 fetchAnalysisQuiz와 같은 형식(owner·hiddenQuestions 포함)이다.
 * 404 ANALYSIS_404(주인 아님)·QUIZ_404, 409 QUIZ_409(보이는 마지막 문항)·QUIZ_004(신고 인정으로 무효가 된 문항을 다시 보이기, UC-2).
 */
export function setQuestionHidden(analysisId, questionId, hidden) {
  return http
    .patch(`/analyses/${analysisId}/quiz/questions/${questionId}`, { hidden })
    .then((res) => res.data)
}

// 퀴즈 문항 신고 (UC-2 R1, docs/specs/UC-2-quiz-trust.md 3.1절)

/** 신고 사유 (서버 허용값과 같은 순서). */
export const QUIZ_REPORT_REASONS = [
  { value: 'WRONG_ANSWER', label: '정답이 틀렸어요' },
  { value: 'AMBIGUOUS', label: '정답이 여러 개예요' },
  { value: 'NOT_IN_CODE', label: '코드에 없는 내용이에요' },
  { value: 'OTHER', label: '그 밖의 문제' },
]

/**
 * 볼 수 있는 문항을 신고한다 (새 신고 201, 처리 전 신고 고침 200). 같은 사람이 다시 보내면 사유·설명이 바뀐다.
 * 400 COMMON_400(사유·설명 300자), 404 QUIZ_404(볼 수 없는 문항), 409 QUIZ_003(이미 처리된 신고).
 * @param {number} questionId
 * @param {{ reason: 'WRONG_ANSWER' | 'AMBIGUOUS' | 'NOT_IN_CODE' | 'OTHER', comment?: string }} body
 * @returns {Promise<{ questionId: number, reason: string, comment: string | null, status: 'OPEN' | 'ACCEPTED' | 'REJECTED', reportedAt: string }>}
 */
export function reportQuizQuestion(questionId, { reason, comment }) {
  return http
    .post(`/quiz-questions/${questionId}/reports`, { reason, comment: comment || null })
    .then((res) => res.data)
}
