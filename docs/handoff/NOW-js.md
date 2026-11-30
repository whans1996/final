# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 09:58 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1c-quiz-review-reward

## 현재 기능

**U-1c 퀴즈·복습 마이크로 보상** · spec `docs/specs/U-1c-quiz-review-reward.md` APPROVED (11-30) · 브랜치 `feature/U-1c-quiz-review-reward`

## 진행

- ✅ AC1~AC3 `frontend/src/utils/reward.js`(quizCelebration·todayAllDone·justCompleted·learnedConceptCount, 상수 COUNT_UP_MS·POP_STAGGER_MS·POP_MS·BURST_PIECES·BURST_MS) + `src/utils/__tests__/reward.spec.js` 16개 green
- ✅ AC4·AC5·AC10·AC11 `components/reward/` ScoreCountUp·RewardPop·RewardBurst (+spec 14개)
- ✅ AC5·AC6·AC9 퀴즈: QuizCelebration, QuizQuestion `popDelay`, QuizView 연결, ChallengeProgressNotice `since`·`@just-completed`(+spec)
- ⬜ AC7 ReviewPlanItem `pop` · AC8 ReviewDayComplete·ReviewPlanView · AC12 ui-verifier

## 바로 다음 할 일

1. AC7: `components/reviewplan/__tests__/ReviewPlanItem.spec.js` 새로 → ReviewPlanItem `pop` prop(체크·학습 상태 줄 RewardPop)
2. AC8: `ReviewDayComplete.vue` + ReviewPlanView(방금 DONE id 기억, todayAllDone false→true면 배너+RewardBurst, `ChallengeProgressNotice :since=doneAt`), `views/__tests__/ReviewPlanView.spec.js` 케이스
3. 전체 verify → ui-verifier(AC12) → 산출물 화면 설계서 SC-08·SC-11 한 줄 → /pr-review

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일 5개 진입점 수정 + 공통 `.github/CODEOWNERS` 줄 추가 → PR에 @whans1996 멘션
- `.harness/auth.json` refresh 토큰 만료: ui-verifier 전에 로컬 테스트 계정으로 다시 만든다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
