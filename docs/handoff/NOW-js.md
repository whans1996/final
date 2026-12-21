# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-21 15:33 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-9-block-cards

## 현재 기능

**UX-9 FE 전체 "왜이코드 길(Way)" 디자인 개편** · 브랜치 `feature/UX-9-block-cards` · Opus/high · 결정로그 12-21 · 로드맵 UX-9 (12/21~12/23) · **로컬 커밋만 (push·PR·배포 없음)**

## 진행
- ✅ 기반(토큰·Pretendard·Jua·버튼·배지·탭·WayBuddy) a77057b, 셸 a020eda·185ef87
- ✅ 랜딩 709b437 (`views/landing/LandingWay{Hero,Story,Stations,Tools,Tunnel,Finale,Path}.vue`, 옛 Hero·Steps 등 지움)
- ✅ 홈 `components/dashboard/WayRoute.vue` 22af6ee·a47c435, 분석 결과 `JourneyBar` 정거장, 코드 지도 `map/StudyMap.vue` 밤 지도 64780bd·11b4a62, 코드 창 508d5b5, 퀴즈·면접 카드 1f5a611, 404·빈 목록 길잡이 f3cb408, 로그인·가입 1b8e597, frontend/CLAUDE.md 2a7d503
- ✅ develop(UX-8a #568·8b #571·8c #567) 합침 53741e4. 로컬 BE V77, 분석 #3(mock) 있음
- 🟡 미커밋: `src/content/ossLicenses.js`에 pretendard·@fontsource/jua 추가 → `LicensesView.spec.js` "NU1a AC-A7 /licenses 글꼴은 세 줄" 실패 중

## 바로 다음 할 일
1. **사용자 답 먼저**: "배포에 적용 중이냐" 물음에 로컬만이라고 답함. 계속 / 멈추고 로컬 화면 보여 주기 / 되돌리기 중 고르기를 기다림
2. 계속이면: `src/views/__tests__/LicensesView.spec.js` AC-A7 글꼴 줄 수를 Pretendard·Jua·JetBrains Mono(+옛 두 줄 정리)로 고치고, 루트 `NOTICE` 글꼴 줄 갱신, `package.json`에서 `@fontsource/noto-sans-kr`·`space-grotesk` 지울지 결정 → `node scripts/verify.mjs fe` 통과 → 커밋
3. 남은 화면: 개념 카드 목록·상세, 복습·오답, 팀, 커뮤니티, 프로필·설정 (토큰은 이미 적용, 화면별 다듬기)

## 막힌 점 / 결정 필요
- 사용자 의도 확인 중 (FE 실제 적용 계속할지). 배포는 사용자 지시 있을 때만

## 주의
- 로컬 BE `local,demo` + DB `vibenote_e2e`(V77), FE 5173. 과금 LLM 금지(mock). 시안 `.harness/mockups/ux9-pages.html`
- A 영역 파일(dashboard·analysis·interview·quiz) 바꿈 → PR에서 @whans1996 멘션
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음
