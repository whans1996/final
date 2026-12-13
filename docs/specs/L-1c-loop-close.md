# L-1c 루프 닫기: "학습함" 정의 통일·정답이면 복습 완료·이어서 학습·통계

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #275) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | L-1c (로드맵 트랙 2, 기획서 6.1절 "학습함 정의(L-1c)", 2차 점검 Q-09~13·Q-15·Q-33·34) |
| 우선순위 | T0 (기획서 7.4b) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | ⑫ ⑬ (F-14 퀴즈·F-15 복습·F-16 추천·F-25 챌린지·F-03 학습 통계 보강) |
| 의존 spec | F-14(퀴즈), F-15(복습 계획), F-16(추천), F-25(챌린지 집계), F-03(학습 통계), F-20b(팀 분석 공유), L-1b(오답 노트) |
| 관련 이슈 | #250 일부 (SC-04 `DashboardView.vue`만 `useLatestRequest`로 옮기고 체크, `Closes` 없음) |
| 승인 | 김동환 2026-11-29 |

## 1. 목적

지금은 복습 계획의 체크박스만 눌러도 학습 수와 챌린지 "개념 복습 n회"가 오르고(Q-15), 퀴즈를 맞혀도 그 개념의 복습 TODO와 추천 오답 가중치가 그대로 남는다(Q-11~13). 오답이 복습에 들어가지 않을 때(같은 날짜 계획이 이미 있음, 검수 중 카드) 화면은 아무것도 알리지 않는다(Q-09·Q-10). 대시보드에는 학습 현황과 "아직 안 푼 퀴즈"가 없다(Q-33·34).
이 spec은 **"학습함" 정의 하나**(2절 정의)를 정하고 통계·추천·챌린지가 모두 그 정의를 쓰게 한다. 또 정답을 맞히면 복습 TODO가 닫히고, 오답의 복습 처리 결과를 문항마다 보여 주고, 대시보드에 학습 현황·이어서 학습을 붙여 시연의 학습 루프(분석 → 퀴즈 → 오답 노트 → 복습 → 다시 풀어 학습함)를 닫는다.

## 2. 수용 기준 (Acceptance Criteria)

