# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 11:33 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-323-interview-answer-sync

## 현재 기능

**A 영역 follow-up 이슈 대신 처리** (12-03 사용자 지시: 김동환 K-3d가 오래 걸려 B가 처리, 사용자 합의) · 이슈 6개 #323·#324·#329·#294·#321·#250 · 각 `feature/issue-<번호>-slug` 브랜치·PR, PR마다 @whans1996 멘션. 보류: EV-3 AC2 재채점(판정 키 결정 대기, `feature/EV-3-v3-eval`), SF-2(K-3d 머지 대기)

## 진행

- ✅ ① #323·#324 `feature/issue-323-interview-answer-sync` (801e632): InterviewAnswerBox 다시 조회 반영·보내는 중 초안 보존, Vitest 4개, verify fe 통과. PR 전
- 결정 (사용자): #329 = 회원 행 `FOR UPDATE`로 TODO 생성 경로 직렬화 / #294 = (a) `findBase`에서 concept 단계 성공 기록 없는 분석 제외

## 바로 다음 할 일

1. ① PR: reviewer → `.harness/pr-issue-323.md` → PR (Closes #323·#324, @whans1996)
2. ② #329 `feature/issue-329-review-todo-lock`: `ReviewPlanService`의 TODO 생성 경로(`addIfNoTodo`·`addManual`·`addWish`·오답 `insertAtFreeDate`) 앞에 `UserMapper` 회원 행 `FOR UPDATE`, 다른 날짜 동시 담기 테스트(`ReviewPlanConcurrencyTest`)
3. ③ #294 `findBase`(VersionCompareMapper.xml) 조건 + P-1b spec AC1 한 줄 → ④ #321 `ReviewOutcome.forWrong`·`ReviewAction`을 reviewplan으로(openapi 스키마 이름 그대로) → ⑤ #250 A FE 조회 useLatestRequest 이전
4. 끝나면 EV-3 재채점 키 결정, 그 뒤 UI 참고 사이트 조사(사용자가 예시 사이트 줄 예정)

## 막힌 점 / 결정 필요

- EV-3 AC2: Gemini 키가 무료 등급인지 사용자 확인 필요 (예상 판정 약 2,400회)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 과금 가능한 LLM 호출은 하지 않는다 (무료 등급·GMS만). A 파일 변경 PR은 "공통 코드 변경"에 파일·이유 + @whans1996
