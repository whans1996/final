// 640 미만 회원 하단 탭 4곳 (F-29b AC5, UX-8 AC43). 순서·경로는 spec 고정(대시보드·내 프로젝트·복습·면접 준비)이라
// meta.nav가 아니라 여기 둔다. 더보기 드로어는 옆 메뉴와 같은 네 묶음을 보여 준다 (개념 카드는 드로어 내 프로젝트 묶음).
export const BOTTOM_TABS = [
  { label: '대시보드', to: '/dashboard', icon: 'LayoutDashboard' },
  // NU-3: 옆 메뉴 "내 프로젝트"(/analyses)와 같은 곳. 분석 요청·프로젝트·샘플(meta.navSection 'projects')에서도 강조된다
  { label: '내 프로젝트', to: '/analyses', icon: 'FolderGit2' },
  // 이슈 466: 실제로 복습하는 오늘 복습으로 바로 (복습 계획·오답 노트는 같은 화면의 탭, NU-3 AC9)
  { label: '복습', to: '/review', icon: 'RotateCcw' },
  // UX-8 AC43: 프로젝트별 면접 준비(meta.navSection 'interview')에서도 강조된다
  { label: '면접 준비', to: '/interview', icon: 'Mic' },
]
