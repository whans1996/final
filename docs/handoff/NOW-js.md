# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 14:32 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1d-landing-gsap

## 현재 기능

**U-1d 랜딩 스크롤 연출 GSAP** · 브랜치 `feature/U-1d-landing-gsap` · spec `docs/specs/U-1d-landing-gsap.md` APPROVED (11-30) · 로드맵 U-1d 12/01~12/03

## 진행

- ✅ spec 승인 · 형광펜을 `scaleX` 대신 `backgroundSize` 쓸기로 (inline 구절은 transform이 안 먹음, 사용자 선택, 결정로그)
- ✅ AC1~AC9 Vitest green (`useLandingMotion.spec.js` 20 · `gsapImport.spec.js` · `LandingHero.spec.js` · `LandingPopularConcepts` settled · `LandingView` 연결), verify fe 통과
- ✅ 빌드: GSAP는 `gsap-*.js`·`ScrollTrigger-*.js` 별도 청크, 진입 청크엔 import 경로만
- ⬜ AC10 ui-verifier (`/?motion=off` 1280·375 × 라이트·다크, `/` 콘솔 에러 0)

## 바로 다음 할 일

1. FE dev 서버(`cd frontend && npm run dev`) + BE(local) 띄우고 ui-verifier: `/?motion=off`에서 형광펜 다크 가독성·375 줄마다 칠함·가로 스크롤 없음, `/` 콘솔 에러 0 + 아래로 스크롤 시 절 등장
2. 산출물 06 SC-01 "현재 구현"에 연출 한 줄·스크린샷 교체 → spec 체크 → `/pr-review` (PR 본문 `Roadmap: U-1d`, package.json·lock @whans1996 멘션)

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일(`QuizQuestion.vue`·`CodeViewer.vue`·`sample.json`)은 고치지 않는다. package.json·lock은 공통 → PR에 @whans1996 멘션
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
