// FR-1b AC21·AC22 말풍선 도움말 목록. 붙일 자리는 각 화면 파일이 `data-coach="<key>"` 속성만 단다 (spec 0.6절).
// 핵심 4개는 대시보드에서 차례로 보이고, 그 밖의 key는 그 화면을 처음 열 때 하나만 한 번 보인다.

/** 핵심 4개 (AC21): 분석 시작 → 지도 → 첫 흐름 → 오늘의 길 */
export const CORE_COACHES = [
  {
    key: 'analyze-start',
    title: '분석 시작',
    text: '내 프로젝트 GitHub 주소나 ZIP을 넣으면 왜이코드가 코드 길을 그려 줘요.',
  },
  {
    key: 'map',
    title: '지도',
    text: '분석이 끝나면 지도 방에서 파일과 계층이 어떻게 이어지는지 먼저 봐요.',
  },
  {
    key: 'first-flow',
    title: '첫 기능',
    text: '요청 하나가 코드를 지나가는 길을 4단계로 따라가요: 읽기 → 확인 → 직접 설명 → 면접.',
  },
  {
    key: 'today-path',
    title: '오늘 할 일',
    text: '매일 여기서 복습 카드와 오늘 목표를 이어 가요.',
  },
]

export const CORE_KEYS = CORE_COACHES.map((c) => c.key)

/** "그만 보기"를 누르면 남기는 key. 있으면 어떤 말풍선도 띄우지 않는다 ("도움말 다시 보기"가 지운다, AC23) */
export const OFF_KEY = 'off'

/**
 * 화면마다 한 번 보이는 말풍선 글 (AC22). 화면 파일이 `data-coach`에 이 key를 단다.
 * 목록에 없는 key는 그 요소의 `data-coach-text`를 글로 쓴다.
 */
export const SCREEN_COACHES = {
  'map-room': {
    title: '지도 방',
    text: '계층(화면·API·서비스·DB)을 눌러 파일을 펼치고, 노드를 누르면 코드로 가요.',
  },
  'learn-room': {
    title: '배우기 방',
    text: '추천 순서대로 기능을 따라가요. 순서는 자유롭게 바꿔도 돼요.',
  },
  'talk-room': {
    title: '말하기 방',
    text: '내 코드로 만든 면접 질문에 답하고, 근거 코드와 맞춰 봐요.',
  },
  'review-today': {
    title: '오늘 복습',
    text: '기억나는 만큼 4버튼으로 답하면 다음 복습 날이 정해져요.',
  },
  'concept-cards': {
    title: '개념 카드',
    text: '분석에서 나온 개념을 카드로 모아 두고 퀴즈로 확인해요.',
  },
}

/** key의 글. 모르는 key면 요소의 data-coach-text, 그것도 없으면 null (띄우지 않는다) */
export function coachText(key, el) {
  const core = CORE_COACHES.find((c) => c.key === key)
  if (core) return core
  if (SCREEN_COACHES[key]) return SCREEN_COACHES[key]
  const text = el?.dataset?.coachText
  return text ? { title: el.dataset.coachTitle || '도움말', text } : null
}

/**
 * 말풍선 자리로 포커스를 옮긴다. 링크·버튼이 아닌 자리(제목·구역)는 잠깐 포커스를 받을 수 있게 하고, 포커스가 떠나면 되돌린다
 * (Tab 순서와 요소 속성을 남기지 않는다).
 */
export function focusSpot(el) {
  if (!el?.isConnected || typeof el.focus !== 'function') return
  if (el.tabIndex < 0 && !el.hasAttribute('tabindex')) {
    el.setAttribute('tabindex', '-1')
    el.addEventListener('blur', () => el.removeAttribute('tabindex'), { once: true })
  }
  el.focus({ preventScroll: true })
}
