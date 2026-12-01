# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 13:37 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-243-admin-challenge-tw

## 현재 기능

**#243 관리자 챌린지 화면 Tailwind 이전** (F-29 다크 대비) · 이슈 PR, spec 없음, `Refs #243`(닫지 않음) · 브랜치 `feature/issue-243-admin-challenge-tw` · PR 아직 없음(push 전)

## 진행

- ✅ `AdminChallengeListView`·`EditView`(공통), `AdminChallengeTable`·`Form`·`StatusTabs`(A, 사용자 동의) → 토큰 클래스·BaseButton·BaseBadge (`4f99be0`), 로드맵·WBS AM-1 표기 (`5ba1ccf`)
- ✅ `/pr-review`: verify all 통과, reviewer 반드시 수정 2(`tailwindMigration.spec.js` 39→44, 결정로그 새 행)·권장 4(th 구분선, 아이콘 text-lg, CD-1b spec 8절, 주석) 반영 (`543850c`)
- ✅ PR 설명 `.harness/pr-issue-243.md` (제목 `refactor(F-29): 관리자 챌린지 목록·수정 화면을 Tailwind·토큰으로 이전 (#243)`)
- ⛔ 화면 확인 못함: `.harness/auth.json` 로그인 만료 (ADMIN 계정 필요)

## 바로 다음 할 일

1. 사용자 확인 → `git push -u origin feature/issue-243-admin-challenge-tw` → `gh pr create --base develop --title "<위 제목>" --body-file .harness/pr-issue-243.md` → `node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드
2. 사용자가 `node <scratchpad>/save-login.mjs`로 ADMIN 로그인 → ui-verifier로 `/admin/challenges`·`/new`·수정·삭제 대화상자 라이트·다크 × 1280·375 → `docs/산출물/screens/SC-21-*` 교체·06 SC-21 절 → `node scripts/pr-screens.mjs SC-21` → `gh pr edit --body-file`
3. CI·Codex ✅ 뒤 GitHub에서 본인 머지. SF-2는 K-3d(12/10) 뒤

## 막힌 점 / 결정 필요

- #243 담당자를 AM-1 담당(whans1996)으로 옮길지 — PR 설명에서 물음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- SF-2도 SF-1 부록 형식(spec 9절 ③)과 작업표(`.harness/sf1/` 방식, `build.mjs` 뒤 반드시 `fill.mjs`)를 쓴다
