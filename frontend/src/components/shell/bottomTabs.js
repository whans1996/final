// 주 메뉴 5칸 (UX-16 AC19, 노선도 시안). 왼쪽 메뉴(640 이상)와 하단 탭(640 미만)이 같은 목록을 쓴다.
// 나머지 화면은 묶음 탭 줄(utils/navItems.js SECTION_TABS)과 헤더 "전체" 메뉴로 간다.
export const BOTTOM_TABS = [
  { label: '오늘', to: '/dashboard', icon: 'CalendarCheck' },
  // 분석 요청·저장소별 버전·팀·개념 카드·샘플(meta.navSection 'projects')에서도 강조된다
  { label: '프로젝트', to: '/analyses', icon: 'Route' },
  // 복습 계획·오답 노트는 같은 화면의 탭 (NU-3 AC9)
  { label: '복습', to: '/review', icon: 'RotateCcw' },
  { label: '면접', to: '/interview', icon: 'Mic' },
  // 공개 분석·소식·챌린지·개발 뉴스(meta.navSection 'community')에서도 강조된다
  { label: '둘러보기', to: '/community', icon: 'Compass' },
]
