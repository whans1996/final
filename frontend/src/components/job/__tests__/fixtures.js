// WP-8 테스트 응답 (docs/specs/WP-8-job.md 3절 모양)

const JOB_ROWS = [
  ['APP_SW', '응용SW 개발자', '응용SW엔지니어링', '백엔드 개발자'],
  ['DB', 'DB 엔지니어', 'DB엔지니어링', '데이터베이스 엔지니어'],
  ['SECURITY', '보안 엔지니어', '보안엔지니어링', '정보보안'],
  ['UI_UX', '프론트엔드 개발자', 'UI/UX엔지니어링', '프론트엔드 개발자'],
  ['ARCHITECTURE', 'SW 아키텍트', 'SW아키텍처', '소프트웨어 아키텍트'],
  ['TEST', 'QA 엔지니어', 'IT테스트', 'QA 테스트 엔지니어'],
]

export function jobs() {
  return JOB_ROWS.map(([code, name, subClass, keyword]) => ({
    code,
    name,
    subClass,
    description: `${subClass} 한 줄 설명`,
    unitCount: 13,
    relatedCount: 3,
    jobSearch: {
      provider: '고용24',
      url: `https://www.work24.go.kr/search?q=${encodeURIComponent(keyword)}`,
    },
  }))
}

export function station(partial) {
  return {
    code: 'X',
    name: '역',
    subClass: 'DB엔지니어링',
    level: 3,
    related: false,
    conceptCount: 1,
    learnedCount: 0,
    readCount: 0,
    wrongNoteCount: 0,
    progress: 0,
    status: 'NOT_STARTED',
    ...partial,
  }
}

export function jobMap(partial = {}) {
  return {
    job: { code: 'DB', name: 'DB 엔지니어', subClass: 'DB엔지니어링' },
    summary: { stationCount: 4, withCards: 3, done: 1, inProgress: 1, notStarted: 1, noCards: 1 },
    next: '2001020413_19v4',
    stations: [
      station({
        code: '2001020414_19v3',
        name: '데이터베이스 구현',
        level: 2,
        conceptCount: 2,
        learnedCount: 2,
        progress: 100,
        status: 'DONE',
      }),
      station({
        code: '2001020413_19v4',
        name: 'SQL활용',
        conceptCount: 4,
        learnedCount: 2,
        readCount: 1,
        wrongNoteCount: 2,
        progress: 50,
        status: 'IN_PROGRESS',
      }),
      station({
        code: '2001020408_16v2',
        name: '데이터 전환',
        conceptCount: 0,
        status: 'NO_CARDS',
      }),
      station({
        code: '2001020205_23v6',
        name: '데이터 입출력 구현',
        subClass: '응용SW엔지니어링',
        related: true,
        conceptCount: 3,
        status: 'NOT_STARTED',
      }),
    ],
    ...partial,
  }
}

export const EMPTY_MAP = { job: null, stations: [], summary: null, next: null }

export function recommendations(scores = [8, 6, 2, 0, 0, 0]) {
  const order = ['DB', 'APP_SW', 'SECURITY', 'UI_UX', 'ARCHITECTURE', 'TEST']
  const names = Object.fromEntries(JOB_ROWS.map(([code, name]) => [code, name]))
  const top = Math.max(...scores)
  return order.map((code, i) => ({
    code,
    name: names[code],
    score: scores[i],
    learnedCount: scores[i] > 0 ? i + 1 : 0,
    readCount: 0,
    codeConceptCount: scores[i] > 0 ? 4 - i : 0,
    recommended: top > 0 && i === 0,
  }))
}

export function postings(partial = {}) {
  return {
    available: true,
    source: '고용24 공채속보',
    fetchedAt: '2026-12-06T10:00:00+09:00',
    searchUrl: 'https://www.work24.go.kr/search?q=db',
    items: [
      {
        title: '  2026년 하반기 신입사원 공개채용 (IT)',
        company: '○○공사',
        startDate: '2026-12-01',
        endDate: '2026-12-15',
        url: 'https://recruit.example.or.kr/notice/123',
      },
      {
        title: '전산직 채용',
        company: '△△은행',
        startDate: '2026-12-02',
        endDate: '2026-12-20',
        url: null,
      },
    ],
    ...partial,
  }
}

export function jobFocus(partial = {}) {
  return {
    job: { code: 'DB', name: 'DB 엔지니어', subClass: 'DB엔지니어링' },
    units: [{ code: '2001020413_19v4', name: 'SQL활용', conceptCount: 2 }],
    files: [
      { fileId: 41, path: 'src/main/resources/mapper/UserMapper.xml', conceptCount: 2 },
      { fileId: 43, path: 'src/main/java/UserRepository.java', conceptCount: 1 },
      { fileId: 44, path: 'src/main/java/PostRepository.java', conceptCount: 1 },
      { fileId: 45, path: 'src/main/java/Other.java', conceptCount: 1 },
    ],
    concepts: [
      {
        conceptId: 7,
        name: 'MyBatis 동적 SQL',
        fileId: 41,
        filePath: 'src/main/resources/mapper/UserMapper.xml',
        lineHint: 'L12-L30',
        units: [{ code: '2001020413_19v4', name: 'SQL활용' }],
      },
      {
        conceptId: 8,
        name: '트랜잭션',
        fileId: 43,
        filePath: 'src/main/java/UserRepository.java',
        lineHint: null,
        units: [{ code: '2001020413_19v4', name: 'SQL활용' }],
      },
    ],
    ...partial,
  }
}

export const EMPTY_FOCUS = { job: null, concepts: [], files: [], units: [] }
