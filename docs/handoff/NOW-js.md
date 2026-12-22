# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-22 23:53 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-16-retro-ui

## 현재 기능

**UX-16 레트로 새 UI 구현** · 브랜치 `feature/UX-16-retro-ui` (**로컬에만**, push·PR·머지 금지) · spec `docs/specs/UX-16-retro-ui.md` · 조율 #618

## 진행
- ✅ 레트로 모양(`frontend/src/assets/main.css` 맨 아래), 랜딩 샘플 → `/samples`, 2차 지적(AC7~AC9) 반영
- ✅ 샘플 체험 점검(AC10~AC14): 빈 상자·빈 구역 제거, 가독성(점 바탕·제목 그림자 제거, 줄 간격·여백 확대, 글 줄이기)
- ✅ 로그인·회원가입: 번호 두 줄 깨짐, 점선은 원래 모양 유지, 글자 뒤 구간만 가림(AC15). 로그인·가입·`src/__tests__` 312개 통과
- ✅ 대시보드: 화살표·달력 선(AC16), 새 회원 화면 정리·빈 구역 숨김·상자 속 상자·추천 글·좁은 화면(AC17). FE 테스트 4440개 통과
- ✅ 시연 장면 1 통과 · ❔ 장면 2~6은 2차 뒤로 다시 안 돌림

## 바로 다음 할 일
1. 다음 화면 점검: 첫 질문(`/welcome`, `views/onboarding/WelcomeView.vue`) → 대시보드(`/dashboard`). 사용자가 말한 것만 고친다
2. 화면은 하나씩 **같이** 점검(→ 대시보드 → 분석 → 개념 카드 → 복습·면접 → 팀 → 커뮤니티 → 설정·관리자). "니가 해"라고 하기 전에는 혼자 적용하지 않기 (메모리 `ui-revision-style`)
3. 점검 뒤 A 작업이 끝나면 `git merge origin/develop` → 시연 6장면 → push·PR(`Closes #618`, `Roadmap: UX-16`, @whans1996: 장면 1·전 화면 줄 간격·대시보드 새 회원 화면(FR-1g AC84)·`TodayPath`·`RecommendationList` 변경)
4. #618이 요청한 시연 장면 계획(번호·시간·누르는 순서)을 12/23 정오까지 정하기

## 막힌 점 / 결정 필요
- DM-1(PR #620, 머지됨)도 `scripts/lib/demo/scenes.mjs`를 고침(다른 줄, 자동 병합됨)
- js-ssafy에만 남은 것(커밋 안 함): `FR-1-ui-mockup-1.html` 점검 반영, 결정로그 7줄, `landing-mockup-1~3.html`
