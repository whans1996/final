# U-1c 퀴즈·복습 마이크로 보상

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #277) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | U-1c (U-1을 a 흐름 재생 / b 구조 그래프 / c 퀴즈·복습 보상 / d 랜딩 GSAP로 나눔, 11-29) |
| 우선순위 | T1 |
| 영역 오너 | B 김준섭 (카드·소셜·디자인 공통) |
| 관련 필수 요구사항 | 명세서 "확장"(재미 요소). 기획서 6절 U-1, 결정로그 11-25 UI(퀴즈·복습·챌린지 = 재미, 모션은 학습 순간 집중, reduced-motion 준수) |
| 의존 spec | L-1c 루프 닫기 (DONE, PR #275: `review.action`·`doneVia`·`quizRequired`), F-14 퀴즈, F-15 복습 계획, F-25 챌린지(`MyChallengeResponse.completedAt`), #211 `ChallengeProgressNotice`, U-1a `useReducedMotion` |
| 관련 이슈 | 없음 |
| 승인 | JoonseobKim 2026-11-30 |
| 대체 (12-16 NU-1f) | 물음길(`docs/specs/NU-1-new-ui-question-path.md` AC-F3·F4, 5.4절 금지 목록 "폭죽")로 연출을 바꿨다. AC5 정답 배지 튀기 → 문항마다 ○(맞음)·／(틀림) 빨간 펜을 문항 순서대로 0.3초씩, 내 답 줄긋기. AC7 체크·학습 상태 줄 튀기 → 체크칸 ○와 DONE 줄(방금 체크한 항목만, 처음부터 DONE이면 끝 상태). AC10 색종이(`RewardBurst`)는 뺐다(#519 흔들리던 테스트도 함께 사라짐). AC6·AC8·AC9의 문구·`role=status`는 그대로이고 색종이를 요청하지 않는다 |

## 1. 목적

퀴즈를 맞히거나 복습을 끝내도 화면에는 글 한 줄만 바뀌어서 "해냈다"는 느낌이 없다. L-1c가 학습 루프(퀴즈 → 오답 → 복습 → 다시 풀어 학습함)를 닫았으니, 그 루프의 **성공 순간 네 곳**(퀴즈 점수, 만점·학습함, 복습 체크·오늘 복습 끝, 챌린지 달성)에 짧은 연출을 붙여 다시 돌아오게 만든다.
BE·API는 바꾸지 않는다. 연출은 새 B 컴포넌트(`components/reward/`)에 두고 A 화면 파일에는 진입점만 넣는다 (U-1a와 같은 방식). 틀린 답에는 벌주는 연출(흔들기·빨간 번쩍임)을 넣지 않는다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `it('AC1 제출하면 점수를 0부터 세어 올린다', ...)`
> **연출 줄이기**: `useReducedMotion()`이 true면 모든 AC의 움직임(카운트업·튀기·색종이)이 없고, **글·배지·배너는 그대로** 나온다. 판정 조건은 같다.
> 서버 시각(`createdAt`·`doneAt`·`completedAt`)은 `+09:00`이 붙은 ISO 문자열이고 `Date.parse`로 비교한다.

### 판정 (순수 함수 `src/utils/reward.js`)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 제출 응답 `attempt` (`score`·`total`·`results[].review`) | `quizCelebration(attempt)` | `total > 0`이고 `score === total`이면 `{ kind: 'PERFECT' }`, 아니면 `review.action === 'COMPLETED'`인 개념이 하나 이상이면 `{ kind: 'LEARNED', count }`(개념 수는 L-1c AC12 `completedCount`와 같은 규칙: `concept.id`, 없으면 `questionId`로 센다), 둘 다 아니면 `null`. 0점이면 `null` |
| AC2 | 복습 목록 `data`(`today`·`from`·`items`·`overdue`) | `todayAllDone(data)` | `from === today`이고, `planDate === today`인 항목이 1개 이상이며 모두 `DONE`이고, `overdue`가 비었으면 true. 그 밖(오늘 항목 없음, 다른 기간을 보는 중, TODO 남음)은 false |
| AC3 | 진행 중 내 챌린지 목록과 활동 시각 `since` | `justCompleted(items, since)` | `completedAt`이 있고 `completedAt ≥ since`(초 단위로 내림해 비교)인 챌린지 id 목록. `since`가 null이면 빈 목록 |

### 퀴즈 결과 (SC-08 `QuizView`)

| ID | Given | When | Then |
|---|---|---|---|
| AC4 | 제출에 성공했을 때 | 결과가 나오면 | 점수 숫자가 0에서 `score`까지 0.6초(`COUNT_UP_MS`) 동안 세어 올라간다 (`ScoreCountUp.vue`). 점수 요소 `data-message="score"`는 처음부터 최종 값 `score/total`을 글자로 갖고(낭독·기존 테스트), 세는 숫자는 `aria-hidden` 겹침으로만 보인다. 0점이면 세지 않고 바로 0이다 |
| AC5 | 결과에 정답 문항이 있을 때 | 결과가 나오면 | 정답 문항의 `정답` 배지가 문항 순서대로 80ms 간격으로 한 번 튄다(scale 1 → 1.2 → 1, 0.3초, `RewardPop.vue`). 오답 배지는 움직이지 않는다. `review.action === 'COMPLETED'`인 문항의 "복습을 마쳤어요 (학습함)" 줄도 같이 튄다. 지난 풀이 상세(`QuizAttemptHistory`)에서는 튀지 않는다 |
| AC6 | `quizCelebration`이 `PERFECT` / `LEARNED`일 때 | 결과가 나오면 | 점수 아래에 축하 배너(`QuizCelebration.vue`, `role="status"`, `data-message="celebration"`)가 "만점이에요! 모든 문항을 맞혔어요" / "개념 n개를 학습함으로 만들었어요"를 보이고, 색종이(AC10)가 한 번 터진다. `null`이면 배너도 색종이도 없다. "다시 풀기"를 누르면 배너가 사라지고, 다시 제출하면 새 결과로 다시 판정한다 |

### 복습 계획 (SC-11 `ReviewPlanView`)

| ID | Given | When | Then |
|---|---|---|---|
| AC7 | TODO 항목을 체크해 PATCH가 성공하고 응답이 `DONE`일 때 | 목록이 바뀌면 | 그 항목의 체크 표시와 학습 상태 줄(L-1c AC13 "퀴즈로 학습함"·"학습함"·"읽음 …")이 한 번 튄다(`RewardPop`). 처음 불러올 때 이미 DONE인 항목, 실패해서 되돌아간 체크, DONE → TODO로 되돌린 체크는 튀지 않는다. 밀린 복습 항목은 DONE이 되면 목록에서 빠지므로, 튀는 동안(`POP_MS`) 체크된 채 남겼다가 뺀다(밀린 복습 개수는 바로 줄고, 그 사이 TODO로 되돌리면 남는다. 동작 줄이기면 바로 뺀다, PR #277 Codex 리뷰) |
| AC8 | AC7 직후 `todayAllDone(data)`가 false에서 true로 바뀔 때 | 목록이 바뀌면 | 오늘 날짜 묶음 위에 배너(`ReviewDayComplete.vue`, `role="status"`, `data-message="today-done"`) "오늘 복습을 모두 마쳤어요"와 색종이(AC10)가 한 번 나온다. 처음 불러올 때 이미 true면 배너만 보이고 색종이는 없다. 하나를 TODO로 되돌리면 배너가 사라진다. 다른 기간으로 옮기면 배너가 없다 |

### 챌린지 달성 (`ChallengeProgressNotice`, 퀴즈·복습 화면 공통)

| ID | Given | When | Then |
|---|---|---|---|
| AC9 | 퀴즈 제출(`since = attempt.createdAt`) 또는 복습 체크 DONE(`since = 응답 doneAt`) 뒤 진행 중 챌린지를 다시 불러왔을 때 | `justCompleted(items, since)`에 든 챌린지가 있으면 | 그 챌린지 줄의 "달성 완료" 배지 대신 "방금 달성!" 배지(`data-badge="just-completed"`)가 튀며 나오고 색종이(AC10)가 한 번 터진다. 같은 챌린지는 화면에 머무는 동안 한 번만 축하한다(다시 불러와도 배지는 "방금 달성!" 유지, 색종이는 다시 안 터짐). `since`를 주지 않거나 예전에 달성한 챌린지는 지금처럼 "달성 완료"다. 복습 체크를 TODO로 되돌린 변경은 `since`를 바꾸지 않는다 |

### 색종이 (`RewardBurst.vue`)

| ID | Given | When | Then |
|---|---|---|---|
| AC10 | AC6·AC8·AC9 중 하나가 색종이를 요청할 때 | 터지면 | 화면 위쪽 가운데에서 조각 24개(`BURST_PIECES`)가 퍼졌다 떨어지고 1.2초(`BURST_MS`) 뒤 DOM에서 사라진다. 색은 토큰 `primary`·`accent`·`highlight`·`success`만 쓴다. `position: fixed`, `pointer-events: none`, `aria-hidden="true"`라 클릭·스크롤·낭독을 막지 않는다. 터지는 중에 다른 요청(예: 만점 + 챌린지 달성)이 오면 새로 터뜨리지 않는다(한 번에 하나). 화면을 떠나면 타이머와 조각을 지운다. 새 의존성을 추가하지 않는다(CSS 애니메이션, 조각 위치·각도는 `Math.random`을 주입 가능하게 해 테스트에서 고정) |
| AC11 | `prefers-reduced-motion: reduce`일 때 | AC4~AC10 상황이면 | 카운트업 없이 최종 점수, 튀기 없음, 색종이 DOM을 만들지 않는다. 배너·"방금 달성!" 배지·글은 그대로 나온다 |
| AC12 | 데스크톱(1280)과 375px, 라이트·다크에서 | 만점 결과·오늘 복습 끝·방금 달성을 보면 | 페이지 가로 스크롤이 없고, 배너 글자와 배지가 두 테마에서 읽힌다(토큰 색). 콘솔 에러가 없다 (ui-verifier 스크린샷) |

## 3. API 계약

없음. 기존 `POST /api/quizzes/{id}/attempts`(L-1c `QuizAttemptResponse`: `createdAt`·`results[].review`), `GET /api/review-plans`·`PATCH /api/review-plans/{id}`(`ReviewPlanItemResponse.doneAt`·`doneVia`), `GET /api/users/me/challenges`(`MyChallengeResponse.completedAt`)를 그대로 쓴다. `openapi.json` 변경 없음.

## 4. DB 변경

- Flyway: 없음

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-08 `/analyses/:id/quiz` → `QuizView.vue`, SC-11 `/review-plans` → `ReviewPlanView.vue` (라우트 변경 없음) |
| 새 컴포넌트 (B) | `src/components/reward/ScoreCountUp.vue`(AC4), `RewardPop.vue`(AC5·AC7, 슬롯 감싸기, `play` 키가 바뀔 때만 튐, `delay`), `QuizCelebration.vue`(AC6), `ReviewDayComplete.vue`(AC8), `RewardBurst.vue`(AC10). Tailwind + 토큰, `<style scoped>`는 keyframes만 (`frontend/CLAUDE.md` 애니메이션 예외) |
| 새 유틸 (B) | `src/utils/reward.js` (`quizCelebration`·`todayAllDone`·`justCompleted`, 상수 `COUNT_UP_MS`·`POP_STAGGER_MS`·`BURST_PIECES`·`BURST_MS`) |
| A 파일 최소 수정 (PR에 @whans1996 멘션) | `views/QuizView.vue`: 점수 자리를 `ScoreCountUp`으로, `QuizCelebration`·`RewardBurst` 배치, `ChallengeProgressNotice`에 `:since="attempt.createdAt"`. `components/quiz/QuizQuestion.vue`: `pop-delay` prop(기본 null = 안 튐)을 받아 정답 배지·COMPLETED 줄을 `RewardPop`으로 감싼다. `views/reviewplan/ReviewPlanView.vue`: 방금 DONE이 된 계획 id 기억, `ReviewDayComplete`·`RewardBurst` 배치, `ChallengeProgressNotice`에 `:since`. `components/reviewplan/ReviewPlanItem.vue`: `pop` prop으로 체크·학습 상태 줄을 `RewardPop`으로 감싼다. `components/challenge/ChallengeProgressNotice.vue`: `since` prop, `justCompleted`로 "방금 달성!" 배지, `@just-completed` emit(부모가 색종이 요청). 스타일 이전(AM-1)은 하지 않는다 |
| API 함수 | 변경 없음 |
| 의존성 | 추가 없음 |
| CODEOWNERS | `/frontend/src/components/reward/`·`/frontend/src/utils/reward.*` → @JoonseobKim |
| 상태별 UI | 기존 화면의 로딩·에러·빈 상태 그대로. 축하 조건이 아니면 아무것도 추가로 보이지 않는다 |

## 6. LLM (AI 기능만)

해당 없음.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC3 | `src/utils/__tests__/reward.spec.js` | Vitest 단위 |
| AC4 | `src/components/reward/__tests__/ScoreCountUp.spec.js` (fake timers·`requestAnimationFrame` mock) | Vitest 컴포넌트 |
| AC5·AC7 | `src/components/reward/__tests__/RewardPop.spec.js` + `components/quiz/__tests__/QuizQuestion.spec.js`·`components/reviewplan/__tests__/ReviewPlanItem.spec.js` 새로 만듦 (A 컴포넌트 테스트) | Vitest 컴포넌트 |
| AC6 | `src/views/__tests__/QuizView.spec.js`에 케이스 추가 (api mock: 만점·학습함·둘 다 아님·다시 풀기) | Vitest 컴포넌트 |
| AC8 | `src/views/__tests__/ReviewPlanView.spec.js`에 케이스 추가 (마지막 하나 체크·처음부터 다 끝남·되돌림·기간 이동) | Vitest 컴포넌트 |
| AC9 | `src/components/challenge/__tests__/ChallengeProgressNotice.spec.js`에 케이스 추가 (`since` 있음·없음·예전 달성·다시 불러오기) | Vitest 컴포넌트 |
| AC10·AC11 | `src/components/reward/__tests__/RewardBurst.spec.js` (조각 수·1.2초 뒤 제거·겹침 무시·unmount 정리·reduced-motion이면 DOM 없음, `matchMedia` mock) | Vitest 컴포넌트 |
| AC12 | ui-verifier: SC-08 만점 결과, SC-11 오늘 복습 끝(+ 복습 챌린지 방금 달성) × 1280·375 × 라이트·다크 | 화면 점검 |

## 8. 범위 밖

- 연속 학습일(스트릭)·포인트·레벨 등 새 보상 지표 (새 API 필요, 학습 통계는 A 영역. 11-30 사용자 결정 "FE만")
- 소리·진동
- 오답 연출 (벌주는 연출은 넣지 않는다)
- 분석 완료(ANALYSIS_COUNT) 화면의 챌린지 달성 축하 (A 화면, 같은 `since` prop으로 나중에 한 줄이면 붙는다)
- 대시보드·오답 노트 화면의 연출, 헤더 알림(NT-1)과의 연결
- `QuizView`·`ReviewPlanView` 등 A 화면의 Tailwind 이전 (AM-1)
- U-1d 랜딩 GSAP (따로 spec)

## 9. 결정 필요

- 없음 (11-30 사용자 결정: 보상 순간 4곳 = 퀴즈 점수·만점/학습함 축하·복습 체크/오늘 복습 끝·챌린지 달성, 색종이는 직접 구현(새 의존성 없음), BE는 바꾸지 않음)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/U-1c-quiz-review-reward`
- [x] Flyway 마이그레이션 (없음)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] FE 구현 (green)
- [x] CODEOWNERS 줄 추가
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크)
- [x] reviewer 지적 사항 반영 (권장 3건, Codex P2 3건)
- [x] 산출물 반영 (화면 설계서 SC-08·SC-11에 보상 연출 한 줄)
- [x] PR CI 초록 (A 파일 변경 @whans1996 멘션)
- [x] 상태 DONE (PR #277)
