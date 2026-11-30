# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 10:02 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1c-quiz-review-reward

## 현재 기능

**U-1c 퀴즈·복습 마이크로 보상** · spec `docs/specs/U-1c-quiz-review-reward.md` APPROVED (11-30) · 브랜치 `feature/U-1c-quiz-review-reward`

## 진행

- ✅ AC1~AC3 `frontend/src/utils/reward.js`(quizCelebration·todayAllDone·justCompleted·learnedConceptCount, 상수 COUNT_UP_MS·POP_STAGGER_MS·POP_MS·BURST_PIECES·BURST_MS) + `src/utils/__tests__/reward.spec.js` 16개 green
- ✅ AC4·AC5·AC10·AC11 `components/reward/` ScoreCountUp·RewardPop·RewardBurst (+spec 14개)
- ✅ AC5·AC6·AC9 퀴즈: QuizCelebration, QuizQuestion `popDelay`, QuizView 연결, ChallengeProgressNotice `since`·`@just-completed`(+spec)
- ✅ AC7·AC8·AC9 복습: ReviewPlanItem `pop`, ReviewDayComplete, ReviewPlanView(justDone·reviewSince·todayDone→색종이) (+spec). verify fe 전체 통과
- ⬜ AC12 ui-verifier · 산출물 · /pr-review

## 바로 다음 할 일

1. AC12 ui-verifier: BE local + FE dev, `.harness/auth.json` 다시 만들고 SC-08 만점 결과·SC-11 오늘 복습 끝(+복습 챌린지 방금 달성) × 1280·375 × 라이트·다크
2. 산출물 화면 설계서 SC-08·SC-11에 보상 연출 한 줄, spec 체크리스트
3. `/pr-review` (A 파일 5개 + CODEOWNERS → @whans1996 멘션)

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일 5개 진입점 수정 + 공통 `.github/CODEOWNERS` 줄 추가 → PR에 @whans1996 멘션
- `.harness/auth.json` refresh 토큰 만료: ui-verifier 전에 로컬 테스트 계정으로 다시 만든다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
