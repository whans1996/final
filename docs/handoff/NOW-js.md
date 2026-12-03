# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 14:42 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-323-interview-answer-sync

## 현재 기능

**A 영역 follow-up 이슈 대신 처리 — PR 5개 머지 대기** (12-03 사용자 지시·합의) · #335(#323·#324) #336(#329) #337(#294) #338(#321) #339(#250) 모두 Codex COMPLETE·CI 초록(#336 1개 진행 중). 머지는 사용자가 GitHub에서(@whans1996 멘션함). 다음: SF-2(K-3d #334 머지됨, 시작 가능), EV-3 AC2 재채점(판정 키 결정 대기), UI 참고 사이트 조사
## 진행
- ✅ #336은 Codex P2(챌린지 재집계와 교착)로 사용자 선택에 따라 **DB 제약**으로 바꿈: V27 생성 열 `todo_concept_id`(VIRTUAL, STORED는 CASCADE FK 때문에 MySQL 1215) + UNIQUE `uk_review_plans_one_todo`, 잠금 코드 되돌림, `changeStatus` 중복 키 → 409, `ReviewPlanApiTest` 데이터 정리, 03 ERD·결정로그 (3715631)
- ✅ #335 Codex P1(늦은 조회 응답이 이전 답 덮음) 반영 (b042053)
## 바로 다음 할 일
1. 사용자가 PR 5개 머지 (#339 먼저면 결정로그 12-03 행 순서가 자연스러움). V27은 김동환 I-2와 겹칠 수 있음 → 나중 머지 쪽이 `git mv`로 V28
2. 머지 뒤 `git worktree remove ../final-issues ../final-issues2 ../final-issues3`, `git switch develop && git pull`
3. 사용자가 고르면: SF-2 `/implement SF-2` (Sonnet/medium, `feature/SF-2-seed-review-batch2`에서 `git merge origin/develop` → `node scripts/seed-check.mjs --be` → 부록 A 머리 AC1·AC2) 또는 UI 참고 사이트 조사
## 막힌 점 / 결정 필요
- EV-3 AC2 Gemini 키 무료 등급 확인 (예상 판정 약 2,400회)
## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 과금 가능한 LLM 호출 금지. Gradle은 한 번에 하나씩(#278). stash는 `git stash push -q`(옵션 순서), pop 금지 (예전 stash `sf1-spec` 보존 중)
