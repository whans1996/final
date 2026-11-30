# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 09:47 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1c-quiz-review-reward

## 현재 기능

**U-1c 퀴즈·복습 마이크로 보상** · spec `docs/specs/U-1c-quiz-review-reward.md` APPROVED (11-30) · 브랜치 `feature/U-1c-quiz-review-reward`

## 진행

- ✅ AC1~AC3 `frontend/src/utils/reward.js`(quizCelebration·todayAllDone·justCompleted·learnedConceptCount, 상수 COUNT_UP_MS·POP_STAGGER_MS·POP_MS·BURST_PIECES·BURST_MS) + `src/utils/__tests__/reward.spec.js` 16개 green
- ⬜ AC4 ScoreCountUp · AC5·AC7 RewardPop · AC10·AC11 RewardBurst · AC6 QuizView · AC8 ReviewPlanView · AC9 ChallengeProgressNotice · AC12 ui-verifier

## 바로 다음 할 일

1. `src/components/reward/__tests__/RewardBurst.spec.js`(AC10·AC11, fake timers·matchMedia mock·random 주입) red → `RewardBurst.vue`
2. 이어서 `ScoreCountUp.vue`(AC4, rAF mock)·`RewardPop.vue`(AC5·AC7, `play` 키·`delay`)
3. 그 뒤 A 파일 진입점(QuizView·QuizQuestion·ReviewPlanView·ReviewPlanItem·ChallengeProgressNotice). QuizView `completedCount`는 `learnedConceptCount`로 바꾼다

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일 5개 진입점 수정 → PR에 @whans1996 멘션
- `.harness/auth.json` refresh 토큰 만료: ui-verifier 전에 로컬 테스트 계정으로 다시 만든다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
