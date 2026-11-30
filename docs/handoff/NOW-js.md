# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 11:55 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/LP-1-landing

## 현재 기능

**LP-1 랜딩 SC-01** · 브랜치 `feature/LP-1-landing` · spec `docs/specs/LP-1-landing.md` **APPROVED (11-30)** · 로드맵 LP-1 12/01~12/06 (Opus/high) · `/implement` 진행 중

## 진행

- ✅ AC15 `views/landing/lineHint.js`·`landingSample.spec.js`·`lineHint.spec.js` (cd314dd)
- ✅ AC2 `/` = `LandingView`(bare·guestOnly), 가드 guestOnly·requiresAdmin 실패 → dashboard, `HomeView` 삭제 (59c783e). App.spec·A `AnalysisListView.spec.js` AC16 시작 주소 `/analyses/new`로 (PR 멘션)
- ✅ AC5 `ShikiCode` `foldLines` (1ebcbe5)
- ✅ AC9 그래프 `openableFileIds`·`open-file` (Panel·Graph·Loader, a0247d4)
- 🔨 AC1 윗막대·푸터 뼈대만 (`LandingTopBar`·`LandingFooter`, LandingView 본문은 h1만)
- ⬜ `LandingSample`(AC4·AC6~AC9·AC11) → `LandingQuiz`(AC10) → `LandingPopularConcepts`(AC13) → `LandingHero`·`LandingSteps`·LandingView 조립(AC1·AC3·AC12) → ui-verifier(AC14)

## 바로 다음 할 일

1. `views/landing/__tests__/LandingSample.spec.js` 먼저: 기본 탭 JUNIOR, 탭 바꾸면 summary·role·reason 바뀜(AC4), 첫 개념 파일 id 3·형광펜 25~30·scrollIntoView 안 부름(AC6), 개념 누르면 파일·형광펜·aria-pressed·contextNote·카드 보기 링크(AC7), 읽기 순서 3·7·12만 버튼(AC8), `StructureGraphLoader` 스텁 open-file → 파일 전환(AC9), 출처(AC11)
2. 구현 `LandingSample.vue`: `ShikiCode :fold-lines="file.headerLines" :highlight :animate="!reduced"`, `BaseTabs` 3수준
3. 산출물 06 화면설계서 SC-01 "현재 구현" 줄(125행)은 마무리 때 고친다

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 공통 파일 `router/index.js`·`authGuard.spec.js`·`App.spec.js`, A 테스트 `AnalysisListView.spec.js`(시작 주소만) 변경 → PR에 @whans1996 멘션. A 파일(`QuizQuestion.vue`·`CodeViewer.vue`·`sample.json`)은 고치지 않는다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
