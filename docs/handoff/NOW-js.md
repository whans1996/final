# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-23 01:08 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-16-retro-ui

## 현재 기능

**UX-16 새 UI 구현** (노선도 시안 테마 + 배치) · 브랜치 `feature/UX-16-retro-ui` (**로컬에만**, push·PR·머지 금지) · spec `docs/specs/UX-16-retro-ui.md` · 조율 #618

## 진행
- ✅ 테마(AC18): `frontend/src/assets/main.css` 맨 아래 "UX-16 노선도 테마"
- ✅ 배치(AC19~AC25, 12-23): 왼쪽·하단 5칸 + "전체" 화면 메뉴 + 헤더 가운데 묶음 탭, 오늘(큰 정거장 셋), 분석 요청(큰 알약), 내 프로젝트(카드), 복습, 면접, 커뮤니티
- ✅ `verify.mjs fe` 통과, 1440·1024·375·다크 캡처, 시연 6장면 통과(둘째 서버 + `vibenote_e2e` DB), 발표 자동 시연이 누르는 메뉴 이름 확인
- ❔ 분석 있는 화면은 가짜 응답 캡처로만 확인(데모 계정에 분석 없음), 분석 결과 화면은 눈으로 안 봄. 하네스 테스트의 레인 4건은 바꾸기 전에도 실패
- 레트로 모양은 로컬 브랜치 `keep/UX-16-retro`

## 바로 다음 할 일
1. 사용자가 http://localhost:5173 에서 새 배치 확인. 화면은 하나씩 **같이** 점검, "니가 해" 전에는 혼자 고치지 않음 (메모리 `ui-revision-style`)
2. A 작업이 끝나면 `git merge origin/develop` → 시연 6장면 → push·PR(`Closes #618`, `Roadmap: UX-16`, @whans1996: 메뉴 구조(UX-8c)·오늘 화면(FR-1g)·시연 메뉴 이름 `scripts/lib/demo/plan.mjs`·장면 1·`TodayPath`·`MyProjectsPanel`)
3. #618이 요청한 시연 장면 계획(번호·시간·누르는 순서)을 12/23 정오까지 정하기

## 막힌 점 / 결정 필요
- 시안의 프로젝트 지도·랜딩 상호작용·"이어 걷기"는 새 기능이라 안 만듦 (원하면 별도 결정)
- js-ssafy에만 남은 것(커밋 안 함): `FR-1-ui-mockup-1.html` 점검 반영, 결정로그 7줄, `landing-mockup-1~3.html`
