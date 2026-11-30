# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 14:21 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1d-landing-gsap

## 현재 기능

**U-1d 랜딩 스크롤 연출 GSAP** · 브랜치 `feature/U-1d-landing-gsap` · spec `docs/specs/U-1d-landing-gsap.md` **APPROVED (11-30 김준섭)** · 로드맵 U-1d 12/01~12/03

## 진행

- ✅ spec 승인 (AC1~AC10)
- 🔨 이번 세션 목표: AC1~AC10 전부 (FE만, 작은 기능). 순서: gsap 설치 → `useLandingMotion` AC1·AC3·AC4·AC5·AC7·AC8·AC9 → `LandingHero` AC2 → `LandingPopularConcepts` settled AC6 → `LandingView` 연결 → 빌드 청크 확인 → ui-verifier AC10

## 바로 다음 할 일

1. `cd frontend && npm i -E gsap@3.15.1`, 루트 README 기술 스택에 `GSAP(랜딩 스크롤 연출)`
2. `src/views/landing/__tests__/useLandingMotion.spec.js`·`gsapImport.spec.js` red → `src/views/landing/useLandingMotion.js`

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일(`QuizQuestion.vue`·`CodeViewer.vue`·`sample.json`)은 고치지 않는다. package.json·lock은 공통 → PR에 @whans1996 멘션
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
