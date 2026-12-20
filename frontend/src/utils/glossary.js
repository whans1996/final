// UX-7 AC78 용어 사전: 분석 해설·요약에 자주 나오는 말의 한 줄 뜻과 개념 카드 검색어.
// 해설 문장에서 처음 나온 사전 용어에만 점선 밑줄을 긋는다(splitGlossary). 너무 흔한 말(서비스·화면)은 넣지 않는다.

export const GLOSSARY = [
  {
    term: 'API',
    match: ['API'],
    short: '프로그램끼리 정해 둔 주소와 약속으로 데이터를 주고받는 창구',
    keyword: 'REST',
  },
  {
    term: 'REST',
    match: ['REST', 'RESTful'],
    short: '주소(자원)와 HTTP 메서드(GET·POST…)로 하는 일을 나타내는 API 설계 방식',
    keyword: 'REST',
  },
  {
    term: 'HTTP',
    match: ['HTTP'],
    short: '브라우저와 서버가 요청과 응답을 주고받는 약속',
    keyword: 'HTTP',
  },
  {
    term: '엔드포인트',
    match: ['엔드포인트', 'endpoint'],
    short: 'API 하나의 주소와 메서드 (예: GET /api/studies)',
    keyword: 'REST',
  },
  {
    term: '상태 코드',
    match: ['상태 코드', '상태코드'],
    short: '응답 결과를 숫자로 알려 줌 (200 성공, 404 없음, 500 서버 오류)',
    keyword: '상태 코드',
  },
  {
    term: '컨트롤러',
    match: ['컨트롤러', 'Controller'],
    short: '요청을 받아 알맞은 업무 처리로 넘기는 API 입구',
    keyword: '컨트롤러',
  },
  {
    term: '매퍼',
    match: ['매퍼', 'Mapper'],
    short: '자바 메서드와 SQL을 짝지어 DB에 읽고 쓰는 코드',
    keyword: 'MyBatis',
  },
  {
    term: 'DTO',
    match: ['DTO'],
    short: '계층 사이에 데이터를 담아 옮기는 상자 객체',
    keyword: 'DTO',
  },
  {
    term: '엔티티',
    match: ['엔티티', 'Entity'],
    short: 'DB 테이블 한 줄과 대응하는 객체',
    keyword: '엔티티',
  },
  {
    term: '의존성 주입',
    match: ['의존성 주입', 'DI'],
    short: '필요한 객체를 직접 만들지 않고 스프링이 넣어 주게 하는 방식',
    keyword: '의존성 주입',
  },
  {
    term: '빈',
    match: ['빈(Bean)', 'Bean'],
    short: '스프링이 만들고 관리하는 객체',
    keyword: '빈',
  },
  {
    term: '어노테이션',
    match: ['어노테이션', '애너테이션'],
    short: '@로 시작해 클래스·메서드에 붙이는 표시. 프레임워크가 읽고 동작을 정한다',
    keyword: '어노테이션',
  },
  {
    term: '트랜잭션',
    match: ['트랜잭션', '@Transactional'],
    short: '여러 DB 작업을 전부 성공 또는 전부 취소로 묶는 단위',
    keyword: '트랜잭션',
  },
  {
    term: '인덱스',
    match: ['인덱스'],
    short: 'DB에서 원하는 줄을 빨리 찾게 만든 목차',
    keyword: '인덱스',
  },
  {
    term: '조인',
    match: ['조인', 'JOIN'],
    short: '두 테이블을 공통 값으로 이어 한 번에 읽는 SQL',
    keyword: '조인',
  },
  {
    term: '마이그레이션',
    match: ['마이그레이션', 'Flyway'],
    short: 'DB 구조 변경을 버전 파일로 차례로 적용하는 방법',
    keyword: '마이그레이션',
  },
  {
    term: 'JWT',
    match: ['JWT'],
    short: '로그인한 사용자 정보를 서명해 담은 토큰 문자열',
    keyword: 'JWT',
  },
  {
    term: '리프레시 토큰',
    match: ['리프레시 토큰', 'Refresh 토큰', 'refresh token'],
    short: '짧게 쓰는 접근 토큰이 만료되면 새로 받게 해 주는 긴 수명 토큰',
    keyword: '리프레시',
  },
  {
    term: '쿠키',
    match: ['쿠키'],
    short: '서버가 브라우저에 저장해 두고 요청마다 함께 받는 작은 값',
    keyword: '쿠키',
  },
  {
    term: '세션',
    match: ['세션'],
    short: '서버가 로그인 상태 같은 사용자 정보를 기억해 두는 공간',
    keyword: '세션',
  },
  {
    term: 'CORS',
    match: ['CORS'],
    short: '다른 주소의 웹 페이지가 내 API를 불러도 되는지 브라우저가 확인하는 규칙',
    keyword: 'CORS',
  },
  {
    term: '필터',
    match: ['필터', 'Filter'],
    short: '요청이 컨트롤러에 닿기 전·후에 공통 검사를 하는 단계',
    keyword: '필터',
  },
  {
    term: '인터셉터',
    match: ['인터셉터', 'Interceptor'],
    short: '컨트롤러 실행 앞뒤에 끼어드는 스프링 단계',
    keyword: '인터셉터',
  },
  {
    term: '라우터',
    match: ['라우터', 'Router'],
    short: '주소에 따라 어떤 화면을 보일지 정하는 코드',
    keyword: '라우트',
  },
  {
    term: 'props',
    match: ['props'],
    short: '부모 컴포넌트가 자식에게 내려주는 값',
    keyword: 'props',
  },
  {
    term: '스토어',
    match: ['스토어', 'Pinia'],
    short: '여러 화면이 함께 쓰는 상태를 모아 두는 곳',
    keyword: 'Pinia',
  },
  {
    term: '반응형',
    match: ['반응형', '반응성'],
    short: '값이 바뀌면 화면이 자동으로 다시 그려지는 성질',
    keyword: '반응성',
  },
  {
    term: '비동기',
    match: ['비동기', 'async'],
    short: '기다리는 동안 다른 일을 하다가 결과가 오면 이어서 처리하는 방식',
    keyword: 'async',
  },
  {
    term: 'Promise',
    match: ['Promise'],
    short: '나중에 올 결과(성공·실패)를 담은 자바스크립트 객체',
    keyword: 'Promise',
  },
  {
    term: '캐시',
    match: ['캐시'],
    short: '자주 쓰는 결과를 가까운 곳에 저장해 다시 빨리 쓰는 것',
    keyword: '캐시',
  },
  {
    term: '환경 변수',
    match: ['환경 변수', '환경변수'],
    short: '비밀번호·주소처럼 코드 밖에서 넣어 주는 설정 값',
    keyword: '비밀 값',
  },
  {
    term: '빌드',
    match: ['빌드'],
    short: '소스 코드를 실행·배포할 수 있는 결과물로 만드는 과정',
    keyword: '빌드',
  },
  {
    term: '배포',
    match: ['배포'],
    short: '만든 프로그램을 서버에 올려 사용자가 쓰게 하는 것',
    keyword: '배포',
  },
  {
    term: 'CI',
    match: ['CI', 'GitHub Actions'],
    short: '코드를 올릴 때마다 자동으로 빌드·테스트하는 과정',
    keyword: 'GitHub Actions',
  },
  {
    term: '예외',
    match: ['예외', 'Exception'],
    short: '정상 흐름을 벗어난 오류 상황을 알리는 신호',
    keyword: '예외',
  },
]

