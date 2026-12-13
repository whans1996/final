# F-28a AI 하루 한도·남은 횟수·분석 단계별 진행 표시

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #346) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | F-28a (로드맵 F-28을 12-03에 F-28a·F-28b로 나눔) |
| 우선순위 | T1 |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | ⑬ (AI 기능의 비용·사용량 관리, NF-07 사용량 기록 위에 회원별 한도) |
| 의존 spec | F-05a 분석 요청·하루 한도 (DONE, `ANALYSIS_429`), L-1a 실패 분석 재실행 (DONE, 한도 1회), I-1b 면접 답 피드백 (DONE, `interview_answers.user_id·created_at`), F-26a 인덱스·선별 (DONE, `analyses.indexed_files·dropped_files`), F-06 개요·파일 설명 (DONE, 진행률) |
| 관련 이슈 | #113 (분석 단계별 진행 표시·부분 결과. 11-27 닫고 F-28 행에 흡수, 이 spec이 처리) |
| 승인 | 김동환 2026-12-03 |

## 1. 목적

AI 기능은 팀 GMS 크레딧(키당 총량)을 쓰므로 회원마다 하루 횟수를 나눠 둔다. 지금은 분석 5회만 막고 남은 횟수를 알려 주지 않아서, 사용자는 요청을 보낸 뒤 429를 받고서야 한도를 안다. 면접 답 피드백(I-1b)은 아예 제한이 없다.
이 spec은 (1) 기능별 하루 한도를 한 서비스로 모아 면접 답 피드백 10회를 더하고, (2) 남은 횟수를 요청 화면·면접 답 입력·대시보드에 보이며, (3) 시연 계정은 설정으로 한도를 늘린다.
또 분석은 수십 초 걸리는데 진행 화면에는 상태 배지와 "n%"뿐이다(#113). (4) 단계별 진행(받기 → 거르기 → 고르기 → 개요 → 파일 설명 n/m → 개념 → 퀴즈)과 (5) 개요가 저장되면 끝나기 전에 개요를 먼저 보여 주고, (6) 완료 화면에 커버리지 수치(인덱스 m개 중 선별·설명 수, 상한으로 제외한 수)를 보인다.
선별 밖 파일 목록과 요청 시 설명은 F-28b(12/04~12/05, 12-03 당김)가 한다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_오늘_사용량을_기능별로_돌려준다()`
> "오늘"은 `Clock`(Asia/Seoul) 기준 오늘 0시부터다. 한도 값은 3.1절 설정값이고 아래 예시는 기본값(분석 5·면접 피드백 10)이다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 오늘 내 분석이 DONE 1·EXPLAINING 1·FAILED 1·soft delete된 DONE 1, 어제 DONE 3이고, 오늘 내 면접 답이 DONE 2·FAILED 1·PENDING 1, 어제 DONE 5일 때 | `GET /api/users/me/ai-usage` | 200, `date` 오늘(`2026-12-04`), `resetsAt` 내일 0시(+09:00), `items`가 순서대로 `ANALYSIS`(limit 5, used 3, remaining 2)·`INTERVIEW_FEEDBACK`(limit 10, used 3, remaining 7). FAILED는 세지 않고 soft delete는 센다(F-05a 규칙과 같다). `WRONG_EXPLANATION`은 항목에 없다. 토큰이 없으면 401 `AUTH_401`. LLM을 부르지 않는다 |
| AC2 | 설정 `ai-limits.exempt-emails`에 `Demo@VibeNote.dev`가 있고 회원 이메일이 `demo@vibenote.dev`일 때 / 목록에 없는 회원 | 사용량을 조회하고 분석·면접 피드백을 요청하면 | 두 종류 모두 limit = `ai-limits.exempt-limit`(기본 100), 6번째 분석 요청도 202. 100회를 넘으면 `ANALYSIS_429` 메시지의 횟수가 100이다(대소문자·앞뒤 공백 무시) / 기본 한도 그대로 |
| AC3 | 오늘 FAILED가 아닌 내 면접 답이 10개일 때 / 9개 + FAILED 3개일 때 / 10개가 모두 어제 23:59:59 것일 때 | `POST /api/interview-questions/{id}/answers` | 429 `INTERVIEW_002` "오늘 면접 답 피드백 횟수(10회)를 모두 썼습니다. 내일 다시 받을 수 있어요." 답 행을 만들지 않고 LLM을 부르지 않는다 / 202 / 202. 한도 검사는 형식 검증(400)·질문 없음(404)보다 뒤, 면접·질문 상태 검사(409 `INTERVIEW_001`)보다 뒤에 한다 (막힌 이유를 먼저 알린다) |
| AC4 | 내 답이 FAILED이고 오늘 FAILED가 아닌 답이 10개일 때 / 9개일 때 | `POST /api/interview-answers/{id}/retry` | 429 `INTERVIEW_002`, 그 답은 FAILED 그대로 / 202 (다시 시도는 FAILED → PENDING이라 1회로 센다). 세는 기준은 요청 시각 `requested_at`(보냄·다시 시도 때 지금 시각, V29)이라 **어제 실패한 답을 오늘 다시 시도해도 오늘 사용량에 들어간다** (PR 리뷰 반영, 12-03 사용자 선택) |
| AC5 | 오늘 FAILED가 아닌 답이 9개이고 같은 회원이 서로 다른 분석의 질문 두 개에 동시에 답을 보낼 때 | 두 요청이 겹치면 | 회원 행을 `SELECT … FOR UPDATE`(`UserService.lockActiveMember`)로 먼저 잠근 뒤 분석 행을 잠가 차례로 처리한다. 하나만 202, 다른 하나는 429 `INTERVIEW_002`, 피드백 LLM 호출은 1회. 잠금 순서는 분석 요청·재실행과 같은 회원 → 분석이다 |
| AC6 | 오늘 FAILED가 아닌 분석이 5개일 때 | `POST /api/analyses` / `POST /api/analyses/{id}/rerun` | 지금처럼 429 `ANALYSIS_429`(메시지 횟수는 그 회원의 한도). 분석 한도는 `AiUsageService`를 거치지만 세는 규칙·설정 키(`analysis.daily-limit`)·응답은 바뀌지 않는다 (F-05a·L-1a 기존 테스트 그대로 통과). 설정 `ai-limits.wrong-explanation`(기본 20)은 읽어 두기만 하고 F-31이 쓴다 (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절) |
| AC7 | 선별 30개 중 6개를 설명했고 개요를 저장한 EXPLAINING 분석 / SELECTING 전(FILTERING) 분석 / F-26a 이전 분석(`indexed_files` NULL) | `GET /api/analyses/{id}/status` / `GET /api/analyses/{id}` | 상태 응답에 `overviewReady: true`, `selectedFileCount: 30`, `explainedFileCount: 6` / `false`, `0`, `0`. 상세 응답에 `indexedFileCount`·`droppedFileCount`(예: 120·15) / 둘 다 null. 개수 정의는 상세의 `fileCount`·`explainedFileCount`와 같다(선별 파일, summary가 있는 선별 파일). 권한·에러는 기존 엔드포인트 그대로 |
| AC8 | (FE 유틸 `analysisSteps`) 상태·진행률·개수가 주어질 때 | 단계 목록을 만들면 | 7단계 `받기·거르기·고르기·개요·파일 설명·개념·퀴즈`마다 `done`·`current`·`pending`·`failed`. EXPLAINING이면 `overviewReady`가 false일 때 개요가 current, true일 때 파일 설명이 current이고 라벨에 `6/30`. DONE이면 모두 done. FAILED면 진행률로 멈춘 단계를 찾아(5.3절 표) 그 단계가 failed, 앞은 done, 뒤는 pending. 알 수 없는 상태는 모두 pending (순수 함수) |
| AC9 | (FE SC-07) 주인의 분석이 진행 중일 때 | 분석 결과 화면을 보면 | 기존 배지·진행률 아래에 AC8 단계 목록이 가로(375px에서는 세로)로 보인다. `overviewReady`가 false → true로 바뀐 폴링에서 상세를 **한 번** 다시 불러 **"개요 미리 보기"**(개요 탭의 요약·레이어 구조만, "분석이 끝나면 파일·흐름·개념·퀴즈가 열려요" 안내)를 보인다. 결과 탭은 지금처럼 DONE에서만 보이고, DONE·FAILED가 되면 폴링이 멈춘다(기존). 375px에서 가로 스크롤이 없다 |
| AC10 | (FE SC-07) DONE 분석의 `indexedFileCount` 120, `fileCount` 30, `explainedFileCount` 28, `droppedFileCount` 15일 때 / `droppedFileCount` 0 / `indexedFileCount` null | 결과 화면 머리를 보면 | "인덱스 120개 중 30개 선별 · 28개 설명" + "상한을 넘어 15개 파일은 제외했어요" / 제외 문구 없음 / 지금 문구("설명한 파일 28/30개") |
| AC11 | (FE SC-05·SC-07) 오늘 남은 분석이 2회 / 0회일 때 | 분석 요청 화면, FAILED 분석의 "다시 분석"(L-1a)을 보면 | 제출 버튼 근처에 "오늘 남은 분석 2/5회 · 자정에 다시 채워져요" / "오늘 분석 횟수를 모두 썼어요. 내일 다시 요청할 수 있어요." + 제출·다시 분석 버튼 비활성. 요청이 202·429면 사용량을 다시 불러온다(429는 서버 `message`도 보인다). 사용량 조회가 실패하면 남은 횟수 줄만 숨기고 버튼은 막지 않는다(서버가 최종 판정) |
| AC12 | (FE SC-07 면접 준비 탭) 오늘 남은 피드백이 7회 / 0회일 때 | 질문 카드의 "내 답 쓰기"를 보면 | "AI 피드백 받기" 옆에 "오늘 남은 피드백 7/10회" / "오늘 피드백 횟수를 모두 썼어요. 내일 다시 받을 수 있어요." + "AI 피드백 받기"·"다시 시도" 비활성(입력란은 쓸 수 있다). 질문 카드 여러 개가 같은 store 값을 쓰고, 답을 보내 202·429를 받으면 한 번 다시 불러온다 |
| AC13 | (FE SC-04) 대시보드를 열면 | 사용량을 불러오면 | **"오늘 AI 사용량"** 패널: 종류마다 이름(분석·면접 피드백)·`used/limit` 막대·"n회 남음", 맨 아래 "자정(한국 시간)에 다시 채워져요". 로딩, 에러("불러오지 못했어요" + "다시 시도")가 있다. 라이트·다크, 375px에서 가로 스크롤이 없다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다 (contract-checker, CI가 검사). Swagger Tag: `분석`.

### 3.1 설정 (`application.yml`)

```yaml
analysis:
  daily-limit: 5                 # 기존 그대로 (분석 한도)
ai-limits:
  interview-feedback: 10         # 면접 답 피드백 하루 한도 (FAILED 제외)
  wrong-explanation: 20          # 오답 해설 하루 한도 (F-31이 쓴다, 이 spec은 읽기만) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절. UC-1 B6에서 이 값을 지웠다)
  exempt-emails: ${AI_LIMITS_EXEMPT_EMAILS:}   # 쉼표 구분. 시연 계정 (기획서 7.6절)
  exempt-limit: 100              # exempt 회원의 종류별 하루 한도
```

`.env.example`에 `AI_LIMITS_EXEMPT_EMAILS=`(빈 값)를 더한다. 실제 시연 계정 이메일은 O-1 배포 때 `~/.vibenote/.env`에 넣는다.

> 12-05 WP-2(`docs/specs/WP-2-deploy-base.md` AC16, R17)에서 바뀜: 이메일 면제(`ai-limits.exempt-emails`)를 지우고 회원 ID 면제 `ai-limits.exempt-user-ids`(`AI_LIMITS_EXEMPT_USER_IDS`)로 바꿨다. 옛 키는 prod 가드가 거부한다.

### 3.2 `GET /api/users/me/ai-usage`

- 권한: 로그인 필요
- 응답 `200`

```json
{
  "date": "2026-12-04",
  "resetsAt": "2026-12-05T00:00:00+09:00",
  "items": [
    { "kind": "ANALYSIS", "limit": 5, "used": 3, "remaining": 2 },
    { "kind": "INTERVIEW_FEEDBACK", "limit": 10, "used": 3, "remaining": 7 }
  ]
}
```

- `kind`: `ANALYSIS` | `INTERVIEW_FEEDBACK` (F-31 머지 뒤 `WRONG_EXPLANATION`이 더해진다). 화면 이름은 FE가 붙인다. (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절. UC-1 B6에서 이 값을 지웠다)
- `remaining = max(0, limit - used)` (설정을 낮춰 used가 limit을 넘어도 음수가 되지 않는다).
- 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 401 | AUTH_401 | 토큰 없음·만료·탈퇴 회원 |

### 3.3 `POST /api/interview-questions/{id}/answers`, `POST /api/interview-answers/{id}/retry` (I-1b, 에러 추가)

| 상태 | 코드 | 언제 |
|---|---|---|
| 429 | INTERVIEW_002 | 오늘 면접 답 피드백 횟수 소진 (AC3·AC4). 메시지 "오늘 면접 답 피드백 횟수({limit}회)를 모두 썼습니다. 내일 다시 받을 수 있어요." |

`docs/conventions.md` 3절 `INTERVIEW` 행에 `INTERVIEW_002`를 더한다.

### 3.4 `GET /api/analyses/{id}/status` (응답 필드 추가)

```json
{
  "analysisId": 42,
  "status": "EXPLAINING",
  "progress": 51,
  "errorCode": null,
  "errorMessage": null,
  "sourceUrl": "https://github.com/octo/todo-app",
  "updatedAt": "2026-12-04T14:20:01+09:00",
  "quizStatus": null,
  "overviewReady": true,
  "selectedFileCount": 30,
  "explainedFileCount": 6
}
```

세 필드 모두 required. 2초 폴링이라 개수는 `analysis_files`의 `(analysis_id, selected)` 인덱스로 센다.

### 3.5 `GET /api/analyses/{id}` (응답 필드 추가)

```json
{ "indexedFileCount": 120, "droppedFileCount": 15 }
```

둘 다 nullable (F-26a 이전 분석은 null). 기존 `fileCount`·`explainedFileCount`는 그대로.

## 4. DB 변경

- Flyway: `V29__interview_answer_requested_at.sql` — `interview_answers.requested_at DATETIME NOT NULL`(피드백을 마지막으로 요청한 시각, 기존 행은 `created_at`으로 채움) + 인덱스 `idx_interview_answers_user_requested (user_id, requested_at)`. 처음 안은 마이그레이션 없음이었으나 PR 리뷰에서 전날 FAILED 답의 다시 시도가 한도 밖으로 새는 것을 찾아 추가 (12-03 사용자 선택)
- 사용 테이블: `analyses`(created_at·status·indexed_files·dropped_files·overview), `interview_answers`(user_id·requested_at·status), `analysis_files`(selected·summary), `users`(email, 잠금)

## 5. BE 구조

### 5.1 패키지 `com.vibenote.analysis.usage` (A 영역)

| 클래스 | 역할 |
|---|---|
| `AiLimitKind` | `ANALYSIS`, `INTERVIEW_FEEDBACK`, `WRONG_EXPLANATION`(12-13 UC-1 B6에서 지움, F-31을 하지 않음) (뒤에 더한 종류: `FILE_EXPLANATION`·`SELF_EXPLANATION`·`RECOMMENDATION`·`COVER_LETTER`·`QA`·`FLOW`(#458, 12-11)) |
| `AiLimitProperties` | `ai-limits.*` (record, `@DefaultValue`) |
| `AiUsageCounter` | 종류 하나의 사용 횟수를 그 기능의 도메인이 센다(다른 도메인 Mapper를 직접 부르지 않게). 구현: `analysis.usage.AnalysisUsageCounter`(`AnalysisMapper.countRequestedSince`), `interview.InterviewFeedbackUsageCounter`(`InterviewMapper.countFeedbackSince` — `requested_at` 기준, status ≠ FAILED). F-31은 오답 해설 카운터를 더한다 (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절) |
| `AiUsageService` | `limitFor(User, kind)`(exempt면 exempt-limit), `checkAvailable(User, kind)`(카운터로 오늘 사용량을 세어 소진이면 종류별 에러: ANALYSIS → `ANALYSIS_429`, INTERVIEW_FEEDBACK → `INTERVIEW_002`), `todayUsage(userId)`(카운터가 있는 종류만) |
| `AiUsageController` | `GET /api/users/me/ai-usage` |
| `AiUsageResponse` | 3.2절 |

- `AnalysisService.checkDailyLimit`은 `aiUsageService.checkAvailable(user, ANALYSIS)`로 바꾼다 (이미 `lockActiveMember`로 잠근 `User`를 넘긴다).
- `InterviewAnswerService.submit`·`retry`는 `lockActiveMember(userId)`를 **가장 먼저** 부른 뒤 기존 `lockAndCheck`(분석 잠금·409 판정), 그다음 `checkAvailable(user, INTERVIEW_FEEDBACK)`, 그다음 INSERT·UPDATE한다. 트랜잭션 격리(READ_COMMITTED)는 그대로.
- 면접 질문을 다시 만들면 답 행이 CASCADE로 지워져 덜 세지는데, 다시 만들기는 분석당 2회라 받아들인다(12-03 사용자 선택).

### 5.2 상태·상세

- `AnalysisMapper`에 상태용 조회(`findStatusCounts` 또는 `findViewable`에 서브쿼리 2개 + `overview IS NOT NULL`)를 더한다. 상세의 `indexed_files`·`dropped_files`는 기존 `findViewableDetail`에 칼럼을 더한다.

### 5.3 FAILED일 때 멈춘 단계 (FE `analysisSteps`)

| 진행률 | 단계 |
|---|---|
| < 15 | 받기 (FETCHING 5) |
| 15 ~ 24 | 거르기 (FILTERING 15) |
| 25 ~ 39 | 고르기 (SELECTING 25) |
| 40 ~ 44 | 개요 (EXPLAINING 40) |
| 45 ~ 69 | 파일 설명 (개요 저장 45, 묶음마다 ~69) |
| 70 ~ 84 | 개념 (EXTRACTING 70) |
| ≥ 85 | 퀴즈 (QUIZ 85) |

`AnalysisPipeline`의 진입 진행률(`:105-110`, 개요 뒤 45)과 맞춘다. 구현 때 상수가 다르면 이 표를 고친다.

## 6. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-04 `/dashboard`(`DashboardView.vue`), SC-05 `/analyses/new`(`AnalysisRequestView.vue`), SC-07 `/analyses/:id`(`AnalysisDetailView.vue`, 면접 준비 탭 `InterviewAnswerBox.vue`) |
| 컴포넌트 | 새 `components/usage/AiUsagePanel.vue`(대시보드), 새 `components/usage/AiRemainingNote.vue`(남은 횟수 한 줄, 요청·다시 분석·면접 답 공용), 새 `components/analysis/AnalysisProgressSteps.vue`(AC9), 개요 미리 보기는 `AnalysisOverviewTab.vue`의 요약·레이어 부분을 재사용 |
| store | 새 `stores/aiUsage.js` (`usage`, `loading`, `error`, `load()`, `refresh()`, `remaining(kind)`, `limit(kind)`). 화면 여러 곳이 같은 값을 쓴다 |
| API 함수 | 새 `src/api/aiUsage.js`의 `fetchAiUsage()`. 기존 `fetchAnalysisStatus`·`fetchAnalysis` 응답에 3.4·3.5절 필드 |
| 유틸 | 새 `utils/analysisSteps.js` (AC8, 순수 함수) |
| 상태별 UI | 2절 AC9~AC13. 디자인은 F-29 공통 토큰·컴포넌트(Tailwind), 라이트·다크 |

새 FE·BE 파일은 모두 A 영역 경로라 CODEOWNERS를 확인하고(`node scripts/owners.mjs`), `components/usage/`·`stores/aiUsage.js`·`api/aiUsage.js`가 기본 오너에 걸리면 A로 더한다.

## 7. LLM

없음 (새 호출이 없다. 기존 분석·면접 피드백 호출 앞에서 막기만 한다).

## 8. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1, AC2 | `interview/AiUsageLimitTest` (FAILED 제외·soft delete 포함·어제 제외·PENDING 포함, exempt 대소문자, 401, WRONG_EXPLANATION 없음. 답 행 fixture를 쓰려고 interview 패키지에 둔다) | MockMvc 통합 (Testcontainers MySQL) |
| AC2, AC6 | `analysis/AnalysisControllerTest#F28a_AC2_*` (exempt 6번째 202·100회 메시지) + 기존 AC4·`AnalysisRerunApiTest` | 통합 |
| AC3, AC4 | `interview/AiUsageLimitTest` (10개 429·행 없음·LLM 0회, FAILED 3개 202, 어제 23:59:59 경계, retry 429·FAILED 유지, 409가 429보다 먼저) | MockMvc 통합 |
| AC5 | `interview/AiUsageLimitTest#AC5_*` (두 스레드, 서로 다른 분석, 202 1개·429 1개, LLM 1회) | 통합 |
| AC7 | `analysis/AnalysisControllerTest#F28a_AC7_*` (상태 세 필드), `AnalysisResultApiTest#F28a_AC7_*` (상세 두 필드, NULL) | MockMvc 통합 |
| AC8 | `utils/__tests__/analysisSteps.spec.js` (각 상태, FAILED 진행률 경계 14/15·44/45·69/70·84/85, 알 수 없는 상태) | Vitest 단위 |
| AC9, AC10 | `views/__tests__/AnalysisDetailView.spec.js` (단계 목록, overviewReady 전환 시 상세 1회, 미리 보기, 커버리지 문구 3가지) | Vitest |
| AC11 | `views/__tests__/AnalysisRequestView.spec.js`, `AnalysisDetailView.spec.js` (남은 2·0, 202·429 뒤 refresh, 조회 실패 시 숨김·버튼 활성) | Vitest |
| AC12 | `components/interview/__tests__/InterviewAnswerBox.spec.js` (7·0, 비활성 두 버튼, 202·429 뒤 refresh) | Vitest |
| AC13 | `components/usage/__tests__/AiUsagePanel.spec.js` + `stores/__tests__/aiUsage.spec.js` | Vitest |
| AC9~AC13 화면 | ui-verifier (SC-04·SC-05·SC-07 진행 중·완료, 데스크톱·375px, 라이트·다크) | Playwright |

## 9. 범위 밖

- 선별 밖 파일 목록·요청 시 파일 설명(새 LLM 호출·새 한도 종류) → **F-28b** (12/04~12/05, 12-03 당김)
- 오답 해설 한도 적용·세기·표시 → F-31 (T2-1, 설정값만 이 spec이 둔다) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)
- 헤더(공통 `AppHeader`·`UserMenu`)에 사용량 표시, 관리자 LLM 사용량 화면(#112 X-05), GMS 크레딧 잔여 조회
- 퀴즈 다시 만들기(분석당 3회)·면접·소개 자료 다시 만들기(분석당 2회) 같은 분석당 제한을 하루 한도로 바꾸기
- 진행 중에 파일 설명·개념을 하나씩 보여 주기 (#113의 "부분 결과"는 개요 미리 보기와 파일 설명 n/m까지)
- 진행 상태를 새 칼럼에 저장하거나 폴링 주기 바꾸기 (응답 확장, 2초 유지)

## 10. 결정 필요

- 없음 (12-03 사용자 선택: F-28을 F-28a·F-28b로 나눔, 면접 피드백은 답 행 중 FAILED 제외로 셈, 시연 계정은 설정 이메일 목록, 오답 해설은 설정값만 두고 F-31에서 적용) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)

## 11. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/F-28a-ai-usage-progress`
- [x] Flyway 마이그레이션 (처음엔 없음, 리뷰 반영으로 V29 `requested_at`)
- [x] AC별 실패 테스트 작성 (red 확인, BE 9건)
- [x] BE 구현 (green, 관련 72개)
- [x] FE 구현 (green, 전체 1,703개. FE 테스트는 구현 뒤에 써서 red를 따로 보지 않았다)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신, conventions 3절 `INTERVIEW_002`, `.env.example`
- [x] contract-checker 통과 (2건 반영)
- [x] ui-verifier 통과 (머지 뒤 12-03 확인, 문제 0건. SC-04·05·07 1280·375px, 대시보드 다크. 진행 중 화면은 mock LLM이 빨라 상태 응답만 바꿔 재현. 스크린샷은 F-28b 브랜치 첫 커밋으로 06 화면설계서에)
- [x] reviewer 지적 사항 반영 (반드시 1·권장 5, V29 `requested_at`), Codex 4회(P1 1·P2 3 반영) COMPLETE `f299e71`
- [x] 산출물 반영 (화면 설계서 SC-04·SC-05·SC-07, 요구사항 정의서 F-28a·NF-07, 07은 `/progress`가 생성), CODEOWNERS(FE 새 파일 A)
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 전 마지막 커밋, 로드맵 F-28a 12/03~12/03 → F-28b 12/04~12/05로 당김)
