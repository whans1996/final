// I-1a 면접 질문 응답 예시 (docs/specs/I-1a-interview-prep.md 3절, T-1b ownedPaths). 테스트용으로 직접 만든 값이다.

export function question(partial = {}) {
  return {
    id: 301,
    no: 1,
    category: 'STRUCTURE',
    question: '글 작성 기능을 controller·service·mapper로 나눈 이유는 무엇인가요?',
    keyPoints: ['컨트롤러는 요청 검증만 한다', '서비스가 트랜잭션을 맡는다'],
    evidence: [
      { fileId: 101, path: 'src/main/java/todo/TodoController.java', startLine: 12, endLine: 30 },
      { fileId: 102, path: 'src/main/java/todo/TodoService.java', startLine: 7, endLine: 7 },
    ],
    concepts: [{ id: 12, name: '계층형 아키텍처' }],
    answers: [],
    ...partial,
  }
}

export function interview(partial = {}) {
  return {
    analysisId: 42,
    status: 'NONE',
    errorCode: null,
    errorMessage: null,
    regenerationsLeft: 2,
    generatedAt: null,
    ownedPaths: null,
    teamProject: false, // WP-9 AC21
    answeredQuestionCount: 0,
    questions: null,
    archivedSetCount: 0, // 이슈 460
    ...partial,
  }
}

export function doneInterview(partial = {}) {
  return interview({
    status: 'DONE',
    generatedAt: '2026-11-30T14:05:00+09:00',
    questions: [
      question({ id: 302, no: 2, category: 'FLOW', question: '흐름 질문' }),
      question({ id: 301, no: 1, category: 'STRUCTURE', question: '구조 질문' }),
      question({ id: 303, no: 3, category: 'LIMITATION', question: '한계 질문', concepts: [] }),
    ],
    ...partial,
  })
}

// I-1b 답·피드백 응답 예시 (docs/specs/I-1b-interview-feedback.md 3절)

export function feedback(partial = {}) {
  return {
    grade: 'PARTIAL',
    coveredPoints: [1],
    missedPoints: [2],
    conceptErrors: [
      {
        quote: '중간에 실패하면 둘 다 되돌아갑니다',
        correction: '@Transactional은 기본으로 RuntimeException일 때만 되돌립니다.',
        concept: { id: 27, name: '@Transactional' },
      },
    ],
    advice: 'TodoService.create의 @Transactional을 들어 설명해 보세요.',
    review: [
      { conceptId: 12, conceptName: '계층형 아키텍처', action: 'ADDED', planDate: '2026-12-03' },
      { conceptId: 27, conceptName: null, action: 'NO_CARD', planDate: null },
    ],
    hint: null,
    followUp: null,
    ...partial,
  }
}

export function answer(partial = {}) {
  return {
    id: 901,
    questionId: 301,
    status: 'DONE',
    answer: '컨트롤러가 받고 서비스가 처리합니다.',
    errorCode: null,
    errorMessage: null,
    createdAt: '2026-12-02T10:12:00+09:00',
    feedbackAt: '2026-12-02T10:12:18+09:00',
    feedback: feedback(),
    version: 1,
    followUpOf: null,
    followUpQuestion: null,
    followUpKeyPoints: null, // 이슈 460: 꼬리 답이면 채점한 꼬리 질문 포인트
    elapsedSeconds: null,
    ...partial,
  }
}

export function pendingAnswer(partial = {}) {
  return answer({ status: 'PENDING', feedbackAt: null, feedback: null, ...partial })
}
