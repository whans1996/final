# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 22:30 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13b-social-settings

## 현재 기능

**WP-13b 소셜·설정** · spec `docs/specs/WP-13b-social-settings.md` **APPROVED** · 브랜치 `feature/WP-13b-social-settings` · AC1~AC26

## 진행
- ✅ **AC1~AC26 모두 green**, `/pr-review` 진행 중: verifier all 통과 · contract-checker 불일치 0 · reviewer 반드시 수정 1건(댓글 쓰기 경쟁 → `lockPost` FOR UPDATE + `hasReplies` FOR SHARE) + 권장 반영 `5ae8842` · 산출물 06·03·01 `dc74e15`
- **PR #407 열림** (head `dc74e15`, CI 진행 중, Codex 대기 `codex-review.mjs 407 --wait --status`). 본문 `.harness/pr-WP-13b.md`

## 바로 다음 할 일
1. Codex 루프: `node scripts/codex-review.mjs 407 --request --wait --status`(run_in_background). FINDINGS면 실패 테스트 먼저 → fix → push → 재요청. `gh pr checks 407`
2. 화면 점검: 8080 BE가 08:56에 띄운 옛 코드라 사람이 다시 띄워야 함(kill이 권한에 막힘) → `node scripts/ui-check.mjs /signup /me/settings /community/1 /community/write /notifications /people /admin/community-reports` 또는 ui-verifier → `docs/산출물/screens/SC-37…39`·06 `<img>` 커밋 → `node scripts/pr-screens.mjs SC-03 SC-15 SC-19 SC-37 SC-38 SC-39` → `gh pr edit 407 --body-file .harness/pr-WP-13b.md`
3. COMPLETE + CI 초록 → 완료 표시 커밋(spec DONE·로드맵 WP-13b 끝 날짜·04 WBS·05 간트) → 사람이 머지 (WP-4 #406 먼저 머지 권장)

## 막힌 점 / 결정 필요
- 8080 옛 BE 재시작 필요 (사람)
- 머지 순서: WP-4(V41) 먼저 머지 권장 (PR 본문에 적음)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 파일 변경 목록은 PR 본문 "공통 코드 변경"
- BE 18분. 레인 `final-v1` 작업 트리 detached로 남음 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
