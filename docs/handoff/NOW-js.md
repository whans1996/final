# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-08 16:29 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-416-wrongnote-code

## 현재 기능

**#416 오답 노트에 코드 빈칸 문항의 코드 보이기** (`feature/issue-416-wrongnote-code`, head b791dff, push 전) · 이슈 #416 (area:B) · WP-7b 후속. 직전 #431은 PR #435로 12/08 머지

## 진행
- ✅ 7be99a0 BE `QuizMapper.xml` wrongNotes `q.type, q.code`·`WrongNoteRow`·`WrongNoteItemResponse`·`WrongNoteService.item()`, FE `WrongNoteItem.vue` CodeBlock, openapi.json, WP-7 spec AC18 메모·화면설계서 SC-27 행
- ✅ `/pr-review`: verifier all 통과(7be99a0, 커버리지 95.9%) · reviewer 반드시 0, 권장 3 모두 반영 · contract 불일치 1(L-1b spec 예시) 반영
- ✅ 582aa29 테스트 이름 `AC18_issue416_…`·FE 픽스처 type·code, b791dff L-1b spec API 계약에 type·code
- ✅ PR 설명 `.harness/pr-issue-416.md` (스크린샷 칸 `SCREENSHOTS_PLACEHOLDER`만 남음)
- 🟡 ui-verifier SC-27 스크린샷 중: 오답 노트 API를 가로채 CODE_BLANK·OX 항목 → `.harness/screens/issue416_{desktop,mobile}_wrong_notes_code.png` (BE 8080·FE 5173은 이 트리에서 이미 실행 중, BE는 변경 전 빌드)

## 바로 다음 할 일
1. 스크린샷을 `docs/산출물/screens/SC-27-wrong-notes-code-blank-{desktop,mobile}.png`로 복사 → `06-화면설계서.md` SC-27 절에 `<img>` → 커밋 `docs(WP-7b): 오답 노트 코드 빈칸 스크린샷 (SC-27)`
2. push(`TMPDIR=… git push -u origin feature/issue-416-wrongnote-code`, timeout 600000) → `node scripts/pr-screens.mjs SC-27`로 PLACEHOLDER 교체 → 사용자 확인 후 `gh pr create --base develop --title "fix(WP-7b): 오답 노트에 코드 빈칸 문항의 코드 보이기 (#416)" --body-file .harness/pr-issue-416.md`
3. Codex 루프 `node scripts/codex-review.mjs <PR> --request --wait --status` (background) → 완료 뒤 #429

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- 실제 LLM 호출 금지(mock만)
- 레인 `final-v1` detached
