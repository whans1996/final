# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 12:06 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-321-review-outcome

## 현재 기능

**A 영역 follow-up 이슈 대신 처리** (12-03 사용자 지시·합의) · 6개 이슈, 브랜치 5개(worktree 3개 `../final-issues`·`../final-issues2`·`../final-issues3`) · PR은 사용자 확인 뒤 한꺼번에, @whans1996 멘션. 보류: EV-3 AC2 재채점(판정 키 결정 대기), SF-2(K-3d 머지 대기)

## 진행
- ✅ ① #323·#324 `feature/issue-323-interview-answer-sync` (841f760, reviewer 반영) push. PR 설명 `.harness/pr-issue-323.md`
- ✅ ② #329 `feature/issue-329-review-todo-lock` (`../final-issues`, 1822543): 회원 행 잠금 `ReviewPlanService.lockMember`, 동시성 테스트 3개. push 검증·reviewer 중. `.harness/pr-issue-329.md`
- ✅ ⑤ #250 `feature/issue-250-latest-request-a` (`../final-issues3`, 5241146) push, reviewer 중. 7개 이관, "볼 것" 10개는 변경 불필요. `.harness/pr-issue-250.md`
- 🟡 ③ #294 (b) 사용자 확정: `../final-issues2` `feature/issue-294-incremental-base` 미커밋 — `AnalysisPipeline.extract`에서 `findBaseLinks(id).filter(b -> !b.conceptIds().isEmpty())`, `IncrementalPipelineTest#issue294_*`, P-1b spec AC4 한 줄. 테스트 미실행
- 🟡 ④ #321 메인 폴더 `feature/issue-321-review-outcome` 미커밋 — `reviewplan/ReviewAction`(이동)·`AutoPlanOutcome.forWrong`, `ReviewOutcome.from`, `AutoPlanOutcomeTest`. 테스트 미실행

## 바로 다음 할 일
1. #329 push 끝나면 ③ `cd ../final-issues2/backend && ./gradlew test --tests '*IncrementalPipelineTest'`(red는 issue294만) → green → `verify be` → 커밋·push
2. ④ `verify be`(openapi.json이 바뀌지 않아야 함) → 커밋·push
3. reviewer 반영 → 사용자 확인 → PR 5개 생성(`gh pr create --body-file .harness/pr-issue-<n>.md`) → Codex 루프
4. worktree 정리(`git worktree remove`), EV-3 재채점 키 결정, UI 참고 사이트 조사

## 막힌 점 / 결정 필요
- EV-3 AC2 Gemini 키 무료 등급 확인 (예상 판정 약 2,400회)

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 과금 가능한 LLM 호출 금지. Gradle은 한 번에 하나씩(동시에 돌리면 시간 기준 테스트가 실패, #278)
