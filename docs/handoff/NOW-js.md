# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 11:46 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/LP-1-landing

## 현재 기능

**LP-1 랜딩 SC-01** · 브랜치 `feature/LP-1-landing` · spec `docs/specs/LP-1-landing.md` **APPROVED (11-30)** · 로드맵 LP-1 12/01~12/06 (Opus/high)

## 진행

- ✅ 첫 커밋 `docs(LP-1): LP-1·SF-1 일정 당김` (6a94aec)
- ✅ spec AC1~AC15 승인 (11-30, `docs(LP-1): spec 승인` 커밋·push). 사용자 결정 11-30: 코드 상자 = B `ShikiCode` + `foldLines`(머리 주석 접기), 코드 지도 = 노드 누르면 코드 전환(`openableFileIds`·`open-file`), 가입 링크 `/signup?redirect=/analyses/new`, 첫 화면 = 첫 개념 형광펜, 기본 탭 주니어
- ⬜ `/clear` → 새 세션 `/implement LP-1` (Opus/high)

## 바로 다음 할 일

1. `/clear` → 새 세션 `/implement LP-1` (Opus/high)
2. 구현 첫 순서: `views/landing/lineHint.js` + `landingSample.spec.js`(AC15) → `authGuard`(AC2, home·guestOnly·requiresAdmin → dashboard) → `ShikiCode` `foldLines`(AC5) → `LandingSample`(AC4~AC9, AC11) → `LandingQuiz`(AC10, A `QuizQuestion` import만) → `LandingPopularConcepts`(AC13) → `LandingView`·윗막대·푸터(AC1·AC3·AC12) → ui-verifier(AC14)
3. `HomeView.vue`·`HomeView.spec.js` 삭제, `App.spec.js`·`tailwindMigration.spec.js` 참조 확인

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 공통 파일 `router/index.js`·`authGuard.spec.js` 변경 → PR에 @whans1996 멘션. A 파일(`QuizQuestion.vue`·`CodeViewer.vue`·`sample.json`)은 고치지 않는다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
