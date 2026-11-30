# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 10:09 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1c-quiz-review-reward

## 현재 기능

**U-1c 퀴즈·복습 마이크로 보상** · spec `docs/specs/U-1c-quiz-review-reward.md` APPROVED (11-30) · 브랜치 `feature/U-1c-quiz-review-reward`

## 진행

- ✅ AC1~AC3 `frontend/src/utils/reward.js`(quizCelebration·todayAllDone·justCompleted·learnedConceptCount, 상수 COUNT_UP_MS·POP_STAGGER_MS·POP_MS·BURST_PIECES·BURST_MS) + `src/utils/__tests__/reward.spec.js` 16개 green
- ✅ AC4·AC5·AC10·AC11 `components/reward/` ScoreCountUp·RewardPop·RewardBurst (+spec 14개)
- ✅ AC5·AC6·AC9 퀴즈: QuizCelebration, QuizQuestion `popDelay`, QuizView 연결, ChallengeProgressNotice `since`·`@just-completed`(+spec)
- ✅ AC7·AC8·AC9 복습: ReviewPlanItem `pop`, ReviewDayComplete, ReviewPlanView(justDone·reviewSince·todayDone→색종이) (+spec). verify fe 전체 통과
- ✅ 산출물 06 화면설계서 SC-08·SC-11 마이크로 보상 줄, spec 체크리스트 (3cbc1b3)
- ✅ AC12 ui-verifier: 만점 결과·오늘 복습 끝·reduced-motion × 1280·375 × 라이트·다크 문제 0건 (API는 page.route로 고정. 그 스크린샷은 모킹한 알림 배지에 'undefined'가 찍혀 산출물에 넣지 않음)

## 바로 다음 할 일

1. `/clear` 후 새 세션 `/pr-review` (Opus/high): reviewer·verifier → PR 본문 `Roadmap: U-1c`, A 파일 5개(QuizView·QuizQuestion·ReviewPlanView·ReviewPlanItem·ChallengeProgressNotice)와 공통 `.github/CODEOWNERS` 때문에 @whans1996 멘션. 완료 표시 커밋에서 로드맵 U-1c 날짜를 실제 날짜로 당긴다(원래 12/09~12/11)
2. SC-08·SC-11 보상 스크린샷은 실제 BE로 ST-1 재촬영 때 찍는다

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일 5개 진입점 수정 + 공통 `.github/CODEOWNERS` 줄 추가 → PR에 @whans1996 멘션
- `.harness/auth.json` refresh 토큰 만료: ui-verifier 전에 로컬 테스트 계정으로 다시 만든다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
