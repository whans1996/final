# WP-6 수준 설명

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #378·#381) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-6 (로드맵 트랙 `5 확장`, 12/05~12/05) |
| 우선순위 | 필수: F1·F3 (PR①) / 나중: F2·C5·I3·F4 (PR②). H3은 WP-8로 옮김 (12-04 사용자 결정, 1.2절) |
| 영역 오너 | A 김동환 (공통 파일 `SecurityConfig`(공개 GET 2개), `frontend/src/views/admin/`(관리자 화면)을 고치므로 PR에서 @JoonseobKim 멘션) |
| 관련 필수 요구사항 | AI 활용(수준별 설명), 관리자 기능(설명 신고 지표) |
| 의존 spec | F-06(개요)·F-07(흐름)·F-27b(levelGuide·학습 필드), F-28a·F-28b(하루 한도·요청 시 설명 실행기), WP-1(공개 GET·비밀 링크·선정 파일만), F-13(관리자) |
| 관련 이슈 | #359 (PR②에 `Closes #359`, PR①은 `Refs #359`). #379 (PR① #378 Codex P2 3건: 취소 수준 이어 만들기·설명 조회 실패 표시·자정 뒤 요청 가능 갱신, PR②에서 흡수해 `Closes #379`). #110(F-30 품질 신호)은 `Refs`만: "틀렸어요"만 여기서 하고 나머지는 T2 |
| 승인 | 김동환 2026-12-04 |

## 1. 목적

설명 수준은 분석을 요청할 때 하나로 정해지고 바꿀 수 없다. 입문으로 분석한 사람이 "이제 더 깊게"를 보거나, 같은 코드 줄이 수준마다 어떻게 다르게 설명되는지 비교할 방법이 없다 (시연 장면 3 "수준 전환으로 같은 줄 설명 비교"). 또 수준 기준표(F-27b levelGuide)가 개요·파일·흐름·퀴즈·소개 5단계에만 있고, 개념·면접·면접 피드백·추천 4단계는 단계마다 손으로 쓴 독자 설명을 쓴다 (F1). 설명이 틀렸을 때 알릴 곳(C5)도, 내 포트폴리오 설명을 내 말로 고칠 곳(I3)도 없다. EV-2에서 D 수준 구분이 98%→92%로 내려갔는데 서비스 안에서 수준이 맞는지 볼 지표(F4)가 없다.

정본 근거: 기획서 7.8절 결정 1·3·27·33, `docs/점검/2026-12-04-확장계획.md` 2부 전체 목록(C5·F1~F4·I3)·"UI 개편 > 화면별 인터랙션"(수준 탭·고치기·틀렸어요)·1.4절 시연 장면 3, 산출물 08 1.3절 EV-2 결과.

### 1.1 PR 나누기

spec은 하나, PR은 둘이다 (WP-1과 같은 방식). PR① 본문은 `Roadmap: WP-6 (일부)`, PR② 본문은 `Roadmap: WP-6`를 쓰고 로드맵 끝 날짜는 PR② 머지일이다.

| PR | 항목 | AC | 이유 |
|---|---|---|---|
| ① 필수 | F1, F3 | AC1~AC14 | F3은 시연 장면 3에 나온다. F1은 프롬프트만 바꾸는 작은 일이고 확장계획 "먼저 할 것"이다 |
| ② 나중 | F2, C5, I3, F4 | AC15~AC26 | 12/14에 남으면 이 PR의 남은 항목만 T2로 간다 (7.8절 1) |

### 1.2 H3을 WP-8로 옮김 (12-04 사용자 결정)

H3(직무별 강조 설명)은 H1(희망 직무 선택, WP-8 12/09, 12-05 일정 당김으로 12/08)이 있어야 강조할 직무를 안다. WP-6(12/05) 때는 직무 값이 없으므로 H1과 같은 묶음 WP-8에서 만든다. 로드맵·WBS·확장계획 1.2절·결정로그·#359·#362를 이 spec PR에서 같이 고친다.

### 1.3 용어

- **원래 수준**: 분석을 요청할 때 고른 수준 (`analyses.level`). 그 설명은 지금처럼 `analyses.overview`·`analysis_files.summary` 등 기존 컬럼에 있다.
- **수준 전환 작업(run)**: 원래 수준이 아닌 수준 하나의 설명을 백그라운드로 만드는 일. 분석·수준마다 하나 (`analysis_level_runs`).
- **단위(unit)**: 한 번에 만들어 저장하는 설명 묶음. 개요 1개, 파일 1개(파일 하나의 요약·왜 이렇게·흔한 오해), 흐름 1개(요약 + 단계 설명).
- **문단(paragraph)**: 고치기(I3)·신고(C5)의 대상. 단위 안의 글 하나로, 키는 `(level, targetType, targetId, field)`다.

