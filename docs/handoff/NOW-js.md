# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 12:06 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/LP-1-landing

## 현재 기능

**LP-1 랜딩 SC-01** · 브랜치 `feature/LP-1-landing` · spec `docs/specs/LP-1-landing.md` **APPROVED (11-30)** · 로드맵 LP-1 12/01~12/06 (Opus/high) · `/implement` 진행 중

## 진행

- ✅ AC15 lineHint·sample 계약 (cd314dd) · AC2 가드·`HomeView` 삭제 (59c783e) · AC5 `ShikiCode` `foldLines` (1ebcbe5) · AC9 그래프 `openableFileIds` (a0247d4)
- ✅ AC4·AC6~AC9·AC11 `LandingSample` (2fe7166) · AC10 `LandingQuiz` (5a8ceeb) · AC13 `LandingPopularConcepts` (e283d31) · AC1·AC3·AC12 `LandingView`·`LandingHero`·`LandingSteps` (cf82a30)
- ✅ `verify fe` 테스트·빌드 통과 · 06 화면설계서 SC-01 현재 구현 갱신 (커밋 전)
- ✅ AC14 ui-verifier 1차 통과 (콘솔 에러 0·375 가로 스크롤 없음·다크 대비). 지적 1건 "코드 지도 → 이 파일 코드 보기 후 코드 상자로 안 올라감" → `LandingSample.vue` `revealCode({ always })` block start로 수정 (e8b01ef)
- ✅ ui-verifier 재확인 통과 (1280·375 코드 상자 윗막대 아래·포커스) · 산출물 06 SC-01 현재 구현·스크린샷 `SC-01-landing-{desktop,mobile}.png` 교체 · spec 체크리스트 구현·ui-verifier·산출물 체크

## 바로 다음 할 일

1. `/clear` → 새 세션 `/pr-review` (Opus/high): verifier·reviewer·contract-checker(API 변경 없음, `fetchConcepts` 기존) → PR 본문 `Roadmap: LP-1`, @whans1996 멘션(`router/index.js`·`authGuard.spec.js`·`App.spec.js`·A `AnalysisListView.spec.js` 시작 주소 `/`→`/analyses/new`), spec 3절 `content[]`→`items[]` 수정 사실 적기
2. 남은 체크리스트: reviewer 반영, PR CI 초록, 완료 표시(로드맵·WBS 04·간트 05 LP-1 끝 = 머지일)

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 공통 파일 `router/index.js`·`authGuard.spec.js`·`App.spec.js`, A 테스트 `AnalysisListView.spec.js`(시작 주소만) 변경 → PR에 @whans1996 멘션. A 파일(`QuizQuestion.vue`·`CodeViewer.vue`·`sample.json`)은 고치지 않는다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
