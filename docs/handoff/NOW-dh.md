# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-29 19:49 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/L-1c-loop-close

## 현재 기능

**L-1c 루프 닫기 ("학습함" 정의 통일·정답이면 복습 완료·이어서 학습·통계)** `docs/specs/L-1c-loop-close.md` (APPROVED 11-29) · 브랜치 `feature/L-1c-loop-close` · 로드맵 L-1c 11/30~12/05

## 진행

- ✅ K-3b PR #268 머지 (11/29), develop(CD-1b #269·#270) 합침, verify all 초록
- ✅ L-1c spec 초안: AC1~AC14, 새 API `GET /api/users/me/learning-summary`, 제출 응답 `results[].review`, 복습 계획 `doneVia`·`quizRequired`, V19 `review_plans.done_via`
- ✅ 사용자 선택 4건(마지막 답 기준·챌린지는 학습함 복습만·DRAFT 오답도 복습에·한 PR, #250은 대시보드만) → 결정로그 11-29, 기획서 615줄 보강

## 바로 다음 할 일

1. ✅ spec 승인 커밋·push 완료 → 새 세션에서 아래 2번부터
2. `/clear` 후 `/implement L-1c` (Opus/high). 순서: V19 마이그레이션 → `learning/LearningMapper.xml`·`LearningQueryService`(AC1, 열 수 있는 분석 조건은 `WrongNoteService` 재사용) → `UserStatsMapper`(AC2) → `QuizService.submit` review·자동 완료·빈 날짜·DRAFT(AC3~7) → `ReviewPlanItemResponse` 필드(AC8) → `ChallengeParticipantMapper.countDoneReviews`(AC9) → `RecommendationMapper.countWrongByConcept`·제외 목록(AC10) → 요약 API(AC11) → FE QuizView·ReviewPlanView·DashboardView(AC12~14)
3. 그다음 (11-29 합의): SD-1 12/03 넘겨주기 → K-3c → P-1b

## 막힌 점 / 결정 필요
- 없음. UserStatsService·UserStatsMapper는 공통 파일 → PR에서 @JoonseobKim 멘션
- 사람: 노션 초대, F-05b liveTest + #226 실제 LLM 점검(12/08 전), #251 js PC `--move-env`

## 주의
- 개발 서버 8080·5173 꺼져 있음. 화면 점검 때 다시 띄운다
- 로컬 `feature/K-3b-seed-source` 브랜치는 원격에서 삭제됨 (지워도 됨)
