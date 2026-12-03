// I-2 소개 자료 응답 (docs/specs/I-2-project-pitch.md 3절). 테스트 문장은 직접 만든다 (eval 데이터 금지).
export function techChoice(partial = {}) {
  return {
    name: 'MyBatis',
    role: 'TodoMapper가 조회 SQL을 XML로 씁니다.',
    alternatives: ['JPA(Hibernate)', 'Spring JDBC'],
    tradeoff: 'SQL을 직접 관리해야 합니다.',
    evidence: [
      { fileId: 1201, path: 'src/main/java/todo/TodoMapper.java', startLine: 12, endLine: 30 },
    ],
    concepts: [{ id: 31, name: 'MyBatis' }],
    ...partial,
  }
}

export function pitch(partial = {}) {
  return {
    analysisId: 42,
    status: 'NONE',
    errorCode: null,
    errorMessage: null,
    regenerationsLeft: 2,
    generatedAt: null,
    content: null,
    ...partial,
  }
}

export function donePitch(partial = {}) {
  return pitch({
    status: 'DONE',
    regenerationsLeft: 1,
    generatedAt: '2026-12-04T15:20:00+09:00',
    content: {
      shortScript: '할 일 앱의 백엔드를 만들었습니다.',
      longScript:
        '할 일 앱은 할 일을 적고 끝내는 서비스입니다. 구조는 컨트롤러와 서비스로 나눴습니다.',
      techChoices: [techChoice(), techChoice({ name: 'JWT 인증', concepts: [], alternatives: [] })],
    },
    ...partial,
  })
}
