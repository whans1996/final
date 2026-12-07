# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 11:13 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-learning-loop-later

## 현재 기능

**WP-7b 학습 루프 [나중] AC 23개** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-learning-loop-later` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] (새 spec 없음) · PR 아직 없음 (`Roadmap: WP-7b`, 마지막 PR에 `Closes #412`, PR마다 @whans1996 멘션)

## 진행
- ✅ 묶음 2.4 (AC22~AC25·AC27) BE·FE·산출물 커밋 (9803c5a·18df20d·49f574d). push는 pre-push 전체 검증 중이었음 (첫 시도는 내가 같은 build 폴더에서 gradle을 동시에 돌려 `in-progress-results-generic.bin` 충돌 → push 중엔 gradle 금지)
- 🟡 묶음 2.3 (미커밋):
  - AC16 BE: `QuizAttemptRequest.partial`, `QuizService.selections(…, partial)`·답한 문항만 채점 / 테스트 `quiz/QuizPartialSubmitTest` **아직 안 돌림** (`QuizSubmitConcurrencyTest` 생성자 인자 맞춤)
  - AC16 FE: `QuizView` `?only=` 모드·partial 제출, `QuizNextActions` "틀린 n문항만 다시 풀기"(retryTo), `WrongNoteItem` "이 문항 다시 풀기"(`only=`) ✅ Vitest
  - AC17 FE: `QuizView` sessionStorage `vibenote.quiz.{quizId}` 보존·제출 시 삭제, `useLeaveGuard` "푼 답이 사라져요" ✅
  - AC21 FE: `WrongNoteView` 개념 20개씩 "개념 더 보기"(화면에서 자름), 빈 상태 다음 행동(오늘 복습 → 다른 분석 퀴즈 → 내 분석) ✅. 퀴즈 탭 주인 FAILED "다시 만들기"는 기존(L-1a) 그대로
  - #403 일부: `QuizNextActions`가 `fetchTodayReview` 대신 learning-summary `todayReviewCount` (ReviewPlanAddButton은 그대로)

## 바로 다음 할 일
1. push 끝났는지 확인 → `cd backend && ./gradlew test --tests "*QuizPartialSubmitTest" --tests "*QuizSubmitConcurrencyTest" --tests "*QuizApiTest" --tests "*OpenApiExportTest"` → 2.3 일부 커밋·push
2. spec 9절에 적기: 오답 노트 더 보기는 화면에서 자름(useMoreList 아님), partial 풀이도 퀴즈 챌린지 1회로 셈
3. AC19 문항 숨김(새 세션 권장): `PATCH /api/analyses/{id}/quiz/questions/{qid}`, `hidden_at IS NULL`을 `QuizMapper.findQuestions`·wrongNotes, `LearningMapper` openableQuestions·unsolved question_count에. 주인이 다시 보이게 하려면 GET quiz에 `owner`·`hiddenQuestions` 필요(spec 밖 → 9절에 적고 진행) → AC20 문항 더 만들기 → AC18 G11

## 막힌 점 / 결정 필요
- 없음 (spec 9절 WP-7b 항목은 A 확인 대기)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- A 영역 파일 수정 → PR에 @whans1996. 공통 `UpdateProfileRequest`·`MyProfileResponse`·`api/users.js`·`MySettingsView`
- G11은 12/14까지 머지 못 하면 뺀다 · 레인 `final-v1` detached 남음
