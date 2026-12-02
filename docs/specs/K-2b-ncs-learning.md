# K-2b NCS 능력단위 기준 학습 (학습 현황·팀 약점·복습 담기)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #330) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | K-2b (로드맵 K-2를 12-02에 K-2a·K-2b로 나눔) |
| 우선순위 | T1 (로드맵 K-2b, 12/08 중간 점검에서 T0 80% 미만이면 NT-2·W-1 다음으로 T2로 내림) |
| 영역 오너 | A 김동환. 복습 계획 화면에서 K-2a의 `components/concept/NcsUnitPicker.vue`(B 김준섭 파일)를 **고치지 않고 가져다 쓴다**. 고쳐야 하면 PR에서 @JoonseobKim 멘션 |
| 관련 필수 요구사항 | ⑦ 콘텐츠 데이터 관리(바탕 데이터의 파생 데이터) · ⑪ 학습 기록 · 명세서 1.2 2) 사용 데이터 |
| 의존 spec | K-2a (`ncs_units`·`concept_ncs_units`·`/api/ncs-units`·카드 목록 `?ncsUnit=`·`LEVEL_FIRST` 정렬), L-1c ("학습함"·"읽음" 정의, `LearningQueryService`, 대시보드 학습 현황), L-1b (오답 노트), T-1a (팀 프로젝트 이해도), F-15 (복습 계획 추가 규칙) |
| 관련 이슈 | 없음 |
| 승인 | 김동환 2026-12-02 |

## 1. 목적

K-2a로 NCS 능력단위(공공데이터)가 바탕 데이터가 되었고 개념 카드는 그 능력단위에 연결된 파생 학습 콘텐츠가 되었다. 하지만 지금은 카드 목록에서 능력단위로 거르는 것까지만 된다. 학습 기록(학습함·오답)·팀 이해도·복습 계획은 아직 카드 단위로만 보인다.

K-2b는 사용자의 파생 데이터를 **능력단위 기준으로 다시 묶어** 보여 준다. 대시보드에서 "어느 직무 능력을 얼마나 익혔나"를, 팀 프로젝트 화면에서 "팀이 어느 능력단위를 약하게 알고 있나"를 본다. 복습 계획에서는 능력단위를 하나 골라 아직 학습하지 않은 카드를 한 번에 담는다. 냠냠코치에 비유하면 식약처 음식 DB(바탕) → 식단 기록(파생) → **영양소별 섭취 현황** 단계에 해당한다.