> **정의** (회원 U, 개념 카드 C). 테스트·SQL·화면 문구가 모두 이 정의를 쓴다.
> - **열 수 있는 문항** Q(U,C): 지금 U가 열 수 있는 분석(L-1b와 같은 규칙: 삭제하지 않은 내 분석, 지금 내가 속한 팀에 공유된 삭제하지 않은 분석)의 퀴즈 문항 중 `concept_id = C`인 것.
> - **퀴즈 필요**: Q(U,C)가 하나 이상 있다.
> - **학습함**: 퀴즈 필요이면 → Q(U,C) 중 U가 푼 문항이 하나 이상이고, 푼 문항의 **마지막 답이 모두 정답**이다 (= L-1b 오답 노트에 C의 문항이 없다). 퀴즈 필요가 아니면 → C의 복습 계획을 완료(DONE)했거나, C의 문항을 한 번이라도 맞힌 기록이 있다 (삭제한 분석의 풀이 기록 포함).
> - **읽음**: 퀴즈 필요이고, C의 복습 계획을 완료했지만 학습함이 아니다.
> - 통계·대시보드 숫자는 **공개(PUBLISHED) 카드**만 센다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 개념 A(내 분석에 문항 2개), 개념 B(문항 없음), 개념 C(문항 1개)가 있고, A는 두 문항을 1회차 틀리고 2회차 모두 맞혔고, B는 복습 체크만 했고, C는 복습 체크만 했을 때 | 학습함·읽음을 계산하면 (`LearningQueryService`) | A·B는 학습함, C는 읽음이다. A의 한 문항을 3회차에 다시 틀리면 A는 학습함이 아니다. 문항이 삭제한 분석에만 있는 개념은 퀴즈 필요가 아니므로, 예전에 맞혔거나 체크했으면 학습함이다. 공유가 끊긴 팀 분석의 문항도 Q에서 빠진다 |
| AC2 | AC1 상태에서 | `GET /api/users/{id}/stats` (F-03) | `learnedConceptCount`가 새 정의로 센 **공개 카드** 수(2)다. DRAFT·HIDDEN 카드는 세지 않는다. `analysisCount`·`quizAccuracy`는 그대로다 |
| AC3 | 개념 A에 내 복습 TODO가 있고(사유 무관, 날짜가 미래여도) 이번 풀이로 A가 학습함이 될 때 | 퀴즈를 제출하면 (`POST /api/quizzes/{id}/attempts`) | 같은 트랜잭션에서 그 TODO가 DONE(`doneVia = QUIZ`, `doneAt` = 제출 시각)이 되고, A의 맞힌 문항 결과마다 `review = { "action": "COMPLETED", "planDate": <그 계획 날짜> }`가 붙는다. 그날의 복습 챌린지를 다시 센다. 이번 풀이에서 A를 맞혔어도 A의 다른 문항이 오답 노트에 남아 있으면(학습함 아님) TODO는 그대로이고 `review`는 null이다. 학습함이 된 개념에 체크로 "읽음"이던 완료 계획(`doneVia = CHECK`)이 있으면 모두 `QUIZ`로 바꾸고(완료 시각은 그대로, `review`는 null) 그 완료 날짜의 복습 챌린지를 다시 센다. 챌린지는 바뀐 날짜마다 한 번씩만 센다 (PR 리뷰 반영 11-29). 같은 개념의 다른 퀴즈를 동시에 맞힌 제출은 판정 전에 그 개념의 계획 행(TODO·체크 완료)을 잠가 차례로 판정하므로, 뒤 제출이 앞 제출의 정답까지 보고 완료한다 (PR #275 Codex 리뷰). 제출은 정답·오답 개념의 계획 행을 개념 id 순서로 한 번에 먼저 잠가 엇갈린 두 제출 사이의 교착을 막는다 (Codex 재리뷰). 단 그 개념을 **같은 KST 날짜에 이미 틀린 적이 있으면**(해설을 본 직후 맞힘) TODO를 끝내지 않고 내일부터 그 카드의 빈 날로 옮기며(이미 내일 이후면 그대로, 단계 유지), 맞힌 문항 결과에 `review = { "action": "RECHECK", "planDate": <옮긴 날짜> }`가 붙는다 (#464 AC7, 12-12 개정) |
| AC4 | 틀린 문항의 개념 카드가 공개(PUBLISHED)이고 그 카드의 TODO가 없을 때 | 제출하면 | **내일부터 그 카드의 계획이 없는 가장 이른 날짜**에 TODO(사유 WRONG)를 넣는다. 내일 날짜에 완료한 계획이 이미 있으면 모레에 넣는다 (Q-09). 그 개념의 틀린 문항마다 `review = { "action": "ADDED", "planDate": … }`이고, `reviewAdded`에도 들어간다 (F-14 모양 그대로) |
| AC5 | 틀린 문항의 카드에 TODO가 이미 있을 때 | 제출하면 | 새로 넣지 않고 그 문항에 `review = { "action": "ALREADY_PLANNED", "planDate": <있는 TODO의 날짜> }`. `reviewAdded`에는 없다. 기존 TODO는 잠금 읽기로 봐서, 다른 제출이 그 TODO를 완료하고 커밋하기 전이면 기다렸다가 완료 뒤 상태로 판단한다 (PR #275 Codex 재리뷰) |
| AC6 | 틀린 문항의 카드가 DRAFT(검수 중)일 때 / 카드가 없거나(concept null) HIDDEN일 때 | 제출하면 | DRAFT면 AC4 규칙으로 TODO를 넣고 `review.action = CARD_PENDING`(`planDate` 있음)이다. 이 계획은 F-15 규칙대로 목록에 보이지 않다가 카드가 공개되면 보인다. `reviewAdded`에는 없다 (Q-10) / 카드가 없거나 HIDDEN이면 넣지 않고 `review = { "action": "NO_CARD", "planDate": null }` |
| AC7 | 맞힌 문항이고 AC3에 해당하지 않을 때, 그리고 지난 풀이 상세(L-1b `GET …/attempts/{attemptId}`) | 응답을 보면 | `review`는 null이다 (지난 풀이 상세는 항상 null) |
| AC8 | 복습 계획을 체크할 때 | `PATCH /api/review-plans/{id}` `{"status":"DONE"}` / `{"status":"TODO"}` | DONE이면 `doneVia = CHECK`(퀴즈 필요 카드를 이미 퀴즈로 학습함이면 `QUIZ`, PR 리뷰 반영 11-29), TODO로 되돌리면 `doneVia = null`이다. 목록·응답 항목에 `doneVia`(CHECK·QUIZ·null)와 `quizRequired`(그 카드가 퀴즈 필요인지)가 있다. 마이그레이션 전에 DONE이던 계획은 `CHECK`로 채운다. 체크는 계획 행을 잠근 뒤 상태·완료 방식을 판정해, 정답 제출이 같은 계획을 QUIZ로 완료하는 중이면 기다렸다가 바꾸지 않는다 (PR #275 Codex 재리뷰) |
| AC9 | 챌린지 기간 안에 ① 퀴즈 필요인 카드의 체크 완료, ② 퀴즈 필요가 아닌 카드의 체크 완료, ③ 정답으로 자동 완료(QUIZ)가 하나씩 있을 때 | 복습 챌린지(REVIEW_COUNT) 달성도를 세면 (참여·완료·되돌림·삭제·재집계 job 모두 같은 쿼리) | 2(②·③)다. ①은 "읽음"이라 세지 않는다. 체크한 날 뒤에 그 카드의 분석을 지워 퀴즈 필요가 아니게 되면 다음 집계부터 센다 |
| AC10 | 개념 A의 문항을 3번 틀렸다가 마지막에 맞혔고, 개념 B는 학습함이고, 개념 C의 문항 2개가 오답 노트에 있을 때 | 추천(`GET /api/recommendations`)을 받으면 | 오답 점수는 **오답 노트에 있는 C의 문항 수**(2)로 매기고 A는 오답 점수 0이다 (누적 오답 수를 쓰지 않음). 학습함인 카드(B)는 후보에서 빠진다 (지금의 "복습 끝남" 제외를 대신함). 오늘 복습할 카드·찜한 카드 제외는 그대로다 |
| AC11 | 로그인했을 때 | `GET /api/users/me/learning-summary` | 200, `learnedCount`·`readCount`(공개 카드)·`wrongNoteCount`(L-1b 오답 노트 `totalCount`와 같은 값)·`quizAccuracy`(F-03과 같은 값, 풀이 없으면 null)와 `continueQuizzes`를 받는다. `continueQuizzes`는 **삭제하지 않은 내 완료 분석 중 문항이 있는 퀴즈를 내가 한 번도 풀지 않은 것**, 분석 생성 최신순 최대 3개(`analysisId·analysisTitle·quizId·questionCount·analysisCreatedAt`, 제목 규칙은 L-1b AC6)이고 `continueTotal`은 전체 수다. 비로그인이면 401 `AUTH_401` |
| AC12 | (FE SC-08 퀴즈 결과) 제출 결과에 `review`가 있을 때 | 결과 화면을 보면 | 문항마다 `review.action`에 맞는 한 줄이 보인다: ADDED "11월 30일 복습에 넣었어요", ALREADY_PLANNED "이미 11월 30일 복습에 있어요", CARD_PENDING "검수 중인 카드라 공개되면 복습에 나타나요", NO_CARD "연결된 카드가 없어 복습에 넣지 않았어요", COMPLETED "복습을 마쳤어요 (학습함)". 점수 아래 오답 추가 요약 "틀린 개념 k개를 M월 D일 복습 계획에 추가했습니다."는 카드마다 날짜가 다르면 "틀린 개념 k개를 복습 계획에 추가했습니다 (M월 D일 a개, M월 D일 b개)."로 날짜순 개수를 보인다(PR #275 Codex 리뷰). 요약에 "복습 완료 n개"(COMPLETED 개념 수, 0이면 숨김. 카드가 비공개라 `concept`가 null이면 문항마다 하나로 센다)가 있다 |
| AC13 | (FE SC-11 복습 계획) 완료한 계획이 있을 때 | 목록을 보면 | DONE 항목에 `doneVia = QUIZ`면 "퀴즈로 학습함", `CHECK`이고 `quizRequired`면 "읽음 · 퀴즈를 맞히면 학습함" + 오답 노트 링크, `CHECK`이고 퀴즈 필요가 아니면 "학습함" 표시가 보인다. 체크 직후에도 같은 표시로 바뀐다 |
| AC14 | (FE SC-04 대시보드) 로그인했을 때 | 대시보드를 열면 | "학습 현황" 절에 학습함·읽음·정답률(null이면 "-")·오답 노트 n개(`/wrong-notes` 링크)가, "이어서 학습" 절에 안 푼 퀴즈 최대 3개(분석 제목 + "퀴즈 풀기" → `/analyses/{id}/quiz`)와 `continueTotal`이 3보다 크면 "외 n개"가 보인다. 비어 있으면 "모든 퀴즈를 풀었어요". 두 절은 한 요청을 쓰고 로딩·오류 + "다시 시도"가 있다. 대시보드의 조회는 `useLatestRequest`를 써 화면을 떠난 뒤 온 응답이 상태를 바꾸지 않는다 (`latestRequestAdoption.spec.js` `ADOPTED` 등록, #250) |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. Swagger Tag: 바뀌는 API는 기존 Tag 그대로 (`퀴즈`·`복습 계획`·`추천`·`회원`), 새 API는 `회원`.

### `GET /api/users/me/learning-summary` (새 API)

- 권한: 로그인 필요
- 응답 `200`

```json
{
  "learnedCount": 12,
  "readCount": 3,
  "wrongNoteCount": 4,
  "quizAccuracy": 75,
  "continueQuizzes": [
    {
      "analysisId": 41,
      "analysisTitle": "vibenote-backend 인증 흐름",
      "quizId": 19,
      "questionCount": 6,
      "analysisCreatedAt": "2026-11-29T20:41:10+09:00"
    }
  ],
  "continueTotal": 1
}
```

- `quizAccuracy`는 푼 퀴즈가 없으면 null이다. `continueQuizzes`는 분석 생성 최신순 최대 3개이고, `continueTotal`은 전체 수다 (AC11).

- 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 401 | AUTH_401 | 비로그인 |

### `POST /api/quizzes/{quizId}/attempts` (F-14, 응답만 바뀜)

- `results[]` 항목(`QuizResultItem`)에 `review`(nullable)가 생긴다. 다른 필드·`reviewAdded`는 그대로다. 지난 풀이 상세(L-1b)의 `results[].review`는 항상 null이다.

```json
{
  "attemptId": 32,
  "score": 4,
  "total": 6,
  "createdAt": "2026-11-30T21:14:03+09:00",
  "results": [
    {
      "questionId": 22, "no": 2, "question": "…", "choices": ["…", "…", "…", "…"],
      "selectedIndex": 1, "answerIndex": 1, "correct": true, "explanation": "…",
      "concept": { "id": 57, "name": "JWT", "category": "security", "difficulty": "JUNIOR", "summary": "…", "wishCount": 4 },
      "review": { "action": "COMPLETED", "planDate": "2026-11-30" }
    },
    {
      "questionId": 23, "no": 3, "question": "…", "choices": ["…", "…", "…", "…"],
      "selectedIndex": 0, "answerIndex": 2, "correct": false, "explanation": "…",
      "concept": null,
      "review": { "action": "CARD_PENDING", "planDate": "2026-12-01" }
    }
  ],
  "reviewAdded": []
}
```

- `review.action`: `ADDED` · `ALREADY_PLANNED` · `CARD_PENDING` · `NO_CARD`(오답) / `COMPLETED`(정답). `planDate`는 `NO_CARD`일 때만 null.

### `GET /api/review-plans`, `PATCH /api/review-plans/{id}`, `POST /api/review-plans` (F-15, 항목에 필드 추가)

- 항목(`ReviewPlanItemResponse`)에 `doneVia`(`"CHECK"`·`"QUIZ"`·null, TODO면 null)와 `quizRequired`(boolean)가 생긴다. 요청·에러는 그대로다.

```json
{ "id": 88, "planDate": "2026-11-30", "status": "DONE", "reason": "WRONG", "doneVia": "CHECK", "quizRequired": true, "concept": { "id": 57, "name": "JWT", "…": "…" } }
```

### 의미만 바뀌는 API

- `GET /api/users/{id}/stats` `learnedConceptCount`: 2절 정의의 학습함 공개 카드 수 (Swagger 설명 갱신)
- `GET /api/recommendations`: 오답 점수 = 오답 노트에 있는 그 카드의 문항 수(최대 3), 학습함 카드 제외 (AC10)

## 4. DB 변경

- Flyway: `V19__review_plan_done_via.sql` (번호는 구현 때 `node scripts/next-migration.mjs`로 다시 확인)
  - `ALTER TABLE review_plans ADD COLUMN done_via ENUM('CHECK','QUIZ') NULL AFTER done_at;`
  - `UPDATE review_plans SET done_via = 'CHECK' WHERE status = 'DONE';`
- 사용 테이블: `review_plans`(쓰기), `quiz_attempts`·`quiz_answers`·`quiz_questions`·`quizzes`·`analyses`·`team_members`·`team_analyses`(공유)·`concepts`(읽기)
- 정의 쿼리는 새 `learning/LearningMapper.xml` 한 곳에 두고 통계(`UserStatsMapper`)·추천·챌린지(`ChallengeParticipantMapper.countDoneReviews`)·제출이 같은 조각(`<sql id>`나 서비스 메서드)을 쓴다. "열 수 있는 분석" 조건은 L-1b `WrongNoteService`의 것을 재사용한다
- 산출물: 03 ERD·`Schema.sql`(review_plans.done_via)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-08 `/analyses/:id/quiz` → `QuizView.vue`(결과 줄), SC-11 `/review-plans` → `ReviewPlanView.vue`(완료 표시), SC-04 `/dashboard` → `DashboardView.vue`(학습 현황·이어서 학습) |
| 컴포넌트 | 대시보드 두 절은 `components/dashboard/LearningSummaryPanel.vue`(새)로 묶는다. 결과 줄은 `components/quiz/QuizQuestion.vue`, 완료 표시는 `components/reviewplan/ReviewPlanItem.vue`. 공통 토큰·Tailwind(F-29) 사용 |
| store | 없음 |
| API 함수 | `src/api/learning.js`의 `fetchLearningSummary()` (새 파일, 구현 때 공통 `users.js` 대신 A 파일로). 기존 `submitQuizAttempt`·`fetchReviewPlans` 응답 필드만 늘어남 |
| 상태별 UI | 대시보드: 로딩 / 오류 + "다시 시도" / 빈 "모든 퀴즈를 풀었어요"(분석이 없으면 "분석 요청" 링크) |

## 6. LLM (AI 기능만)

해당 없음 (LLM을 부르지 않는다).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2·AC8 | `quiz/LearningStateTest#AC1_*`·`AC2_*`·`AC8_*` (기존 F-03 `UserStatsApiTest`는 기대값 그대로 통과) | MyBatis·MockMvc 통합 |
| AC3~AC7 | `quiz/QuizAttemptReviewTest#AC3_*`~`AC7_*`, `#이슈464_AC7_*`(같은 날 틀린 뒤 맞히면 RECHECK, 다른 날이면 COMPLETED) (AC7에 지난 풀이 상세 `review` null), F-14 `ReviewPlanServiceTest#AC7_*`는 AC4·AC5 규칙으로 기대값 갱신 | MockMvc 통합 |
| AC3 챌린지 | `challenge/ChallengeProgressTest#L1c_AC3_*` (제출로 TODO 완료·읽음 → 학습함이 되면 REVIEW_COUNT가 오름) | 통합 |
| AC3 동시성 | `quiz/QuizSubmitConcurrencyTest#AC3_*` (같은 개념의 다른 퀴즈 둘을 동시에 맞혀도 TODO 완료) | 통합 (잠금 대기로 순서 고정) |
| AC4·AC5 동시성 | `quiz/QuizSubmitConcurrencyTest#AC4_*` (정답 제출이 TODO를 완료하는 동안 틀리면 새 TODO) | 통합 (잠금 대기로 순서 고정) |
| AC3 잠금 순서·AC8 동시성 | `quiz/QuizSubmitConcurrencyTest#AC3_제출은_*`(개념 순서로 먼저 잠금, NOWAIT로 확인), `#AC8_*`(체크가 QUIZ를 덮어쓰지 않음) | 통합 |
| AC4·AC5 동시성 | `reviewplan/ReviewPlanConcurrencyTest#L1c_AC5_*` (같은 회원이 두 탭에서 같은 개념을 틀려도 TODO 하나, 잠금 대기를 `performance_schema`로 확인) | 통합 |
| AC8 백필 | V19 `UPDATE`는 별도 테스트 없이 리뷰로 확인 (Flyway가 최신까지 올린 컨테이너라 이전 버전 데이터를 만들 수 없음) | — |
| AC9 | `challenge/ChallengeProgressTest#L1c_AC9_*` | 통합 |
| AC10 | `recommendation/RecommendationApiTest#L1c_AC10_*`, F-16 AC1·AC2 기대값을 새 규칙으로 갱신 | MockMvc 통합 |
| AC11 | `quiz/LearningSummaryApiTest#AC11_*` | MockMvc 통합 |
| AC12 | `QuizView.spec.js` (AC12, 날짜가 다른 오답 요약 포함) | Vitest |
| AC13 | `ReviewPlanView.spec.js` (AC13) | Vitest |
| AC14 | `DashboardView.spec.js` (AC14, 패널을 대시보드에서 함께 검사), `latestRequestAdoption.spec.js` | Vitest |

## 8. 범위 밖

- 간격 반복(F-23, T2), 오답 개인화 해설·변형 문항(F-31) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)
- 카드 상세의 내 복습 상태·학습함 표시(J3-11·12, B 여유 작업). 이 spec은 `quizRequired`·`doneVia`를 복습 계획 API에만 준다
- "이어서 학습"에 공유받은 팀 분석 넣기 (T-1a 범위 밖, 12-02. 팀원은 각자 분석하므로 내 분석으로 들어간다)
- 프로필(SC-12) 화면 문구 변경 (숫자 의미만 바뀌고 라벨 "학습한 카드"는 그대로)
- 팀 기간 목표(F-20c)·팀 이해도 집계 변경 (퀴즈 정답 기준이라 그대로)
- 챌린지 목표 유형 추가(예: "개념 n개 학습")
- 대시보드 외 A 화면의 `useLatestRequest` 이전 (#250 나머지)

## 9. 결정 필요

- 없음 (11-29 사용자 선택 4건은 본문과 결정로그에 반영)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/L-1c-loop-close`
- [x] Flyway 마이그레이션 (`done_via` + 백필)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] BE 구현 (green): 정의 쿼리 → 통계 → 제출(`review`·자동 완료·빈 날짜·DRAFT) → 복습 계획 필드 → 챌린지 → 추천 → 요약 API
- [x] FE 구현 (green): QuizView 결과 줄 → ReviewPlanView 완료 표시 → 대시보드 학습 현황·이어서 학습(`useLatestRequest`)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과
- [x] ui-verifier 통과 (FE 변경 시, 데스크톱·모바일) — 11-29 1280·375 × 라이트·다크 문제 0 (COMPLETED·ALREADY_PLANNED 표시는 데이터 없어 단위 테스트로만)
- [x] reviewer 지적 사항 반영 (동시 오답 TODO 중복, CHECK 뒤 학습함, 제출 시각·챌린지 1회 집계, 문서)
- [x] 산출물 반영 (06 화면 설계서 SC-04·08·11 ✅, 03 ERD ✅, Schema.sql은 `/progress`·제출 전 `export-schema.mjs`)
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 후)