| targetType | targetId | field |
|---|---|---|
| `OVERVIEW` | 분석 id | `summary` |
| `FILE` | `analysis_files.id` | `summary`, `whyThisWay`, `commonMisconception` |
| `FLOW` | `analysis_flows.id` | `summary`, `steps.{i}` (i = 0부터, 단계 설명) |

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_...()`. "주인"은 분석을 요청한 회원, "남"은 로그인한 다른 회원, "비회원"은 토큰 없는 요청, "링크 열람자"는 유효한 `X-Share-Token`을 보낸 요청(WP-1 AC18)이다. 남·비회원·링크 열람자는 분석 상세 GET과 같은 규칙으로 공개·링크 분석만 본다.

### PR① 필수

**F1 levelGuide 4단계 확대**

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `concept`·`interview`·`interview_feedback`·`recommend` 단계의 수준별 템플릿 12개가 | 렌더링하면 | 각 템플릿에 `{{levelGuide}}` 자리가 있고 그 수준 기준표(`prompts/_levels/<level>.md`)로만 채워진다. 손으로 쓴 "## 독자:" 문단과 `recommend`의 `{{level}}`은 없어지고, 단계 고유 지시(예: contextNote 쓰는 법, 질문 형식, 해요체)는 "기준표를 이 단계 출력에 맞게 적용하는 법" 줄로 남는다. 출력 JSON 스키마·mock fixture는 그대로이고 4단계 기존 테스트가 통과한다 |

**F3 수준 전환 (요청·실행)**

| ID | Given | When | Then |
|---|---|---|---|
| AC2 | 주인이 원래 수준 JUNIOR인 DONE 분석에서 | `POST /api/analyses/{id}/levels/SENIOR` `{ "focusFileId": 12 }` | 202와 작업 상태(`RUNNING` 또는 `PENDING`, `totalUnits` = 1 + 원래 수준 설명이 있는 파일 수 + DONE 흐름 수)를 받는다. 오늘 분석 한도가 1 줄어든다 (`GET /api/users/me/ai-usage`의 ANALYSIS `used` +1, 7.8절 27 "한도는 분석 1회") |
| AC3 | AC2의 작업이 | 실행되면 | 개요 → `focusFileId` 파일 → 나머지 파일(`explain.batch-size` 묶음) → 흐름 순으로 그 수준 프롬프트로 만들고 단위마다 바로 저장하며 `doneUnits`를 늘린다. 파일 프롬프트에는 **그 수준의 새 개요 요약**을 넣는다. 끝나면 `DONE`, `finishedAt` |
| AC4 | 원래 수준에서 만든 DONE 흐름이 | 다른 수준으로 만들어지면 | 원래 단계의 개수·순서·`layer`·`path`·`symbol`은 그대로이고 흐름 요약과 단계마다 `title`·`description`만 그 수준 글이 된다 (새 단계 `flow_level`, 6절). 응답 단계 수나 번호가 원래와 다르면 그 흐름은 실패한 단위다 |
| AC5 | 분석 상세를 볼 수 있는 누구나(주인·남·비회원·링크 열람자) | `GET /api/analyses/{id}/levels` | 수준 3개를 `BEGINNER→JUNIOR→SENIOR` 순으로 받는다: 원래 수준은 `ORIGINAL`, 작업이 없으면 `NONE`, 있으면 `PENDING`·`RUNNING`·`DONE`·`FAILED`·`CANCELED`와 `doneUnits`·`failedUnits`·`totalUnits`. `canRequest`는 주인이고 분석이 DONE이며 한도가 남았을 때만 true다 |
| AC6 | 분석 상세를 볼 수 있는 누구나 | `GET /api/analyses/{id}/explanations?level=SENIOR` | 그 수준에서 **만든 단위만** 받는다: `overview`(없으면 null), `files`(만든 파일만), `flows`(만든 흐름만). `level`을 빼거나 원래 수준이면 기존 컬럼의 설명을 같은 모양으로 받는다. 남·비회원·링크 열람자에게는 선정 파일만 들어간다 (WP-1 V2, F-28b로 설명한 선정 밖 파일은 주인만). 작업이 없는 수준이면 200, `status: NONE`, 빈 목록 |
| AC7 | 작업 중 일부 단위가 실패하면 (LLM 장애·JSON 검증 실패) | 끝까지 진행한 뒤 | 만든 단위가 1개 이상이면 `DONE`이고 `failedUnits`에 실패 수가 남는다. 만든 단위가 0이면 `FAILED`(`errorCode`)이고 **한도에서 빠진다** (ai-usage `used`가 요청 전 값으로 돌아감). 단 (#465 PR 리뷰, 12-11) 다시 연 작업(AC9)에 이미 만든 단위가 있으면 이번에 모두 실패해도 `DONE`과 `failedUnits`로 닫는다 (다 만든 수준이 실패로 보이거나 같은 날 이어 간 차감이 사라지지 않게. 빠진 단위는 "n개 없음 · 마저 만들기") |
| AC8 | 주인이 `PENDING`·`RUNNING` 작업을 | `DELETE /api/analyses/{id}/levels/SENIOR` | 204. 작업은 `CANCELED`가 되고 실행기는 다음 단위를 시작하기 전에 멈춘다. 이미 만든 단위는 남고, **취소할 때 응답을 기다리던 단위는 응답이 와도 버린다** (12-04 PR① 리뷰). 만든 단위가 0이면 한도에서 빠지고, 1개 이상이면 그대로 1회 차감이다. 분석을 지우면 진행 중인 작업도 같은 방식으로 취소된다 |
| AC9 | `FAILED`·`CANCELED`인 수준, 또는 (#465, 12-11) 끝난 뒤 단위가 늘어 빠진 단위가 있는 `DONE` 수준을 | 주인이 다시 요청하면 | 202. 같은 행을 다시 쓰고, 이미 만든 단위는 건너뛰고 **빠진 단위만** 만든다 (`totalUnits`는 빠진 단위 수가 아니라 전체 수, `doneUnits`는 이미 만든 수부터). 한도는 다시 1회 센다. 단 **같은 날 만든 단위가 있는 `CANCELED`·`DONE`을 다시 요청하면 그 차감을 이어 간다**(`made_units`를 0으로 되돌리지 않음, 다시 요청 → 바로 취소로 앞의 차감이 사라지지 않게, 12-04 PR① 리뷰). 빠진 단위가 없으면 한도를 쓰지 않고 바로 `DONE`. 취소 직후 다시 요청해도 옛 작업은 새 작업의 행에 쓰지 않는다 (`attempt`, 4절) |
| AC10 | 요청이 | 규칙에 맞지 않으면 | 순서대로: 비회원 401 → 남의 분석·없는 분석·삭제한 분석 404 `ANALYSIS_404` → `level` 값 틀림 400 `COMMON_400` → 분석이 DONE이 아님 409 `ANALYSIS_014` → 원래 수준이거나 진행 중인 그 수준, 또는 빠진 단위가 없는 `DONE` 수준 409 `ANALYSIS_015` (#465: 끝난 뒤 선별 밖 파일 설명·WP-5로 넣은 파일·새 흐름이 생겼으면 AC9처럼 빠진 단위만 만든다. 수준 목록은 `DONE` 수준의 `doneUnits`·`totalUnits`를 지금 단위 기준으로 주고 화면은 주인에게 "n개 없음 · 마저 만들기") → 다른 수준이 진행 중 409 `ANALYSIS_016` → `focusFileId`가 이 분석의 설명 있는 파일이 아님 400 `COMMON_400` → 한도 없음 429 `ANALYSIS_429`. 취소할 작업이 없으면(`NONE`·`DONE`·`FAILED`·`CANCELED`·원래 수준) 409 `ANALYSIS_017` |
| AC11 | 실행기 큐가 가득 차 작업을 거절하거나, 서버가 작업 중 재기동되면 | 거절 즉시 / 기동 때 | 그 작업은 `FAILED`(`ANALYSIS_500`)가 되고 한도에서 빠진다 (F-28b `failInterrupted`와 같은 방식, `AnalysisRecovery`) |
| AC12 | 하루 분석 한도를 셀 때 | `AnalysisUsageCounter.countSince` | 분석 요청 수 + 오늘 요청한 수준 전환 작업 중 `PENDING`·`RUNNING`과 "만든 단위가 1개 이상인 `DONE`·`CANCELED`" 수를 더한다. `FAILED`, "만든 단위 0인 `CANCELED`", 만들 것이 없어 바로 닫은 `DONE`은 세지 않는다. 다시 요청(AC9)은 `requested_at`을 새로 쓴다 |

**F3 화면**

| ID | Given | When | Then |
|---|---|---|---|
| AC13 | 주인이 분석 상세(DONE)에서 | 수준 탭(입문·주니어·숙련, 원래 수준에 "원래" 표시)을 누르면 | 만든 수준이면 개요·파일·흐름 탭의 설명이 바로 그 수준으로 바뀌고 보던 탭·파일·흐름은 그대로다. 없는 수준이면 바로 요청하고(지금 보는 파일을 `focusFileId`로) 탭 아래에 "숙련 설명을 만드는 중… 3/12 · 남은 n회 · 실패 시 차감 없음 · 취소" 한 줄을 보이며 기존 설명은 흐리게 둔다. 3초마다 `levels`를 다시 읽어 지금 보는 파일·개요가 만들어지면 바로 바꾸고, 끝나면 "방금 만듦" 표시. `[`·`]` 키는 **만든 수준 사이에서만** 옮긴다(입력창에 포커스가 있으면 무시). 주소에 `?level=`이 남아 새로고침·뒤로 가기에도 유지된다 |
| AC14 | 남·비회원·링크 열람자이거나 주인의 한도가 0이면 | 수준 탭을 보면 | 없는 수준 탭은 비활성이고 아래에 이유 한 줄("분석 주인만 다른 수준을 만들 수 있어요" / "오늘 분석 횟수를 모두 썼어요"). 작업이 `FAILED`면 빨간 한 줄과 "다시 시도"(주인만). 만든 수준에서 빠진 파일·흐름을 열면 "이 수준 설명이 없어요 · 원래 수준으로 보기"를 보인다. (#379) 일부 만들고 취소된 수준(`CANCELED`, doneUnits < totalUnits)은 주인에게 "n/m 만들고 멈춤 · 이어서 만들기", 보는 수준 설명 조회가 실패하면 "설명을 불러오지 못했어요 · 다시 시도"(흐리게 두지 않음), 남은 분석 횟수·초기화 시각이 바뀌면(자정 지남) 수준 목록을 다시 읽어 요청 가능 여부를 맞춘다 |

### PR② 나중

**F2 프로젝트를 관통하는 비유**

| ID | Given | When | Then |
|---|---|---|---|
| AC15 | 입문(BEGINNER) 개요를 만들 때 (분석 파이프라인·수준 전환 모두) | LLM이 `metaphor`를 돌려주면 | 검증(`theme` 1~30자, `mappings` 1~8개, `layer`는 `LayerRole` 허용값, `role` 1~60자) 뒤 개요 JSON에 저장하고 상세·`explanations` 응답의 `overview.metaphor`로 준다. 검증에 실패하면 `metaphor`만 null이고 개요는 성공이다. 주니어·숙련 개요는 늘 null이다 |
| AC16 | 입문 파일 설명·흐름 생성·흐름 수준 전환 프롬프트를 | 렌더링하면 | `{{projectMetaphor}}` 자리에 그 분석 입문 개요의 비유("식당 — controller: 주문을 받는 직원, …")가 들어가고 "이 비유를 이어 쓰고 새 비유를 만들지 않는다" 지시가 있다. 비유가 없으면(옛 분석·검증 실패) "(없음)"이 들어가고 기준표대로 비유 하나를 고른다 |
| AC17 | 입문 설명을 보는 사람이 | 개요 탭을 열면 | 요약 아래 "이 프로젝트의 비유: 식당" 인용 상자(왼쪽 세로줄)와 레이어 → 역할 목록이 보인다. `metaphor`가 null이면 상자가 없다 |

**C5 "틀렸어요" 신고**

| ID | Given | When | Then |
|---|---|---|---|
| AC18 | 분석을 볼 수 있는 로그인 회원(주인 포함)이 | `POST /api/analyses/{id}/explanation-reports` `{level, targetType, targetId, field, reason}` (`reason` = `CODE_MISMATCH`·`HARD_TO_UNDERSTAND`·`LEVEL_MISMATCH`) | 200과 `{ "reason": "LEVEL_MISMATCH" }`. 같은 회원이 같은 문단을 다시 신고하면 행은 하나이고 `reason`만 바뀐다. `explanations` 응답의 그 문단 `myReport`가 그 이유가 된다(로그인 회원만, 비회원은 null) |
| AC19 | 신고가 | 규칙에 맞지 않으면 | 비회원(링크 열람자 포함) 401 → 볼 수 없는 분석 404 `ANALYSIS_404` → `reason`·`targetType`·`field` 형식 틀림 400 `COMMON_400` → 그 수준에 그 문단이 없음(만들지 않은 단위, 남에게 안 보이는 선정 밖 파일 포함) 404 `ANALYSIS_018` |
| AC20 | 로그인 회원이 문단 아래 "틀렸어요"를 누르면 | 이유 3개(코드와 달라요·이해가 안 돼요·수준이 안 맞아요) 중 하나를 고르면 | 바로 닫히고 "알려 주셔서 고마워요" 알림이 뜬다. 이미 신고한 문단은 "신고함 · 이유 바꾸기"로 보인다. 비회원에게는 버튼이 없다 |

**I3 설명 고치기·메모 (원본 유지)**

| ID | Given | When | Then |
|---|---|---|---|
| AC21 | 주인이 | `PUT /api/analyses/{id}/explanation-notes` `{level, targetType, targetId, field, text: "고친 글", memo: null}` | 200. `explanations` 응답에서 그 문단은 `text` = 고친 글, `edited: true`, `aiText` = AI 원문으로 **누구에게나**(남·비회원·링크 열람자) 보인다. 원본 행(`analyses.overview`·`analysis_files.*`·`analysis_flows.*`·수준 전환 설명)은 바뀌지 않는다 |
| AC22 | 주인이 `memo`를 적으면 | `explanations`를 읽을 때 | 주인 응답에만 `memo`가 있고 남·비회원·링크 열람자 응답에서는 `memo`가 null이다 |
| AC23 | 수정·메모를 | 되돌리거나 규칙에 맞지 않게 보내면 | `text: null`이면 수정만 지워 `edited: false`, `memo: null`이면 메모만 지우고 둘 다 null이면 행을 지운다. `DELETE /api/analyses/{id}/explanation-notes?level=&targetType=&targetId=&field=`는 둘 다 지우고 204. 검증: 비회원 401 → 주인 아님 404 `ANALYSIS_404` → `text` 1~2,000자·`memo` 1~500자·형식 틀림 400 `COMMON_400` → 그 수준에 없는 문단 404 `ANALYSIS_018` |
| AC24 | 문단을 보는 사람이 | 화면에서 | 주인에게는 문단 옆 "고치기"가 있어 그 자리에서 편집하고(Esc 취소, 저장 버튼), 메모를 적는다. 고친 문단에는 누구에게나 "작성자 수정" 표시와 "원본 보기"(AI 원문으로 바꿔 보기)가 있고, 주인에게는 "되돌리기"가 있다 |

**F4 수준 지표**

| ID | Given | When | Then |
|---|---|---|---|
| AC25 | 관리자가 | `GET /api/admin/explanation-reports/stats?days=30` | 수준별로 `explanationSets`(기간 안에 DONE이 된 원래 수준 분석 + DONE 수준 전환 작업 수), 이유별 신고 수, `levelMismatchRate`(LEVEL_MISMATCH 신고가 하나라도 있는 묶음 / `explanationSets`, 소수 셋째 자리), 그리고 수준 전환 방향(`from`(원래 수준) → `to`, DONE 작업 수, "더 쉽게"는 아래 수준으로)을 받는다. `days`는 1~90(기본 30, 밖이면 400). 관리자가 아니면 403, 비회원 401 |
| AC26 | 관리자가 | 관리자 홈의 "설명 신고·수준 지표"로 가면 (`/admin/explanation-reports`) | 수준별 표(묶음 수·이유별 신고·수준 안 맞음 비율)와 전환 방향 표, 기간 선택(7·30·90일)이 보인다. 데이터가 없으면 "아직 신고가 없어요" |

## 3. API 계약

> Swagger Tag: `분석` (수준·설명·고치기·신고), `관리자` (지표). `docs/api/openapi.json`을 함께 커밋한다.

### `POST /api/analyses/{id}/levels/{level}` (PR①)

- 권한: 로그인 필요, 주인만
- 요청 (본문은 없어도 된다)

```json
{ "focusFileId": 12 }
```

- 응답 `202`

```json
{ "level": "SENIOR", "status": "PENDING", "doneUnits": 0, "failedUnits": 0, "totalUnits": 12,
  "errorCode": null, "requestedAt": "2026-12-05T10:00:00+09:00", "finishedAt": null }
