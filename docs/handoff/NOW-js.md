# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 20:36 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/rename-waycode

## 현재 기능

**PR #426 서비스 이름 왜이코드(WayCode)** (`feature/rename-waycode`) — Codex 지적 2건 반영, 재리뷰 요청 · **PR #424 WP-7b PR②** 머지됨 (12-07 20:33 KST)

## 진행
- #426 Codex FINDINGS 2건 반영: [P1] 머지된 `V1__init.sql` 주석 되돌림(CI check-migrations 실패 원인, 078c142), [P2] `frontend/public/og-image.png` 다시 생성(f1dde77)
- develop 병합(#424 포함, 64e54cc) 뒤 새로 들어온 파일에 "바이브노트" 없음 확인. `R__` 시드는 name upsert라 다시 적용돼도 안전, `seed-build --check` ✅
- 상대 PR #425(WP-9) 열림 → 먼저 머지되면 #426에서 `git merge origin/develop` 후 새 "바이브노트" 문구가 있는지 grep해 바꾼다

## 바로 다음 할 일
1. #426 Codex 재리뷰 결과 → COMPLETE면 사람이 GitHub에서 머지, FINDINGS면 /pr-review 8-3
2. #426 머지 뒤 `git switch develop && git pull` → `feature/WP-7b-seed-cards` 새 브랜치로 2.7 AC37 새 카드 20장(`html`·`css`·`jpa` 카테고리, `ConceptCategories.ORDERED`·FE `utils/conceptCategories.js`·NCS `category-defaults.json`, 카드마다 `prereq:`, 쓴 에이전트와 다른 에이전트의 원문 대조 검수) → 2.6 AC32·33 (마지막 PR이 `Roadmap: WP-7b`·`Closes #412`·spec DONE)
3. `feature/EV-3-v3-eval`(원격, spec APPROVED)은 12/15~ EV-3 때 이어 간다

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다 (레인 하네스 테스트 /var vs /private/var)
- 이름 바꿀 때 머지된 `V*__*.sql`은 주석도 고치지 않는다 (Flyway 체크섬)
- 레인 `final-v1` detached