12-02 사용자 선택 (AskUserQuestion): ① 대시보드 절, 진척 = 학습함 ÷ 연결 카드 ② T-1a 팀 프로젝트 화면에 능력단위 막대 추가 (레이어는 그대로) ③ 능력단위를 고르면 서버가 최대 5장을 골라 담는다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_...()`
>
> **정의** (회원 U, 능력단위 N)
> - **연결 카드** K(N): N에 연결된(`concept_ncs_units`) **PUBLISHED** 카드.
> - **학습함·읽음·퀴즈 필요**: L-1c 2절 정의 그대로 (`LearningQueryService`·`LearningMapper`의 `conceptStates` SQL을 다시 쓴다. 새 정의를 만들지 않는다).
> - **오답 노트 문항 수**: L-1b 오답 노트(`GET /api/users/me/wrong-notes`)에 있는 문항 중 개념이 K(N)에 속한 것의 수.
> - **만난 능력단위**: K(N) 중 퀴즈 필요·학습함·읽음인 카드가 하나라도 있는 N.
> - **진척** `progress` = round(학습함 카드 수 × 100 ÷ |K(N)|), 정수 0~100.

### 내 학습 현황 능력단위별 (BE `learning`)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 능력단위 N1(연결 카드 4장: a·b·c·d), N2(연결 카드 2장: c·e), N3(연결 카드 3장, 하나도 안 만남)이 있고, U는 a를 학습함, c를 읽음(퀴즈 필요인데 체크만), d는 퀴즈 필요이고 d의 문항 2개가 오답 노트에 있을 때. DRAFT 카드 x도 N1에 연결되어 있고 U가 x를 학습함일 때 | `GET /api/users/me/ncs-progress` | 200. 목록에 N1·N2만 있다(N3은 만나지 않음). N1 = `{conceptCount:4, learnedCount:1, readCount:1, wrongNoteCount:2, progress:25}` (x는 DRAFT라 어느 수에도 들지 않는다), N2 = `{conceptCount:2, learnedCount:0, readCount:1, wrongNoteCount:0, progress:0}`. 카드 하나가 여러 능력단위에 연결되면(c) 각 능력단위에서 센다 |
| AC2 | AC1 상태에서 | 같은 요청의 순서·경계 | 정렬은 `progress` 오름차순, 같으면 `wrongNoteCount` 내림차순, 같으면 `code` 오름차순이다 (AC1이면 N2, N1 순). 만난 능력단위가 없으면 `[]`. 다른 회원의 학습 기록은 섞이지 않는다. 비로그인은 401 `AUTH_401` |

### 팀 약점 능력단위 (BE `team`, T-1a 응답 확장)

| ID | Given | When | Then |
|---|---|---|---|
| AC3 | T-1a AC7 상태에서(U는 q1·q3·q4를 맞힘, V는 q5를 틀림). 개념 연결이 q1·q2 → 개념 C1(N_server·N_iface 두 능력단위에 연결), q3 → C2(N_ui), q4 개념 없음, q5 → C1일 때 | 멤버가 `GET /api/teams/{T}/projects/{P}` | 응답에 `ncsUnits`가 추가된다. 푼 멤버들의 기준 분석 문항을 **문항 → 개념 → 그 개념에 연결된 능력단위**로 묶어 정오를 더한다: `N_server {correct:1, total:3, correctRate:33}`(U q1 ○·q2 ×, V q5 ×), `N_iface {1, 3, 33}`, `N_ui {1, 1, 100}`. 개념이 없거나 연결된 능력단위가 없는 문항(q4)은 어디에도 넣지 않는다. 개념의 카드 상태(DRAFT·PUBLISHED)는 보지 않는다 (AI 초안 카드도 K-2a AC3로 기본 연결이 있다). HIDDEN 카드의 개념은 넣지 않는다. 항목은 `{code, name, subClass, correct, total, correctRate}`이다 |
| AC4 | AC3에서 | 순서·경계 | `ncsUnits` 정렬은 `correctRate` 오름차순, 같으면 `total` 내림차순, 같으면 `code` 오름차순이다 (AC3이면 33%가 같고 total도 같은 N_server `2001020211_23v6`·N_iface `2001020212_23v6`가 code 순, 그다음 N_ui). 아무도 풀지 않았으면 `[]`. 기준 분석·풀이·팀원 범위는 T-1a AC8 규칙 그대로다 (다른 사람의 풀이, 떠난 회원, 삭제·미완료 분석은 세지 않는다). 기존 필드(`modules`·`members`·`me`)는 바뀌지 않는다 |

### 복습 계획에 능력단위 담기 (BE `reviewplan`)

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | 회원 U(수준 JUNIOR)와 능력단위 N(연결 PUBLISHED 카드 9장: JUNIOR 4장·BEGINNER 3장·SENIOR 2장)이 있고, U는 JUNIOR 카드 하나를 학습함이고, BEGINNER 카드 하나에 다른 날짜의 TODO가 있을 때 | `POST /api/review-plans/ncs-units/{code}` `{"planDate":"2026-12-05"}` | 200. 학습함이 아니고 TODO가 없고 그 날짜에 계획이 없는 카드 중 **K-2a `LEVEL_FIRST` 순서**(내 수준 난이도 먼저, 그 안은 POPULAR 순, 같으면 id)로 **최대 5장**을 그 날짜의 TODO(`reason = NCS`)로 넣는다: JUNIOR 3장 + 나머지 순서의 2장. 응답은 `{added:[ReviewPlanItem…], skippedLearned:1, skippedPlanned:1, remaining:2}`이다 (`remaining` = 담을 수 있었지만 5장 상한으로 남은 카드 수). `planDate`를 생략하면 내일이다. 같은 요청을 다시 보내면 남은 2장이 담긴다 |
| AC6 | 경계 | 같은 요청 | 연결 카드가 모두 학습함이거나 계획이 있으면 200 `{added:[], skippedLearned:n, skippedPlanned:m, remaining:0}`이고 아무것도 저장하지 않는다. 그 날짜에 DONE 계획이 있는 카드는 `skippedPlanned`로 센다. 판정은 **학습함이 계획 있음보다 먼저**다 (퀴즈 필요가 아닌 카드는 DONE 계획이 있으면 L-1c 정의로 학습함이라 `skippedLearned`, 퀴즈 필요인데 체크만 한 "읽음" 카드가 `skippedPlanned`). DRAFT·HIDDEN 카드는 후보에도 건너뜀 수에도 들지 않는다. 카드를 한 장씩 넣는 규칙은 F-15 AC5와 같다 (그 카드의 TODO는 날짜와 상관없이 하나) |
| AC7 | 잘못된 요청 | 같은 API | 없는 능력단위 코드 → 404 `NCS_404`. 탈퇴한 회원의 남은 토큰 → 401 `AUTH_401` (PR 리뷰 반영). `planDate`가 오늘 이전이거나 오늘+365일보다 뒤 → 400 `COMMON_400`(`details.planDate`). 비로그인 → 401 `AUTH_401`. 에러 때는 아무것도 저장하지 않는다 |
| AC8 | 같은 회원이 같은 능력단위 담기를 **같은 날짜로** 두 탭에서 동시에 보낼 때 (다른 날짜끼리·다른 경로와 엇갈리는 경우는 복습 계획 공통 약점이라 #329) | 두 요청이 함께 처리되면 | 어느 카드도 TODO가 두 개가 되지 않는다. 두 응답의 `added`를 합쳐도 같은 카드가 두 번 나오지 않는다. 개념 id 순서로 잠가 교착이 없다 (`ReviewPlanService`의 기존 잠금 순서를 따른다) |
| AC9 | `reason = NCS`인 계획이 있을 때 | `GET /api/review-plans`, 복습 챌린지 집계, 퀴즈 정답 자동 완료(L-1c AC3) | 다른 사유와 똑같이 다룬다 (목록 항목 `reason: "NCS"`, 체크·삭제·퀴즈로 완료 모두 동작) |

### FE

| ID | Given | When | Then |
|---|---|---|---|
| AC10 | 로그인한 회원이 SC-04 대시보드를 열 때 | "능력단위별 이해도" 절이 그려지면 | 만난 능력단위를 응답 순서(진척 낮은 순)로 5개 보여 준다. 행마다 능력단위 이름·세분류, 진척 막대(너비 = `progress`%)와 "{learnedCount}/{conceptCount}장 학습", 오답 노트 문항이 있으면 "오답 {n}" 배지. 행을 누르면 `/concepts?ncsUnit={code}`로 간다. 6개 이상이면 "전체 보기 ({n}개)"로 나머지를 펼친다. 비어 있으면 "아직 학습한 능력단위가 없어요. 분석 퀴즈를 풀거나 복습을 하면 여기에 보여요." 로딩·실패("다시 시도")가 있고 학습 현황 절과 따로 요청한다. 조회는 `useLatestRequest`를 쓴다 |
| AC11 | 팀 멤버가 SC-29 팀 프로젝트 화면을 열 때 | `ncsUnits`가 있으면 | 레이어별 이해도 아래에 "능력단위별 이해도" 막대(이름·세분류, "{total}문항", 정답률)가 응답 순서로 보이고, 첫 항목(가장 낮은 것)에 "가장 약한 능력단위" 칩이 붙는다. 항목마다 "카드 보기"(→ `/concepts?ncsUnit={code}`)가 있다. `[]`이면 이 절을 그리지 않는다 (레이어 절의 빈 상태 문구가 이미 있다) |
| AC12 | SC-11 복습 계획 화면에서 | "능력단위로 담기"를 열면 | K-2a `NcsUnitPicker`(세분류 탭 + 능력단위 칩)로 능력단위를 고르고 날짜(기본 내일, 오늘~1년)를 정해 "최대 5장 담기"를 누른다. 누르는 동안 버튼이 비활성이고, 결과로 "{added}장을 담았어요" + 건너뜀이 있으면 "학습함 {n}장·이미 계획 {m}장은 건너뛰었어요", `remaining > 0`이면 "남은 카드 {r}장 · 다시 누르면 이어서 담아요"가 보인다. `added`가 0이면 "새로 담을 카드가 없어요". 담은 뒤 목록을 다시 불러온다. 에러는 서버 `message`(400·404)를 보여 준다 |
| AC13 | 복습 계획 항목의 사유가 `NCS`일 때 | SC-11 복습 계획 목록에서 | 사유 배지가 "능력단위"다 (대시보드 오늘 복습은 어떤 사유도 배지를 그리지 않아 범위에서 뺌, 12-02 PR 리뷰) |

## 3. API 계약

> Swagger Tag: 학습 현황은 `회원`(기존 `learning-summary`와 같음), 팀 프로젝트는 `팀`, 담기는 `복습 계획` (`docs/conventions.md` 8절).

### `GET /api/users/me/ncs-progress` (새)

- 권한: 회원
- 응답 `200`

```json
[
  {
    "code": "2001020225_23v6",
    "name": "화면 구현",
    "level": 3,
    "subClass": "응용SW엔지니어링",
    "conceptCount": 24,
    "learnedCount": 2,
    "readCount": 1,
    "wrongNoteCount": 3,
    "progress": 8
  },
  {
    "code": "2001020211_23v6",
    "name": "서버프로그램 구현",
    "level": 5,
    "subClass": "응용SW엔지니어링",
    "conceptCount": 38,
    "learnedCount": 6,
    "readCount": 0,
    "wrongNoteCount": 0,
    "progress": 16
  }
]
```

- 에러: 401 `AUTH_401`

### `GET /api/teams/{id}/projects/{projectId}` (변경)

- 응답 필드 추가 (기존 필드는 그대로)

```json
{
  "ncsUnits": [
    { "code": "2001020212_23v6", "name": "인터페이스 구현", "subClass": "응용SW엔지니어링", "correct": 1, "total": 3, "correctRate": 33 },
    { "code": "2001020225_23v6", "name": "화면 구현", "subClass": "응용SW엔지니어링", "correct": 1, "total": 1, "correctRate": 100 }
  ]
}
```

- `correctRate`는 T-1a `modules`와 같은 반올림 정수다. `total`이 0인 항목은 넣지 않는다.

### `POST /api/review-plans/ncs-units/{code}` (새)

- 권한: 회원
- 요청

```json
{ "planDate": "2026-12-05" }
```

`planDate`는 선택(생략하면 내일). 본문 자체를 생략해도 된다.

- 응답 `200` (`added`의 항목은 `GET /api/review-plans`의 항목과 같은 `ReviewPlanItemResponse`)

```json
{
  "added": [
    {
      "id": 101,
      "planDate": "2026-12-05",
      "status": "TODO",
      "reason": "NCS",
      "doneAt": null,
      "doneVia": null,
      "quizRequired": false,
      "concept": { "id": 12, "name": "v-model 양방향 바인딩", "category": "vue", "difficulty": "JUNIOR" }
    }
  ],
  "skippedLearned": 1,
  "skippedPlanned": 1,
  "remaining": 2
}
```

(`concept`는 기존 `ConceptSummaryResponse` 전체 필드. 위는 줄임)

- 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | `planDate` 범위 밖 (`details.planDate`) |
| 401 | AUTH_401 | 비로그인 |
| 404 | NCS_404 | 없는 능력단위 코드 |

## 4. DB 변경

- Flyway: `V26__review_plan_reason_ncs.sql` (12-02 기준 develop 최신 V25. 구현 시작 때 `node scripts/next-migration.mjs`로 다시 확인)

```sql
ALTER TABLE review_plans MODIFY COLUMN reason ENUM('WRONG','WISH','MANUAL','INTERVIEW','NCS') NOT NULL;
```

- `ReviewPlanReason`에 `NCS` 추가.
- 새 테이블 없음. 사용 테이블: `ncs_units`, `concept_ncs_units`, `concepts`, `review_plans`, 퀴즈·풀이 테이블(L-1c `conceptStates`), T-1a 기준 분석 문항.
- 산출물: `docs/산출물/03-ERD.md` `review_plans.reason` 허용값, `Schema.sql`은 `/progress`·제출 전 `export-schema.mjs`가 맞춘다.

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-04 `/dashboard`(`DashboardView.vue`), SC-29 `/teams/:id/projects/:projectId`, SC-11 `/review-plans`(`ReviewPlanView.vue`) |
| 컴포넌트 | `components/dashboard/NcsProgressPanel.vue`(새), `components/team/NcsUnderstandingBars.vue`(새), `components/reviewplan/NcsPlanAdder.vue`(새, K-2a `NcsUnitPicker` 재사용), `ReviewPlanItem.vue` 사유 배지 |
| store | 없음 |
| API 함수 | `src/api/learning.js` `fetchNcsProgress()`, `src/api/reviewPlans.js` `addNcsUnitPlans(code, { planDate })` (JSDoc `reason`에 `'NCS'` 추가), 팀 프로젝트 응답 JSDoc에 `ncsUnits` |
| 상태별 UI | AC10~AC12의 로딩·빈 상태·실패·진행 중. 새 화면 코드는 Tailwind·다크 확인 (F-29a 기준) |

## 6. LLM

없음. AI 호출·프롬프트·fixture는 바뀌지 않는다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `quiz/NcsProgressApiTest#AC1_…`·`AC2_…` (L-1c 픽스처 재사용: 학습함·읽음·오답, DRAFT 제외, 다중 연결, 정렬, 401) | MockMvc 통합 |
| AC3·AC4 | `team/TeamProjectApiTest#K2b_AC3_…`·`K2b_AC4_…`, `TeamProjectUnderstandingCalculatorTest`에 능력단위 합산 단위 테스트 | MockMvc 통합 + 단위 |
| AC5~AC7 | `reviewplan/ReviewPlanNcsApiTest#AC5_…`~`AC7_…` (고정 Clock, LEVEL_FIRST 순서, 건너뜀 수, 다시 보내면 남은 카드, 에러 때 행 수 그대로) | MockMvc 통합 |
| AC8 | `ReviewPlanConcurrencyTest#K2b_AC8_…` (스레드 2개로 같은 날짜 요청, 잠금 대기 확인, TODO 중복 없음) | 통합 |
| AC9 | `ReviewPlanNcsApiTest#AC5_…`(목록 `reason: NCS`)·`#AC9_…`(체크·되돌림·삭제), `QuizAttemptReviewTest#K2b_AC9_…`(정답으로 퀴즈 완료) | MockMvc 통합 |
| AC10 | `NcsProgressPanel.spec.js`, `DashboardView.spec.js`(배치), `latestRequestAdoption.spec.js` 등록 | Vitest |
| AC11 | `TeamProjectView.spec.js` K-2b AC11 (막대·칩·링크·빈 배열이면 없음) | Vitest |
| AC12·AC13 | `NcsPlanAdder.spec.js`, `ReviewPlanView.spec.js` K-2b(열 때 마운트·다시 불러오기), `ReviewPlanItem.spec.js`(배지) | Vitest |
| 계약 | contract-checker: spec ↔ `openapi.json` ↔ `src/api` | 정적 |
| 화면 | ui-verifier: SC-04·SC-11·SC-29 데스크톱·모바일·다크 | 화면 점검 |

