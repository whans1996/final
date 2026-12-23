# WP-7 학습 루프

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #411, [나중]은 WP-7b PR #418·#424·#430) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-7 (로드맵 트랙 `5 확장`, 12/06~12/07. 처음 계획 12/07~12/08) |
| 우선순위 | **필수**: R22, G2·P4, G3·U2, G5, B7, U20 (시연 4·6장면, 동결 전 필수) / **나중**: G1·P7, G7, G8·P9, G9, G10, G11, I4, I5, I9, U3, U9, U11, U14, U15, U18 (12-06 사용자 선택, 기획서 7.8절 1). PR 하나 |
| 영역 오너 | A 김동환. 공통 파일 `ErrorCode`(블록 안 추가), `UpdateProfileRequest`·`MySettingsView`(목표량·면접일), `utils/conceptCategories.js`(카테고리 3종), `LicensesView.vue`(문구)를 고치므로 PR에서 @JoonseobKim 멘션 |
| 관련 필수 요구사항 | ⑦ 콘텐츠 데이터 관리(시드 카드), ⑪ 학습 기록, ⑬ AI 활용(내 말로 설명하기 피드백·문항 유형) |
| 의존 spec | F-14(퀴즈), F-15(복습 계획), L-1a(퀴즈 다시 만들기), L-1b(오답 노트), L-1c(학습함 정의), F-28a·F-28b(하루 한도·비동기 LLM 패턴), K-1·K-3a(시드 형식·검사기), UV-1·WP-12a·WP-12b(v2 토큰·공통 부품·탭 제목) |
| 관련 이슈 | #361 (`Closes #361`). T2 F-23 망각곡선 자동 복습은 G2로 흡수(로드맵 105행). U4는 NT-2(12/09~12/11, 12-08 WP-5가 일찍 끝나 당김)로 넘긴다 |
| 승인 | 김동환 2026-12-06 |

## 1. 목적

지금 학습 루프는 "분석 → 퀴즈 → 틀리면 내일 복습 → 체크"에서 끝난다. 복습은 항상 다음 날 한 번이고(간격 반복 없음), 끝내도 다음 회차가 없어 기억을 붙잡지 못한다. 오늘 복습을 차례로 하는 화면이 없고, 퀴즈 뒤 무엇을 할지, 빈 대시보드에서 무엇부터 할지 안내가 없다. 시드 카드 약 60장은 "링크만" 라이선스 문서를 옮긴 흔적이 있어 동결 전에 다시 써야 한다(R22).

WP-7은 **4버튼 간격 복습**(G2·P4)과 **오늘 복습 모드**(G3·U2)로 루프를 매일 돌게 하고, 퀴즈 결과·빈 화면마다 다음 행동(G5·B7·U15)을 잇는다. 하루 목표량·연속 학습·달력(G8·P9)과 면접일(P7)이 "왜 오늘 하는가"를 준다. 카드 쪽은 시드 다시 쓰기(R22)·새 카드 20장(G7)·선수 개념(G9), 문항 쪽은 O/X·코드 빈칸(G11)·문항 숨김·내 문항·문항 더 만들기(I5), 그리고 내 말로 설명하고 AI 피드백을 받는 G10을 더한다.

정본 근거: 기획서 7.8절 결정 1·21·29·31·33·37, `docs/점검/2026-12-04-확장계획.md` 2부 항목 표(B7·G1~G11·I4·I5·I9·U2~U20·P4·P7·P9)·1.4절 시연 4·6장면·1.11절 R22, 이슈 #361.

### 1.1 12-06 사용자 결정 (AskUserQuestion)

| # | 결정 | 버린 안 |
|---|---|---|
| 1 | **PR 하나** | 7a 복습 루프 + 7b 카드·문항, 셋으로 |
| 2 | **필수 = 시연 장면 기준** (R22, G2·P4, G3·U2, G5, B7, U20). 나머지는 나중 | 전부 필수, 필수 + G8·P9 |
| 3 | G11 = **O/X + 코드 빈칸** (둘 다 선지 고르기라 채점·오답·복습 흐름 그대로) | + 실행 결과 예측, 주관식 단답 |
| 4 | G10 = **LLM 피드백** (비동기, 하루 한도 새 종류) | 자기 채점(LLM 없음), 빼기 |
| 5 | G7 = **주제마다 5장, 총 20장** (html·css·jpa 카테고리 신설, axios는 javascript) | 12장, 32장 |
| 6 | G1·P7 = **목표일(면접일) 하나** | 복습 항목마다 기한, 둘 다 |
| 7 | I5 = **숨김 + 내 문항 + 문항 수·난이도** | 숨김 + 내 문항, 숨김만 |
| 8 | #395(팀 상세 확인창)는 **WP-10에 흡수** (같은 팀 화면) | WP-7 흡수, 따로 |

### 1.2 용어

