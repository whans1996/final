# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 11:46 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-323-interview-answer-sync

## 현재 기능

**A 영역 follow-up 이슈 대신 처리** (12-03 사용자 지시·합의) · 이슈 6개 #323·#324·#329·#294·#321·#250 · 각 `feature/issue-<번호>-slug` 브랜치·PR, @whans1996 멘션. 보류: EV-3 AC2 재채점(판정 키 결정 대기), SF-2(K-3d 머지 대기)

## 진행

- ✅ ① #323·#324 `feature/issue-323-interview-answer-sync` (801e632·841f760 reviewer 권장 2 반영, Vitest 7개), push. PR 설명 `.harness/pr-issue-323.md` 준비, PR은 사용자 확인 뒤 한꺼번에
- 🟡 ② #329 worktree `../final-issues` 브랜치 `feature/issue-329-review-todo-lock`: `ReviewPlanConcurrencyTest#issue329_*` 2개 작성(red 확인 중, 커밋 전)
- ⚠️ #294 (a)안 빈틈 발견: 형식 오류 실패는 concept 호출이 success=TRUE로 남아 못 거르고, 바뀐 파일이 없어 추출을 건너뛴 정상 분석을 기준에서 뺌 → 사용자에게 (b) 재확인 필요

## 바로 다음 할 일

1. ② green: `ReviewPlanMapper.lockMember(userId)`(`SELECT id FROM users WHERE id=#{userId} FOR UPDATE`) + `ReviewPlanService.lockMember` 공개 메서드, `addManual`·`addNcsUnit`·`changeStatus`·`addWish`·`addAutoPlans`·`lockForQuiz` 첫 문장에서 호출. 트랜잭션 첫 잠금이어야 교착이 없으므로 `QuizService.submit` 맨 앞(insertAttempt의 FK S 잠금 전), `ConceptWishService.wish` 맨 앞(lockConcept 전)에도 호출 → `verify be`
2. #294 방식 재확인 → ③ → ④ #321: `reviewplan/ReviewAction`·`AutoPlanOutcome.forWrong` 새로, `ReviewOutcome.from()`, openapi 그대로 → ⑤ #250
3. 끝나면 PR 일괄 확인·생성, EV-3 재채점 키 결정, UI 참고 사이트 조사

## 막힌 점 / 결정 필요

- #294 방식 (a)/(b) 재확인. EV-3 AC2 Gemini 키 무료 등급 확인

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 과금 가능한 LLM 호출 금지. A 파일 변경 PR은 "공통·상대 영역 변경"에 파일·이유 + @whans1996