const LATIN = /^[A-Za-z@]/
function escape(s) {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}
// 긴 말부터 맞춘다 (리프레시 토큰이 토큰보다 먼저)
const ENTRIES = GLOSSARY.flatMap((entry) => entry.match.map((m) => ({ m, entry }))).sort(
  (a, b) => b.m.length - a.m.length,
)
const PATTERN = new RegExp(
  ENTRIES.map(({ m }) =>
    LATIN.test(m) ? `(?<![A-Za-z0-9_])${escape(m)}(?![A-Za-z0-9_])` : escape(m),
  ).join('|'),
  'g',
)
const BY_MATCH = new Map(ENTRIES.map(({ m, entry }) => [m, entry]))

/** 용어 하나 찾기 (이름 또는 맞춤 말) */
export function findTerm(word) {
  return GLOSSARY.find((g) => g.term === word) ?? BY_MATCH.get(word) ?? null
}

/**
 * 문장을 [글, 용어, 글…] 조각으로 나눈다. 같은 용어는 처음 한 번만 용어 조각이 된다.
 * @returns {{text:string, entry?:object}[]}
 */
export function splitGlossary(text) {
  if (typeof text !== 'string' || !text) return text ? [{ text: String(text) }] : []
  const parts = []
  const seen = new Set()
  let last = 0
  for (const m of text.matchAll(PATTERN)) {
    const entry = BY_MATCH.get(m[0])
    if (!entry || seen.has(entry.term)) continue
    seen.add(entry.term)
    if (m.index > last) parts.push({ text: text.slice(last, m.index) })
    parts.push({ text: m[0], entry })
    last = m.index + m[0].length
  }
  if (last < text.length) parts.push({ text: text.slice(last) })
  return parts
}
