# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 19:11 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-review-schedule

## 현재 기능

**WP-7b PR② #424** (`feature/WP-7b-review-schedule`, `Roadmap: WP-7b (일부)`) Codex ✅ 881d86e (재리뷰 3회) + **서비스 이름 왜이코드(WayCode)** (`feature/rename-waycode`, 커밋 1945e3c, 아직 push·PR 안 함)

## 진행
- #424 Codex: 1차 P2(내 문항 상한 스냅샷) → e6e2349, 2차 P2 2건(날짜를 오늘로 옮기면 평가 버튼·개념 연결 변경 시 직무 강조 다시 부름) → 881d86e (`ReviewPlanAddButton.saveDate` 오늘이면 `fetchTodayReview` 다시, `AnalysisConceptsTab` `links-changed` → `AnalysisDetailView` `loadJobFocus`). push + `codex-review.mjs 424 --request --wait` 백그라운드 (재리뷰 3회째)
- develop 병합(WP-4 #423): 내 에러 코드 `ANALYSIS_023`(이미 연결)·`024`(끝나지 않은 분석)
- BE 개발 서버 8080 새 코드로 띄움(옛 서버 종료), ui-verifier 스크린샷 진행 중(한도로 멈췄다가 재개)

## 바로 다음 할 일
1. Codex 결과: COMPLETE면 NOW에 `Codex ✅ <sha>`, FINDINGS면 /pr-review 8-3 (같은 주제 2회 재지적이면 멈추고 보고)
2. ui-verifier 결과 → `docs/산출물/screens/SC-10-wp7b-*`·`SC-11-wp7b-*`·`SC-40-wp7b-*`·`SC-07-wp7b-*`를 `06-화면설계서.md` SC-07·10·11·40 절에 `<img>` → 커밋·push → `node scripts/pr-screens.mjs SC-10 SC-11 SC-40 SC-07` → `.harness/pr-WP-7b-2.md` "스크린샷" → `gh pr edit 424 --body-file`
3. `git switch feature/rename-waycode` → `git merge origin/develop` → push → 사용자 확인 후 PR (@whans1996 멘션)
4. 그다음 2.7 AC37 → 2.6 (새 PR)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다 (레인 하네스 테스트 /var vs /private/var). push 검증 중 gradle 금지
- 브랜치를 바꾸면 FE dev 서버(5173)가 그 코드를 보여 준다 → 스크린샷 끝난 뒤 바꾸기
- 레인 `final-v1` detached