```

- 접수 직후는 늘 `PENDING`이고 작업이 시작되면 `RUNNING`이 된다 (다시 요청해도 PENDING부터)
- 에러: AC10 순서 (401 / 404 `ANALYSIS_404` / 400 `COMMON_400` / 409 `ANALYSIS_014`·`ANALYSIS_015`·`ANALYSIS_016` / 429 `ANALYSIS_429`)

### `DELETE /api/analyses/{id}/levels/{level}` (PR①)

- 권한: 로그인 필요, 주인만. 응답 `204`. 에러 401 / 404 `ANALYSIS_404` / 400 / 409 `ANALYSIS_017`

### `GET /api/analyses/{id}/levels` (PR①, 공개 GET)

- 권한: 분석 상세와 같음 (주인·공개 분석은 누구나·비밀 링크). `SecurityConfig.PUBLIC_GET_PATHS` ANALYSIS 블록에 더한다
- 응답 `200`

```json
{
  "originalLevel": "JUNIOR",
  "canRequest": true,
  "levels": [
    { "level": "BEGINNER", "status": "DONE", "doneUnits": 11, "failedUnits": 1, "totalUnits": 12, "errorCode": null,
      "requestedAt": "2026-12-05T10:00:00+09:00", "finishedAt": "2026-12-05T10:03:10+09:00" },
    { "level": "JUNIOR", "status": "ORIGINAL", "doneUnits": 0, "failedUnits": 0, "totalUnits": 0, "errorCode": null,
      "requestedAt": null, "finishedAt": null },
    { "level": "SENIOR", "status": "NONE", "doneUnits": 0, "failedUnits": 0, "totalUnits": 0, "errorCode": null,
      "requestedAt": null, "finishedAt": null }
  ]
}
```

- 에러: 404 `ANALYSIS_404`

### `GET /api/analyses/{id}/explanations?level=SENIOR` (PR①, 공개 GET, PR②에서 문단 필드 추가)

- 권한: 분석 상세와 같음. `level`을 빼면 원래 수준
- 응답 `200` (문단 객체 P는 PR①에서 `{ "text" }`, PR②에서 `edited`·`aiText`·`memo`·`myReport`가 더해진다)

```json
{
  "level": "SENIOR",
  "status": "RUNNING",
  "overview": {
    "summary": { "text": "읽기·쓰기 서비스를 나눠 조회를 화면에 맞췄습니다.", "edited": false, "aiText": null, "memo": null, "myReport": null },
    "layers": [ { "layer": "service", "role": "트랜잭션 경계와 규칙 검사" } ],
    "readingOrder": [ { "path": "src/main/java/com/example/todo/TodoController.java", "reason": "요청 입구" } ],
    "metaphor": null  // PR② F2(AC15)에서 더한다. PR①에는 없다
  },
  "files": [
    { "fileId": 12, "path": "src/main/java/com/example/todo/TodoService.java", "layer": "service", "role": "트랜잭션 경계",
      "summary": { "text": "…", "edited": true, "aiText": "…", "memo": "면접에서 이 문장 쓰기", "myReport": null },
      "whyThisWay": { "text": "…" }, "commonMisconception": null }
  ],
  "flows": [
    { "flowId": 3, "endpoint": "POST /api/todos", "summary": { "text": "…" },
      "steps": [ { "no": 1, "layer": "controller", "fileId": 11, "path": "…/TodoController.java", "symbol": "create", "title": "요청 받기",
                   "description": { "text": "…" } } ] }
  ]
}
```

- 파일 `layer`, 단계 `no`·`fileId`(선별 밖·못 찾은 파일이면 null)는 원래 파일·흐름 값이다 (FE가 파일 탭 링크·단계 맞추기에 쓴다, 구현 때 더함)
- `overview.layers`·`readingOrder`·`techStack`·`apis`는 고치기·신고 대상이 아니다. 개요의 `techStack`·`apis`는 수준과 무관하므로 원래 개요 값을 쓰고 이 응답에는 넣지 않는다 (FE는 상세 응답 값을 쓴다)
- 에러: 400 `COMMON_400`(level 형식), 404 `ANALYSIS_404`

### `PUT /api/analyses/{id}/explanation-notes` · `DELETE` (PR②)

- 권한: 로그인 필요, 주인만
- 요청 `PUT`

```json
{ "level": "SENIOR", "targetType": "FILE", "targetId": 12, "field": "summary", "text": "고친 글", "memo": null }
```

- 응답 `200`: 바뀐 문단 P (`{ "text": "고친 글", "edited": true, "aiText": "…", "memo": null, "myReport": null }`). `DELETE ?level=&targetType=&targetId=&field=` → `204`
- 에러: AC23 순서

### `POST /api/analyses/{id}/explanation-reports` (PR②)

- 권한: 로그인 필요, 분석을 볼 수 있는 회원
- 요청 `{ "level": "SENIOR", "targetType": "FLOW", "targetId": 3, "field": "steps.1", "reason": "LEVEL_MISMATCH" }`
- 응답 `200` `{ "reason": "LEVEL_MISMATCH" }`
- 에러: AC19 순서

### `GET /api/admin/explanation-reports/stats?days=30` (PR②)

- 권한: ADMIN
- 응답 `200`

```json
{
  "days": 30,
  "levels": [
    { "level": "BEGINNER", "explanationSets": 14, "reports": { "CODE_MISMATCH": 2, "HARD_TO_UNDERSTAND": 1, "LEVEL_MISMATCH": 3 }, "levelMismatchRate": 0.143 },
    { "level": "JUNIOR", "explanationSets": 20, "reports": { "CODE_MISMATCH": 0, "HARD_TO_UNDERSTAND": 0, "LEVEL_MISMATCH": 0 }, "levelMismatchRate": 0.0 },
    { "level": "SENIOR", "explanationSets": 5, "reports": { "CODE_MISMATCH": 1, "HARD_TO_UNDERSTAND": 0, "LEVEL_MISMATCH": 1 }, "levelMismatchRate": 0.2 }
  ],
  "switches": [ { "from": "JUNIOR", "to": "BEGINNER", "count": 4 }, { "from": "JUNIOR", "to": "SENIOR", "count": 2 } ]
}
```

- 에러: 400 `COMMON_400`(days), 401, 403

### 새 에러 코드 (`ErrorCode`)

| 코드 | 상태 | 메시지 |
|---|---|---|
| `ANALYSIS_014` | 409 | 분석이 끝난 뒤에 다른 수준 설명을 요청할 수 있습니다. |
| `ANALYSIS_015` | 409 | 이미 있거나 만드는 중인 수준입니다. |
| `ANALYSIS_016` | 409 | 다른 수준 설명을 만드는 중입니다. 끝난 뒤 다시 요청해 주세요. |
| `ANALYSIS_017` | 409 | 취소할 수 있는 수준 설명 작업이 없습니다. |
| `ANALYSIS_018` | 404 | 설명 문단을 찾을 수 없습니다. (PR②) |

## 4. DB 변경

번호는 구현 때 `node scripts/next-migration.mjs`로 정한다 (WP-4 레인이 V33을 먼저 쓸 수 있다). 파일 이름은 아래와 같다.

### PR① `V{n}__analysis_level_runs.sql`

```sql
-- WP-6 F3 수준 전환 (docs/specs/WP-6-level-explain.md 4절)
CREATE TABLE analysis_level_runs (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    analysis_id   BIGINT      NOT NULL,
    level         ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    status        VARCHAR(16) NOT NULL COMMENT 'PENDING·RUNNING·DONE·FAILED·CANCELED',
    focus_file_id BIGINT      NULL     COMMENT '먼저 만들 파일 (지금 보는 파일)',
    total_units   INT         NOT NULL DEFAULT 0,
    done_units    INT         NOT NULL DEFAULT 0,
    made_units    INT         NOT NULL DEFAULT 0 COMMENT '이번 요청에서 만든 단위 수. 0이면 한도에서 빠진다 (AC7·AC8·AC12)',
    failed_units  INT         NOT NULL DEFAULT 0,
    error_code    VARCHAR(30) NULL,
    requested_by  BIGINT      NOT NULL,
    requested_at  DATETIME    NOT NULL COMMENT '하루 분석 한도 세기 (AC12). 다시 요청하면 새로 쓴다',
    finished_at   DATETIME    NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_level_runs (analysis_id, level),
    KEY idx_analysis_level_runs_user_requested (requested_by, requested_at),
    KEY idx_analysis_level_runs_status (status),
    CONSTRAINT fk_analysis_level_runs_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE,
    CONSTRAINT fk_analysis_level_runs_user FOREIGN KEY (requested_by) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE analysis_level_explanations (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    analysis_id  BIGINT      NOT NULL,
    level        ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    target_type  VARCHAR(10) NOT NULL COMMENT 'OVERVIEW·FILE·FLOW',
    target_id    BIGINT      NOT NULL COMMENT 'OVERVIEW면 분석 id, FILE이면 analysis_files.id, FLOW면 analysis_flows.id',
    content      JSON        NOT NULL COMMENT 'OVERVIEW {summary, layers, readingOrder} · FILE {role, summary, whyThisWay, commonMisconception} · FLOW {summary, steps[{title, description}]}',
    created_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_level_explanations (analysis_id, level, target_type, target_id),
    CONSTRAINT fk_analysis_level_explanations_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);
```

- `attempt`(PR① 리뷰로 더함, 12-04, V34 `analysis_level_runs_attempt`): 다시 요청(AC9)마다 +1. 작업은 시작 때 읽은 값을 들고 다니고 시작·단위 셈·저장·끝내기를 모두 `attempt`가 같고 `RUNNING`일 때만 한다. 취소 직후 다시 요청하면 옛 작업과 새 작업이 같은 행을 함께 쓰던 경합(단위 수 초과, 새 작업 도중 행이 닫힘, 크레딧 두 배)을 막는다. 단위는 셈(행 잠금)을 먼저 하고 저장하므로 취소 뒤에 온 응답은 저장되지 않는다 (AC8). 잠금 순서는 취소·삭제·다시 요청과 같이 분석 행 → 작업 행이다 (저장은 분석 행 공유 잠금부터, PR #378 Codex).
- `made_units`(구현 때 더함, 12-04): AC7·AC8·AC12의 "만든 단위가 0이면 한도에서 빠진다"를 다시 요청(AC9) 때도 이번 요청 기준으로 판정하려고 `done_units`(이미 만든 수부터 셈)와 따로 센다. 취소·실패 뒤 빠진 단위가 없는 수준을 다시 요청하면 한도를 쓰지 않고 바로 `DONE`이다.
- 원래 수준 설명은 옮기지 않는다 (기존 컬럼 그대로). `explanations` 조회가 원래 수준이면 기존 컬럼을, 아니면 이 표를 읽는다.
- 파일·흐름 행이 지워지는 경로(E3 흐름 삭제는 WP-5)가 생기면 조회는 `analysis_files`·`analysis_flows`와 join해 남은 것만 낸다.

### PR② `V{n}__explanation_notes_reports.sql`

```sql
-- WP-6 I3 설명 고치기·메모, C5 "틀렸어요" 신고 (docs/specs/WP-6-level-explain.md 4절)
CREATE TABLE explanation_notes (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    analysis_id  BIGINT      NOT NULL,
    level        ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    target_type  VARCHAR(10) NOT NULL,
    target_id    BIGINT      NOT NULL,
    field        VARCHAR(40) NOT NULL COMMENT 'summary·whyThisWay·commonMisconception·steps.{i}',
    edited_text  TEXT        NULL     COMMENT '주인이 고친 글 (누구에게나 보임). NULL이면 AI 원문',
    memo         VARCHAR(500) NULL    COMMENT '주인만 보는 메모',
    updated_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_explanation_notes (analysis_id, level, target_type, target_id, field),
    CONSTRAINT fk_explanation_notes_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);

CREATE TABLE explanation_reports (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    user_id      BIGINT      NOT NULL,
    analysis_id  BIGINT      NOT NULL,
    level        ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    target_type  VARCHAR(10) NOT NULL,
    target_id    BIGINT      NOT NULL,
    field        VARCHAR(40) NOT NULL,
    reason       VARCHAR(30) NOT NULL COMMENT 'CODE_MISMATCH·HARD_TO_UNDERSTAND·LEVEL_MISMATCH',
    created_at   DATETIME    NOT NULL,
    updated_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_explanation_reports (user_id, analysis_id, level, target_type, target_id, field),
    KEY idx_explanation_reports_created (created_at),
    CONSTRAINT fk_explanation_reports_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_explanation_reports_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);
```

- F2는 DB 변경이 없다 (개요 JSON에 `metaphor` 필드가 더해질 뿐, 옛 행은 null). 수준 전환 개요는 `analysis_level_explanations.content.metaphor`에 둔다 (구현 때 정함).
- PR② 구현 때 정함 (12-05): V35. F4 "기간 안에 DONE이 된 원래 수준 분석"은 분석에 끝난 시각 컬럼이 없어 DONE 분석의 `updated_at`으로 센다. `levelMismatchRate`는 기간 밖에 만든 묶음에 달린 신고 때문에 1을 넘을 수 있어 1로 자른다. 신고는 비밀 링크로 본 **로그인 회원**도 할 수 있다(`X-Share-Token` 함께, 비회원은 401). 고친 글이 없고 메모만 있으면 `edited: false`·`aiText: null`이다. (PR② 리뷰 반영) F4 지표는 지운 분석(`deleted_at`)의 묶음·전환·신고를 모두 세지 않는다(지우면 `updated_at`이 바뀌어 옛 분석이 기간 안 묶음이 되는 것도 막는다). 비유 `mappings`에서 같은 `layer`가 다시 오면 처음 역할만 남긴다.
- 산출물: ERD(`docs/산출물/03-*`)에 표 4개, 요구사항 정의서·API 명세 표에 행을 같은 PR에서 더한다. 스크린샷 재촬영은 ST-1 (확장계획 R13).

## 5. 프론트엔드

UI v2 토큰(UV-1, 12/06)을 기다리지 않고 지금 F-29a 토큰·공통 부품으로 만든다 (7.8절 3).

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/analyses/:id` → `AnalysisDetailView.vue` (`?level=` 쿼리 추가). PR② `/admin/explanation-reports` → `views/admin/AdminExplanationReportsView.vue`(구현 때 정함: 관리자 홈 링크 대신 다른 관리 화면처럼 사이드 메뉴 `meta.adminNav` "설명 신고·수준 지표", route는 `routes/analysis.js` `adminChildren`이고 공통 `admin.js`는 합치기 한 줄) |
| 컴포넌트 | PR① `components/analysis/LevelSwitcher.vue`(탭 3개·진행 줄·취소·`[` `]`), 개요·파일·흐름 탭(`AnalysisOverviewTab`·`AnalysisFilesTab`·`AnalysisFlowsTab`/`AnalysisFlowCard`)은 설명 글을 store에서 읽는다. PR② `components/analysis/ExplanationParagraph.vue`(글·작성자 수정·원본 보기·고치기·메모·틀렸어요), 개요 비유 상자 |
| store | `stores/analysisExplanations.js` (Pinia): 분석 id·지금 수준·수준 목록·수준별 설명 캐시·진행 중 폴링(3초, 화면을 떠나면 멈춤) |
| API 함수 | `src/api/analysisExplanations.js`: `fetchLevels()`, `requestLevel()`, `cancelLevel()`, `fetchExplanations()` / PR② `saveExplanationNote()`, `deleteExplanationNote()`, `reportExplanation()` / `src/api/adminExplanationReports.js` `fetchExplanationReportStats()` |
| 상태별 UI | 진행 줄(만드는 중 n/m·남은 횟수·실패 시 차감 없음·취소), 실패 빨간 한 줄 + 다시 시도, 빠진 단위 안내, 비활성 탭 이유 한 줄 (확장계획 "공통 부품 상태") |

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | F3 수준 전환 작업: 기존 `OVERVIEW`·`FILE` 단계를 **목표 수준**으로 다시 부르고, 흐름은 새 단계 `FLOW_LEVEL`. F1은 `CONCEPT`·`INTERVIEW`·`INTERVIEW_FEEDBACK`·`RECOMMEND` 템플릿만 바꾼다 |
| 프롬프트 파일 | F1: `prompts/{concept,interview,interview_feedback,recommend}/<level>.md`. F3: `prompts/flow_level/<level>.md` (새, `{{levelGuide}}`·`{{projectName}}`·`{{endpoint}}`·`{{overviewSummary}}`(그 수준의 새 개요 요약)·`{{steps}}`(`<<<STEP no=n layer= path= symbol=>>>` + 원래 단계 이름)·`{{files}}`(원래 흐름 생성과 같은 입력 파일, `FlowContextBuilder`) 자리. 구현 때 코드 조각을 단계마다 자르지 않고 원래 생성과 같은 파일 묶음으로 넣었다). F2: `prompts/overview/beginner.md`에 `metaphor` 출력 지시, `prompts/{file,flow,flow_level}/beginner.md`에 `{{projectMetaphor}}` |
| 입력 | 수준 전환 개요·파일: 원래 파이프라인과 같은 입력(선정 파일 원문, 파일 묶음). 흐름: 원래 흐름의 단계 목록과 단계마다 원래 생성 때와 같은 코드 조각 |
| Mock fixture | `llm-fixtures/flow_level/<level>.json` 3개 (새). `MockLlmClient`가 프롬프트의 `<<<STEP no=n>>>`마다 단계 하나씩 채운다(`fillQuizChecks`와 같은 방식). F2: `llm-fixtures/overview/beginner.json`에 `metaphor`. **fixture는 dev·demo 데이터와 직접 쓴 예로만 만든다 (eval 금지, 절대 규칙 11·R14)** |
| 캐시·재사용 | (분석, 수준, 단위)마다 한 번 만들어 저장하고, 분석을 지우면 수준 설명과 고친 글·메모를 함께 지운다(#457, 작업 행은 코드·글 없이 하루 한도를 세므로 남기고 신고 `explanation_reports`는 관리자 지표용으로 남긴다). 다시 요청은 빠진 단위만 만든다(AC9). P-1b 증분 재분석은 원래 수준만 복사하고 수준 전환 설명은 복사하지 않는다(범위 밖) |
| 실행기 | F-28b 실행기 방식(`@TransactionalEventListener(AFTER_COMMIT)` → 전용 `ThreadPoolTaskExecutor`, 거절 시 FAILED). 단위마다 작업 상태를 다시 읽어 `CANCELED`면 멈춘다 |

`flow_level` 출력:

```json
{ "summary": "요청이 컨트롤러에서 검증된 뒤 서비스의 트랜잭션 안에서 저장됩니다.",
  "steps": [ { "no": 1, "title": "요청 받기", "description": "@PostMapping create가 @Valid로 본문을 검사합니다." } ] }
```

F2 `overview` 입문 출력에 더해지는 필드 (스키마는 OpenAI strict 규칙대로 `metaphor`를 required + `anyOf [object, null]`로 두어 주니어·숙련은 null을 낸다, 구현 때 정함):

```json
{ "metaphor": { "theme": "식당", "mappings": [ { "layer": "controller", "role": "주문을 받는 직원" }, { "layer": "service", "role": "요리사" }, { "layer": "mapper", "role": "창고 관리인" } ] } }
```

- F1·F3·F2는 출력 품질이 바뀌므로 EV-3(12/15~16)에서 함께 잰다. 실제 LLM 확인은 사람이 요청할 때만 `prompt-evaluator`로 한다 (절대 규칙 6). 평가 러너가 `flow_level`을 돌리는 것은 범위 밖이다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `PromptTemplatesTest#AC1_...`(단계 목록에 4단계 더함), 기존 `ConceptExtractorTest`·`InterviewGeneratorTest`·`InterviewFeedbackPromptsTest`·`RecommendationApiTest` | 단위 |
| AC2·AC5·AC6·AC10 | `AnalysisLevelControllerTest#AC2_...` 등 | MockMvc 통합 (Testcontainers) |
| AC3·AC4·AC7·AC8·AC9 | `LevelRunJobTest#AC3_...` (가짜 LlmClient로 순서·실패 주입·취소) | 통합 |
| AC4 | `FlowLevelExplainerTest`, `MockLlmClientTest#flow_level_단계마다_채운다` | 단위 |
| AC11 | `LevelRunLauncherTest#AC11_거절하면_FAILED`, `AnalysisRecoveryTest#AC11_...` | 통합 |
| AC12 | `AnalysisLevelUsageTest#AC12_...` (새), `AiUsageLimitTest`(기존 통과) | 통합 |
| AC13·AC14 | `components/analysis/__tests__/LevelSwitcher.spec.js`, `stores/__tests__/analysisExplanations.spec.js`, `views/__tests__/AnalysisDetailView.spec.js` | Vitest |
| AC15·AC16 | `OverviewExplainerTest#AC15_...`, `FileExplainerTest#AC16_...`, `FlowGeneratorTest#AC16_...` | 단위 |
| AC17 | `AnalysisOverviewTab.spec.js#AC17` | Vitest |
| AC18·AC19 | `ExplanationReportControllerTest` | MockMvc 통합 |
| AC20·AC24 | `ExplanationParagraph.spec.js` | Vitest |
| AC21~AC23 | `ExplanationNoteControllerTest` | MockMvc 통합 |
| AC25 | `AdminExplanationStatsControllerTest` | MockMvc 통합 |
| AC26 | `views/admin/__tests__/AdminExplanationReportsView.spec.js` | Vitest |
| 화면 | ui-verifier: 분석 상세 수준 탭 전환·만드는 중·실패, 고치기·틀렸어요, 관리자 지표 (데스크톱·모바일) | E2E 점검 |

## 8. 범위 밖

- **H3 직무별 강조 설명** → WP-8 (1.2절)
- 개념 연결 문장(`contextNote`)·퀴즈·면접 질문·소개 스크립트를 다른 수준으로 다시 만들기 (12-04 사용자 결정: F3은 개요·파일·흐름 설명만)
- 수준 전환 뒤 새로 만든 흐름을 다른 수준으로 자동으로 만들기 (그 흐름은 원래 수준만 있고 "이 수준 설명이 없어요"로 보인다). 만든 수준 지우기·다시 만들기
- 수준 전환 설명의 증분 재분석 복사 (P-1b), 시연 장면 3용 사전 생성 (ST-1·O-1에서 배포 DB에 만든다, 7.8절 27)
- 워크스페이스 선로·줄 팝오버·"■ 코드로 확인" (WP-5). WP-5는 이 spec의 `levels`·`explanations` API를 그대로 쓴다
- F-30의 나머지(설명 "이해됐어요/어려워요", 퀴즈 문항 신고, #110) → T2. 신고에 따른 자동 조치(설명 다시 만들기·숨기기)
- 평가 러너·채점기 변경 (F4는 서비스 안 지표만, 오프라인 D 수준 혼동 행렬은 E-3에 있음). EV-2 하락을 겨냥한 개요·파일·흐름 프롬프트 개선은 EV-3
- 남에게 메모 보이기, 고친 설명의 변경 이력

## 9. 결정 필요

- 없음 (12-04 사용자 결정 4개를 본문에 반영: H3 → WP-8, F3 범위 = 개요·파일·흐름, I3 수정은 모두에게 "작성자 수정", F4 = C5 신고 집계 관리자 API·표)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/WP-6-level-explain`
- [x] PR① Flyway `analysis_level_runs`·`analysis_level_explanations` (V33), 리뷰 반영 `attempt` (V34)
- [x] PR① AC1 (F1 템플릿 12개), AC2~AC12 BE (`AnalysisLevelControllerTest`·`LevelRunJobTest`·`LevelRunLauncherTest`)
- [x] PR① AC1~AC14 실패 테스트 (red) → BE·FE 구현 (green). FE AC13·AC14: `LevelSwitcher`·`LevelMissingNote`, store `analysisExplanations`, 개요·파일·흐름 탭이 수준 글을 읽음 (`LevelSwitcher.spec.js` 9·store 7·탭 7·상세 5)
- [x] PR① `flow_level` 프롬프트 3개·mock fixture 3개 (eval 데이터 안 씀 확인, R14: fixture는 직접 쓴 일반 문장)
- [x] PR① Swagger + `openapi.json`, `SecurityConfig` 공개 GET 2개 (@JoonseobKim 멘션은 PR 본문)
- [x] PR① contract-checker·ui-verifier·reviewer, 산출물(ERD·요구사항·API 명세 표) — contract-checker(막는 불일치 0)·ui-verifier(치명 0)·산출물(ERD·요구사항·화면 설계서+스크린샷 6장)·reviewer(반드시 1·권장 → d00aa25, 결정로그 12-05). API 명세(07)는 생성본이라 `/progress`에서
- [x] PR② Flyway `explanation_notes`·`explanation_reports` (V35)
- [x] PR② BE AC15~AC19·AC21~AC23·AC25 (`OverviewExplainerTest`·`FileExplainerTest`·`FlowGeneratorTest`·`LevelRunJobTest` AC15·16, `ExplanationNoteControllerTest`·`ExplanationReportControllerTest`·`AdminExplanationStatsControllerTest`·`ExplanationStatsServiceTest`)
- [x] PR② FE AC17·AC20·AC24·AC26, #379 흡수 (`ExplanationParagraph.spec.js` 10·`AnalysisOverviewTab.spec.js` AC17 3·`AdminExplanationReportsView.spec.js` 4·`LevelSwitcher.spec.js` #379 4·store 2. 원래 수준 설명도 문단 메타(고친 글·메모·신고)용으로 읽게 바뀌어 store·상세 테스트 기대값 조정)
- [x] PR② Swagger + `openapi.json`, 관리자 화면(공통 폴더, @JoonseobKim 멘션) — `/admin/explanation-reports`는 `routes/analysis.js` `adminChildren`(A)로, `admin.js`(공통)는 합치기 한 줄
- [x] PR② contract-checker·ui-verifier·reviewer, 산출물 — contract-checker(막는 것 0, 권장 4 반영 b2406a89, `/pr-review` 때 다시 0)·ui-verifier(치명 0·권장 0, 관리자 SC-33은 ADMIN 계정이 없어 단위 테스트로만)·산출물(ERD·요구사항·화면 설계서+스크린샷 6장)·reviewer(반드시 0·권장 4 → f90674ed, 결정로그 12-05, 흐름 재생 패널 → #380)
- [x] PR CI 초록·Codex COMPLETE — PR① #378 ✅ (Codex ✅ 7b2f592, P1 2건 고침·P2 3건 → #379) / PR② #381 ✅ (Codex ✅ 83a490f, P1 2건 고침 172ee8f7: 비밀 링크 신고 토큰 헤더·새 문단 원래 수준 다시 읽기)
- [x] 상태 DONE (PR #381, 12/05)
