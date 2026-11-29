# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-29 20:26 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/L-1c-loop-close

## 현재 기능

**L-1c 루프 닫기 ("학습함" 정의 통일·정답이면 복습 완료·이어서 학습·통계)** `docs/specs/L-1c-loop-close.md` (APPROVED 11-29, `/implement` 진행 중) · 브랜치 `feature/L-1c-loop-close` · 로드맵 L-1c 11/30~12/05

## 진행

- ✅ spec 승인 커밋·push (8e1ddff6)
- 🟡 미커밋, AC1~AC14 코드·테스트 모두 작성. 1차 verify: FE 내 spec 4개 통과(무관 3개 부하 실패 → 재실행 중), BE는 F-14 `QuizApiTest#AC7`만 실패 → L-1c 규칙으로 기대값 고침, BE 전체 재실행 중. 문서: spec 5·7절, 06 SC-04·08·11, 03 ERD
  - BE: V19 `done_via`, `learning/`(LearningMapper.xml 조각 openableQuestions·lastAnswers·conceptStates, LearningQueryService, LearningSummaryService·Controller `GET /api/users/me/learning-summary`), UserStatsMapper, QuizService.submit `review`·completeByQuiz, ReviewPlanService(빈 날짜·doneVia·quizRequired), ChallengeParticipantMapper.countDoneReviews, RecommendationMapper·Service
  - BE 테스트: `quiz/LearningStateTest`(AC1·2·8), `QuizAttemptReviewTest`(AC3~7), `LearningSummaryApiTest`(AC11), `ChallengeProgressTest#L1c_AC9`, `RecommendationApiTest#L1c_AC10`·AC1·AC2 기대값 갱신, `ReviewPlanServiceTest#AC7` 갱신
  - FE: `utils/quizFormat.reviewLabel`, `QuizQuestion`·`QuizView`(AC12), `ReviewPlanItem`(AC13), `api/learning.js`·`components/dashboard/LearningSummaryPanel.vue`·`DashboardView`(useLatestRequest, AC14), adoption spec 등록

## 바로 다음 할 일

1. verifier 결과로 실패 고치기 → 커밋 `feat(L-1c): 학습함 정의·정답이면 복습 완료·학습 현황 (AC1~AC14)` + `docs/api/openapi.json` 포함 → push
2. contract-checker(spec 3절 ↔ openapi ↔ `api/learning.js`·`quizzes.js`·`reviewPlans.js`), BE·FE dev 서버 띄워 ui-verifier(`/dashboard`·`/review-plans`·퀴즈 결과)
3. `/pr-review` (공통 파일 V19·UserStatsMapper·UserStatsResponse → @JoonseobKim 멘션, `#250` 일부)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 개발 서버 8080·5173 꺼져 있음. 화면 점검 때 다시 띄운다
