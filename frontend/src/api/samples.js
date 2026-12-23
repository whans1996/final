import http from '@/api/http'

// 비회원 샘플 체험 (WP-4 B3·P1, docs/specs/WP-4-analysis-request.md 3절). 로그인 없이 부른다.

/**
 * 샘플 분석 목록 (설정 순서). 준비된 샘플이 없으면 빈 배열.
 * @returns {Promise<{ analysisId: number, title: string, projectName: string, level: string, fileCount: number, conceptCount: number, quizQuestionCount: number }[]>}
 */
export function fetchSamples() {
  return http.get('/samples').then((res) => res.data)
}

/**
 * 샘플 퀴즈 (정답·해설 포함, 화면에서만 채점하고 서버에 아무것도 보내지 않는다). 샘플이 아니면 404 ANALYSIS_404.
 * unitId를 주면 그 흐름의 확인 문항 (보여 줄 것이 없으면 서버가 분석 전체 문항을 준다, UX-17 AC41)
 * @returns {Promise<{ analysisId: number, questions: { id: number, question: string, choices: string[], answerIndex: number, explanation: string|null, conceptId: number|null }[] }>}
 */
export function fetchSampleQuiz(analysisId, unitId) {
  return http
    .get(`/samples/${analysisId}/quiz`, unitId ? { params: { unitId } } : undefined)
    .then((res) => res.data)
}
