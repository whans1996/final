# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-23 01:50 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-16-retro-ui

## 현재 기능

**UX-16 새 UI 구현: 12-23 시안 그대로 다시 만들기** · 브랜치 `feature/UX-16-retro-ui` (**로컬에만**, push·PR·머지 금지) · 조율 #618
- 시안: https://claude.ai/artifact/QxeMVkNnwb73sT8wNZFKs8#page-dcb81aee8d83 (Design artifact `project/*.dc.html`). 사용자 지시: "딱 저대로, 우리 서비스에 맞게, 시키는 일만"
- 바꾸기 전 상태 저장: 로컬 브랜치 `keep/UX-16-before-mockup-rebuild`

## 진행
- 방식: 시안 마크업을 Vue 템플릿으로 옮기고 실제 API 데이터 연결. 새 화면은 `frontend/src/design/screens/`, 틀은 `design/chrome/DcShell.vue`, route `meta.layout: 'bare'`
- ✅ 랜딩·로그인·가입·대시보드·분석 요청·분석 중·한눈에·내 프로젝트·프로젝트·지도/배우기·파일·퀴즈·복습 3종·면접 5종·팀 4종·커뮤니티 3종·공개 분석·소식·챌린지·개발 뉴스
- ⬜ 공유·카드·카드 상세·내 정보·설정·알림·도움말·약관·메뉴·관리자·체험·샘플·휴대폰(390px)

## 바로 다음 할 일
1. Shared·Cards·CardDetail·Me·Settings·Alerts·Help·Terms·Menu·Admin·Try·Sample 시안을 읽어 `design/screens/`에 옮기고 route 연결
2. 전부 옮긴 뒤 vitest·빌드(색 리터럴 금지 등 깨지는 테스트), spec·문서 정리
3. 머지는 A 작업 뒤 두 사람이 확인하고 (PR `Closes #618`, `Roadmap: UX-16`, @whans1996)

## 막힌 점 / 결정 필요
- 없음
