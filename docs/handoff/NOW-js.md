# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 14:32 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-323-interview-answer-sync

## 현재 기능

**A 영역 follow-up 이슈 대신 처리** (12-03 사용자 지시·합의) · PR 5개 #335~#339 (@whans1996 멘션). 머지는 사용자가 GitHub에서. 그 뒤: SF-2(K-3d #334 머지됨 → 시작 가능), EV-3 AC2 재채점(판정 키 결정 대기), UI 참고 사이트 조사
## 진행
- ✅ Codex COMPLETE: #335(b042053, P1 반영: 부모가 목록 바꾸면 진행 중 조회 무효), #337(#294), #338(#321), #339(#250, develop 합침)
- 🟡 #336(#329, worktree `../final-issues`): Codex P2(챌린지 재집계와 교착)로 **사용자 선택: DB 제약 방식으로 변경**. 미커밋: 잠금 코드 develop으로 되돌림, `V27__review_plan_one_todo.sql`(생성 열 `todo_concept_id` + UNIQUE `uk_review_plans_one_todo`, 중복 TODO 정리), `ReviewPlanService.changeStatus` DuplicateKeyException → 409, `ReviewPlanConcurrencyTest#issue329_DB는_…` 추가·주석 정리, 03 ERD V27, 결정로그 12-03 행. `verify be` 백그라운드 실행 중
- 사고 기록: 메인 폴더에서 `git stash -q push` 오타로 예전 stash(sf1-spec)가 문서 3개에 충돌로 들어옴 → 사용자가 `git restore`로 되돌림, stash는 그대로
## 바로 다음 할 일
1. `../final-issues` verify be 통과 → 커밋 `fix(K-2b): 복습 TODO 하나를 DB 제약으로 (#329 Codex P2)` → push → `gh pr edit 336 --body-file .harness/pr-issue-329.md` → `node scripts/codex-review.mjs 336 --request --wait --status`
2. V27 번호: 김동환 I-2도 V27 예정 → 먼저 머지되는 쪽이 V27, 나중 쪽 `git mv`로 V28 (PR 본문에 적음)
3. 모두 머지되면 `git worktree remove ../final-issues ../final-issues2 ../final-issues3`
## 막힌 점 / 결정 필요
- EV-3 AC2 Gemini 키 무료 등급 확인 (예상 판정 약 2,400회)
## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 과금 가능한 LLM 호출 금지. Gradle은 한 번에 하나씩(#278). stash 명령은 `git stash push -q`(옵션 순서 주의), pop 금지
