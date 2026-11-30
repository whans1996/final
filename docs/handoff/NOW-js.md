# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 09:35 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1c-quiz-review-reward

## 현재 기능

**U-1c 퀴즈·복습 마이크로 보상** · spec `docs/specs/U-1c-quiz-review-reward.md` **APPROVED (11-30)** · 브랜치 `feature/U-1c-quiz-review-reward`

## 진행

- ✅ PR #276(#274 U-1b) 11/30 09:13 머지, #274 닫힘
- ✅ U-1c spec 초안 AC1~AC12: 판정 유틸 `utils/reward.js`(quizCelebration·todayAllDone·justCompleted), 점수 카운트업, 정답 배지 튀기, 만점·학습함 배너+색종이, 복습 체크 튀기·오늘 복습 끝 배너, 챌린지 "방금 달성!"(since = attempt.createdAt / doneAt), RewardBurst(직접 구현), reduced-motion
- ✅ 사용자 결정 11-30: 4곳 모두, FE만(BE·API 변경 없음), 새 의존성 없음 → 결정로그 행 추가

## 바로 다음 할 일

1. `/clear` 후 새 세션 `/implement U-1c` (Opus/high): AC1~AC3 `src/utils/__tests__/reward.spec.js`부터 red
2. 로드맵 U-1c는 12/09~12/11 그대로(당길지 미정). 일찍 끝나면 완료 표시 커밋에서 실제 날짜로 고친다

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일 5개(QuizView·QuizQuestion·ReviewPlanView·ReviewPlanItem·ChallengeProgressNotice) 진입점 수정 → PR에 @whans1996 멘션
- `.harness/auth.json` refresh 토큰 만료: ui-verifier 전에 로컬 테스트 계정으로 다시 만든다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
