// 자소서 검증 응답 (WP-9 3절). 문장은 팀이 쓴 시연용 글이다 (eval 데이터 아님, R14).

export const SAMPLE_TEXT =
  '저는 게시판 프로젝트에서 댓글 기능을 맡았습니다. MyBatis 동적 SQL로 검색 조건을 조합했습니다. 팀원과 매일 코드 리뷰를 했습니다.'

export function sentence(partial = {}) {
  return {
    no: 1,
    text: null,
    claim: '게시판 댓글 기능 담당',
    label: 'PARTIAL',
    evidence: [
      { fileId: 11, path: 'backend/comment/CommentService.java', startLine: 20, endLine: 41 },
    ],
    concepts: [{ id: 7, name: '트랜잭션' }],
    warning: null,
    ...partial,
  }
}

export function check(partial = {}) {
  return {
    id: 31,
    analysisId: 42,
    mode: 'CHECK',
    status: 'PENDING',
    errorMessage: null,
    originalSaved: false,
    originalText: null,
    ownedPaths: [],
    sentences: [],
    questions: [],
    missingStrengths: [],
    jobMatch: null,
    materials: [],
    blanks: [],
    star: [],
    requestedAt: '2026-12-08T10:12:00',
    completedAt: null,
    ...partial,
  }
}

export function doneCheck(partial = {}) {
  return check({
    status: 'DONE',
    completedAt: '2026-12-08T10:12:40',
    ownedPaths: ['backend/comment'],
    sentences: [
      sentence(),
      sentence({
        no: 2,
        claim: 'MyBatis 동적 SQL로 검색 조건 조합',
        label: 'CONFIRMED',
        evidence: [
          { fileId: 12, path: 'backend/board/BoardMapper.xml', startLine: 12, endLine: 30 },
        ],
        concepts: [{ id: 9, name: 'MyBatis 동적 SQL' }],
        warning: { type: 'OUTSIDE_OWNERSHIP', paths: ['backend/board/BoardMapper.xml'] },
      }),
      sentence({ no: 3, claim: '매일 코드 리뷰', label: 'NOT_CODE', evidence: [], concepts: [] }),
    ],
    questions: [
      {
        sentenceNo: 2,
        question: 'BoardMapper.xml에서 검색 조건이 모두 비었을 때 WHERE 절은 어떻게 되나요?',
        intent: '동적 SQL의 where 태그 동작',
      },
      { sentenceNo: 1, question: '댓글 트랜잭션 범위는 어디까지인가요?', intent: '트랜잭션 경계' },
      { sentenceNo: 1, question: '댓글 수정은 누가 할 수 있나요?', intent: '권한 검사' },
    ],
    missingStrengths: [
      {
        title: '댓글 삭제 권한 검사',
        detail: '작성자만 지울 수 있게 서비스에서 확인합니다.',
        evidence: [
          { fileId: 11, path: 'backend/comment/CommentService.java', startLine: 50, endLine: 58 },
        ],
        concepts: [{ id: 3, name: '인가' }],
      },
    ],
    ...partial,
  })
}

export function summary(partial = {}) {
  return {
    id: 31,
    mode: 'CHECK',
    status: 'DONE',
    sentenceCount: 3,
    labelCounts: { CONFIRMED: 1, PARTIAL: 1, NOT_FOUND: 0, NOT_CODE: 1 },
    originalSaved: false,
    requestedAt: '2026-12-08T10:12:00',
    ...partial,
  }
}

/** 쓸 거리 찾기 DONE (AC38). 팀이 쓴 시연용 글. */
export function materialCheck(partial = {}) {
  return check({
    mode: 'MATERIAL',
    status: 'DONE',
    completedAt: '2026-12-08T10:12:40',
    materials: [
      {
        no: 1,
        title: '댓글 작성자 확인',
        detail: 'CommentService.delete가 작성자와 요청자를 비교합니다.',
        evidence: [
          { fileId: 11, path: 'backend/comment/CommentService.java', startLine: 50, endLine: 58 },
        ],
        concepts: [{ id: 7, name: '트랜잭션' }],
      },
      {
        no: 2,
        title: '검색 조건 조합',
        detail: 'BoardMapper.xml이 조건을 골라 붙입니다.',
        evidence: [
          { fileId: 12, path: 'backend/board/BoardMapper.xml', startLine: 12, endLine: 30 },
        ],
        concepts: [],
      },
    ],
    blanks: [
      { materialNo: 1, question: '작성자 확인을 서비스에 둔 이유는 무엇이었나요?' },
      { materialNo: 2, question: '조건이 모두 비면 어떻게 되나요?' },
      { materialNo: 1, question: '이 검사가 없으면 어떤 일이 생기나요?' },
    ],
    star: [
      {
        materialNo: 1,
        situation: '게시판 댓글을 누구나 지울 수 있는 상태',
        task: '작성자만 지우게 막기',
        action: null,
        result: null,
      },
    ],
    ...partial,
  })
}
