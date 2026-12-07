# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 20:32 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/rename-waycode

## 현재 기능

**PR #424 WP-7b PR②** (`feature/WP-7b-review-schedule`, `Roadmap: WP-7b (일부)`) — CI ✅·**Codex ✅ 881d86e**, 사람이 GitHub에서 머지 대기 · **PR #426 서비스 이름 왜이코드(WayCode)** (`feature/rename-waycode`) — Codex 요청·대기 중

## 진행
- #424: Codex 지적 3건 모두 반영(재리뷰 3회), 스크린샷 SC-10·11·40을 화면 설계서·PR 본문에 반영 (8bf2fd5). SC-07 개념 탭은 완료 분석이 없어 Vitest로만 확인
- #426: 보이는 이름만 변경(식별자·`data/demo/team-repo`·지난 기록 그대로), develop 병합 뒤 push 전체 검증 ✅, PR 본문에 @whans1996 멘션
- 상대 PR #425(WP-9) 열림 → 먼저 머지되면 #426에서 `git merge origin/develop` 후 새 "바이브노트" 문구가 있는지 grep해 바꾼다

## 바로 다음 할 일
1. #426 Codex 결과 → COMPLETE면 NOW에 `Codex ✅`, FINDINGS면 /pr-review 8-3
2. #424 머지되면 `git switch develop && git pull` → `feature/WP-7b-seed-cards` 같은 새 브랜치로 2.7 AC37 새 카드 20장(`html`·`css`·`jpa` 카테고리, `ConceptCategories.ORDERED`·FE `utils/conceptCategories.js`·NCS `category-defaults.json`, 카드마다 `prereq:`, 쓴 에이전트와 다른 에이전트의 원문 대조 검수) → 2.6 AC32·33 (마지막 PR이 `Roadmap: WP-7b`·`Closes #412`·spec DONE)
3. BE dev 서버(8080)는 이 세션이 띄운 WP-7b 코드. 테스트 회원 `.harness/ui7b-*.txt` (커밋 안 됨)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다 (레인 하네스 테스트 /var vs /private/var)
- #424와 #426 둘 다 `docs/specs/WP-7-learning-loop.md`·`openapi.json`·NOW를 바꿈 → 나중 머지 쪽이 develop 병합으로 풀기 (openapi는 BE 테스트로 재생성)
- 레인 `final-v1` detached