## 8. 범위 밖

- F-20b 공유 분석 이해도(SC-24)의 능력단위 막대 (12-02 선택: T-1a만)
- 팀 프로젝트 멤버별 표의 능력단위 열, 내 담당·안 만든 부분의 능력단위 분해
- 담을 카드를 사람이 하나씩 고르기·상한 바꾸기 (12-02 선택: 서버가 최대 5장)
- 추천(F-16)·퀴즈 생성에 능력단위 신호 넣기
- 능력단위별 학습 현황 전용 화면 (대시보드 절만)
- NCS 능력단위요소·수행준거 (K-2a 범위 밖과 같음)

## 9. 문서·산출물 (같은 PR)

- `docs/산출물/06-화면설계서.md` SC-04(능력단위별 이해도 절)·SC-11(능력단위로 담기, 사유 배지 "능력단위")·SC-29(능력단위별 이해도 막대)
- `docs/산출물/01-요구사항정의서.md` K-2b 행, `03-ERD.md` reason 허용값, `09-데이터셋.md` DS-10 사용 기능(이미 K-2b 적힘, 실제 화면 이름으로 고침)
- `docs/api/openapi.json` (테스트가 생성)

## 10. 결정 필요

- 없음 (12-02 사용자 선택: 대시보드 절·학습함 ÷ 연결 카드, T-1a에 능력단위 막대 추가, 서버가 최대 5장 담기)