- **간격 단계** `step` (0~4): 다음 간격 `S = [1, 3, 7, 14, 30]`일의 위치. 새로 생긴 복습(오답·찜·직접 추가·NCS·면접)은 0이다.
- **복습 평가** `grade`: `AGAIN`(다시)·`HARD`(어려움)·`GOOD`(알았음)·`EASY`(쉬움). 평가하면 그 TODO가 DONE이 되고 다음 회차 TODO가 생긴다 (2절 AC1).
- **오늘 복습**: 밀린 TODO + 오늘 날짜 TODO (대시보드 "오늘 복습할 카드"와 같은 집합, 날짜순·같은 날은 id순).
- **목표량** `dailyGoal`: 하루에 채울 확인 행동 수 (기본 3, 1~20). 퀴즈 1문항 답 = 1, 복습 평가 1개 = 1 (결정 29).
- **학습한 날**: KST 하루의 확인 행동 수 ≥ 목표량. **읽은 날**: 확인 행동이 목표량 미만이지만 카드 상세를 하나 이상 연 날 (달력에 연하게).
- **쉬는 날(프리즈)**: 학습한 날 사이 빈 날을 달마다 2개까지 자동으로 메운다. 오늘은 메우지 않는다. 어제부터 거꾸로 공백(이어진 미달 날)을 보고, 통째로 메울 수 있는 공백에만 쓴다 (#464 AC6, 12-12).
- **연속 학습** `streak`: 오늘(오늘을 아직 못 채웠으면 어제)부터 거꾸로 학습한 날·쉬는 날이 이어진 날 수 (쉬는 날은 세지 않고 잇기만 한다).
- **목표일** `targetDate`: 면접일. 다음 복습 날짜가 그날 이후면 목표일 전날로 당긴다.
- **확신** `confident`: 퀴즈 문항마다 "확신해요" 체크 (기본 꺼짐).
- **위험군 카드 (R22)**: `reference` 호스트가 `docs.oracle.com`(24)·`dev.mysql.com`(14)·`developer.mozilla.org`(22)인 시드 카드 60장.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `WP7_AC1_알았음이면_다음_단계_날짜로_TODO를_만든다()`. [필수]/[나중]은 1절 우선순위.

### 2.1 간격 복습 (G2·P4·G1·P7·I9·U9) 

| ID | Given | When | Then |
|---|---|---|---|
| AC1 [필수] | 오늘이 12/07이고 내 TODO 복습(개념 A, step 2, plan_date 12/07)이 있을 때 | `POST /api/review-plans/{id}/grade` `{"grade":"GOOD"}` | 200. 그 행은 `status=DONE`, `grade=GOOD`, `doneVia=CHECK`(퀴즈 필요이고 이미 학습함이면 QUIZ, L-1c AC8 규칙), `done_at`=지금. 새 TODO(개념 A, `step=3`, `plan_date=12/21`, `reason` 그대로, `source_plan_id`=원래 id)가 같은 트랜잭션에서 생긴다. 응답은 `{ plan, nextPlan }`. 단계 계산: AGAIN → 0(1일), HARD → `max(step,0)` 유지, GOOD → `min(step+1,4)`, EASY → `min(step+2,4)`, 날짜 = 오늘 + `S[새 step]`. step 4에서 GOOD·EASY면 4(30일) |
| AC2 [필수] | 같은 TODO에 평가 두 요청이 동시에 올 때 / DONE이거나 남의 계획일 때 / grade가 목록 밖일 때 / 다음 날짜에 그 개념의 다른 행(DONE)이 이미 있을 때 | 같은 POST | 하나만 200이고 다른 하나는 409 `REVIEW_PLAN_002` "이미 평가한 복습입니다."(계획 행 잠금) / 409 `REVIEW_PLAN_002`, 404 `REVIEW_PLAN_404` / 400 `COMMON_400` / 다음 날부터 비어 있는 가장 이른 날로 넣는다(기존 `insertAtFreeDate`) **12-06 PR 리뷰로 더함**: 날짜가 아직 오지 않은 TODO(`planDate` > 오늘)는 409 `REVIEW_PLAN_003`으로 평가하지 않는다 (미래 회차를 연달아 평가해 간격을 끝까지 올리는 것을 막음. 화면은 오늘·밀린 복습만 평가 버튼을 보인다). |
| AC3 [필수] | 평가 화면에서 각 버튼을 볼 때 | `GET /api/review-plans/{id}/grade-preview` 또는 오늘 복습 목록 항목의 `gradePreview` | 네 버튼마다 다음 날짜가 `{"AGAIN":"2026-12-08","HARD":"2026-12-14","GOOD":"2026-12-21","EASY":"2027-01-06"}`처럼 온다 (AC1과 같은 계산 함수, 목표일 당김 포함). 계산만 하고 아무것도 저장하지 않는다 |
| AC4 [필수] | 방금 평가한 계획 | `DELETE /api/review-plans/{id}/grade` (되돌리기) | 200. 그 행은 TODO·`grade=null`·`doneVia=null`로 돌아가고, `source_plan_id`가 그 행인 TODO를 지운다. 다음 회차가 이미 평가됐으면(DONE) 409 `REVIEW_PLAN_002`. 챌린지 REVIEW_COUNT를 다시 센다(L-1c와 같은 refresh) |
| AC5 [필수] | 퀴즈 제출에서 개념 A의 문항을 **확신하고** 틀렸을 때 / 확신 없이 틀렸을 때 / 확신하고 맞혀 A가 학습함이 됐을 때 / 확신 없이 맞혀 학습함이 됐을 때 | `POST /api/quizzes/{quizId}/attempts` (답마다 `confident` 선택, 없으면 false) | A의 TODO가 있으면 `step=0`·`plan_date=내일`로 당기고(AGAIN, 응답 `review.action=RESET`), 없으면 지금처럼 내일 TODO(step 0) / 지금과 같음(TODO가 있으면 그대로 ALREADY_PLANNED) / A의 TODO를 QUIZ로 완료하며 `grade=GOOD`과 다음 회차 TODO를 만든다(AC1 계산) / 같은데 `grade=HARD`. `quiz_answers.confident`에 저장한다 **12-06 PR 리뷰로 더함**: 평가로 생긴 다음 회차(`source_plan_id` 있음)는 그 날짜가 되기 전에는 퀴즈 정답으로 끝내지 않는다 ("다시 풀기"로 같은 퀴즈를 연달아 맞혀 1분 만에 30일 간격·복습 챌린지가 오르던 것을 막음). 오답·찜·직접 추가로 생긴 원래 계획은 L-1c처럼 날짜와 상관없이 끝낸다. 확신하고 틀린 카드의 복습이 이미 밀려 있으면 날짜는 두고 결과 문구는 "오늘 복습에 넣어 두었어요". **12-07 Codex 리뷰로 더함**: 원래 계획을 지워 `source_plan_id`가 NULL이 돼도 단계 1 이상이면 다음 회차로 본다(단계 0 다음 회차는 내일이라 원래 계획과 같게 다룸). 확신 오답으로 당길 때 옮길 계획 자신이 있는 날은 빈 날로 본다. |
| AC6 [나중] | 내 목표일이 12/15이고 오늘이 12/07일 때 | AC1·AC3·AC5에서 다음 날짜가 12/15 이상으로 계산되면 | 12/14로 당긴다 (오늘보다 늦을 때만). 목표일이 오늘이거나 지났으면 당기지 않는다. `PATCH /api/users/me` `{"targetDate":"2026-12-15"}`로 정하고 `null`로 지운다. 오늘 이전 날짜는 400 `COMMON_400` |
| AC7 [나중] | 내 TODO 계획 | `PATCH /api/review-plans/{id}` `{"planDate":"2026-12-10"}` | 200, 날짜만 바뀐다 (오늘~오늘+365일, 밖이면 400). DONE이면 409 `REVIEW_PLAN_002`. 같은 개념·같은 날 행이 있으면 409 `REVIEW_PLAN_409`. 기존 `{"status":…}` 요청은 그대로 동작하고, status와 planDate를 함께 보내면 400 |
| AC8 [나중] | 학습함인 개념 (L-1c 정의) | `GET /api/concepts/{id}`의 `myLearning` · 복습 목록 항목 | `learnedAt`(학습함이 된 마지막 확인 시각: 퀴즈 필요면 마지막 답들 중 가장 늦은 풀이 시각, 아니면 가장 늦은 DONE의 `done_at`·정답 시각 중 늦은 것, WP-7b 구현 중 정함)과 `nextPlanId`·`nextPlanDate`(TODO가 있으면 그 계획, 날짜 바꾸기용 id는 WP-7b 구현 중 추가)가 온다. 학습함이 아니면 `learnedAt: null` |

### 2.2 오늘 복습 모드 (G3·U2·G9·I5 내 문항)

| ID | Given | When | Then |
|---|---|---|---|
| AC9 [필수] | 밀린 TODO 2개 + 오늘 TODO 3개가 있을 때 | `GET /api/review-plans/today` | 200 `{ today, total: 5, items:[{ plan, concept(수준별 요약·본문은 viewer level), gradePreview, prerequisites, myQuestions }] }`, 순서는 날짜·id 오름차순. PUBLISHED가 아닌 카드의 계획은 빠진다(지금 목록과 같음). 없으면 `items: []` |
| AC10 [필수] | (FE `/review` 오늘 복습 화면) 항목이 5개 | 화면을 열면 | 한 장씩 "1 / 5", 개념 이름·요약이 보이고 본문은 접혀 있다. **스페이스**(또는 "답 보기")로 본문·예제·내 문항이 펼쳐진다. 네 버튼에 각자 다음 날짜("알았음 · 12월 21일")가 있고 **1~4** 키로 누른다 (`useHotkeys`, label "복습 평가"). 평가하면 다음 카드로 가고 "되돌리기"(AC4)가 3초 보인다. 마지막 카드 뒤에는 기존 `ReviewDayComplete`와 목표량 진행(AC20)이 보인다. 탭 제목은 "오늘 복습". 로딩·오류·빈 상태(AsyncState, 빈 상태는 "오늘 복습할 카드가 없어요" + 퀴즈 이어서 풀기 링크, 풀 퀴즈가 없으면 "면접 질문에 답해 보기"(`/interview`), 제목 줄에 "복습 계획" 링크 — 12-11 #466). 키를 누르고 있어 생기는 자동 반복은 평가로 받지 않는다 (12-07 Codex 리뷰) |
| AC11 [필수] | 카드 상세를 열었는데 그 카드에 오늘 또는 밀린 TODO가 있을 때 (U2) | 화면을 보면 | "복습에 추가" 자리에 "오늘 복습할 카드예요" + 네 평가 버튼(다음 날짜 포함)과 "오늘 복습 이어서"(`/review`) 링크가 보인다. 평가하면 "12월 21일에 다시 볼게요"로 바뀐다. TODO가 미래 날짜면 "12월 10일 복습 예정 · 날짜 바꾸기"(AC7, 나중) |
| AC12 [나중] | 시드 카드에 `prereq` frontmatter가 있을 때 (G9) | `node scripts/seed-build.mjs` → Flyway 반복 마이그레이션 | `concept_prerequisites(concept_id, prereq_id)`가 채워진다. 검사기는 없는 이름·자기 자신·순환을 오류로 낸다. 카드 상세·오늘 복습 항목의 `prerequisites:[{id,name,learned}]`가 오고, 학습함이 아닌 선수 개념이 있으면 "먼저 보면 좋은 카드" 줄이 보인다. 새 카드 20장과 위험군 60장 중 40장 이상에 `prereq`를 단다 |
| AC13 [나중] | 로그인한 회원, PUBLISHED 카드 (I5 내 문항) | `POST /api/concepts/{id}/my-questions` `{"type":"OX","question":"…","choices":["맞다","아니다"],"answerIndex":0,"explanation":"…"}` / `GET`·`PUT /{qid}`·`DELETE /{qid}` | 201 / 200 목록(내 것만) / 200 / 204. 유형은 `OX`(선지 2)·`MCQ`(선지 4), 질문 5~300자, 카드마다 20개. 남의 문항 id는 404 `QUIZ_404`. 오늘 복습 모드에서 그 카드의 내 문항을 풀어 보고(저장하지 않음, 맞힘·틀림만 표시) 평가한다. 탈퇴하면 지운다(FK CASCADE) |

### 2.3 퀴즈 (G5·G11·I5·U3·U14·U15·U20)

| ID | Given | When | Then |
|---|---|---|---|
| AC14 [필수] | (FE SC-08) 퀴즈를 제출했을 때 (G5) | 결과를 보면 | 점수 아래 "다음에 할 일" 줄: 틀린 문항이 있으면 "틀린 n문항만 다시 풀기"(AC16, 나중이면 오답 노트 링크), 오늘 복습이 있으면 "오늘 복습 n개 시작"(`/review`), 이어서 풀 퀴즈가 있으면 "다음 퀴즈: {분석 제목}" (learning-summary `continueQuizzes[0]`). 개념마다 다음 복습 날짜 문구는 L-1c AC12 그대로이고 RESET이면 "확신했는데 틀려서 내일 다시 볼게요" *(12-11 #466: 셋 다 없으면 "면접 질문에 답해 보기"(`/interview`)·"다른 분석 보기"(`/analyses`)를 보인다)* |
| AC15 [필수] | 점수가 나올 때 (U20) | 스크린리더로 들으면 | 점수 문장 "5문항 중 4문항 맞혔어요"가 `role="status"`(`aria-live="polite"`) 안에 한 번에 들어간다. 올라가는 숫자 `ScoreCountUp`은 쓰지 않는다(WP-12a 금지 목록). 다시 풀어 점수가 바뀌어도 새 문장으로 알린다 |
| AC16 [나중] | 지난 풀이에서 3문항을 틀렸을 때 (U3) | "틀린 3문항만 다시 풀기" 또는 오답 노트 문항의 "이 문항 다시 풀기" → `/analyses/{id}/quiz?only=12,15,18` | 그 문항만 보이고, 제출은 `{"answers":[…3개],"partial":true}`로 받아 `total=3`인 풀이로 저장한다. `partial`이 아니면 지금처럼 모든 문항이 필요하다(400 `QUIZ_400`). 맞힌 문항은 오답 노트에서 빠지고 학습함 계산(마지막 답)에 그대로 들어간다 |
| AC17 [나중] | 퀴즈를 풀다가 (U14) | 새로고침하거나 다른 화면으로 가려고 하면 | 고른 답·확신 체크가 `sessionStorage`(`vibenote.quiz.{quizId}`)에서 돌아온다. 하나라도 답했고 제출 전이면 `useLeaveGuard`가 "푼 답이 사라질 수 있어요" 확인창을 띄운다. 제출하면 지운다 |
| AC18 [나중] | 퀴즈 생성·다시 만들기 (G11) | LLM 응답에 `type`이 `OX`·`CODE_BLANK`인 문항이 있을 때 | `OX`는 선지 2개(["맞다","아니다"], 섞지 않음), `CODE_BLANK`는 `code`(빈칸 `____` 정확히 1개, 30줄 이하)와 선지 4개다. 문항이 5개 이상이면 프롬프트가 O/X 1개 이상, 예제 코드가 있는 개념이 있으면 코드 빈칸 1개 이상을 요구한다. 형식이 틀린 문항은 지금처럼 버린다(남은 문항이 최소 수보다 적으면 1회 재시도). `type` 없는 옛 문항·응답은 `MCQ`. 화면은 `CODE_BLANK`의 코드를 Shiki 블록으로, O/X는 버튼 두 개로 보인다. `selectedIndex`는 선지 수 안이어야 한다(밖이면 400) |
| AC19 [나중] | 내 분석(주인)의 READY 퀴즈 (I5) | `PATCH /api/analyses/{id}/quiz/questions/{qid}` `{"hidden":true}` / `false` | 200. 숨긴 문항은 모든 사람의 `GET …/quiz`·채점·오답 노트·학습함 Q(U,C)에서 빠진다. 단 숨긴 문항의 마지막 답이 오답이면 그보다 늦은 확인(보이는 문항의 정답, 퀴즈가 없으면 복습 완료·정답)이 있어야 학습함이다 (#464 AC5: 틀린 문항을 숨겨 학습함을 만들 수 없게). 보이는 문항이 1개뿐이면 숨길 수 없다(409 `QUIZ_409`). 주인이 아니면 404 `ANALYSIS_404`. 숨긴 문항에 답을 보내면 400 |
| AC20 [나중] | 내 분석의 퀴즈가 READY이고 다시 만들기가 남았을 때 / FAILED일 때 (I5 수·난이도) | `POST /api/analyses/{id}/quiz` `{"count":5,"difficulty":"HARD"}` | **문항 더 만들기**: 202 GENERATING, 지금 문항을 프롬프트에 넣어 겹치지 않는 문항 `count`개를 **덧붙인다**(지금 풀이·오답 기록은 그대로) / 지금처럼 새로 만든다. `count` 3~10(기본 5), `difficulty` `EASY`·`NORMAL`·`HARD`(기본 NORMAL, 프롬프트 변수). 둘 다 다시 만들기 횟수(3회)를 쓴다. 문항은 분석당 최대 30개(넘으면 409 `QUIZ_409`) |
| AC21 [나중] | 퀴즈·오답이 없을 때 (U15) | 퀴즈 탭·오답 노트를 열면 | 빈 상태마다 다음 행동이 있다: 퀴즈 없음(주인) → "퀴즈 다시 만들기"(L-1a), 오답 없음 → "오늘 복습" 또는 "다른 분석 퀴즈". 오답 노트는 개념 묶음 20개씩 "더 보기"(`useMoreList`)로 모두 보이고, 서버 상한 200을 넘으면 지금 안내를 그대로 둔다 |

### 2.4 목표량·연속 학습·달력·면접일 (G8·P9·P7·B7)

| ID | Given | When | Then |
|---|---|---|---|
| AC22 [나중] | 회원이 퀴즈 4문항에 답하고(한 풀이) 복습 평가 1개를 하고 카드 상세를 2번 열었을 때 | 같은 KST 날짜의 학습 기록 | `learning_days(user_id, day, quiz_count=4, review_count=1, read_count=2)` 한 행이 upsert된다. 퀴즈는 제출한 답 수(partial 포함, 같은 날 같은 문항은 1번: 다시 풀기로 부풀지 않게, #464 AC1. 그날 행을 먼저 잠근 뒤 세서 같은 퀴즈를 동시에 제출해도 한 번이다), 복습은 AC1·AC5 평가 수(되돌리면 빼고. 퀴즈 정답으로 끝낸 복습은 이미 퀴즈 수로 셌으므로 더하지 않는다, #464 AC2), 읽기는 로그인한 회원의 `GET /api/concepts/{id}` 200 (같은 카드 같은 날은 1번). 날짜는 서버 Clock의 KST |
| AC23 [나중] | 12/01 가입, 목표량 3, 12/01~12/09 확인 수 [3,0,4,1(읽기 있음),3,3,0,2(읽기 있음),0], 오늘 12/09(0) | `GET /api/users/me/learning-calendar?month=2026-12` | 200 `{ month, dailyGoal:3, streak, todayCount:0, freezesLeft, milestone, days:[{date, count, status}] }`. 쉬는 날은 **어제부터 거꾸로** 첫 MET 뒤의 공백(이어진 미달 날 NONE·READ)을 찾아, 공백 전체가 그 날들의 달마다 남은 수(2개) 안에 들 때만 통째로 메운다. 못 메우는 공백은 하나도 쓰지 않는다 (#464 AC6, 12-12 개정. 전에는 날짜순이라 옛 공백이 쉬는 날을 다 써서 연속을 끊는 최근 공백을 못 메웠다): 12/01 `MET`, 12/02 `NONE`(남은 쉬는 날 없음), 12/03 `MET`, 12/04 `READ`(목표 미달 + 읽기, 연하게), 12/05 `MET`, 12/06 `MET`, 12/07 `FREEZE`, 12/08 `FREEZE`(읽기가 있어도 메워짐), 12/09 `NONE`(오늘은 메우지 않음). streak = 2 (오늘 미달 → 어제 12/08부터, 쉬는 날 12/08·07을 건너 12/06·05, 12/04에서 멈춤). 같은 데이터에서 12/07·12/08이 3이었다면 streak = 6 (12/08·07·06·05·03·01, 쉬는 날 12/04·12/02는 잇기만 하고 세지 않음). `freezesLeft: 0`. 범위는 가입일~오늘이고 다른 달도 같은 규칙(달이 바뀌면 다시 2개, 달을 걸친 공백은 달마다 센다) |
| AC24 [나중] | 연속 학습이 오늘 3·7·14·30·50·100일이 됐을 때 (P9). **FR-1g AC83(12-21)부터 7일만** (`docs/specs/FR-1-flow-redesign.md` 2.7절) | 대시보드·오늘 복습 완료 화면 | "7일 연속 학습했어요" 글자 배지(`BaseBadge`) 한 줄이 그날만 보인다 (`milestone: 7`). 폭죽·숫자 카운터·흔들림은 없다(금지 목록) |
| AC25 [나중] | 설정 화면 (G8·P7) | 목표량 1~20, 면접일(날짜)을 바꾸면 | `PATCH /api/users/me` `{"dailyGoal":5,"targetDate":"2026-12-15"}` → 200, `GET /api/users/me`에 두 값. 범위 밖은 400. 대시보드에 "면접까지 D-8 · 그날까지 복습 n개"(목표일 전 TODO 수)가 보이고 목표일이 지나면 숨는다 |
| AC26 [필수] | 분석·복습·퀴즈 기록이 하나도 없는 회원 (B7) | 대시보드를 열면 | 맨 위에 "처음 오셨네요" 절이 세 단계(① 샘플 분석 둘러보기 ② 내 코드 분석 요청 `/analyses/new` ③ 퀴즈 풀고 복습 시작)를 보이고, 끝낸 단계는 ■, 남은 단계는 □로 표시한다(분석 1개·퀴즈 풀이 1개로 판정, `learning-summary`의 `onboarding` 필드). 셋 다 끝나면 절이 사라진다. 다른 절의 빈 상태도 다음 행동 버튼이 하나씩 있다. *(구현 중 바뀜: 회원은 랜딩의 샘플 분석을 볼 수 없어 ①은 "개념 카드 둘러보기"(`/concepts`)로 두고, 기록이 하나라도 있으면 끝난 것으로 본다. ②는 `analyzed`(지운 분석 포함), ③은 `quizzed`)* *(12-11 #466: 순서를 ① 분석 요청(끝난(DONE) 분석 1개, 지운 것 포함) ② 퀴즈 풀고 복습 시작(이어서 풀 퀴즈가 있으면 그 퀴즈로 바로)으로 바꾸고, 개념 카드 둘러보기는 판정 없는 "선택" 줄로 내림. 오늘 복습이 비고 풀 퀴즈도 없으면 "면접 질문에 답해 보기", 오늘 복습 머리에 "복습 계획" 링크)* |
| AC27 [나중] | (FE 대시보드) 로그인했을 때 | 대시보드를 열면 | "오늘 할 일" 절에 오늘 복습 n개 + "시작"(`/review`), 목표량 진행("오늘 2 / 3"), 연속 n일, 이번 달 달력(7열, ■ 학습한 날·연한 □ 읽은 날·"쉼" 쉬는 날·빈칸; 색이 아니라 모양·글자로)과 이전·다음 달이 보인다 |

### 2.5 개념 연결·복습 담기 (I4·U11·U18)

| ID | Given | When | Then |
|---|---|---|---|
| AC28 [나중] | 내 분석(주인)에 개념 연결이 있을 때 (I4) | `PATCH /api/analyses/{id}/concepts/{conceptId}` `{"hidden":true}` / `POST /api/analyses/{id}/concepts` `{"conceptId":31,"fileId":7}` | 200, 그 연결은 개념 탭(남·주인 기본 목록)·카드 상세 등장 위치·직무 강조(H3)·NCS 만남에서 빠진다. 주인은 "숨긴 연결 n개"에서 되살린다 / 201, `source=MANUAL` 연결이 생긴다(PUBLISHED 카드만, 이미 연결돼 있으면 409 `ANALYSIS_023` "이미 연결된 카드입니다."(구현 중 번호 바꿈)). 주인이 아니면 404 `ANALYSIS_404` |
| AC29 [나중] | 분석 개념 탭에서 카드 5개를 골랐을 때 (U11) | "선택한 5개 복습에 담기" → `POST /api/review-plans/bulk` `{"conceptIds":[…]}` | 200 `{ results:[{conceptId, action: ADDED|ALREADY_PLANNED|NOT_PUBLISHED, planDate}] }`, ADDED는 내일 날짜(빈 날 규칙), reason MANUAL, step 0. 한 번에 최대 50개(넘으면 400). 화면은 "3개 담았어요 · 2개는 이미 복습에 있어요" |
| AC30 [나중] | 비회원이 카드 상세를 볼 때 (U18) | "복습에 추가"를 누르면 | 로그인 화면으로 가고(`redirect`=그 카드), 로그인 뒤 돌아와 다시 누르게 한다. 버튼 아래 "로그인하면 복습 날짜를 잡아 드려요" |
| AC31 [나중] | 복습 계획 목록에서 항목을 지울 때 (U9) | "삭제"를 누르면 | 항목 자리에 "삭제했어요 · 되돌리기"가 5초 보이고, 되돌리기를 누르면 그대로 남는다. 5초가 지나거나 화면을 떠나면 그때 `DELETE`를 보낸다. 목록의 체크박스는 "알았음"(GOOD) 평가로 바꾸고 옆에 "평가하기"(→ `/review?plan={id}`) |

### 2.6 내 말로 설명하기 (G10, LLM)

| ID | Given | When | Then |
|---|---|---|---|
| AC32 [나중] | 로그인한 회원, PUBLISHED 카드, 오늘 사용 0회 | `POST /api/concepts/{id}/self-explanations` `{"text":"인터페이스는 … (30~1000자)"}` | 202 `{id, status:"PENDING"}`. 커밋 뒤 실행기에서 `SelfExplanationReviewer`가 카드 본문(내 수준)과 내 글로 1회 LLM 호출(stage `SELF_EXPLAIN`), 성공하면 결과를 저장하고 `DONE`. `GET /api/self-explanations/{id}`(본인만)가 `{status, result:{covered[], missing[], incorrect[], suggestedGrade, feedback}}`를 준다. 화면(카드 상세·오늘 복습의 "내 말로 설명하기")은 2초 폴링, 결과의 `suggestedGrade` 버튼을 강조한다(평가는 사람이 누른다). 내 글은 본인만 보고 `DELETE`로 지운다 |
| AC33 [나중] | 오늘 FAILED가 아닌 요청 20개 / LLM 형식 오류 2회·LLM_503 / 서버 재시작 | 같은 POST / 작업이 끝나면 / 기동 때 | 429 `CONCEPT_004` "오늘 설명 피드백 횟수(20회)를 모두 썼습니다." (`AiLimitKind.SELF_EXPLANATION`, `ai-limits.self-explanation: 20`, 시연 계정 100, 사용량 API 네 번째) / `FAILED`, 사용량에 세지 않음, 다시 요청 가능 / PENDING을 FAILED로 (F-28b와 같은 복구). 글이 30자 미만·1000자 초과면 400. 내 글은 프롬프트에서 데이터 구획으로 넣고 그 안의 지시를 따르지 않는다(#115 인젝션 규칙) |

### 2.7 시드 카드 (R22·G7)

| ID | Given | When | Then |
|---|---|---|---|
| AC34 [필수] | 위험군 카드 60장 (R22) | 다시 쓴 뒤 | 모든 절(요약·본문·수준별 6절)과 예제가 원문 문장·문단 순서·예제를 옮기지 않은 새 글이다: 예제는 왜이코드 맥락(회원·분석·카드 등)으로 새로 쓰고, `reference` 링크는 "더 읽을 곳"으로 남긴다. 다시 쓴 카드는 `data/seed/rewrite-r22.json`에 목록(파일·이전 해시·검수자)으로 남기고 PR에서 사람이 10장 이상 표본 검수한다. **12-06 바뀜**: 사용자가 "기술 내용을 판단할 지식이 없어 AI가 검수"하기로 정함 → 쓴 에이전트와 다른 새 에이전트가 **65장 전부**를 reference 원문(MySQL은 저장본)과 대조해 번역체 문장·문단 순서·예제 옮김과 사실 오류를 찾아 고치고, 결과를 `rewrite-r22.json` `review`에 남긴다 (결정로그 12-06). 위험군 밖 5장도 처음부터 다시 쓴다 (reviewer 지적) |
| AC35 [필수] | 시드 검사기 (R22) | `node scripts/seed-check.mjs` | 새 규칙 ④ **원문 인용** (모든 카드, 오류): 코드 블록·인라인 코드 밖에서 라틴 문자 단어 8개 이상이 이어지거나, 인라인 코드 안이 영어 문장 구절(소문자 기능어가 든 3단어 이상, 예 `store or transfer data`)이면 "④ 원문 인용 의심". TS·JS 문법(`pet is Fish`, `x as T`, `item in items`)·SQL 키워드·코드 블록 속 오류 메시지는 걸리지 않는다. 구현 때 위험군 밖 5장(base64·list-key·oauth2-login·password-encoder·security-headers, 19곳)도 걸려 같이 고친다. (`source-check.json`에는 원문 예제가 없어 "원문 예제 식별자 대조"는 하지 않고 표본 검수로 본다, 12-06 구현 중 수정.) 검사기 단위 테스트 `scripts/test/seed-format.test.mjs` `WP7_AC35_*` |
| AC36 [필수] | `/licenses` 화면 (R22) | 문구를 보면 | 실제와 맞는다: "기본 카드는 팀이 AI(Claude Code)와 함께 공식 문서를 읽고 새로 쓴 글입니다. 원문 문장을 그대로 옮기지 않도록 검사기로 막고, 저작권 위험이 큰 출처(Oracle Java·MDN·MySQL 문서)의 카드는 원문 문장·예제를 옮기지 않고 다시 쓴 뒤 원문과 대조해 검수했습니다. 출처 링크는 더 읽을 곳입니다." (12-06 PR 리뷰로 바뀜: 처음 문구 "기본 카드는 팀이 AI(Claude Code)와 함께 공식 문서를 읽고 새로 쓴 글이며, 원문 문장·예제를 옮기거나 번역하지 않습니다. 출처 링크는 더 읽을 곳입니다."는 위험군 밖 135장까지 번역하지 않았다고 말해 실제보다 넓었다) AI 초안 카드·직접 인용 문장은 지금 문구 유지. `LicensesView.spec.js` 갱신 |
| AC37 [나중] | 새 카드 20장 (G7) | seed-build·seed-check | `html`·`css`·`jpa` 카테고리가 BE `ConceptCategories.ORDERED`·FE `conceptCategories.js` 끝에 같은 순서로 붙고(`conceptCategories.spec.js` 통과), 카드는 html 5·css 5·jpa 5·javascript(axios) 5장이다. 형식·수준별 6절·예제 실행·NCS 연결(해당 능력단위가 있으면)이 검사기를 통과한다. reference는 DS-01 출처만(새 출처는 `data/datasets.json`에 라이선스와 함께 먼저 등록). 개념 추출 프롬프트가 카테고리 목록을 쓰면 3종을 더한다 |

## 3. API 계약

> Swagger Tag: 복습 계획 `복습 계획`, 퀴즈 `퀴즈`, 카드 `개념 카드`, 회원 `회원`, 학습 `학습`. 에러 코드는 `ErrorCode` 해당 블록 끝에 추가.

### `POST /api/review-plans/{id}/grade` (AC1·AC2)

- 권한: 로그인 필요 (본인 계획)
- 요청 `{ "grade": "GOOD" }`
- 응답 `200` (예시는 일부 필드 생략. `plan`·`nextPlan`은 복습 계획 항목 전체 필드 `reason`·`doneAt`·`concept` 요약 등을 가진다, 정본은 `openapi.json`)

```json
{
  "plan": { "id": 88, "planDate": "2026-12-07", "status": "DONE", "grade": "GOOD", "step": 2, "doneVia": "CHECK", "quizRequired": false, "concept": { "id": 57, "name": "JWT" } },
  "nextPlan": { "id": 131, "planDate": "2026-12-21", "status": "TODO", "grade": null, "step": 3, "reason": "WRONG", "concept": { "id": 57, "name": "JWT" } }
}
```

- 에러: 400 `COMMON_400`, 404 `REVIEW_PLAN_404`, 409 `REVIEW_PLAN_002`

### `DELETE /api/review-plans/{id}/grade` (AC4) → 200 `{ plan, nextPlan: null }` / 404 `REVIEW_PLAN_404` / 409 `REVIEW_PLAN_002`(평가로 끝낸 계획이 아니거나 다음 회차가 DONE)·`REVIEW_PLAN_409`(그 카드의 다른 TODO가 있음, 구현 중 추가)

### `GET /api/review-plans/{id}/grade-preview` (AC3)

```json
{ "planId": 88, "step": 2, "targetDate": null, "dates": { "AGAIN": "2026-12-08", "HARD": "2026-12-14", "GOOD": "2026-12-21", "EASY": "2027-01-06" } }
```

### `GET /api/review-plans/today` (AC9) — 예시는 일부 필드 생략 (`concept.difficulty`, `plan`의 복습 계획 항목 전체 필드)

```json
{
  "today": "2026-12-07",
  "total": 5,
  "items": [
    {
      "plan": { "id": 88, "planDate": "2026-12-05", "status": "TODO", "step": 2, "reason": "WRONG" },
      "overdue": true,
      "concept": { "id": 57, "name": "JWT", "category": "security", "summary": "…(내 수준)", "body": "…", "exampleCode": "…" },
      "gradePreview": { "AGAIN": "2026-12-08", "HARD": "2026-12-14", "GOOD": "2026-12-21", "EASY": "2027-01-06" },
      "prerequisites": [{ "id": 12, "name": "HTTP 헤더", "learned": true }],
      "myQuestions": [{ "id": 4, "type": "OX", "question": "…", "choices": ["맞다", "아니다"], "answerIndex": 0, "explanation": "…" }]
    }
  ]
}
```

### `PATCH /api/review-plans/{id}` (AC7, 기존 확장) — 요청 `{ "planDate": "2026-12-10" }` 또는 기존 `{ "status": "DONE" }` (둘 다·둘 다 없음 400 `details.status`). 응답은 복습 계획 항목, 409 `REVIEW_PLAN_002`(완료한 계획)·`REVIEW_PLAN_409`(그 카드의 그날 계획)

### `GET /api/concepts/{id}`·복습 계획 항목 (AC8·AC12, WP-7b) — 상세에 `myLearning: { learnedAt, nextPlanId, nextPlanDate }`(비로그인 null)·`prerequisites: [{ id, name, learned }]`, 복습 계획 항목(목록·평가·추가·오늘 복습)에 `myLearning`. 필드·코드 정본은 `docs/api/openapi.json`

### `POST /api/review-plans/bulk` (AC29)

```json
{ "conceptIds": [31, 32, 33] }
```

```json
{ "results": [ { "conceptId": 31, "action": "ADDED", "planDate": "2026-12-08" }, { "conceptId": 32, "action": "ALREADY_PLANNED", "planDate": "2026-12-09" }, { "conceptId": 33, "action": "NOT_PUBLISHED", "planDate": null } ] }
```

### 퀴즈 (AC5·AC16·AC18~AC20)

- `POST /api/quizzes/{quizId}/attempts` 요청: `{ "answers": [{ "questionId": 12, "selectedIndex": 1, "confident": true }], "partial": false }`. 응답 문항별 `review.action`에 `RESET` 추가, 항목에 `grade`(GOOD·HARD·null)와 `nextPlanDate`(COMPLETED일 때 평가로 생긴 다음 복습 날짜, 아니면 null, 구현 중 추가)
- `GET /api/analyses/{id}/quiz` 문항: `{ "id": 12, "type": "CODE_BLANK", "question": "빈칸에 들어갈 어노테이션은?", "code": "@____\npublic class MemberController {", "choices": ["RestController", "Entity", "Mapper", "Value"] }` (정답·개념 없음, 숨긴 문항 없음). 응답에 `owner`(요청자가 분석 주인인지)와 주인에게만 `hiddenQuestions: [{ id, question }]`(아니면 빈 배열)가 온다 (WP-7b 구현 중 정함). 채점·풀이 기록의 `results[]`에도 `type`·`code`
- `PATCH /api/analyses/{id}/quiz/questions/{qid}` `{ "hidden": true }` → 200 바뀐 퀴즈 (`GET …/quiz`와 같은 형식, WP-7b 구현 중 정함)
- `POST /api/analyses/{id}/quiz` 요청(선택) `{ "count": 5, "difficulty": "HARD" }` → 202 `{ analysisId, quizStatus: "GENERATING", quizRegenerationsLeft, mode: "APPEND" | "CREATE" }`

### 내 문항 (AC13) `GET|POST /api/concepts/{id}/my-questions`, `PUT|DELETE /api/concepts/{id}/my-questions/{qid}`

요청 `{ "type": "OX"|"MCQ", "question", "choices", "answerIndex", "explanation" }` → GET 200 `{ items: [MyQuestionItem] }`, POST 201·PUT 200 `MyQuestionItem { id, type, question, choices, answerIndex, explanation }`, DELETE 204. 400 `COMMON_400`(details), 404 `CONCEPT_404`(공개 카드 아님)·`QUIZ_404`(내 문항 아님), 409 `CONCEPT_005`(카드마다 20개, WP-7b 구현 중 추가)

### 학습 달력 (AC22~AC24)

`GET /api/users/me/learning-calendar?month=2026-12` (month 생략 = 이번 달, 가입 달 이전·다음 달 이후는 400)

```json
{ "month": "2026-12", "dailyGoal": 3, "todayCount": 0, "streak": 1, "freezesLeft": 0, "milestone": null,
  "days": [ { "date": "2026-12-01", "count": 3, "status": "MET" }, { "date": "2026-12-02", "count": 0, "status": "FREEZE" } ] }
```

`GET /api/users/me/learning-summary`(기존)에 `onboarding: { analyzed, quizzed, reviewed }`, `todayReviewCount`, `dailyGoal`, `todayCount`, `streak`, `targetDate`, `plansBeforeTarget`, `milestone`(AC24) 추가.

### 회원 (AC6·AC25) `PATCH /api/users/me`에 `dailyGoal`(1~20)·`targetDate`(오늘 이후 또는 null) 추가, `GET /api/users/me`에 같은 두 값

### 개념 연결 (AC28) `PATCH /api/analyses/{id}/concepts/{conceptId}` `{ "hidden": true }`, `POST /api/analyses/{id}/concepts` `{ "conceptId": 31, "fileId": 7 }` → 201. 개념 탭 응답 항목에 `source`(AI·MANUAL), 주인에게 `hiddenConcepts: [{ conceptId, name }]`(아니면 빈 배열). PATCH·POST 응답은 바뀐 개념 탭(`GET …/concepts`와 같은 형식, WP-7b 구현 중 정함). 404 `ANALYSIS_404`(내 분석 아님)·`CONCEPT_404`(없는 연결·공개 카드 아님)·`ANALYSIS_001`(이 분석 파일 아님), 409 `ANALYSIS_023`(이미 연결)·`ANALYSIS_024`(끝나지 않은 분석)

### 내 말로 설명하기 (AC32·AC33)

`POST /api/concepts/{id}/self-explanations` `{ "text": "…" }` → 202 `{ "id": 9, "status": "PENDING" }`, `GET /api/self-explanations/{id}` →

```json
{ "id": 9, "conceptId": 57, "status": "DONE", "text": "…", "result": { "covered": ["서버가 상태를 저장하지 않는다"], "missing": ["서명 검증"], "incorrect": [], "suggestedGrade": "HARD", "feedback": "…" }, "errorCode": null, "requestedAt": "2026-12-07T10:01:00" }
```

`result`는 `DONE`일 때만, `errorCode`는 `FAILED`일 때만 값이 있다(`LLM_502` 형식 오류 2회·`ANALYSIS_500` 재시작·멈춤 감시·`CONCEPT_404` 처리 전 카드 비공개). `GET /api/concepts/{id}/self-explanations` → 200 `{ "items": [ …위 형식… ] }` (그 카드의 내 설명, 지운 것 빼고 최근 5개, WP-7b 구현 중 추가, 공개 카드가 아니면 404 `CONCEPT_404`). 단건 `GET`·`DELETE`는 남의 것·지운 것·없는 것이면 404 `CONCEPT_006`. 글 앞뒤 공백을 뺀 30~1000자가 아니면 400 `COMMON_400` `details.text`.

`DELETE /api/self-explanations/{id}` → 204 (soft delete, 하루 한도에는 센다). `GET /api/users/me/ai-usage` items에 `SELF_EXPLANATION` 추가.

### 새 에러 코드

| 상태 | 코드 | 메시지 |
|---|---|---|
| 409 | `REVIEW_PLAN_002` | 이미 평가한 복습입니다. 화면을 새로 고쳐 주세요. |
| 409 | `ANALYSIS_023` | 이미 연결된 카드입니다. (WP-7b 구현 중 번호 바꿈: `ANALYSIS_012`는 WP-1 비밀 링크 상한, `ANALYSIS_022`는 WP-4 브랜치 없음이 먼저 씀) |
| 409 | `ANALYSIS_024` | 분석이 끝난 뒤에 카드를 연결할 수 있습니다. (WP-7b 구현 중 추가) |
| 429 | `CONCEPT_004` | 오늘 설명 피드백 횟수({limit}회)를 모두 썼습니다. 내일 다시 받을 수 있어요. |
| 404 | `CONCEPT_006` | 설명 기록을 찾을 수 없습니다. (WP-7b 구현 중 추가) |

## 4. DB 변경

번호는 구현 시작 때 `node scripts/next-migration.mjs`로 다시 본다 (지금 V39까지, WP-4 레인과 겹치면 나중 PR이 `git mv`).

- `V44__review_grade_and_learning.sql` (처음 V40으로 만들었으나 WP-13a `V40__concept_notes.sql`이 먼저 머지되어 번호만 바꿈, 그사이 WP-4 V41·WP-13b V42·V43)
  - `review_plans`: `step TINYINT NOT NULL DEFAULT 0`, `grade ENUM('AGAIN','HARD','GOOD','EASY') NULL`, `source_plan_id BIGINT NULL`(FK SET NULL)
  - `quiz_answers.confident BOOLEAN NOT NULL DEFAULT FALSE`
  - `quiz_questions`: `type ENUM('MCQ','OX','CODE_BLANK') NOT NULL DEFAULT 'MCQ'`, `code TEXT NULL`, `hidden_at DATETIME NULL`
  - `users`: `daily_goal TINYINT NOT NULL DEFAULT 3`, `target_date DATE NULL`
  - `learning_days(user_id, day DATE, quiz_count, review_count, read_count, PK(user_id, day))`, `learning_reads(user_id, concept_id, day, PK(...))` (같은 날 같은 카드 1번)
  - `concept_prerequisites(concept_id, prereq_id, PK, FK CASCADE)`
  - `user_questions(id, user_id, concept_id, type, question, choices JSON, answer_index, explanation, created_at, updated_at)`
  - `analysis_concepts`: `hidden_at DATETIME NULL`, `source ENUM('AI','MANUAL') NOT NULL DEFAULT 'AI'`
  - `self_explanations(id, user_id, concept_id, text TEXT, status ENUM('PENDING','DONE','FAILED'), result JSON, requested_at, completed_at)`
- `R__seed_concepts.sql`: seed-build가 새 카드·다시 쓴 카드·`concept_prerequisites`(이름으로 찾아 넣기)를 생성
- 산출물: ERD(03), 테이블 정의 갱신

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 새 `/review` → `views/reviewplan/TodayReviewView.vue` (`meta.title` "오늘 복습", `requiresAuth`, `meta.nav` 학습 묶음). 기존 SC-04 대시보드, SC-08 퀴즈, SC-10 카드 상세, SC-11 복습 계획, 오답 노트, 분석 개념 탭, 설정 |
| 컴포넌트 | `components/reviewplan/GradeButtons.vue`(4버튼·날짜·1~4 키), `ReviewCard.vue`(접힘·스페이스), `components/dashboard/OnboardingSteps.vue`·`TodayPanel.vue`·`LearningCalendar.vue`, `components/quiz/QuizNextActions.vue`·`ConfidenceToggle.vue`·`OxChoices.vue`, `components/concept/SelfExplainPanel.vue`·`MyQuestionsPanel.vue`·`PrerequisiteLine.vue` |
| store | 없음 (화면별 조회, `useLatestRequest`) |
| API 함수 | `api/reviewPlans.js` `gradeReviewPlan`·`undoGrade`·`fetchGradePreview`·`fetchTodayReview`·`changePlanDate`·`bulkAddReviewPlans`, `api/quizzes.js` `hideQuestion`·`regenerateQuiz(id, {count, difficulty})`, `api/learning.js` `fetchLearningCalendar`, `api/concepts.js` `my-questions`·`self-explanations` 함수 |
| 상태별 UI | `AsyncState` 로딩("불러오는 중" 글자)·오류+다시 시도·빈 상태+다음 행동. 스피너·카운터·폭죽 없음 (WP-12a 금지 목록), 상태는 ■□·글자로 |
| 접근성 | 점수·평가 결과 `role="status"`, 4버튼은 `aria-keyshortcuts`, 달력은 `<table>` + 각 칸 `aria-label`("12월 2일 쉬는 날") |

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | 퀴즈(기존 `QUIZ`, 유형·난이도·덧붙이기), 새 `SELF_EXPLAIN` |
| 프롬프트 파일 | `prompts/quiz/{beginner,junior,senior}.md`에 유형·`{{difficulty}}`·`{{existingQuestions}}` 절, 새 `prompts/self_explain/{beginner,junior,senior}.md` |
| 입력 | 퀴즈: 지금 입력 + 난이도 + (덧붙이기면) 지금 문항 질문 목록. 설명: 카드 이름·내 수준 요약·본문, 내 글(데이터 구획) |
| 출력 JSON 스키마 | `llm-schemas/quiz.json`에 `type`·`code`, 새 `llm-schemas/self_explain.json` (아래) |
| Mock fixture | `llm-fixtures/quiz.json`(MCQ·OX·CODE_BLANK 섞음), 새 `llm-fixtures/self_explain.json` |
| 캐시·재사용 | 없음 (요청마다 1회, 결과는 행에 저장) |
| 실호출 평가 | 사람이 요청할 때만 `prompt-evaluator` (절대 규칙 6). EV-3 전에 퀴즈 유형 비율·코드 빈칸 정답 단일성 확인 권장 |

```json
{ "covered": ["string"], "missing": ["string"], "incorrect": ["string"], "suggestedGrade": "AGAIN|HARD|GOOD|EASY", "feedback": "string (200자 이하, 칭찬만 하지 않는다)" }
```

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC4, AC7 | `reviewplan/ReviewGradeTest#WP7_AC1_*`~`AC4`, `reviewplan/ReviewPlanScheduleApiTest#WP7_AC7_*`, 단계 계산 `ReviewScheduleTest`(단위) | 통합·단위 |
| AC5, AC16, AC18~AC20 | `quiz/QuizServiceTest#WP7_AC5_*`, `QuizControllerTest#WP7_AC16_*`, `QuizResponseParserTest#WP7_AC18_*`, `QuizQuestionHideTest#WP7_AC19_*`, `QuizRegenerationTest#WP7_AC20_*` | 통합·단위 |
| AC6, AC25 | `reviewplan/ReviewPlanScheduleApiTest#WP7_AC6_*`, `user/UserProfileApiTest#WP7_AC25_*`, `ReviewScheduleTest#WP7_AC6_*` | 통합 |
| AC8, AC9, AC12 | `concept/ConceptMyLearningTest#WP7_AC8_*`, `ReviewPlanScheduleApiTest#WP7_AC8_*`, `reviewplan/TodayReviewTest#WP7_AC9_*`, `concept/ConceptPrerequisiteTest#WP7_AC12_*` + `scripts/test/seed-prereq.test.mjs`·`seed-build.test.mjs#WP7_AC12_*` | 통합·하네스 |
| AC13 | `concept/MyQuestionApiTest#WP7_AC13_*`, `user/UserWithdrawalServiceTest` | 통합 |
| AC22~AC24 | `learning/LearningCalendarTest#WP7_AC22_*`~`AC24`(Clock 고정, 표의 예 그대로) | 통합 |
| AC28, AC29 | `analysis/AnalysisConceptLinkApiTest#WP7_AC28_*`, `reviewplan/ReviewPlanBulkApiTest#WP7_AC29_*`, FE `AnalysisConceptsTab.spec.js` | 통합 |
| AC32, AC33 | `concept/SelfExplanationTest#WP7_AC32_*`·`AC33`(mock LLM, 실행기 동기화), `AiUsageControllerTest` 네 번째 항목 | 통합 |
| AC34~AC37 | `scripts/test/seed-quote.test.mjs`, `node scripts/seed-check.mjs --be`, `LicensesView.spec.js`, `conceptCategories.spec.js` | 하네스·Vitest |
| AC10, AC11, AC14, AC15, AC17, AC21, AC26, AC27, AC30, AC31 | `TodayReviewView.spec.js`, `GradeButtons.spec.js`, `ConceptDetailView.spec.js`, `QuizView.spec.js`, `WrongNoteView.spec.js`, `DashboardView.spec.js`, `LearningCalendar.spec.js`, `ReviewPlanView.spec.js` | Vitest |
| 화면 | ui-verifier: `/review`(데스크톱·375px, 1~4·스페이스), 대시보드 빈 회원·기록 있는 회원, 퀴즈 결과 | Playwright |

## 8. 범위 밖

- U4 복습 알림(헤더 알림 "오늘 복습할 카드")은 **NT-2**(12/09~12/11). 메일은 7.8절 35로 뺐다
- 카드 화면의 상태 배지·필터(G4)·확인 문항(G6)은 B WP-13
- 관리자 화면에서 선수 개념·카테고리 편집 (시드 파일로만)
- 내 문항을 남과 공유, 내 문항의 풀이 기록 저장·통계
- 퀴즈 주관식·실행 결과 예측 유형 (1.1 결정 3)
- 목표일을 여러 개 두기, 항목별 기한 (1.1 결정 6)
- 연속 학습 순위·친구 비교 (순위표 없음)
- #395 팀 상세 확인창 (WP-10)

## 9. 결정 필요

- (반대 의견) **일정**: 필수 6개만으로 하루, 나중 18개 + 카드 80장(다시 쓰기 60 + 새 20)까지는 3~4일이 든다. 로드맵은 12/07~12/08(이틀)이다. 구현은 필수부터 하고, 12/08 중간 점검에서 남은 나중 항목을 이 PR에 계속 넣을지(WP-10·WP-9를 하루씩 미룸) 필수만 머지하고 나머지를 이 spec의 2부 PR(같은 spec, `Roadmap: WP-7`)로 이어 갈지 정한다. 12/14에 남은 나중 항목만 T2로 간다 (7.8절 1)
  - **12-07 중간 점검 결정** (기획서 7.8절 39): 필수만 PR #411로 머지했고, [나중] AC 23개(AC6~8·12·13·16~25·27~33·37)는 **전부** 2부 PR로 동결 전에 넣는다. 로드맵 ID는 **WP-7b**(`Roadmap: WP-7b`, 이 spec 그대로), B에게 넘기자고 제안했고 12-07 B가 받았다(`handoff` #412, 담당 B). AC18 G11은 퀴즈 프롬프트를 바꾸므로 12/14까지 못 하면 T2로 넘기지 않고 뺀다

- (WP-7b 구현 중 정함, 12-07 김준섭 · 2.4 묶음) A에게 확인 요청:
  - 면접일 지우기는 `PATCH /api/users/me` `{"targetDate":""}`다 (`null`은 다른 필드처럼 "안 바꿈"). 오늘은 허용(D-day), 없는 날짜·형식 오류·어제 이전은 400 `details.targetDate`
  - 목표량은 **지금 값**을 지난 날에도 적용해 달력을 다시 계산한다 (날짜별 목표 기록 없음). `freezesLeft`는 이번 달 기준
  - 달력 응답 `days`는 그달의 가입일~오늘만 담고, 이전 달 버튼을 위해 `hasPrevious`(가입한 달보다 뒤)를 더했다
  - 카드 읽기(AC22)는 활성 회원만 센다. 그래서 `ConceptService.getDetail`만 쓰기 트랜잭션이다
  - 퀴즈 정답으로 복습을 끝낸 것(AC5)도 복습 평가 수로 센다(퀴즈 답 수와 함께 두 번 셈). 되돌리기는 그 평가의 완료 날짜에서 뺀다
  - AC24 완료 화면 배지는 `TodayReviewView`가 다 마친 뒤 learning-summary `milestone`을 다시 받아 보인다
- (WP-7b 구현 중 정함, 12-07 김준섭 · 2.3 묶음) A에게 확인 요청:
  - AC16 `partial` 풀이도 퀴즈 챌린지(QUIZ_COUNT) 1회로 센다 (기존 집계 그대로). `?only=`의 id 중 퀴즈에 없는 것은 버리고, 남는 게 없으면 전체 문항
  - AC21 오답 노트 "더 보기"는 서버가 한 번에 주므로 화면에서 개념 묶음 20개씩 자른다 (`useMoreList` 아님). 퀴즈 탭 주인 FAILED "다시 만들기"는 L-1a 그대로
  - #403 일부: `QuizNextActions`의 오늘 복습 수는 learning-summary `todayReviewCount`로 읽는다 (`ReviewPlanAddButton`은 그대로)
  - AC19 숨긴 문항을 주인이 다시 보이게 하려고 `GET /api/analyses/{id}/quiz`에 `owner`·`hiddenQuestions[{id, question}]`(주인에게만, 아니면 빈 배열)를 더했고 PATCH 응답도 같은 퀴즈다. 지난 풀이 기록(`GET …/attempts/{id}`)은 숨긴 문항도 그대로 보인다. 마지막 문항 409는 `QUIZ_409` + `details.hidden`. 팀 이해도 집계(TeamMapper)는 숨김을 따로 거르지 않는다. 화면은 퀴즈 탭 펼침 "문항 관리"
  - AC20 수·난이도는 READY 퀴즈에 **덧붙일 때만** 쓴다. FAILED 다시 만들기는 L-1a 그대로(같은 입력, 본문 무시). 덧붙이기 지시는 기본 퀴즈 프롬프트 파일을 바꾸지 않고 `QuizPrompts.moreSection`이 프롬프트 뒤에 붙인다 (분석 파이프라인·EV-3 입력이 그대로이게, spec 6절 `{{difficulty}}`·`{{existingQuestions}}` 절 대신). 지금 문항(숨긴 것 포함)의 질문을 `<existing_questions>`에 넣는다. 30개 상한은 숨긴 문항 포함, 넘으면 `QUIZ_409` + `details.count`이고 횟수를 쓰지 않는다. 새 문항이 0개로 끝나면 서버가 쓴 횟수를 돌려주고(AU-1 AC5), 화면은 끝날 때 남은 횟수를 다시 받아 "쓴 횟수는 돌아왔어요"라고 알린다 (12-23 코드 리뷰).
  - 팀 공유·비밀 링크로 보는 사람의 퀴즈에는 흐름 확인(`FLOW`)·전체 파일 보강(`EXPANDED`) 문항을 넣지 않는다. 선별 파일만 보이는 규칙(WP-1)과 같다 (12-23 자체 점검). 덧붙이기가 실패하거나 빈 결과면 READY로 돌아가고(문항 그대로) 횟수는 돌아오지 않는다. 화면은 퀴즈 탭 펼침 "문항 더 만들기 (남은 n회)"
  - AC18 G11: 퀴즈 프롬프트 3개(수준별)의 규칙·출력 형식에 `type`·`code`를 더하고 `llm-schemas/quiz.json`에 두 필드를 required(nullable)로 넣었다 (**EV-3 측정 전 12/14까지 머지, 못 하면 이 커밋을 되돌려 뺀다**). OX는 LLM이 쓴 선지 문구를 버리고 늘 `["맞다","아니다"]`·섞지 않음, CODE_BLANK는 빈칸 `____` 정확히 1번·30줄·3,000자 이하. 모르는 `type`은 그 문항만 버린다. `selectedIndex`가 그 문항 선지 수 밖이면 `QUIZ_400`. 코드 상자는 언어를 모르므로 색 없이(`CodeBlock` lang null). 오답 노트 항목도 `type`·`code`를 주고 코드 빈칸이면 질문 아래 코드 상자를 보인다 (#416, 12-08)
  - (reviewer 반드시 4, 사용자 결정) AC16 partial 풀이가 "마지막 풀이"가 되어 팀 이해도·지난 풀이 요약이 일부 문항 점수만 보던 문제: `V48__quiz_attempt_partial.sql`로 `quiz_attempts.partial`을 두고(보낸 문항 수 < 보이는 문항 수면 true) `QuizMapper.findLastAttempt`·`TeamMapper` 팀 분석 목록 my_*·`findLatestAnswers`가 partial을 뺀다. 풀이 기록 목록에는 남는다. 학습함·오답 노트는 문항별 마지막 답이라 partial 답도 그대로 반영한다
- (WP-7b 구현 중 정함, 12-07 김준섭 · 2.1 묶음 AC6~AC8) A에게 확인 요청:
  - AC6은 계산(`ReviewSchedule.nextDate`)과 면접일 설정(AC25)이 이미 있어 평가·미리보기 통합 테스트(`ReviewPlanScheduleApiTest#WP7_AC6_*`)만 더했다. 당김 기준은 "목표일 전날이 오늘보다 뒤일 때"라 목표일이 내일이면 당기지 않는다
  - AC7 `PATCH /api/review-plans/{id}`는 status·planDate 중 하나만 받는다(둘 다·둘 다 없음 400 `details.status`). 범위·메시지는 직접 추가(F-15 AC5)와 같다. 평가로 생긴 다음 회차도 오늘로 옮길 수 있다(직접 추가로도 오늘 계획을 만들 수 있어 막지 않음). 화면은 카드 상세에서 오늘 복습이 아닌 TODO가 있으면 "복습에 추가" 자리에 "12월 10일 복습 예정 · 날짜 바꾸기"(날짜 입력·저장·취소). 복습 계획 목록의 날짜 바꾸기는 넣지 않았다
  - AC8 `myLearning`은 `{ learnedAt, nextPlanId, nextPlanDate }`다. 카드 상세에서 날짜를 바꾸려고 `nextPlanId`를 더했다. 퀴즈 필요 아님이면 `learnedAt` = 가장 늦은 복습 완료·정답 시각(삭제한 분석의 정답 포함, 학습함 정의와 같은 근거)이다. 정의는 `LearningMapper.conceptStates`의 `learned_at` 열 하나라 통계·추천·직무가 같은 SQL을 쓴다. 복습 계획 항목(목록·평가·추가·오늘 복습)에도 같은 객체가 오고, 카드 상세 제목 옆에 "12월 3일 학습함"을 보인다
- (WP-7b 구현 중 정함, 12-07 김준섭 · 2.5 묶음 AC28) A에게 확인 요청:
  - 직접 연결은 DONE 분석만(아니면 409 `ANALYSIS_024`, 파이프라인의 개념 저장과 겹치지 않게). `fileId`가 이 분석 파일이 아니면 404 `ANALYSIS_001`. 숨긴 연결을 다시 POST하면 409 `ANALYSIS_023`(되살리기는 PATCH). 없는 연결을 PATCH하면 404 `CONCEPT_404`
  - 숨김을 거르는 곳은 spec 그대로 개념 탭(`AnalysisConceptService.getConcepts`, 직무 강조 H3는 이 결과를 씀)·카드 상세 등장 위치(`ConceptMapper.findAppearances`)·NCS 만남(`JobMapper.findMyAnalysisConceptLinks`·`findAnalysisConceptLinks`)이다. 퀴즈 프롬프트(`findForQuiz`)·추천·팀 모듈 매핑·함께 등장 카드·버전 비교·개념 수는 거르지 않는다
  - AC28 화면: 개념 탭 주인에게 행마다 "숨기기", "숨긴 연결 n개"(펼침)에서 되살리기, "카드 직접 연결"(카드 이름 검색 5개 → 연결, 파일 지정은 화면에 없음). 직접 연결 행은 "직접 연결" 글자
  - AC29 여러 장 담기는 퀴즈 오답 자동 추가(`addAutoPlans`)와 같은 규칙(TODO 있으면 그 날짜, 없으면 내일부터 빈 날)이고 사유만 MANUAL이다. 중복 id는 한 번만, 결과는 요청 순서. 화면은 개념 탭의 회원(주인이 아니어도)에게 고르기 상자, 결과 "2개 담았어요 · 1개는 이미 복습에 있어요 · 1개는 공개 카드가 아니라 담지 못했어요"(0인 부분은 뺌)
  - AC30은 F-15 AC11의 "비로그인이면 버튼을 숨긴다"를 바꾼다 (`ReviewPlanAddButton.spec`의 그 테스트를 AC30 테스트로 바꿈)
  - AC31 체크박스: 오늘·밀린 TODO만 "알았음"(GOOD) 평가다(체크 이름 "… 알았음으로 평가"). 미래 TODO는 평가할 수 없어(AC2 `REVIEW_PLAN_003`) 지금처럼 완료 체크로 둔다. 평가로 끝낸 항목(grade 있음)을 풀면 평가 되돌리기(AC4)이고 다음 회차를 목록에서 뺀다. 평가로 생긴 다음 회차는 기간 안이면 그 날 묶음에 넣는다. "평가하기"(`/review?plan={id}`)는 오늘·밀린 TODO에만 있고, 오늘 복습은 그 카드를 맨 앞에 둔다. 삭제 대기 중 기간을 옮기면 그때 지운다
- (WP-7b 구현 중 정함, 12-07 김준섭 · 2.2 묶음 AC12·AC13) A에게 확인 요청:
  - AC12 시드 형식: frontmatter `prereq:`는 쉼표로 나눈 **시드 카드 name**이다(`ncs:`와 같은 방식). `scripts/lib/seed/prereq.mjs`가 없는 이름·자기 자신·순환을 찾고, seed-build는 생성하지 않으며 seed-check ①이 오류로 보인다. 생성본은 `R__seed_prereqs.sql`(이름순으로 `R__seed_concepts`·`R__seed_ncs_units` 뒤에 실행, 시드 카드의 연결을 지우고 이름으로 다시 넣음). 위험군 60장 중 42장에 달았다 (새 카드 20장은 2.7에서). 카드 SQL·출처 대조 상태는 바뀌지 않는다
  - AC12 응답: 카드 상세·오늘 복습 `prerequisites`는 공개 카드만 이름순이고, 비회원은 `learned` 모두 false. 화면은 요약 아래 `PrerequisiteLine`("먼저 보면 좋은 카드" + 학습함이 아닌 카드 링크)
  - AC13 내 문항: 카드마다 20개 넘으면 409 `CONCEPT_005`(새 코드, `CONCEPT_004`는 2.6 설명 한도에 남김). 앞뒤 공백을 지운 뒤 질문 5~300자·선지 200자·해설 500자, 선지 수·정답 위치가 유형과 맞지 않으면 400 `details`. 다른 카드 경로로 남의 문항이나 내 문항을 부르면 404 `QUIZ_404`. `PrerequisiteItem`·`MyQuestionItem` DTO는 `concept.dto`로 옮겼다. 화면은 카드 상세 "내 문항" 절(회원만, `MyQuestionsPanel`)과 오늘 복습 펼침의 "내 문항 풀어 보기"(`MyQuestionTry`, 저장 없음)
- (WP-7b 구현 중 정함, 12-07 김준섭 · 2.7 묶음 AC37) A에게 확인 요청:
  - 카테고리 15종: `html`·`css`·`jpa`를 `ConceptCategories.ORDERED` 끝에 붙였다(FE 표시명 HTML·CSS·JPA). 별칭 `jpa`는 `database`가 아니라 `jpa`이고, `hibernate`·`springdatajpa`→jpa, `html5`→html, `css3`·`scss`·`sass`·`less`→css, `axios`→javascript를 더했다. 개념 추출 프롬프트 3종의 `database` 설명에서 JPA를 빼고 세 카테고리 설명 줄을 더했다
  - 카탈로그 거르기(K-2a AC18): `.html`·`.htm`→html, `.css`·`.scss`·`.sass`·`.less`→css, 템플릿·스타일을 담는 `.vue`·`.jsx`·`.tsx`→html·css도, entity 폴더나 이름이 `Repository.java`로 끝나는 java→jpa도 (경로만 보므로 짐작). 안 넣으면 스택이 탐지된 분석에서 새 카드가 카탈로그에 들어가지 못한다
  - NCS 기본 연결: html→화면 구현(2001020225_23v6), css→화면 구현·UI 제작(2001020712_25v4), jpa→데이터 입출력 구현(2001020205_23v6)·서버프로그램 구현(2001020211_23v6)
  - 예제 언어: `html`·`css`를 허용하되 실행하지 않는다("검사 안 함"으로 보고, dockerfile과 같은 처리). css 카드 예제는 가능하면 `vue` SFC(`<style scoped>`)로 써서 컴파일 검사를 받는다
  - 새 출처(DS-01): Spring Data JPA Reference(Apache-2.0 + 문서 고지)·Axios 문서(`axios.rest`, MIT. 옛 `axios-http.com`은 이리로 옮겨 감). html·css는 MDN(R22 위험군과 같은 조건: 글 각색 금지라 직접 쓰고 원문과 대조 검수)
  - (12-12, #429) jpa 카드 2장(연관관계 매핑·영속성 컨텍스트)은 본문이 JPA 표준 동작이라 Spring Data JPA 문서가 뒷받침하지 않아, DS-01에 Hibernate ORM 7 User Guide(7.0부터 Apache-2.0)를 더하고 reference를 그 절(`#associations`·`#pc-managed-state`)로 바꿨다
  - 카드 20장은 작성 에이전트 4개가 쓰고, 쓴 에이전트와 다른 에이전트가 reference 원문과 대조해 번역체·문단 순서·예제 옮김·사실 오류를 고쳤다. `SeedConceptsTest.K3d_AC1`은 220장(처음 12종은 그대로, 새 3종 5장씩, javascript 15 → 20)
  - 검수 결과 (12-07, 카테고리마다 다른 검수 에이전트, 20장 모두 고침): 원문 문장·구조를 거의 그대로 옮긴 곳 html 2·css 4·jpa 2·axios 1곳과 문서 예제와 같은 줄 axios 3곳을 새로 씀. 사실 오류 고침: html(header 랜드마크 조건, section 이름, charset 위치, X의 Open Graph 대체 범위, maxlength, `</body>` 앞 스크립트), css(`fr`과 box-sizing, `flex: 1` 같은 폭 조건, 예제 영역 순서, 대체값 조건), jpa(isNew와 `@Version`, Spring Data 3 인터페이스 계층, OSIV 단서, orphanRemoval은 플러시 때, fetch join은 `left join fetch`, 컬렉션 fetch join 페이지 경고), axios(왜이코드 `http.js`·`errorMessage` 설명, 대괄호 인코딩, 예제 도착 순서). 예제는 javac(누락 import 1곳 고침)·FE 검사·axios 1.21.1 실행으로 확인
- (WP-7b 구현 중 정함, 12-08 김준섭 · 2.6 묶음 AC32·AC33) A에게 확인 요청:
  - 표 `self_explanations`는 V44가 이미 만들어 V56은 ALTER다: `level`(요청 때 회원 수준, 프롬프트·본문 수준)·`error_code`·`deleted_at`, `text` NULL 허용, 인덱스 `(concept_id, user_id, requested_at)`·`status`
  - `DELETE`는 soft delete: 글·결과를 비우고 `deleted_at`만 남겨 하루 한도에는 센다 (행을 지우면 요청·삭제를 되풀이해 한도를 넘긴다. WP-9 `cover_letter_usages`와 같은 이유를 표 하나로). 처리 중에 지우면 끝나도 결과를 남기지 않는다. PENDING을 지우면 그 자리에서 결과 없는 `DONE`으로 끝내 실행기가 건너뛰고 한도에는 센다(FAILED로 두면 한도에서 빠져 요청·삭제를 되풀이할 수 있다, PR 리뷰). 탈퇴하면 그 회원의 설명 행을 모두 지운다(카드 메모·내 문항과 같은 개인 기록, PR 리뷰)
  - 새 API `GET /api/concepts/{id}/self-explanations`(그 카드의 내 설명, 지운 것 빼고 최근 5개): 화면을 다시 열어도 지난 결과를 볼 수 있게. 남의 것·지운 것·없는 것은 404 `CONCEPT_006`(새 코드)
  - 실행기는 `quickExecutor`(면접 답 피드백과 같음), 재시작(`AnalysisRecovery`)·멈춤 감시(`StuckJobWatchdog`)가 PENDING을 FAILED·`ANALYSIS_500`으로. 처리 전에 카드가 비공개가 되면 FAILED·`CONCEPT_404`
  - 응답 검증: 세 목록은 배열이어야 하고 빈 항목은 버리며 5개·200자까지, 등급은 네 가지 중 하나(대소문자 무시), 피드백은 비지 않고 200자까지. 아니면 형식 오류로 1회 더 부르고 또 틀리면 FAILED·`LLM_502`
  - 화면: 카드 상세는 "내 메모" 다음, 오늘 복습은 답 보기 전(먼저 떠올려 쓰게). 오늘 복습의 제안은 `GradeButtons` `suggested`로 그 버튼만 굵은 선·"제안" 글자(형광펜은 상태에 쓰지 않는다). 오늘 복습은 지난 설명 중 **오늘 쓴 것만** 불러온다(지난날 결과의 빠진 점·틀린 점과 제안을 답 보기 전에 보이지 않게, PR 리뷰). 카드 상세는 최근 것을 그대로 보인다. 폴링은 오류 1회를 다시 부르고, 또 실패하면 멈춘 채 "다시 불러오기"를 보인다. 처음 불러온 목록이 새로 보낸 뒤에 도착하면 버린다(Codex 리뷰)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다. 순서는 필수(AC1~AC5·AC9~AC11·AC14·AC15·AC26·AC34~AC36) 먼저.

- [x] 브랜치 `feature/WP-7-learning-loop`
- [x] Flyway 마이그레이션 (`next-migration.mjs`로 번호 확인) — V44
- [x] AC별 실패 테스트 작성 (red 확인) — 필수 BE·FE
- [x] BE 구현 (green) — 필수 AC1~AC5·AC9·AC26
- [x] FE 구현 (green) — 필수 AC10·AC11·AC14·AC15·AC26
- [x] 시드 다시 쓰기 60장 + 위험군 밖 5장(`data/seed/rewrite-r22.json`), AI 전수 검수 65장 중 41장 고침(결정로그 12-06)·검사기 ④·`/licenses` — 새 카드 20장(AC37)은 WP-7b에서 220장(12-07)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과 (불일치 0, 문서 낡음 5건 수정)
- [x] ui-verifier 통과 (FE 변경 시, 데스크톱·모바일) — /review 빈 상태·카드 2장(Space·3 키·되돌리기·완료), /concepts 평가 버튼, 대시보드, 퀴즈 확신해요, 375px 가로 넘침 없음
- [x] reviewer 지적 사항 반영 (reviewer 높음1·중간2·낮음11, Codex P2 3건)
- [x] 산출물 반영 (화면 설계서 SC-04·08·10·11·새 오늘 복습, ERD, 요구사항 정의서, 데이터셋 09)
- [x] PR CI 초록
- [x] 상태 DONE (PR #411, 머지 전 완료 표시)
- [x] WP-7b [나중] AC 23개 (B, `handoff` #412): PR① #418(2.3·2.4)·PR② #424(2.1·2.2·2.5)·PR③ #430(2.6 AC32·AC33·2.7 AC37, 12-08). PR③ reviewer 반드시 1(탈퇴 시 설명 삭제)·권장 7 반영, Codex P1 1(한도 잠금 순서)·P2 2 반영, P2 1 → #431, jpa reference → #429. Codex ✅ 9bbcf9c
