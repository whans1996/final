# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 12:40 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-321-review-outcome

## 현재 기능

**A 영역 follow-up 이슈 대신 처리** (12-03 사용자 지시·합의) · 6개 이슈, 브랜치 5개 모두 push·reviewer 반영 끝 · **PR 생성 사용자 확인 대기** (각 `.harness/pr-issue-<n>.md`, @whans1996 멘션). 보류: EV-3 AC2 재채점(판정 키 결정 대기), SF-2(K-3d 머지 대기)
## 진행
- ✅ #323·#324 `feature/issue-323-interview-answer-sync` (841f760) · `pr-issue-323.md`
- ✅ #329 `feature/issue-329-review-todo-lock` (`../final-issues`, d7ff463): `UserService.lockMember`, 잠금 순서 회원 → 카드(리뷰 쓰기 포함), 동시성 테스트 5개 · `pr-issue-329.md`
- ✅ #294 `feature/issue-294-incremental-base` (`../final-issues2`, 5809544): 기준 연결 0개면 전체 추출 · `pr-issue-294.md`
- ✅ #321 `feature/issue-321-review-outcome` (메인 폴더, 6729102): `reviewplan.AutoPlanOutcome`·`ReviewAction`, openapi 그대로 · `pr-issue-321.md`
- ✅ #250 `feature/issue-250-latest-request-a` (`../final-issues3`, fd62a11): 7개 + ReviewPlanView 이관, `api/analyses.js` signal, 로드맵 AM-1·결정로그 12-03 행 · `pr-issue-250.md`
## 바로 다음 할 일
1. 사용자 확인 뒤 PR 5개: 브랜치마다 `gh pr create --base develop --head <브랜치> --title "<첫 커밋 제목>" --body-file .harness/pr-issue-<n>.md` → `node scripts/codex-review.mjs <PR>`로 Codex 루프
2. 머지는 사람이 GitHub에서 (A 확인 뒤). 머지되면 `git worktree remove ../final-issues ../final-issues2 ../final-issues3` (worktree의 `frontend/node_modules` 링크는 `.git/info/exclude`에 넣음)
3. 그 뒤 EV-3 AC2 재채점 키 결정(무료 등급 확인), UI 참고 사이트 조사(사용자가 예시 사이트 줄 예정)
## 막힌 점 / 결정 필요
- PR 생성 확인. EV-3 AC2 Gemini 키 무료 등급 확인 (예상 판정 약 2,400회)
## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 과금 가능한 LLM 호출 금지. Gradle은 한 번에 하나씩(동시에 돌리면 시간 기준 테스트가 실패, #278)