## 11. 구현 체크리스트

- [x] 브랜치 `feature/K-2b-ncs-learning`
- [x] Flyway `V26__review_plan_reason_ncs.sql` + `ReviewPlanReason.NCS`
- [x] AC별 실패 테스트 작성 (red 확인. BE AC1~AC7·AC9 12-02, AC8 동시성·계산기 단위는 구현 뒤 추가)
- [x] BE 구현 (green, 12-02): `LearningMapper` 능력단위 집계, `TeamProjectUnderstandingCalculator` 능력단위 합산, `ReviewPlanService.addNcsUnit`
- [x] FE 구현 (green, 12-02. 테스트를 구현과 함께 씀)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과 (12-02 불일치 0)
- [x] ui-verifier 통과 (12-02 SC-04·SC-11 데스크톱·모바일·다크 문제 0. SC-29 능력단위 막대는 로컬에 팀 분석 데이터가 없어 Vitest로만)
- [x] reviewer 지적 사항 반영 (12-02: 반드시 수정 0, 권장 7 중 6 반영·1건 #329)
- [x] 9절 문서·산출물 반영 (06 SC-04·11·29, 03 V26, 01 K-2b 행, 09 DS-10 사용 기능)
- [x] PR CI 초록
- [x] 상태 DONE (PR #330, 12/02. Codex ✅ 6285ee7)
