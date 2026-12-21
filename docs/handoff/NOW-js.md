# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-21 16:12 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-9-block-cards

## 현재 기능

**UX-9 FE 전체 "왜이코드 길(Way)" 디자인 개편** · 브랜치 `feature/UX-9-block-cards` · Opus/high · 결정로그 12-21 · 로드맵 UX-9 (12/21~12/23) · PR #572 열림 (배포는 팀원이 PR 보고 적용)

## 진행
- ✅ 기반(토큰·Pretendard·Jua·버튼·배지·탭·WayBuddy) a77057b, 셸 a020eda·185ef87
- ✅ 랜딩 709b437 (`views/landing/LandingWay{Hero,Story,Stations,Tools,Tunnel,Finale,Path}.vue`, 옛 Hero·Steps 등 지움)
- ✅ 홈 `components/dashboard/WayRoute.vue` 22af6ee·a47c435, 분석 결과 `JourneyBar` 정거장, 코드 지도 `map/StudyMap.vue` 밤 지도 64780bd·11b4a62, 코드 창 508d5b5, 퀴즈·면접 카드 1f5a611, 404·빈 목록 길잡이 f3cb408, 로그인·가입 1b8e597, frontend/CLAUDE.md 2a7d503
- ✅ develop(UX-8a #568·8b #571·8c #567) 합침 53741e4. 로컬 BE V77, 분석 #3(mock) 있음
- ✅ 글꼴 정리 68737ff: Noto Sans KR·Space Grotesk 패키지 제거, /licenses·NOTICE를 Pretendard·Jua·JetBrains Mono로. `verify.mjs fe` 통과

## 바로 다음 할 일
1. PR #572: Codex 지적 1차 3건(9d49d4c)·2차 1건(47ad6e4, `JourneyBar.vue` journey-pitch `text-current`)·3차 2건(d03f436, `LandingWayFinale.vue` still이면 rAF 멈춤·`LandingWayHero.vue` `.mic` 가로 배치) 반영 → 4차 재리뷰 대기 (`node scripts/codex-review.mjs 572`, 재리뷰 5회 한도). COMPLETE면 사용자가 머지
2. 사용자 지시: 팀원이 이 PR을 토대로 배포에 적용. 머지 뒤 PR에 완료 표시(로드맵·WBS·간트 끝 날짜)
3. 남은 다듬기(선택): 화면 제목 위 노란 이름표(MY WAYS 등), 개념 카드 목록 트랙 카드 파스텔

## 막힌 점 / 결정 필요
- 없음. 배포는 팀원이 함 (사용자 12-21 "팀원이 이걸 토대로 배포에 적용")

## 주의
- 로컬 BE `local,demo` + DB `vibenote_e2e`(V77), FE 5173. 과금 LLM 금지(mock). 시안 `.harness/mockups/ux9-pages.html`
- A 영역 파일(dashboard·analysis·interview·quiz) 바꿈 → PR에서 @whans1996 멘션
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음
