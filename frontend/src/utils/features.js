// 기능별 코드 지도 (UX-17): API 주소의 첫 이름을 기능으로 보고, 메서드·주소로 "무엇을 하는 API"인지 한국어 이름을 붙인다.
// AI를 부르지 않는다. 사전에 없는 낱말은 주소에 적힌 그대로 보인다 (지어내지 않는다).

const WORDS = {
  analyses: '분석',
  analysis: '분석',
  'public-analyses': '공개 분석',
  auth: '로그인·가입',
  users: '회원',
  user: '회원',
  members: '멤버',
  me: '내 정보',
  teams: '팀',
  team: '팀',
  projects: '프로젝트',
  concepts: '개념 카드',
  'concept-tracks': '학습 트랙',
  posts: '글',
  boards: '게시판',
  articles: '글',
  comments: '댓글',
  reviews: '후기',
  'review-plans': '복습',
  challenges: '챌린지',
  notifications: '알림',
  quizzes: '퀴즈',
  quiz: '퀴즈',
  'quiz-questions': '퀴즈 문항',
  'cover-letters': '자소서',
  'interview-answers': '면접 답',
  'interview-questions': '면접 질문',
  interview: '면접',
  'self-explanations': '내 말로 설명',
  'share-links': '공유 링크',
  recommendations: '추천',
  samples: '샘플',
  feed: '소식',
  news: '뉴스',
  jobs: '직무',
  admin: '관리자',
  studies: '스터디',
  study: '스터디',
  products: '상품',
  orders: '주문',
  carts: '장바구니',
  cart: '장바구니',
  payments: '결제',
  categories: '분류',
  tags: '태그',
  files: '파일',
  images: '사진',
  messages: '메시지',
  chats: '채팅',
  todos: '할 일',
  schedules: '일정',
  events: '행사',
  places: '장소',
  foods: '음식',
  meals: '식단',
  flows: '실행 흐름',
  'flow-units': '흐름 단원',
  conversations: '대화',
  questions: '질문',
  answers: '답',
  status: '상태',
  map: '지도',
  structure: '구조',
  routes: '요청 경로',
  likes: '좋아요',
  follows: '팔로우',
  followers: '팔로워',
  invites: '초대',
  invitations: '초대',
  goals: '목표',
  settings: '설정',
  profile: '프로필',
  password: '비밀번호',
  attachments: '첨부',
  versions: '버전',
  stats: '통계',
}
const ACTIONS = {
  login: '로그인하기',
  logout: '로그아웃하기',
  'logout-all': '모든 기기에서 로그아웃하기',
  signup: '회원가입하기',
  register: '회원가입하기',
  refresh: '로그인 이어 가기',
  search: '찾기',
  cancel: '취소하기',
  join: '참여하기',
  leave: '나가기',
  like: '좋아요 누르기',
  follow: '팔로우하기',
  rerun: '다시 하기',
  retry: '다시 하기',
  export: '내보내기',
  estimate: '예상 보기',
}
const METHOD_ORDER = ['POST', 'GET', 'PUT', 'PATCH', 'DELETE']

const isParam = (segment) => /[{}]|^:/.test(segment)
/** /api/v1/analyses/{id} → ['analyses', '{id}'] */
function segments(path) {
  const list = String(path ?? '')
    .replace(/\{([^}:]*):(?:[^{}]|\{[^}]*\})*\}/g, '{$1}')
    .split('/')
    .filter(Boolean)
  while (list.length > 1 && /^(api|v\d+)$/i.test(list[0])) list.shift()
  return list
}
const word = (segment) => WORDS[segment.toLowerCase()] ?? segment

/** 정규식이 섞인 주소를 사람이 읽는 모양으로: /api/analyses/{id:\d+} → /api/analyses/{id} */
export function plainPath(path) {
  return String(path ?? '').replace(/\{([^}:]*):(?:[^{}]|\{[^}]*\})*\}/g, '{$1}')
}

/** API 하나가 하는 일 한마디: POST /api/analyses → "분석 만들기" */
export function apiTitle(method, path) {
  const list = segments(path)
  const names = list.filter((s) => !isParam(s))
  const last = names.at(-1)
  if (!last) return plainPath(path)
  const action = ACTIONS[last.toLowerCase()]
  if (action) {
    const target = names.length > 1 && names.at(-2) !== 'auth' ? `${word(names.at(-2))} ` : ''
    return `${target}${action}`
  }
  const one = list.length > 0 && isParam(list.at(-1))
  const verb = {
    GET: one ? '하나 보기' : names.length === 1 ? '목록 보기' : '보기',
    POST: '만들기',
    PUT: '바꾸기',
    PATCH: '바꾸기',
    DELETE: '지우기',
  }[String(method ?? '').toUpperCase()]
  return `${word(last)} ${verb ?? '요청'}`
}

/**
 * 요청 경로를 기능(주소 첫 이름)으로 묶는다. API가 많은 기능부터, 관리자 기능은 맨 뒤.
 * 기능 안에서는 주소가 짧은 것(기본 동작)부터, 만들기 → 보기 → 바꾸기 → 지우기 순서다.
 * @param {{ method: string, path: string, steps: object[] }[]} routes
 * @returns {{ key: string, label: string, routes: object[] }[]}
 */
export function groupFeatures(routes) {
  const map = new Map()
  for (const route of routes ?? []) {
    if (!route.steps?.length) continue
    const key = segments(route.path).find((s) => !isParam(s)) ?? '/'
    if (!map.has(key)) map.set(key, { key, label: word(key), routes: [] })
    map.get(key).routes.push(route)
  }
  const order = (r) => METHOD_ORDER.indexOf(String(r.method).toUpperCase())
  for (const feature of map.values())
    feature.routes.sort(
      (a, b) =>
        segments(a.path).length - segments(b.path).length ||
        order(a) - order(b) ||
        a.path.localeCompare(b.path),
    )
  return [...map.values()].sort(
    (a, b) =>
      (a.key === 'admin') - (b.key === 'admin') ||
      b.routes.length - a.routes.length ||
      a.key.localeCompare(b.key),
  )
}

/** 매퍼 인터페이스 바로 뒤의 같은 이름 XML은 한 역으로 본다 (같은 SQL을 두 번 그리지 않게) */
export function mergeSteps(steps) {
  const base = (p) =>
    String(p ?? '')
      .split(/[\\/]/)
      .pop()
      .replace(/\.[^.]+$/, '')
  return steps.filter(
    (s, i) => i === 0 || s.layer !== steps[i - 1].layer || base(s.path) !== base(steps[i - 1].path),
  )
}
