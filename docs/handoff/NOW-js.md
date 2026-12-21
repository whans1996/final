# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-21 13:59 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-9-block-cards

## 현재 기능

**UX-9 FE 전체 "왜이코드 길(Way)" 디자인 개편** · 브랜치 `feature/UX-9-block-cards` · Opus/high · 결정로그 12-21 (범위 넓힘) · 로드맵 UX-9 (12/21~12/23)

## 진행
- ✅ 시안 확정: `.harness/mockups/ux9-pages.html`(42화면, v9 기반·길잡이 캐릭터). 이전 시안 v1~v9도 같은 폴더(git 밖)
- ✅ develop(UX-8a #568·UX-8c #567) 합침, 로드맵·WBS·간트 충돌 양쪽 행 살림 (24bf00f)
- ✅ 기반 a77057b: 토큰(크림 #fffaf1·잉크 #1f1d2b·노랑 #ffd84d·길 주황 #ff7a59·파스텔 lav/peach/mint/sky/pink, on-yel, shadow-sticker, radius 14/24), Pretendard+Jua(npm), BaseButton 노란 스티커 알약, BaseBadge 파스텔 이름표, BaseTabs·FilterTabs 알약, BaseCard, `components/brand/WayBuddy.vue`, uiBans 무한 반복 허용에 vn-buddy-*·vn-way-run
- ✅ 셸 a020eda: 크림 헤더·옆 메뉴, 지금 위치 노란 스티커 알약, Jua 묶음 이름

- 🟡 랜딩 wip 293e42d: LandingWay{Hero,Story,Stations,Tools,Tunnel,Finale,Path}.vue 새로, 옛 Hero·HeroStage·Steps·SupportedStacks 지움, 랜딩 테스트 87개 통과. 남은 것: `uiBans.spec.js` NU1a AC-A8(무한 반복) 1개 실패 — `npx vitest run src/__tests__/uiBans.spec.js`로 어느 줄인지 보고 keyframes 이름을 vn-way-*/vn-scene-*/vn-buddy-*로 맞추거나 허용식 고친 뒤 정식 커밋

## 바로 다음 할 일
1. 위 uiBans 실패 고치고 랜딩 정식 커밋, 로컬 화면 확인(`/` 로그아웃 상태)
2. 홈 `views/dashboard/DashboardView.vue`·`components/dashboard/*` → 시안 홈(STUDYMATE의 길·4정거장 카드·흐름 카드·오늘)
3. 분석 결과·코드 지도(UX-8b 머지 뒤), 면접·복습·개념·함께·나 순서. 화면마다 `node scripts/verify.mjs fe` 뒤 커밋
4. frontend/CLAUDE.md 금지 목록·물음길 설명, NU-1 spec 5절을 새 디자인으로 고치기 (같은 PR)

## 막힌 점 / 결정 필요
- A UX-8b(분석 상세)와 같은 파일 → 머지(12/22 밤) 뒤 맞춤. REL-1 리허설·발표 12/23~24라 시간 빠듯

## 주의
- 로컬 BE `local,demo` + DB `vibenote_e2e`(분석 데이터 없음), FE 5173. 과금 LLM 금지. 스크린샷 scratchpad `shots.mjs`
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음
